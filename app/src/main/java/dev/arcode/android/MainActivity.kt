package dev.arcode.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101114)
private val Panel = Color(0xFF1A1C21)
private val Gold = Color(0xFFD6AD59)
private val Muted = Color(0xFF9A9DA6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ArCodeApp() }
    }
}

@Composable
private fun ArCodeApp() {
    var selected by remember { mutableStateOf("Chat") }
    var prompt by remember { mutableStateOf("") }
    val sections = listOf("Chat", "Sessions", "Terminal", "Files", "Git", "Previews", "Settings")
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
                Spacer(Modifier.height(16.dp))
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
            Column(Modifier.fillMaxSize().padding(20.dp)) {
                Text("ARCODE", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(selected, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                when (selected) {
                    "Chat" -> {
                        Surface(Modifier.weight(1f).fillMaxWidth(), color = Panel, shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Android port workspace", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                Text("The native workspace shell is in place. Engine connectivity, live AI sessions, and tool execution are being ported in separate milestones.", color = Muted)
                                Text("Milestones", color = Gold, fontWeight = FontWeight.Bold)
                                listOf("Native Android shell ✓", "OpenCode session client — pending", "Standalone engine runtime — pending", "Terminal, Git and previews — pending").forEach {
                                    Text("•  $it", color = Color.White)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = prompt, onValueChange = { prompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Connect an engine to start a session…") },
                            enabled = false,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Text("Chat input activates when the Android engine/client is implemented.", color = Muted, fontSize = 11.sp)
                    }
                    else -> {
                        Surface(Modifier.fillMaxWidth(), color = Panel, shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("$selected module", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("This module is part of the port plan and is not wired to a backend yet.", color = Muted)
                            }
                        }
                    }
                }
            }
        }
    }
}
