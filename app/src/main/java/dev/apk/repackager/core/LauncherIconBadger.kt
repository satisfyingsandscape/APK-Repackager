package dev.apk.repackager.core

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import com.reandroid.apk.ApkModule
import com.reandroid.archive.ByteInputSource
import com.reandroid.arsc.chunk.PackageBlock
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Renders the original archive icon through Android's own PackageManager, then adds a small
 * clone marker. Rendering the complete Drawable first keeps its original artwork and adaptive
 * icon background instead of replacing it with a generic placeholder.
 */
object LauncherIconBadger {
    private const val ICON_SIZE = 432
    private const val BADGE_COLOR = 0xFF2563EB.toInt()

    fun apply(context: Context, module: ApkModule, sourceApk: File): Result<Unit> = runCatching {
        val manifest = requireNotNull(module.androidManifest) { "The APK manifest is missing." }
        val originalIconId = manifest.iconResourceId
        require(originalIconId != 0) { "The source APK does not declare a resource-based launcher icon." }

        val packageInfo = readPackageInfo(context, sourceApk)
        val appInfo = requireNotNull(packageInfo.applicationInfo) { "Android could not read the source app icon metadata." }
        appInfo.sourceDir = sourceApk.absolutePath
        appInfo.publicSourceDir = sourceApk.absolutePath

        val drawable = context.packageManager.getApplicationIcon(appInfo)
        val size = ICON_SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        drawBadge(canvas, size)

        val bytes = ByteArrayOutputStream().use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "Android could not encode the new launcher icon."
            }
            output.toByteArray()
        }
        bitmap.recycle()

        val table = requireNotNull(module.tableBlock) { "The APK resource table is missing." }
        val packageId = (originalIconId ushr 24) and 0xff
        val packageBlock = requireNotNull(table.getPackageBlockById(packageId)) {
            "The original launcher icon resource package could not be found."
        }
        val resourceName = uniqueResourceName(packageBlock)
        val resourcePath = "res/mipmap-nodpi/$resourceName.png"
        val entry = packageBlock.getOrCreate("-nodpi", "mipmap", resourceName)
        entry.setValueAsString(resourcePath)
        module.add(ByteInputSource(bytes, resourcePath))

        val newIconId = entry.resourceId
        require(newIconId != 0) { "ARSCLib could not create the new launcher icon resource." }
        manifest.setIconResourceId(newIconId)
        if (manifest.roundIconResourceId != 0) {
            manifest.setRoundIconResourceId(newIconId)
        }
    }

    private fun uniqueResourceName(packageBlock: PackageBlock): String {
        val base = "repackager_badged_icon"
        var candidate = base
        var suffix = 2
        while (packageBlock.getResource("mipmap", candidate) != null) {
            candidate = "${base}_${suffix++}"
        }
        return candidate
    }

    private fun drawBadge(canvas: Canvas, size: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BADGE_COLOR }
        val radius = size * 0.19f
        val centerX = size * 0.79f
        val centerY = size * 0.79f
        canvas.drawCircle(centerX, centerY, radius, paint)

        paint.color = android.graphics.Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.025f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND

        val back = RectF(
            centerX - radius * 0.35f,
            centerY - radius * 0.48f,
            centerX + radius * 0.28f,
            centerY + radius * 0.28f
        )
        val front = RectF(
            centerX - radius * 0.08f,
            centerY - radius * 0.22f,
            centerX + radius * 0.55f,
            centerY + radius * 0.54f
        )
        canvas.drawRoundRect(back, size * 0.035f, size * 0.035f, paint)
        canvas.drawRoundRect(front, size * 0.035f, size * 0.035f, paint)
    }

    private fun readPackageInfo(context: Context, apk: File): android.content.pm.PackageInfo {
        val flags = PackageManager.GET_META_DATA
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageArchiveInfo(
                apk.absolutePath,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
        }
        return info ?: error("Android could not inspect the source APK to render its icon.")
    }
}
