package dev.arcode.android

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArSession(val id: String, val title: String)

class OpenCodeClient(
    baseUrl: String,
    private val apiKey: String = ""
) {
    private val base = baseUrl.trim().trimEnd('/')

    private suspend fun request(path: String, method: String = "GET", body: JSONObject? = null): String =
        withContext(Dispatchers.IO) {
            require(base.startsWith("https://") || base.startsWith("http://")) { "Enter a valid http(s) server URL." }
            val connection = (URL(base + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 12000
                readTimeout = 120000
                setRequestProperty("Accept", "application/json")
                if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer $apiKey")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            try {
                if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error("Server returned HTTP $code: ${response.take(500)}")
                response
            } finally { connection.disconnect() }
        }

    suspend fun health(): String = request("/global/health")
    suspend fun sessions(): List<ArSession> {
        val json = JSONArray(request("/session"))
        return (0 until json.length()).mapNotNull { i ->
            val item = json.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optString("id")
            if (id.isBlank()) null else ArSession(id, item.optString("title", "New session"))
        }
    }
    suspend fun createSession(title: String = "New session"): ArSession {
        val result = JSONObject(request("/session", "POST", JSONObject().put("title", title)))
        return ArSession(result.optString("id"), result.optString("title", title))
    }
    suspend fun providers(): String = request("/provider")
    suspend fun sendMessage(sessionId: String, prompt: String): String {
        val payload = JSONObject()
            .put("parts", JSONArray().put(JSONObject().put("type", "text").put("text", prompt)))
        val result = JSONObject(request("/session/${URLEncoder.encode(sessionId, "UTF-8")}/message", "POST", payload))
        val parts = result.optJSONArray("parts") ?: JSONArray()
        return buildString {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optString("type") == "text") append(part.optString("text"))
            }
        }.ifBlank { result.toString() }
    }
}
