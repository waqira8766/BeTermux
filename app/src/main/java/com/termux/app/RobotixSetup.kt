package com.termux.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.res.painterResource
import com.termux.R
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.betermux.compose.ComposeDialogHost
import com.betermux.theme.LocalWarpPalette
import kotlinx.coroutines.delay

internal object RobotixSetup {
    @JvmStatic
    fun show(activity: TermuxActivity, onReady: Runnable, onNative: Runnable) {
        RobotixEnvironment.start(activity)
        ComposeDialogHost.show(activity, cancelable = false) { dialog ->
            var status by remember { mutableStateOf(RobotixEnvironment.status()) }
            LaunchedEffect(Unit) {
                while (true) {
                    status = RobotixEnvironment.status()
                    if (status.stage == RobotixEnvironment.Stage.READY) {
                        dialog.dismiss()
                        onReady.run()
                        break
                    }
                    delay(200)
                }
            }

            val palette = LocalWarpPalette.current
            val stage = when (status.stage) {
                RobotixEnvironment.Stage.IDLE, RobotixEnvironment.Stage.VERIFY -> "Checking device and storage"
                RobotixEnvironment.Stage.TOOLS -> "Installing the native PRoot tools"
                RobotixEnvironment.Stage.ROOTFS -> "Verifying and extracting Debian"
                RobotixEnvironment.Stage.PACKAGES -> "Installing the development toolchain"
                RobotixEnvironment.Stage.STORAGE -> "Checking shared workspace storage"
                RobotixEnvironment.Stage.CHECK -> "Checking tools and network access"
                RobotixEnvironment.Stage.READY -> "Debian is ready"
                RobotixEnvironment.Stage.FAILED -> "Setup needs attention"
            }
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_robotix_terminal), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("RAQUAZA Terminal", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                HorizontalDivider(color = palette.borderSubtle)
                Text("Debian 13 · ARM64", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Text(stage, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                if (status.stage != RobotixEnvironment.Stage.FAILED) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (status.detail.isNotBlank()) {
                    Text(status.detail, fontFamily = FontFamily.Monospace, maxLines = 6,
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (status.stage == RobotixEnvironment.Stage.FAILED) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            dialog.dismiss()
                            onNative.run()
                        }) { Text("Use native Termux") }
                        TextButton(onClick = { RobotixEnvironment.start(activity) }) { Text("Retry") }
                    }
                }
            }
        }
    }
}
