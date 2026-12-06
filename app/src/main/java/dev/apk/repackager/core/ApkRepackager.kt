package dev.apk.repackager.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import brut.androlib.ApkBuilder
import brut.androlib.ApkDecoder
import brut.androlib.Config
import com.android.apksig.ApkSigner
import com.android.apksig.ApkVerifier
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Element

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
    val signerSha256: String
)

class ApkRepackager(private val context: Context) {
    fun repackage(request: RepackageRequest): RepackageOutput {
        require(request.sourceApk.isFile) { "The source APK is no longer available. Please select it again." }
        require(PackageIdGenerator.isValid(request.newPackage)) { "The new package ID is invalid." }
        require(request.newPackage != request.originalPackage) {
            "The new package ID must be different from the original package ID."
        }
        require(request.displayName.isNotBlank()) { "Enter a name for the new app." }
        require(request.displayName.length <= 80) { "The app name must be 80 characters or fewer." }

        val appContext = context.applicationContext
        val jobDir = File(appContext.cacheDir, "repackager-${System.currentTimeMillis()}").apply { mkdirs() }
        val decodedDir = File(jobDir, "decoded")
        val unsignedApk = File(jobDir, "rebuilt-unsigned.apk")
        val signedApk = File(appContext.cacheDir, "repackaged-${System.currentTimeMillis()}.apk")
        try {
            val config = createConfig(appContext).apply { setForced(true) }
            ApkDecoder(request.sourceApk, config).decode(decodedDir)
            val manifest = File(decodedDir, "AndroidManifest.xml")
            require(manifest.isFile) { "Apktool did not produce a decoded AndroidManifest.xml." }
            rewriteManifest(manifest, request.originalPackage, request.newPackage, request.displayName)
            ApkBuilder(decodedDir, config).build(unsignedApk)
            require(unsignedApk.isFile && unsignedApk.length() > 0L) {
                "The APK rebuild step did not produce an output file."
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
            return RepackageOutput(signedApk, packageInfo.packageName, request.displayName, certDigest)
        } catch (error: Throwable) {
            signedApk.delete()
            throw error
        } finally {
            jobDir.deleteRecursively()
        }
    }

    private fun createConfig(appContext: Context): Config {
        val frameworkDir = File(appContext.filesDir, "apktool/framework").apply { mkdirs() }
        val tempDir = File(appContext.cacheDir, "apktool").apply { mkdirs() }
        val aapt2 = File(appContext.applicationInfo.nativeLibraryDir, "libaapt2.so")
        require(aapt2.isFile) { "The bundled Android aapt2 binary is missing for this device ABI." }

        // Apktool 3.0.3's OSDetection static initializer assumes desktop JVM
        // properties exist. Android may omit these and crash before Framework setup.
        System.setProperty("os.name", "Linux")
        System.setProperty("sun.arch.data.model", if (android.os.Process.is64Bit()) "64" else "32")
        System.setProperty("user.home", appContext.filesDir.absolutePath)

        // Apktool creates temporary directories with File.createTempFile(),
        // which reads java.io.tmpdir. Point it into this app's writable cache.
        System.setProperty("java.io.tmpdir", tempDir.absolutePath)
        return Config("android").apply {
            setAaptBinary(aapt2.absolutePath)
            setFrameworkDirectory(frameworkDir.absolutePath)
        }
    }

    private fun rewriteManifest(manifest: File, oldPackage: String, newPackage: String, displayName: String) {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        }
        val document = factory.newDocumentBuilder().parse(manifest)
        val root = document.documentElement
        require(root.tagName == "manifest") { "The decoded manifest has an unexpected root element." }
        require(root.getAttribute("package") == oldPackage) {
            "The manifest package ID differs from the inspected package. Refusing to guess."
        }
        require(!root.hasAttributeNS(ANDROID_NS, "sharedUserId")) {
            "This APK declares a shared user ID. Automatic repackaging is disabled for this format."
        }
        root.setAttribute("package", newPackage)
        val applications = root.getElementsByTagName("application")
        require(applications.length == 1) { "The manifest must contain exactly one application element." }
        val application = applications.item(0) as Element
        application.setAttributeNS(ANDROID_NS, "android:label", displayName)

        val elements = root.getElementsByTagName("*")
        for (index in 0 until elements.length) {
            val element = elements.item(index) as? Element ?: continue
            listOf("authorities", "permission", "readPermission", "writePermission", "taskAffinity")
                .forEach { updatePackagePrefixedAttribute(element, it, oldPackage, newPackage) }
            if (element.tagName in setOf("permission", "permission-tree", "permission-group")) {
                updatePackagePrefixedAttribute(element, "name", oldPackage, newPackage)
            }
        }
        // The parser above rejects DOCTYPE declarations and disables external entities.
        // This transformer only serializes the already-parsed in-memory DOM.
        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            setOutputProperty(OutputKeys.INDENT, "yes")
        }
        transformer.transform(DOMSource(document), StreamResult(manifest))
    }

    private fun updatePackagePrefixedAttribute(
        element: Element, attribute: String, oldPackage: String, newPackage: String
    ) {
        val value = element.getAttributeNS(ANDROID_NS, attribute)
        if (value == oldPackage || value.startsWith("$oldPackage.")) {
            element.setAttributeNS(ANDROID_NS, "android:$attribute", newPackage + value.removePrefix(oldPackage))
        }
    }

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

    companion object {
        private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
