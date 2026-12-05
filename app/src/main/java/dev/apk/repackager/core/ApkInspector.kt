package dev.apk.repackager.core

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

data class ApkMetadata(val fileName: String, val packageName: String, val label: String, val versionName: String?, val sizeBytes: Long, val cachedFile: File)

object ApkInspector {
    fun inspect(context: Context, uri: Uri): Result<ApkMetadata> = runCatching {
        val name = queryDisplayName(context, uri) ?: "selected.apk"
        require(name.endsWith(".apk", ignoreCase = true)) { "Please select a single .apk file." }
        val temp = File.createTempFile("source-", ".apk", context.cacheDir)
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Android could not open the selected file." }
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        }
        require(temp.length() >= 4) { "The selected file is empty or incomplete." }
        ZipFile(temp).use { zip -> require(zip.getEntry("AndroidManifest.xml") != null) { "This ZIP has no Android manifest." } }
        val flags = PackageManager.GET_META_DATA
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageArchiveInfo(temp.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(temp.absolutePath, flags)
        } ?: error("Android could not read this APK's package metadata.")
        val appInfo = info.applicationInfo
        appInfo.sourceDir = temp.absolutePath
        appInfo.publicSourceDir = temp.absolutePath
        val label = runCatching { context.packageManager.getApplicationLabel(appInfo).toString() }.getOrDefault(info.packageName)
        ApkMetadata(name, info.packageName, label, info.versionName, temp.length(), temp)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment
    }
}
