package dev.apk.repackager.core

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.reandroid.apk.ApkModule
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

data class ApkMetadata(
    val fileName: String,
    val packageName: String,
    val label: String,
    val versionName: String?,
    val sizeBytes: Long,
    val cachedFile: File,
    val splitName: String?
)

object ApkInspector {
    private const val MAX_ZIP_ENTRIES = 100_000


    fun inspectMany(context: Context, uris: List<Uri>): Result<List<ApkMetadata>> = runCatching {
        require(uris.isNotEmpty()) { "Select at least one APK." }
        val inspected = mutableListOf<ApkMetadata>()
        try {
            uris.distinct().forEach { uri ->
                inspected += inspect(context, uri).getOrThrow()
            }
            if (inspected.size == 1) {
                require(inspected.single().splitName.isNullOrBlank()) {
                    "This is a split APK, not the base APK. Select the base APK and all matching splits together."
                }
            }
            if (inspected.size > 1) {
                val packageNames = inspected.map { it.packageName }.distinct()
                require(packageNames.size == 1) {
                    "All selected split APKs must belong to the same original app."
                }
                val baseCount = inspected.count { it.splitName.isNullOrBlank() }
                require(baseCount == 1) {
                    "A split APK set must contain exactly one base APK and its matching split APKs."
                }
                val splitNames = inspected.mapNotNull { it.splitName }
                require(splitNames.size == splitNames.distinct().size) {
                    "The selection contains duplicate split names."
                }
            }
            inspected.toList()
        } catch (error: Throwable) {
            inspected.forEach { it.cachedFile.delete() }
            throw error
        }
    }

    fun inspect(context: Context, uri: Uri): Result<ApkMetadata> = runCatching {
        val name = queryDisplayName(context, uri) ?: "selected.apk"
        require(name.endsWith(".apk", ignoreCase = true)) {
            "Please select one APK file. Split-package archives are not supported yet."
        }
        val temp = File.createTempFile("source-", ".apk", context.cacheDir)
        try {
            var copied = 0L
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Android could not open the selected file." }
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(temp.length() >= 4) { "The selected file is empty or incomplete." }
            ZipFile(temp).use { zip ->
                require(zip.getEntry("AndroidManifest.xml") != null) {
                    "This ZIP does not contain an Android manifest."
                }
                var entries = 0
                val iterator = zip.entries()
                while (iterator.hasMoreElements()) {
                    val entry = iterator.nextElement()
                    entries++
                    require(entries <= MAX_ZIP_ENTRIES) { "APK contains too many ZIP entries to inspect safely." }
                }
            }
            val flags = PackageManager.GET_META_DATA
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageArchiveInfo(
                    temp.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(temp.absolutePath, flags)
            } ?: error("Android could not read this APK's package metadata.")
            val appInfo = info.applicationInfo ?: error("Android could not read this APK's application metadata.")
            appInfo.sourceDir = temp.absolutePath
            appInfo.publicSourceDir = temp.absolutePath
            val manifest = requireNotNull(ApkModule.loadApkFile(temp).androidManifest) {
                "Android's binary manifest parser could not read this APK."
            }
            require(manifest.packageName == info.packageName) {
                "The APK package metadata does not match its binary manifest."
            }
            val splitName = manifest.split
            val label = runCatching {
                context.packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(info.packageName)
            ApkMetadata(name, info.packageName, label, info.versionName, temp.length(), temp, splitName)
        } catch (error: Throwable) {
            temp.delete()
            throw error
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment
    }
}
