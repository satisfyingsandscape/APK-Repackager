package dev.apk.repackager.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.android.apksig.ApkSigner
import com.android.apksig.ApkVerifier
import com.reandroid.apk.ApkModule
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class RepackageRequest(
    val sourceApk: File,
    val originalPackage: String,
    val newPackage: String,
    val displayName: String,
    val sourceApks: List<File> = listOf(sourceApk)
)

data class RepackageOutput(
    val file: File,
    val packageName: String,
    val displayName: String,
    val signerSha256: String,
    val iconBadgeApplied: Boolean,
    val iconBadgeWarning: String?,
    val isSplitSet: Boolean = false
)

/** Rewrites binary manifests/resource tables with Android-compatible ARSCLib and signs locally. */
class ApkRepackager(private val context: Context) {
    private companion object { const val ANDROID_NS = "http://schemas.android.com/apk/res/android" }

    fun repackage(request: RepackageRequest): RepackageOutput {
        validateRequest(request)
        val files = request.sourceApks.distinct()
        return if (files.size > 1) {
            repackageSplitSet(request.copy(sourceApks = files))
        } else {
            repackageSingle(request.copy(sourceApk = files.single(), sourceApks = files))
        }
    }

    private fun repackageSingle(request: RepackageRequest): RepackageOutput {
        val workDir = File(context.cacheDir, "repackager-${System.currentTimeMillis()}").apply { mkdirs() }
        val unsignedApk = File(workDir, "unsigned.apk")
        val signedApk = File(workDir, "signed.apk")
        var finalApk: File? = null
        try {
            val module = ApkModule.loadApkFile(request.sourceApk)
            val manifest = requireNotNull(module.androidManifest) {
                "This APK does not contain a readable Android manifest."
            }
            rewriteManifest(module, manifest, request, updateLabel = true)
            val iconBadgeResult = LauncherIconBadger.apply(context, module, request.sourceApk)
            module.writeApk(unsignedApk)
            require(unsignedApk.isFile && unsignedApk.length() > 0L) {
                "ARSCLib did not produce a rebuilt APK."
            }

            val identity = ApkSigningKey.loadOrCreate()
            val signerConfig = signerConfig(identity)
            signAndVerify(unsignedApk, signedApk, signerConfig, request.newPackage)
            val certDigest = certificateDigest(identity.certificateChain.first().encoded)
            finalApk = File(context.cacheDir, "repackaged-${System.currentTimeMillis()}.apk")
            signedApk.copyTo(finalApk!!, overwrite = true)
            return RepackageOutput(
                finalApk!!,
                request.newPackage,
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

    private fun repackageSplitSet(request: RepackageRequest): RepackageOutput {
        val workDir = File(context.cacheDir, "repackager-splits-${System.currentTimeMillis()}").apply { mkdirs() }
        val zipOutput = File(context.cacheDir, "repackaged-set-${System.currentTimeMillis()}.zip")
        try {
            val modules = request.sourceApks.map { source ->
                val module = ApkModule.loadApkFile(source)
                val manifest = requireNotNull(module.androidManifest) {
                    "One of the selected APKs does not contain a readable Android manifest: ${source.name}"
                }
                require(module.packageName == request.originalPackage) {
                    "All selected APKs must have the same original package ID."
                }
                Triple(source, module, manifest)
            }
            val bases = modules.filter { it.third.split.isNullOrBlank() }
            require(bases.size == 1) {
                "A split APK set must contain exactly one base APK and its matching split APKs."
            }
            val splitNames = modules.mapNotNull { it.third.split }
            require(splitNames.size == splitNames.distinct().size) {
                "The selected split APKs contain duplicate split names."
            }

            val identity = ApkSigningKey.loadOrCreate()
            val signer = signerConfig(identity)
            val signedEntries = mutableListOf<Pair<String, File>>()
            var badgeApplied = false
            var badgeWarning: String? = null

            modules.sortedBy { if (it.third.split.isNullOrBlank()) 0 else 1 }.forEachIndexed { index, item ->
                val (source, module, manifest) = item
                val isBase = manifest.split.isNullOrBlank()
                rewriteManifest(module, manifest, request, updateLabel = isBase)
                if (isBase) {
                    val badgeResult = LauncherIconBadger.apply(context, module, source)
                    badgeApplied = badgeResult.isSuccess
                    badgeWarning = badgeResult.exceptionOrNull()?.message
                }

                val unsigned = File(workDir, "unsigned-$index.apk")
                val signed = File(workDir, "signed-$index.apk")
                module.writeApk(unsigned)
                require(unsigned.isFile && unsigned.length() > 0L) {
                    "ARSCLib did not rebuild ${source.name}."
                }
                signAndVerify(unsigned, signed, signer, request.newPackage)

                val splitName = manifest.split
                val archiveName = if (isBase) {
                    "base.apk"
                } else {
                    // Prefix with a stable index so distinct split names that sanitize to the
                    // same filename can never overwrite one another inside the ZIP.
                    val safeName = requireNotNull(splitName).replace(Regex("[^A-Za-z0-9._-]"), "_")
                    "split-${index.toString().padStart(3, '0')}-$safeName.apk"
                }
                signedEntries += archiveName to signed
            }

            require(signedEntries.size == request.sourceApks.size) {
                "Not every selected APK was included in the rebuilt split set."
            }
            ZipOutputStream(FileOutputStream(zipOutput)).use { zip ->
                signedEntries.forEach { (name, file) ->
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
                zip.putNextEntry(ZipEntry("INSTALL.txt"))
                zip.write(
                    ("This archive contains a rebuilt base APK and its signed split APKs. " +
                        "Extract all APK files and install them together using a split-APK installer.\n")
                        .toByteArray(Charsets.UTF_8)
                )
                zip.closeEntry()
            }

            require(zipOutput.isFile && zipOutput.length() > 0L) {
                "The rebuilt split APK archive is empty."
            }
            return RepackageOutput(
                zipOutput,
                request.newPackage,
                request.displayName,
                certificateDigest(identity.certificateChain.first().encoded),
                badgeApplied,
                badgeWarning,
                isSplitSet = true
            )
        } catch (error: Throwable) {
            zipOutput.delete()
            throw error
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun validateRequest(request: RepackageRequest) {
        require(request.sourceApk.isFile) { "The source APK is no longer available. Please select it again." }
        require(request.sourceApks.isNotEmpty() && request.sourceApks.all { it.isFile }) {
            "One or more selected APK files are no longer available. Please select them again."
        }
        require(PackageIdGenerator.isValid(request.newPackage)) { "The new package ID is invalid." }
        require(request.newPackage != request.originalPackage) {
            "The new package ID must be different from the original package ID."
        }
        require(request.displayName.isNotBlank()) { "Enter a name for the new app." }
        require(request.displayName.length <= 80) { "The app name must be 80 characters or fewer." }
    }

    private fun signerConfig(identity: SigningIdentity): ApkSigner.SignerConfig =
        ApkSigner.SignerConfig.Builder(
            "APK Repackager", identity.privateKey, identity.certificateChain
        ).build()

    private fun signAndVerify(
        unsignedApk: File,
        signedApk: File,
        signerConfig: ApkSigner.SignerConfig,
        expectedPackage: String
    ) {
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
        require(packageInfo.packageName == expectedPackage) {
            "A rebuilt APK package ID does not match the requested value."
        }
    }

    private fun certificateDigest(certificate: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(certificate)
            .joinToString("") { byte -> "%02X".format(byte.toInt() and 0xff) }

    private fun rewriteManifest(
        module: ApkModule,
        manifest: AndroidManifestBlock,
        request: RepackageRequest,
        updateLabel: Boolean
    ) {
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

        module.setPackageName(request.newPackage)
        if (updateLabel) manifest.setApplicationLabel(request.displayName)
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
