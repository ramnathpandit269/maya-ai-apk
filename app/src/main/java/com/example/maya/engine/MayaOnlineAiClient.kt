package com.example.maya.engine

import com.example.maya.model.MayaSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class MayaOnlineAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun askOnlineQuestion(query: String, settings: MayaSettings): Result<String> =
        withContext(Dispatchers.IO) {
            val apiKey = settings.geminiApiKey.trim()
            if (apiKey.isEmpty()) {
                val offlineMsg =
                    "जी ${settings.userHonorific}, मैं अभी ऑफ़लाइन मोड में हूँ... कॉल लगाना, ऐप्स खोलना, टॉर्च और टाइम जैसे कमांड बिना इंटरनेट चलते हैं। सामान्य सवालों के लिए सेटिंग्स में अपनी ऑप्शनल Gemini API Key डाल दें।"
                return@withContext Result.success(offlineMsg)
            }

            try {
                val systemPrompt = buildString {
                    append("You are ${settings.assistantName}, a warm, respectful, intelligent Hindi-speaking personal voice AI assistant. ")
                    append("Always address the user politely as '${settings.userHonorific}'. ")
                    append("Respond in natural conversational Hindi (Devanagari) with occasional everyday English words like a helpful Indian assistant. ")
                    append("Keep answers crisp (2 to 3 short spoken sentences), warm, and never use markdown symbols like asterisks or bullet points.")
                }

                val payload = JSONObject().apply {
                    put(
                        "system_instruction",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", systemPrompt))
                        )
                    )
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", query))
                            )
                        )
                    )
                    put(
                        "generationConfig",
                        JSONObject().apply {
                            put("temperature", 0.7)
                            put("maxOutputTokens", 220)
                        }
                    )
                }

                val url =
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
                val request = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errMsg = try {
                            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
                        } catch (_: Exception) {
                            null
                        } ?: "HTTP ${response.code}"
                        return@withContext Result.failure(
                            IllegalStateException("Gemini API error: $errMsg")
                        )
                    }

                    val root = JSONObject(bodyStr)
                    val candidates = root.optJSONArray("candidates")
                    val first = candidates?.optJSONObject(0)
                    val parts = first?.optJSONObject("content")?.optJSONArray("parts")
                    val text = parts?.optJSONObject(0)?.optString("text")?.trim().orEmpty()

                    if (text.isBlank()) {
                        Result.failure(IllegalStateException("Empty AI response"))
                    } else {
                        val sanitized = text.replace("**", "").replace("*", "").trim()
                        Result.success(sanitized)
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
