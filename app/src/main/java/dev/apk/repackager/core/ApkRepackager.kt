package dev.apk.repackager.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.android.apksig.ApkSigner
import com.android.apksig.ApkVerifier
import com.reandroid.apk.ApkModule
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import java.io.File

data class RepackageRequest(
    val sourceApk: File,
    val originalPackage: String,
    val newPackage: String,
    val displayName: String
)

data class RepackageOutput(
    val file: File,
    val packageName: String,
    val displayName: String,
    val signerSha256: String,
    val iconBadgeApplied: Boolean,
    val iconBadgeWarning: String?
)

/** Rewrites the binary manifest and resource table in place with Android-compatible ARSCLib. */
class ApkRepackager(private val context: Context) {
    private companion object { const val ANDROID_NS = "http://schemas.android.com/apk/res/android" }
    fun repackage(request: RepackageRequest): RepackageOutput {
        require(request.sourceApk.isFile) { "The source APK is no longer available. Please select it again." }
        require(PackageIdGenerator.isValid(request.newPackage)) { "The new package ID is invalid." }
        require(request.newPackage != request.originalPackage) {
            "The new package ID must be different from the original package ID."
        }
        require(request.displayName.isNotBlank()) { "Enter a name for the new app." }
        require(request.displayName.length <= 80) { "The app name must be 80 characters or fewer." }

        val workDir = File(context.cacheDir, "repackager-${System.currentTimeMillis()}").apply { mkdirs() }
        val unsignedApk = File(workDir, "unsigned.apk")
        val signedApk = File(workDir, "signed.apk")
        var finalApk: File? = null
        try {
            val module = ApkModule.loadApkFile(request.sourceApk)
            val manifest = requireNotNull(module.androidManifest) {
                "This APK does not contain a readable Android manifest."
            }
            rewriteManifest(module, manifest, request)
            val iconBadgeResult = LauncherIconBadger.apply(context, module, request.sourceApk)
            module.writeApk(unsignedApk)
            require(unsignedApk.isFile && unsignedApk.length() > 0L) {
                "ARSCLib did not produce a rebuilt APK."
            }

            val identity = ApkSigningKey.loadOrCreate()
            val signerConfig = ApkSigner.SignerConfig.Builder(
                "APK Repackager", identity.privateKey, identity.certificateChain
            ).build()
            ApkSigner.Builder(listOf(signerConfig))
                .setInputApk(unsignedApk)
                .setOutputApk(signedApk)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(true)
                .setV4SigningEnabled(false)
                .build()
                .sign()

            val verification = ApkVerifier.Builder(signedApk).build().verify()
            require(verification.isVerified) {
                "The generated APK failed signature verification: " +
                    verification.errors.joinToString("; ") { it.toString() }
            }
            val packageInfo = readPackageInfo(signedApk)
            require(packageInfo.packageName == request.newPackage) {
                "The rebuilt APK package ID does not match the requested value."
            }
            val certDigest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(identity.certificateChain.first().encoded)
                .joinToString("") { byte -> "%02X".format(byte.toInt() and 0xff) }
            finalApk = File(context.cacheDir, "repackaged-${System.currentTimeMillis()}.apk")
            signedApk.copyTo(finalApk!!, overwrite = true)
            return RepackageOutput(
                finalApk!!,
                packageInfo.packageName,
                request.displayName,
                certDigest,
                iconBadgeResult.isSuccess,
                iconBadgeResult.exceptionOrNull()?.message
            )
        } catch (error: Throwable) {
            finalApk?.delete()
            throw error
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun rewriteManifest(module: ApkModule, manifest: AndroidManifestBlock, request: RepackageRequest) {
        require(module.packageName == request.originalPackage) {
            "The APK package ID differs from the inspected package. Refusing to guess."
        }
        val root = requireNotNull(manifest.manifestElement) { "The manifest root element is missing." }
        require(root.searchAttributeByName("sharedUserId") == null) {
            "This APK declares a shared user ID. Automatic repackaging is disabled for this format."
        }

        // Expand relative component names before changing the package they are relative to.
        manifest.ensureFullClassNames()
        val elements = manifest.recursiveElements()
        while (elements.hasNext()) {
            val element = elements.next()
            val tag = element.name
            val attributes = element.attributes
            while (attributes.hasNext()) {
                val attribute = attributes.next()
                val name = attribute.name
                val value = attribute.valueString ?: continue
                val replacement = when {
                    name == "authorities" -> rewriteAuthorityList(value, request.originalPackage, request.newPackage)
                    name in setOf("permission", "readPermission", "writePermission", "taskAffinity") ->
                        rewritePackagePrefix(value, request.originalPackage, request.newPackage)
                    name == "process" && !value.startsWith(":") ->
                        rewritePackagePrefix(value, request.originalPackage, request.newPackage)
                    name == "name" && tag in setOf(
                        "permission", "permission-tree", "permission-group",
                        "uses-permission", "uses-permission-sdk-23", "uses-permission-sdk-m"
                    ) -> rewritePackagePrefix(value, request.originalPackage, request.newPackage)
                    else -> value
                }
                if (replacement != value) attribute.encode(ANDROID_NS, "android", name, replacement, true)
            }
        }

        // Updates both the binary manifest and the package name in resources.arsc.
        module.setPackageName(request.newPackage)
        manifest.setApplicationLabel(request.displayName)
    }

    private fun rewriteAuthorityList(value: String, oldPackage: String, newPackage: String): String =
        value.split(';').joinToString(";") { rewritePackagePrefix(it.trim(), oldPackage, newPackage) }

    private fun rewritePackagePrefix(value: String, oldPackage: String, newPackage: String): String =
        if (value == oldPackage || value.startsWith("$oldPackage.")) {
            newPackage + value.removePrefix(oldPackage)
        } else value

    private fun readPackageInfo(apk: File): android.content.pm.PackageInfo {
        val flags = 0
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageArchiveInfo(
                apk.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
        }
        return info ?: error("Android could not inspect the rebuilt APK.")
    }
}
