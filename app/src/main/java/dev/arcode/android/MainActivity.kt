package com.arcode.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { ArCodeApp() } }
    }
}

@Composable
fun ArCodeApp() {
    val context = LocalContext.current
    var root by remember { mutableStateOf<DocumentFile?>(null) }
    var current by remember { mutableStateOf<DocumentFile?>(null) }
    var openedName by remember { mutableStateOf("") }
    var openedText by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val doc = DocumentFile.fromTreeUri(context, uri)
            root = doc
            current = doc
            openedText = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(openedName.ifEmpty { current?.name ?: "ArCode" }) },
                actions = {
                    TextButton(onClick = { picker.launch(null) }) { Text("فتح مجلد") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            val text = openedText
            if (text != null) {
                Row(Modifier.padding(8.dp)) {
                    Button(onClick = { openedText = null; openedName = "" }) { Text("رجوع") }
                }
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)
                ) {
                    Text(text, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
            } else {
                val folder = current
                if (folder == null) {
                    Text("اختر مجلد مشروع للبدء", Modifier.padding(16.dp))
                } else {
                    Row(Modifier.padding(8.dp)) {
                        if (folder.uri != root?.uri) {
                            Button(onClick = { current = folder.parentFile }) { Text("للأعلى") }
                        }
                    }
                    val items = folder.listFiles().sortedWith(
                        compareBy({ !it.isDirectory }, { it.name ?: "" })
                    )
                    LazyColumn {
                        items(items) { item ->
                            Text(
                                text = (if (item.isDirectory) "📁 " else "📄 ") + (item.name ?: ""),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (item.isDirectory) {
                                            current = item
                                        } else if (item.length() < 1_000_000) {
                                            openedText = context.contentResolver
                                                .openInputStream(item.uri)
                                                ?.bufferedReader()?.use { it.readText() }
                                                ?: ""
                                            openedName = item.name ?: ""
                                        } else {
                                            openedText = "الملف أكبر من 1 ميغابايت ولا يمكن عرضه هنا."
                                            openedName = item.name ?: ""
                                        }
                                    }
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
