package com.termux.app

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.opengl.EGL14
import android.opengl.GLES20
import android.util.AtomicFile
import android.view.WindowManager
import java.io.File
import kotlin.math.roundToInt

internal data class HardwareSample(
    val cpu: Int?, val cores: Map<String, Int?>, val ram: Int?, val gpu: Int?,
    val details: Map<String, String>,
)

internal class RaquazaHardware(private val context: Context) {
    private var cpuBaseline = emptyMap<String, Pair<Long, Long>>()
    private var previousAppCpu: Pair<Long, Long>? = null
    private var previousTraffic: Triple<Long, Long, Long>? = null

    fun collect(publish: Boolean = false, probeGraphics: Boolean = false): HardwareSample {
        val readings = read("/proc/stat").orEmpty().lineSequence().mapNotNull(::cpuCounters).toMap()
        val activity = readings.mapValues { (name, current) -> utilization(cpuBaseline[name], current) }
        cpuBaseline = readings
        val mem = ActivityManager.MemoryInfo()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        activityManager.getMemoryInfo(mem)
        val used = (mem.totalMem - mem.availMem).coerceAtLeast(0)
        val ram = if (mem.totalMem > 0) (100.0 * used / mem.totalMem).roundToInt() else null
        val gpuRoot = "/sys/class/kgsl/kgsl-3d0"
        val directGpu = read("$gpuRoot/gpu_busy_percentage")?.substringBefore(' ')?.trimEnd('%')
            ?.toIntOrNull()?.takeIf { it in 0..100 }
        val gpu = directGpu ?: gpuBusyInterval(read("$gpuRoot/gpubusy"))
        val gpuSource = when {
            directGpu != null -> "KGSL gpu_busy_percentage"
            gpu != null -> "KGSL gpubusy interval"
            else -> "N/A"
        }
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 0) ?: 0
        val status = when (battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "N/A"
        }
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = if (Build.VERSION.SDK_INT >= 23) connectivity.getNetworkCapabilities(connectivity.activeNetwork) else null
        val legacy = if (Build.VERSION.SDK_INT < 23) connectivity.activeNetworkInfo else null
        val transport = when {
            network == null -> legacy?.takeIf { it.isConnected }?.typeName ?: "Offline"
            network.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            network.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            network.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            network.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Other"
        }
        val now = SystemClock.elapsedRealtime()
        val appCpuNow = android.os.Process.getElapsedCpuTime()
        val appCpu = previousAppCpu?.let { (time, value) ->
            if (now > time && appCpuNow >= value) format("%.1f%% of one core", 100.0 * (appCpuNow - value) / (now - time))
            else null
        }
        previousAppCpu = now to appCpuNow
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val rates = previousTraffic?.let { (time, oldRx, oldTx) ->
            if (now > time && oldRx >= 0 && oldTx >= 0 && rx >= oldRx && tx >= oldTx)
                "↓ ${rate(rx - oldRx, now - time)}  ↑ ${rate(tx - oldTx, now - time)}" else null
        }
        previousTraffic = Triple(now, rx, tx)
        val display = (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
        val displaySummary = if (Build.VERSION.SDK_INT >= 23) {
            val mode = display.mode
            "${mode.physicalWidth}×${mode.physicalHeight} · ${format("%.1f", mode.refreshRate.toDouble())} Hz"
        } else {
            val pixels = android.util.DisplayMetrics()
            display.getRealMetrics(pixels)
            "${pixels.widthPixels}×${pixels.heightPixels} · ${format("%.1f", display.refreshRate.toDouble())} Hz"
        }
        val cpuDirectories = File("/sys/devices/system/cpu").listFiles().orEmpty()
            .filter { it.name.matches(Regex("cpu[0-9]+")) }.sortedBy { it.name.drop(3).toInt() }
        val frequencies = cpuDirectories.joinToString(" · ") {
            val path = "${it.path}/cpufreq"
            "${it.name.drop(3)}: ${mhz(read("$path/scaling_cur_freq"), 1000)} / ${mhz(read("$path/cpuinfo_max_freq"), 1000)}"
        }
        val temperatures = File("/sys/class/thermal").listFiles().orEmpty()
            .filter { it.name.startsWith("thermal_zone") }.mapNotNull {
                val type = read("${it.path}/type")?.lowercase() ?: return@mapNotNull null
                val value = read("${it.path}/temp")?.toDoubleOrNull() ?: return@mapNotNull null
                type to (if (value > 1000) value / 1000 else value)
            }
        fun thermal(vararg names: String) = temperatures.firstOrNull { entry ->
            names.any { entry.first.contains(it) }
        }?.let { format("%.1f °C", it.second) } ?: "N/A"
        val batteryManager = (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager)
        val voltage = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }
        val current = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val graphics = if (probeGraphics) identifyGraphics() else graphicsInfo.orEmpty()
        val cpuInfo = read("/proc/cpuinfo").orEmpty().lineSequence().mapNotNull {
            val separator = it.indexOf(':')
            if (separator < 0) null else it.substring(0, separator).trim() to it.substring(separator + 1).trim()
        }.toList()
        val cpuModel = cpuInfo.firstOrNull { (key, _) -> key in setOf("model name", "Hardware", "Processor") }?.second
        val cpuParts = cpuInfo.filter { it.first == "CPU part" }.map { it.second }.distinct().joinToString(", ")
        val power = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        val disk = android.os.StatFs(context.filesDir.path)
        val details = linkedMapOf(
            "Device" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Android" to Build.VERSION.RELEASE,
            "Host kernel" to (System.getProperty("os.version") ?: "N/A"),
            "Architecture" to Build.SUPPORTED_ABIS.joinToString(", "),
            "Display" to displaySummary,
            "SoC" to (if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else "N/A"),
            "CPU cores" to "${Runtime.getRuntime().availableProcessors()} available to app · present ${read("/sys/devices/system/cpu/present") ?: "N/A"} · online ${read("/sys/devices/system/cpu/online") ?: "N/A"}",
            "CPU clusters" to (File("/sys/devices/system/cpu/cpufreq").listFiles().orEmpty()
                .filter { it.name.startsWith("policy") }.sortedBy { it.name }
                .mapNotNull { read("${it.path}/related_cpus") }.joinToString(" | ").ifEmpty { "N/A" }),
            "CPU model" to (cpuModel ?: "N/A"),
            "CPU part IDs" to cpuParts.ifEmpty { "N/A" },
            "CPU load" to percent(activity["cpu"]),
            "CPU load source" to (if (readings.containsKey("cpu")) "/proc/stat" else "N/A"),
            "App CPU" to (appCpu ?: "N/A"),
            "Per-core load" to activity.filterKeys { it != "cpu" }.entries.joinToString(" · ") { "${it.key}: ${percent(it.value)}" }.ifEmpty { "N/A" },
            "CPU MHz current / max" to frequencies.ifEmpty { "N/A" },
            "CPU temperature" to thermal("cpu", "cpuss"),
            "GPU model" to (read("$gpuRoot/gpu_model") ?: graphics["renderer"] ?: "N/A"),
            "GPU manufacturer" to (graphics["vendor"] ?: "N/A"),
            "GPU architecture" to "N/A",
            "GPU load" to percent(gpu),
            "GPU load source" to gpuSource,
            "GPU MHz current / max" to "${mhz(read("$gpuRoot/gpuclk"), 1000000)} / ${mhz(read("$gpuRoot/max_gpuclk"), 1000000)}",
            "GPU temperature" to thermal("gpu"),
            "OpenGL ES" to activityManager.deviceConfigurationInfo.glEsVersion,
            "Vulkan" to (context.packageManager.systemAvailableFeatures.orEmpty().firstOrNull { it?.name == "android.hardware.vulkan.version" }?.version?.let {
                "${it ushr 22}.${(it ushr 12) and 1023}.${it and 4095}"
            } ?: "N/A"),
            "Graphics driver" to (graphics["version"] ?: read("$gpuRoot/device/uevent")?.lineSequence()?.firstOrNull { it.startsWith("DRIVER=") }?.substringAfter('=') ?: "N/A"),
            "RAM" to "${gib(used)} / ${gib(mem.totalMem)} · ${gib(mem.availMem)} available · ${percent(ram)} used",
            "Android storage" to "${gib(disk.totalBytes - disk.freeBytes)} / ${gib(disk.totalBytes)} · ${gib(disk.availableBytes)} available",
            "Thermal status" to (if (Build.VERSION.SDK_INT >= 29) when (power.currentThermalStatus) {
                0 -> "None"; 1 -> "Light"; 2 -> "Moderate"; 3 -> "Severe"
                4 -> "Critical"; 5 -> "Emergency"; 6 -> "Shutdown"
                else -> "N/A"
            } else "N/A"),
            "Battery" to "${if (level >= 0 && scale > 0) percent(100 * level / scale) else "N/A"} · $status",
            "Battery temperature" to (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)?.takeUnless { it == Int.MIN_VALUE }?.let { format("%.1f °C", it / 10.0) } ?: "N/A"),
            "Battery voltage" to (voltage?.let { format("%.2f V", it / 1000.0) } ?: "N/A"),
            "Battery power" to (if (voltage != null && current != Int.MIN_VALUE && current != 0) format("%+.2f W (net)", voltage.toDouble() * current / 1e9) else "N/A"),
            "Connection" to (transport + if (network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true) " · validated" else ""),
            "Wi-Fi signal" to (if (Build.VERSION.SDK_INT >= 29 && transport == "Wi-Fi") network?.signalStrength?.takeIf { it != Int.MIN_VALUE }?.let { "$it dBm" } ?: "N/A" else "N/A"),
            "Network rate" to (rates ?: "N/A"),
        )
        if (publish) publish(details)
        return HardwareSample(activity["cpu"], activity.filterKeys { it != "cpu" }, ram, gpu, details)
    }

    private fun publish(details: Map<String, String>) = synchronized(snapshotLock) {
        val home = File(context.filesDir, "home")
        if (!home.isDirectory) return@synchronized
        val directory = File(home, ".termux")
        if (!directory.isDirectory && !directory.mkdirs()) return@synchronized
        val target = AtomicFile(File(directory, "raquaza-host.tsv"))
        runCatching {
            val out = target.startWrite()
            try {
                val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", java.util.Locale.ROOT)
                dateFormat.timeZone = java.util.TimeZone.getTimeZone("UTC")
                out.write(("Host sample\t${dateFormat.format(java.util.Date())}\n" + details.entries.joinToString("") {
                    "${it.key}\t${it.value.replace(Regex("[\\p{Cntrl}]"), " ")}\n"
                }).toByteArray())
                target.finishWrite(out)
            } catch (error: java.io.IOException) {
                target.failWrite(out)
            }
        }
    }

    companion object {
        private val snapshotLock = Any()
        @Volatile private var graphicsInfo: Map<String, String>? = null

        @Synchronized
        private fun identifyGraphics(): Map<String, String> {
            graphicsInfo?.let { return it }
            val result = runCatching {
                val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, null, 0, null, 0))
                    return@runCatching emptyMap()
                var surface = EGL14.EGL_NO_SURFACE
                var context = EGL14.EGL_NO_CONTEXT
                try {
                    val configs = arrayOfNulls<android.opengl.EGLConfig>(1)
                    val count = IntArray(1)
                    EGL14.eglChooseConfig(display, intArrayOf(EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                        EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE),
                        0, configs, 0, 1, count, 0)
                    val config = configs[0] ?: return@runCatching emptyMap()
                    surface = EGL14.eglCreatePbufferSurface(display, config,
                        intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
                    context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
                        intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
                    if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return@runCatching emptyMap()
                    listOf("renderer" to GLES20.GL_RENDERER, "vendor" to GLES20.GL_VENDOR, "version" to GLES20.GL_VERSION)
                        .mapNotNull { (key, enum) -> GLES20.glGetString(enum)?.let { key to it } }.toMap()
                } finally {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                    if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                    EGL14.eglTerminate(display)
                    EGL14.eglReleaseThread()
                }
            }.getOrDefault(emptyMap())
            graphicsInfo = result
            return result
        }

        internal fun cpuCounters(line: String): Pair<String, Pair<Long, Long>>? {
            val fields = line.trim().split(Regex("\\s+"))
            if (fields.size < 6 || !fields[0].matches(Regex("cpu[0-9]*"))) return null
            val values = fields.drop(1).take(8).map { it.toLongOrNull() ?: return null }
            return fields[0] to (values.sum() to (values[3] + values[4]))
        }
        internal fun gpuBusyInterval(value: String?): Int? {
            val counts = value?.trim()?.split(Regex("\\s+")) ?: return null
            if (counts.size != 2) return null
            val busy = counts[0].toLongOrNull() ?: return null
            val total = counts[1].toLongOrNull() ?: return null
            return if (total > 0 && busy in 0..total) (100.0 * busy / total).roundToInt() else null
        }
        internal fun utilization(old: Pair<Long, Long>?, current: Pair<Long, Long>): Int? {
            if (old == null) return null
            val total = current.first - old.first
            val idle = current.second - old.second
            return if (total > 0 && idle in 0..total) (100.0 * (total - idle) / total).roundToInt() else null
        }
        private fun read(path: String) = runCatching {
            File(path).bufferedReader().use { input ->
                val buffer = CharArray(8192)
                val count = input.read(buffer)
                if (count > 0) String(buffer, 0, count).trim() else null
            }
        }.getOrNull()
        private fun format(pattern: String, value: Double) = String.format(java.util.Locale.ROOT, pattern, value)
        private fun gib(value: Long) = format("%.1f GiB", value / 1073741824.0)
        private fun rate(bytes: Long, ms: Long) = format("%.1f KiB/s", bytes / (ms * 1.024))
        private fun mhz(value: String?, divisor: Int) = value?.toDoubleOrNull()?.takeIf { it > 0 }?.let { format("%.0f", it / divisor) } ?: "N/A"
        internal fun percent(value: Int?) = value?.let { "$it%" } ?: "N/A"
    }
}
