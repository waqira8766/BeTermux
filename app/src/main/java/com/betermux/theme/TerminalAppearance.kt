package com.betermux.theme

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object TerminalAppearance {
    data class Wallpaper(val zoom: Float, val x: Float, val y: Float, val opacity: Float, val blur: Float, val transparency: Float)

    private fun preferences(context: Context) = context.getSharedPreferences("robotix_appearance", Context.MODE_PRIVATE)

    private fun readFloat(context: Context, key: String, default: Float, range: ClosedFloatingPointRange<Float>): Float {
        val value = preferences(context).getFloat(key, default)
        return if (value.isFinite()) value.coerceIn(range) else default
    }

    @JvmStatic
    fun wallpaper(context: Context) = Wallpaper(
        readFloat(context, "zoom", 1f, 1f..3f),
        readFloat(context, "x", 0.5f, 0f..1f),
        readFloat(context, "y", 0.5f, 0f..1f),
        readFloat(context, "opacity", 1f, 0f..1f),
        readFloat(context, "blur", 0f, 0f..20f),
        readFloat(context, "transparency", 1f, 0f..1f),
    )

    fun setWallpaper(context: Context, value: Wallpaper) {
        preferences(context).edit().putFloat("zoom", value.zoom).putFloat("x", value.x)
            .putFloat("y", value.y).putFloat("opacity", value.opacity).putFloat("blur", value.blur)
            .putFloat("transparency", value.transparency).apply()
    }

    @JvmStatic
    fun cursor(context: Context): Int = preferences(context).getInt("cursor", -1).coerceIn(-1, 2)

    @JvmStatic
    fun typographyRevision(context: Context) = preferences(context).getLong("type_revision", 0)

    fun typographyChanged(context: Context) {
        preferences(context).edit().putLong("type_revision", typographyRevision(context) + 1).apply()
    }

    fun setCursor(context: Context, value: Int) {
        preferences(context).edit().putInt("cursor", value.coerceIn(-1, 2)).apply()
        typographyChanged(context)
    }

    @JvmStatic
    fun customFont(context: Context): File = File(context.filesDir, "robotix-terminal-font.ttf")

    suspend fun importFont(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val font = customFont(context)
        val staged = File.createTempFile("robotix-font-", ".tmp", context.filesDir)
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext false
            stream.use { input ->
                staged.outputStream().use { output ->
                    val bytes = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val size = input.read(bytes)
                        if (size < 0) break
                        total += size
                        if (total > 8 * 1024 * 1024) return@withContext false
                        output.write(bytes, 0, size)
                    }
                }
            }
            val paint = Paint().apply { typeface = Typeface.createFromFile(staged); textSize = 64f }
            if (kotlin.math.abs(paint.measureText("W") - paint.measureText("i")) > 0.5f) return@withContext false
            android.system.Os.rename(staged.absolutePath, font.absolutePath)
            typographyChanged(context)
            true
        } catch (_: Exception) {
            false
        } finally {
            staged.delete()
        }
    }

    fun reset(context: Context) {
        val revision = typographyRevision(context) + 1
        preferences(context).edit().clear().putLong("type_revision", revision).apply()
        customFont(context).delete()
        BackgroundImageStore.clearImage(context)
        BackgroundImageStore.setScrimAlpha(context, BackgroundImageStore.DEFAULT_SCRIM_ALPHA)
    }
}
