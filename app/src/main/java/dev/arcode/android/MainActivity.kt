package dev.arcode.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Ink = Color(0xFF101114)
private val Panel = Color(0xFF1A1C21)
private val Gold = Color(0xFFD6AD59)
private val Muted = Color(0xFF9A9DA6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("arcode", MODE_PRIVATE)
        setContent {
            ArCodeApp(
                initialUrl = prefs.getString("server_url", "") ?: "",
                saveUrl = { prefs.edit().putString("server_url", it).apply() }
            )
        }
    }
}

@Composable
private fun ArCodeApp(initialUrl: String, saveUrl: (String) -> Unit) {
    var selected by remember { mutableStateOf("Chat") }
    var serverUrl by remember { mutableStateOf(initialUrl) }
    var apiKey by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var sessions by remember { mutableStateOf(emptyList<ArSession>()) }
    var models by remember { mutableStateOf(emptyList<ArModel>()) }
    var selectedModel by remember { mutableStateOf<ArModel?>(null) }
    var modelMenu by remember { mutableStateOf(false) }
    var activeSession by remember { mutableStateOf<ArSession?>(null) }
    var transcript by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var status by remember { mutableStateOf("Add an OpenCode-compatible server in Settings.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sections = listOf("Chat", "Sessions", "Terminal", "Files", "Git", "Previews", "Settings")
    fun client() = OpenCodeClient(serverUrl, apiKey)

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Gold,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Row(Modifier.fillMaxSize().background(Ink)) {
            Column(
                Modifier.width(82.dp).fillMaxHeight().background(Panel).padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("A", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(12.dp))
                sections.forEach { item ->
                    NavigationRailItem(
                        selected = selected == item,
                        onClick = { selected = item },
                        icon = { Text(item.take(1), fontWeight = FontWeight.Bold) },
                        label = { Text(item, fontSize = 9.sp) },
                        alwaysShowLabel = true
                    )
                }
            }
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("ARCODE", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(selected, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                when (selected) {
                    "Settings" -> {
                        Text("OpenCode-compatible engine", color = Gold, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(),
                            label = { Text("Server URL") }, placeholder = { Text("https://your-engine.example") },
                            singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(),
                            label = { Text("API key (kept in memory)") },
                            visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            saveUrl(serverUrl)
                            busy = true
                            scope.launch {
                                status = try { client().health(); "Connected to engine." }
                                catch (e: Exception) { "Connection failed: ${e.message}" }
                                busy = false
                            }
                        }, enabled = !busy && serverUrl.isNotBlank()) { Text(if (busy) "Connecting…" else "Save URL & test connection") }
                        Text(status, color = Muted, modifier = Modifier.padding(top = 10.dp))
                        Text("The API key is not saved to disk. Use HTTPS for remote servers; HTTP is enabled for local development.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
                    }
                    "Chat" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(enabled = !busy && serverUrl.isNotBlank(), onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        models = client().models()
                                        if (selectedModel == null) selectedModel = models.firstOrNull()
                                        status = models.size.toString() + " models loaded."
                                    } catch (e: Exception) { status = e.message ?: "Could not load models." }
                                    busy = false
                                }
                            }) { Text("Load models") }
                            Button(enabled = !busy && serverUrl.isNotBlank(), onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        val s = client().createSession()
                                        activeSession = s
                                        sessions = listOf(s) + sessions
                                        transcript = emptyList()
                                        status = "Session created."
                                    } catch (e: Exception) { status = e.message ?: "Could not create session." }
                                    busy = false
                                }
                            }) { Text("New session") }
                            OutlinedButton(enabled = !busy && serverUrl.isNotBlank(), onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        sessions = client().sessions()
                                        status = "${sessions.size} sessions loaded."
                                    } catch (e: Exception) { status = e.message ?: "Could not load sessions." }
                                    busy = false
                                }
                            }) { Text("Refresh") }
                        }
                        Box {
                            OutlinedButton(onClick = { modelMenu = true }, enabled = models.isNotEmpty()) {
                                Text(selectedModel?.label ?: "Select model")
                            }
                            DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                                models.forEach { model ->
                                    DropdownMenuItem(
                                        text = { Text(model.label) },
                                        onClick = { selectedModel = model; modelMenu = false }
                                    )
                                }
                            }
                        }
                        Text(activeSession?.title ?: "No active session", color = Gold, modifier = Modifier.padding(vertical = 8.dp))
                        Surface(Modifier.weight(1f).fillMaxWidth(), color = Panel, shape = RoundedCornerShape(16.dp)) {
                            LazyColumn(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(transcript) { line ->
                                    Column {
                                        Text(line.first, color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(line.second, color = Color.White)
                                    }
                                }
                                if (transcript.isEmpty()) item {
                                    Text("Connect to an OpenCode-compatible engine, create a session, then send a prompt.", color = Muted)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(prompt, { prompt = it }, Modifier.fillMaxWidth(),
                            placeholder = { Text("Message ArCode…") }, enabled = !busy,
                            maxLines = 4)
                        Button(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            enabled = !busy && prompt.isNotBlank() && activeSession != null,
                            onClick = {
                                val text = prompt.trim()
                                prompt = ""
                                transcript = transcript + ("You" to text)
                                busy = true
                                scope.launch {
                                    try {
                                        val answer = client().sendMessage(activeSession!!.id, text, selectedModel)
                                        transcript = transcript + ("ArCode" to answer)
                                        status = "Reply received."
                                    } catch (e: Exception) {
                                        status = e.message ?: "Message failed."
                                        transcript = transcript + ("System" to status)
                                    }
                                    busy = false
                                }
                            }
                        ) { Text(if (busy) "Working…" else "Send") }
                        Text(status, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                    }
                    "Sessions" -> {
                        Button(enabled = !busy && serverUrl.isNotBlank(), onClick = {
                            busy = true
                            scope.launch {
                                try { sessions = client().sessions(); status = "Sessions loaded." }
                                catch (e: Exception) { status = e.message ?: "Request failed." }
                                busy = false
                            }
                        }) { Text("Load sessions") }
                        LazyColumn { items(sessions) { s ->
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        activeSession = s
                                        busy = true
                                        scope.launch {
                                            try {
                                                val history = client().messages(s.id)
                                                transcript = history.map {
                                                    (if (it.role == "user") "You" else "ArCode") to it.text
                                                }
                                                selected = "Chat"
                                                status = "Loaded ${history.size} messages."
                                            } catch (e: Exception) {
                                                status = e.message ?: "Could not load session history."
                                            }
                                            busy = false
                                        }
                                    }
                                ) {
                                    Text("${s.title}  ·  ${s.id.take(8)}", color = Color.White)
                                }
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            try {
                                                client().deleteSession(s.id)
                                                sessions = sessions.filterNot { it.id == s.id }
                                                if (activeSession?.id == s.id) {
                                                    activeSession = null
                                                    transcript = emptyList()
                                                }
                                                status = "Session deleted."
                                            } catch (e: Exception) {
                                                status = e.message ?: "Could not delete session."
                                            }
                                            busy = false
                                        }
                                    }
                                ) { Text("Delete", color = Gold) }
                            }
                        } }
                        Text(status, color = Muted)
                    }
                    "Terminal" -> {
                        TermuxTerminal(onStatus = { status = it })
                    }
                    else -> {
                        Surface(Modifier.fillMaxWidth(), color = Panel, shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("$selected module", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("Not yet ported. This module will not be marked complete until its Android implementation is connected and tested.", color = Muted)
                            }
                        }
                    }
                }
            }
        }
    }
}
