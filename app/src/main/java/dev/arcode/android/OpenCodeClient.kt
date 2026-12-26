package dev.arcode.android

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArSession(val id: String, val title: String)
data class ArModel(val providerId: String, val modelId: String, val label: String)
data class ArChatMessage(val role: String, val text: String)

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
                if (code !in 200..299) error("Server returned HTTP $code: \${response.take(500)}")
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
    suspend fun models(): List<ArModel> {
        val root = JSONObject(providers())
        val all = root.optJSONArray("all") ?: root.optJSONArray("providers") ?: JSONArray()
        val result = mutableListOf<ArModel>()
        for (i in 0 until all.length()) {
            val provider = all.optJSONObject(i) ?: continue
            val providerId = provider.optString("id").ifBlank { provider.optString("name") }
            val models = provider.optJSONObject("models") ?: continue
            val keys = models.keys()
            while (keys.hasNext()) {
                val modelId = keys.next()
                val model = models.optJSONObject(modelId) ?: JSONObject()
                val label = model.optString("name").ifBlank { modelId }
                result += ArModel(providerId, modelId, "$label · $providerId")
            }
        }
        return result.sortedBy { it.label.lowercase() }
    }
    suspend fun messages(sessionId: String): List<ArChatMessage> {
        val encodedId = URLEncoder.encode(sessionId, Charsets.UTF_8.name())
        val json = JSONArray(request("/session/" + encodedId + "/message"))
        val result = mutableListOf<ArChatMessage>()
        for (i in 0 until json.length()) {
            val item = json.optJSONObject(i) ?: continue
            val info = item.optJSONObject("info") ?: JSONObject()
            val role = info.optString("role", "assistant")
            val parts = item.optJSONArray("parts") ?: JSONArray()
            val text = buildString {
                for (j in 0 until parts.length()) {
                    val part = parts.optJSONObject(j) ?: continue
                    if (part.optString("type") == "text") {
                        val value = part.optString("text")
                        if (value.isNotBlank()) {
                            if (isNotEmpty()) append("\\n")
                            append(value)
                        }
                    }
                }
            }
            if (text.isNotBlank()) result += ArChatMessage(role, text)
        }
        return result
    }

    suspend fun deleteSession(sessionId: String) {
        val encodedId = URLEncoder.encode(sessionId, Charsets.UTF_8.name())
        request("/session/" + encodedId, "DELETE")
    }

    suspend fun sendMessage(sessionId: String, prompt: String, model: ArModel? = null): String {
        val payload = JSONObject()
            .put("parts", JSONArray().put(JSONObject().put("type", "text").put("text", prompt)))
        if (model != null) payload.put("model", JSONObject()
            .put("providerID", model.providerId).put("modelID", model.modelId))
        val encodedId = URLEncoder.encode(sessionId, Charsets.UTF_8.name())
        val result = JSONObject(request("/session/" + encodedId + "/message", "POST", payload))
        val parts = result.optJSONArray("parts") ?: JSONArray()
        return buildString {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optString("type") == "text") append(part.optString("text"))
            }
        }.ifBlank { result.toString() }
    }
}
