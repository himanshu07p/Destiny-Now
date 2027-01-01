package com.destiny.now.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class AiFunctionCall(
    val name: String,
    val args: JsonObject
)

data class AiTurnResponse(
    val text: String?,
    val functionCalls: List<AiFunctionCall>
)

class AiClient {
    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(apiKey: String, model: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim().trim('"', '\'').replace("\\s+".toRegex(), "")
            // Step 1: Verify API key itself against GET /v1beta/models (independent of model name).
            val listReq = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?key=$cleanKey")
                .addHeader("x-goog-api-key", cleanKey)
                .get()
                .build()

            val availableModels = http.newCall(listReq).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val msg = parseApiError(raw, res.code)
                    Log.e("DestinyNow", "Key list-models failed code=${res.code} body=$raw")
                    error("Key rejected (${res.code}): $msg")
                }
                val root = json.parseToJsonElement(raw).jsonObject
                root["models"]?.jsonArray.orEmpty().mapNotNull {
                    it.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/")
                }
            }

            val cleanModel = model.trim().removePrefix("models/")
            if (cleanModel !in availableModels) {
                val suggested = availableModels.firstOrNull { it.contains("flash") } ?: availableModels.firstOrNull()
                return@runCatching "Key valid! Model '$cleanModel' unavailable. Try: $suggested"
            }

            // Step 2: Light generate check on chosen model.
            val body = buildJsonObject {
                put(
                    "contents",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("role", "user")
                                put(
                                    "parts",
                                    buildJsonArray {
                                        add(buildJsonObject { put("text", "Reply: OK") })
                                    }
                                )
                            }
                        )
                    }
                )
            }
            val turn = executeRequest(cleanKey, cleanModel, body)
            turn.text?.trim().orEmpty().ifEmpty { "Connected" }
        }
    }

    suspend fun generateWithTools(
        apiKey: String,
        model: String,
        systemInstruction: String,
        contents: JsonArray,
        tools: JsonArray = AiToolSchemas.buildGeminiToolsArray()
    ): Result<AiTurnResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim().trim('"', '\'').replace("\\s+".toRegex(), "")
            val body = buildJsonObject {
                put(
                    "system_instruction",
                    buildJsonObject {
                        put(
                            "parts",
                            buildJsonArray {
                                add(buildJsonObject { put("text", systemInstruction) })
                            }
                        )
                    }
                )
                put("contents", contents)
                put("tools", tools)
            }
            executeRequest(cleanKey, model, body)
        }
    }

    private fun executeRequest(apiKey: String, model: String, payload: JsonObject): AiTurnResponse {
        val cleanModel = model.trim().removePrefix("models/")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = parseApiError(raw, response.code)
                Log.e("DestinyNow", "Gemini generate failed model=$cleanModel code=${response.code} body=$raw")
                throw IllegalStateException("Gemini API (${response.code}): $msg")
            }

            val root = json.parseToJsonElement(raw).jsonObject
            val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
            val parts = candidate?.get("content")?.jsonObject?.get("parts")?.jsonArray.orEmpty()

            val textParts = mutableListOf<String>()
            val calls = mutableListOf<AiFunctionCall>()

            for (part in parts) {
                val obj = part.jsonObject
                obj["text"]?.jsonPrimitive?.contentOrNull?.let { textParts.add(it) }
                obj["functionCall"]?.jsonObject?.let { fc ->
                    val name = fc["name"]?.jsonPrimitive?.contentOrNull ?: return@let
                    val args = fc["args"]?.jsonObject ?: buildJsonObject {}
                    calls.add(AiFunctionCall(name = name, args = args))
                }
            }

            return AiTurnResponse(
                text = textParts.joinToString("\n").trim().takeIf { it.isNotEmpty() },
                functionCalls = calls
            )
        }
    }

    private fun parseApiError(raw: String, code: Int): String =
        runCatching {
            json.parseToJsonElement(raw).jsonObject["error"]
                ?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
        }.getOrNull() ?: "HTTP $code"

    suspend fun synthesizeSpeechPcm(
        apiKey: String,
        text: String,
        voiceName: String = "Kore",
        model: String = "gemini-2.5-flash-preview-tts"
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim().trim('"', '\'').replace("\\s+".toRegex(), "")
            val cleanModel = model.trim().removePrefix("models/")
            val payload = buildJsonObject {
                put(
                    "contents",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("role", "user")
                                put(
                                    "parts",
                                    buildJsonArray {
                                        add(buildJsonObject { put("text", text) })
                                    }
                                )
                            }
                        )
                    }
                )
                put(
                    "generationConfig",
                    buildJsonObject {
                        put(
                            "responseModalities",
                            buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive("AUDIO")) }
                        )
                        put(
                            "speechConfig",
                            buildJsonObject {
                                put(
                                    "voiceConfig",
                                    buildJsonObject {
                                        put(
                                            "prebuiltVoiceConfig",
                                            buildJsonObject { put("voiceName", voiceName) }
                                        )
                                    }
                                )
                            }
                        )
                    }
                )
            }
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$cleanKey"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", cleanKey)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            http.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val msg = parseApiError(raw, res.code)
                    Log.e("DestinyNow", "Gemini TTS failed code=${res.code} msg=$msg")
                    error("Gemini TTS (${res.code}): $msg")
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val part = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()?.jsonObject
                val b64 = part?.get("inlineData")?.jsonObject?.get("data")?.jsonPrimitive?.contentOrNull
                    ?: error("Gemini TTS returned no audio data")
                android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            }
        }
    }
}
