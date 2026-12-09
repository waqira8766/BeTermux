package com.termux.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.termux.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun RaquazaMonitorAction() {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    var foreground by remember(lifecycle) { mutableStateOf(lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) }
    val hardware = remember(context) { RaquazaHardware(context) }
    val preferences = remember(context) { context.getSharedPreferences("raquaza_monitor", 0) }
    var compact by remember { mutableStateOf(preferences.getBoolean("compact", false)) }
    var open by remember { mutableStateOf(false) }
    var sample by remember { mutableStateOf<HardwareSample?>(null) }
    var history by remember { mutableStateOf<List<HardwareSample>>(emptyList()) }
    val sampling = foreground && (open || compact)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            foreground = lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(foreground, sampling) {
        if (!foreground) return@LaunchedEffect
        var tick = 0
        do {
            sample = withContext(Dispatchers.IO) { hardware.collect(publish = tick % 5 == 0, probeGraphics = sampling) }
            tick++
            if (sampling) sample?.let { history = (history + it).takeLast(40) }
            if (sampling) delay(1000)
        } while (sampling)
    }
    Box {
        IconButton(onClick = { open = !open }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Performance monitor" }) {
            if (compact) {
                val values = sample
                Text(
                    "C ${RaquazaHardware.percent(values?.cpu)}\nM ${RaquazaHardware.percent(values?.ram)}\nG ${RaquazaHardware.percent(values?.gpu)}",
                    style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, lineHeight = 11.sp,
                )
            } else {
                Box {
                    Icon(painterResource(R.drawable.ic_raquaza_monitor), null, Modifier.size(20.dp))
                    if (sampling) Box(Modifier.align(Alignment.TopEnd).size(4.dp).background(MaterialTheme.colorScheme.primary))
                }
            }
        }
        if (open && foreground) {
            val config = LocalConfiguration.current
            val anchorHeight = with(LocalDensity.current) { 48.dp.roundToPx() }
            var drag by remember(config.screenWidthDp, config.screenHeightDp) { mutableStateOf(Offset.Zero) }
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(drag.x.roundToInt(), drag.y.roundToInt() + anchorHeight),
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = false),
            ) {
                Surface(
                    modifier = Modifier.width(minOf(360, config.screenWidthDp - 18).coerceAtLeast(120).dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth().pointerInput(config.screenWidthDp, config.screenHeightDp) {
                                val xLimit = (config.screenWidthDp.dp.toPx() / 2)
                                val yLimit = (config.screenHeightDp.dp.toPx() / 3)
                                detectDragGestures { change, amount ->
                                    change.consume()
                                    drag = Offset((drag.x + amount.x).coerceIn(-xLimit, xLimit),
                                        (drag.y + amount.y).coerceIn(-yLimit, yLimit))
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Performance", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { open = false }) { Text("Close") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Toolbar readout", Modifier.weight(1f))
                            Switch(compact, {
                                compact = it
                                preferences.edit().putBoolean("compact", it).apply()
                            })
                        }
                        val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.secondary)
                        Text("CPU ${RaquazaHardware.percent(sample?.cpu)}   RAM ${RaquazaHardware.percent(sample?.ram)}   GPU ${RaquazaHardware.percent(sample?.gpu)}",
                            style = MaterialTheme.typography.labelMedium)
                        Canvas(Modifier.fillMaxWidth().height(52.dp).padding(vertical = 5.dp)) {
                            for (series in 0..2) {
                                var previous: Offset? = null
                                history.forEachIndexed { index, measurement ->
                                    val value = when (series) { 0 -> measurement.cpu; 1 -> measurement.ram; else -> measurement.gpu }
                                    val point = value?.let { Offset(size.width * index / 39, size.height * (1 - it / 100f)) }
                                    previous?.let { from -> if (point != null) drawLine(colors[series], from, point, 2.dp.toPx()) }
                                    previous = point
                                }
                            }
                        }
                        Column(Modifier.heightIn(max = minOf(270, config.screenHeightDp / 2).dp)
                            .verticalScroll(rememberScrollState())) {
                            sample?.details?.filterKeys { it in monitorFields }?.forEach { (key, value) ->
                                HorizontalDivider()
                                Text(key, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                Text(value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private val monitorFields = setOf("CPU load source", "App CPU", "GPU load source", "Thermal status", "Per-core load", "CPU MHz current / max", "CPU temperature",
    "GPU MHz current / max", "GPU temperature", "RAM", "Battery", "Battery temperature",
    "Battery voltage", "Battery power", "Connection", "Wi-Fi signal", "Network rate")
