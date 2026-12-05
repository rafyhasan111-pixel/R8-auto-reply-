package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GraphPageInfo(
    val id: String,
    val name: String
)

data class GraphIncomingMessage(
    val messageId: String,
    val senderId: String,
    val senderName: String,
    val text: String
)

sealed interface GraphApiResult<out T> {
    data class Success<T>(val data: T) : GraphApiResult<T>
    data class Error(val message: String) : GraphApiResult<Nothing>
}

class FacebookGraphClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun verifyPageToken(pageId: String, accessToken: String): GraphApiResult<GraphPageInfo> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://graph.facebook.com/v21.0/${pageId.trim()}"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("fields", "id,name")
                    .addQueryParameter("access_token", accessToken.trim())
                    .build()

                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    if (!response.isSuccessful) {
                        val apiErr = json?.optJSONObject("error")?.optString("message")
                            ?: "HTTP ${response.code}"
                        return@withContext GraphApiResult.Error(apiErr)
                    }
                    val id = json?.optString("id").orEmpty()
                    val name = json?.optString("name").orEmpty()
                    if (id.isEmpty()) {
                        return@withContext GraphApiResult.Error("Invalid Page response")
                    }
                    GraphApiResult.Success(GraphPageInfo(id = id, name = name.ifBlank { "Facebook Page" }))
                }
            } catch (e: Exception) {
                GraphApiResult.Error(e.message ?: "Network error")
            }
        }

    suspend fun fetchLatestIncomingMessages(
        pageId: String,
        accessToken: String
    ): GraphApiResult<List<GraphIncomingMessage>> = withContext(Dispatchers.IO) {
        try {
            val cleanPageId = pageId.trim()
            val url = "https://graph.facebook.com/v21.0/$cleanPageId/conversations"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("fields", "id,messages.limit(2){id,message,from,created_time}")
                .addQueryParameter("limit", "10")
                .addQueryParameter("access_token", accessToken.trim())
                .build()

            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                if (!response.isSuccessful) {
                    val apiErr = json?.optJSONObject("error")?.optString("message")
                        ?: "HTTP ${response.code}"
                    return@withContext GraphApiResult.Error(apiErr)
                }
                val conversations = json?.optJSONArray("data")
                    ?: return@withContext GraphApiResult.Success(emptyList())

                val result = mutableListOf<GraphIncomingMessage>()
                for (i in 0 until conversations.length()) {
                    val conv = conversations.optJSONObject(i) ?: continue
                    val messagesObj = conv.optJSONObject("messages") ?: continue
                    val messagesData = messagesObj.optJSONArray("data") ?: continue
                    if (messagesData.length() == 0) continue

                    val latestMsg = messagesData.optJSONObject(0) ?: continue
                    val msgId = latestMsg.optString("id")
                    val text = latestMsg.optString("message")
                    val fromObj = latestMsg.optJSONObject("from")
                    val senderId = fromObj?.optString("id").orEmpty()
                    val senderName = fromObj?.optString("name").orEmpty().ifBlank { "Facebook User" }

                    if (msgId.isNotBlank() &&
                        text.isNotBlank() &&
                        senderId.isNotBlank() &&
                        senderId != cleanPageId
                    ) {
                        result.add(
                            GraphIncomingMessage(
                                messageId = msgId,
                                senderId = senderId,
                                senderName = senderName,
                                text = text
                            )
                        )
                    }
                }
                GraphApiResult.Success(result)
            }
        } catch (e: Exception) {
            GraphApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun sendPageReply(
        recipientPsid: String,
        replyText: String,
        accessToken: String
    ): GraphApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val url = "https://graph.facebook.com/v21.0/me/messages"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("access_token", accessToken.trim())
                .build()

            val payload = JSONObject().apply {
                put("recipient", JSONObject().put("id", recipientPsid))
                put("messaging_type", "RESPONSE")
                put("message", JSONObject().put("text", replyText))
            }

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    val apiErr = json?.optJSONObject("error")?.optString("message")
                        ?: "HTTP ${response.code}"
                    return@withContext GraphApiResult.Error(apiErr)
                }
                GraphApiResult.Success(Unit)
            }
        } catch (e: Exception) {
            GraphApiResult.Error(e.message ?: "Network error")
        }
    }
}
