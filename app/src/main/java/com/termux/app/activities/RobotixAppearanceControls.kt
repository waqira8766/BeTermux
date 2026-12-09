package com.termux.app.activities

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.betermux.theme.BackgroundImageStore
import com.betermux.theme.LocalWarpPalette
import com.betermux.theme.TerminalAppearance
import com.betermux.theme.TerminalWallpaperView

@Composable
internal fun RobotixWallpaperControls(dim: Float, onDim: (Float) -> Unit, onDimFinished: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalWarpPalette.current
    val version = BackgroundImageStore.version
    var image by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaper by remember { mutableStateOf(TerminalAppearance.wallpaper(context)) }
    LaunchedEffect(version) {
        image = BackgroundImageStore.loadBitmap(context)
    }
    val combinedShade = 1f - (1f - dim) * wallpaper.transparency
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().height(118.dp).background(palette.background)) {
            AndroidView(
                factory = { TerminalWallpaperView(it, null) },
                update = { view ->
                    if ((view.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap !== image) {
                        view.setImageBitmap(image)
                    }
                    view.applyAppearance(wallpaper)
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(palette.background.copy(alpha = combinedShade)))
            Text("robotix:~$ ", modifier = Modifier.padding(14.dp), color = palette.textPrimary,
                fontFamily = FontFamily.Monospace, fontSize = 15.sp)
        }
        AppearanceSlider("Crop / zoom", wallpaper.zoom, 1f..3f,
            { wallpaper = wallpaper.copy(zoom = it) }, { TerminalAppearance.setWallpaper(context, wallpaper) })
        AppearanceSlider("Horizontal position", wallpaper.x, 0f..1f,
            { wallpaper = wallpaper.copy(x = it) }, { TerminalAppearance.setWallpaper(context, wallpaper) })
        AppearanceSlider("Vertical position", wallpaper.y, 0f..1f,
            { wallpaper = wallpaper.copy(y = it) }, { TerminalAppearance.setWallpaper(context, wallpaper) })
        AppearanceSlider("Image opacity", wallpaper.opacity, 0f..1f,
            { wallpaper = wallpaper.copy(opacity = it) }, { TerminalAppearance.setWallpaper(context, wallpaper) })
        AppearanceSlider("Dimming", dim, BackgroundImageStore.MIN_SCRIM_ALPHA..BackgroundImageStore.MAX_SCRIM_ALPHA,
            onDim, onDimFinished)
        AppearanceSlider("Terminal transparency", wallpaper.transparency, 0f..1f,
            { wallpaper = wallpaper.copy(transparency = it) }, { TerminalAppearance.setWallpaper(context, wallpaper) })
        if (Build.VERSION.SDK_INT >= 31) {
            AppearanceSlider("Blur", wallpaper.blur, 0f..20f,
                { wallpaper = wallpaper.copy(blur = it) }, { TerminalAppearance.setWallpaper(context, wallpaper) })
        }
        TextButton(onClick = {
            wallpaper = TerminalAppearance.Wallpaper(1f, 0.5f, 0.5f, 1f, 0f, 1f)
            TerminalAppearance.setWallpaper(context, wallpaper)
        }) { Text("Reset framing and effects") }
    }
}

@Composable
internal fun AppearanceSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>,
                              onChange: (Float) -> Unit, onFinished: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${((value - range.start) * 100 / (range.endInclusive - range.start)).toInt()}%",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, onValueChangeFinished = onFinished)
    }
}


@Composable
internal fun RobotixTypographyPreview(fontSizePixels: Int, cursor: Int, fontRevision: Long) {
    val context = LocalContext.current
    val palette = LocalWarpPalette.current
    var face by remember { mutableStateOf(android.graphics.Typeface.MONOSPACE) }
    LaunchedEffect(fontRevision) {
        face = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val file = TerminalAppearance.customFont(context)
            if (file.isFile) runCatching { android.graphics.Typeface.createFromFile(file) }
                .getOrDefault(android.graphics.Typeface.MONOSPACE) else android.graphics.Typeface.MONOSPACE
        }
    }
    val previewColor = palette.textPrimary.toArgb()
    AndroidView(
        factory = { viewContext -> android.widget.TextView(viewContext) },
        update = { view ->
            view.typeface = face
            view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, fontSizePixels.toFloat())
            view.setTextColor(previewColor)
            view.text = "robotix:~$ " + when (cursor) { 1 -> "_"; 2 -> "▏"; else -> "█" }
        },
        modifier = Modifier.fillMaxWidth().background(palette.background).padding(12.dp),
    )
}
