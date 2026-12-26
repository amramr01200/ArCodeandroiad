package dev.arcode.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val TERMUX_PACKAGE = "com.termux"
private const val TERMUX_RUN_COMMAND = "com.termux.RUN_COMMAND"
private const val TERMUX_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
private const val TERMUX_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
private const val TERMUX_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
private const val TERMUX_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
private const val TERMUX_SESSION_ACTION = "com.termux.RUN_COMMAND_SESSION_ACTION"

object TermuxBridge {
    fun isInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE) != null

    fun runCommand(context: Context, command: String) {
        require(command.isNotBlank()) { "Write a command first." }
        val intent = Intent(TERMUX_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, "com.termux.app.RunCommandService")
            putExtra(TERMUX_COMMAND_PATH, "/data/data/com.termux/files/usr/bin/bash")
            putExtra(TERMUX_ARGUMENTS, arrayOf("-lc", command))
            putExtra(TERMUX_WORKDIR, "~/")
            putExtra(TERMUX_BACKGROUND, false)
            putExtra(TERMUX_SESSION_ACTION, "0")
        }
        context.startService(intent)
    }

    fun open(context: Context) {
        val launch = context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE)
        if (launch != null) context.startActivity(launch)
        else context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$TERMUX_PACKAGE"))
        )
    }

    fun openAppPermissions(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"))
        )
    }
}

@Composable
fun TermuxTerminal(onStatus: (String) -> Unit) {
    val context = LocalContext.current
    var command by remember { mutableStateOf("pwd && ls -la") }
    val installed = remember { TermuxBridge.isInstalled(context) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1A1C21),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.background(Color(0xFF1A1C21)).then(Modifier), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Termux bridge", color = Color(0xFFD6AD59))
                Text(
                    if (installed) "Termux detected. Commands open in a Termux terminal session."
                    else "Termux is not detected on this device.",
                    color = Color(0xFFB7BAC2)
                )
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Shell command") },
                    minLines = 3,
                    maxLines = 6
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = installed && command.isNotBlank(),
                        onClick = {
                            try {
                                TermuxBridge.runCommand(context, command)
                                onStatus("Command sent to Termux. Its terminal session should open.")
                            } catch (e: Exception) {
                                onStatus("Termux launch failed: ${e.message}. Check RUN_COMMAND permission and allow-external-apps.")
                            }
                        }
                    ) { Text("Run in Termux") }
                    OutlinedButton(onClick = { TermuxBridge.open(context) }) {
                        Text("Open Termux")
                    }
                }
            }
        }
        Text(
            "One-time setup: in Termux, set allow-external-apps=true in ~/.termux/termux.properties and restart Termux. Then grant ArCode the “Run commands in Termux environment” permission in Android App permissions.",
            color = Color(0xFF9A9DA6)
        )
        OutlinedButton(onClick = { TermuxBridge.openAppPermissions(context) }) {
            Text("Open ArCode app permissions")
        }
        Text(
            "Commands run only after you press Run in Termux. Output is shown in the Termux session, not streamed into this screen yet.",
            color = Color(0xFF9A9DA6)
        )
    }
}
