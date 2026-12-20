package com.jiating.caidan.data.vision

import android.util.Base64
import com.jiating.caidan.BuildConfig
import com.jiating.caidan.domain.FridgeVisionFood
import com.jiating.caidan.domain.FridgeVisionParser
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject

sealed class FridgeVisionException(message: String) : Exception(message) {
    class NotConfigured : FridgeVisionException("视觉识别未配置 API Key")
    class Network(message: String) : FridgeVisionException(message)
    class Api(message: String) : FridgeVisionException(message)
    class Empty : FridgeVisionException("没有识别到可用食材")
}

object FridgeVisionConfig {
    val baseUrl: String
        get() = BuildConfig.VISION_API_BASE_URL.trimEnd('/')

    val apiKey: String
        get() = BuildConfig.VISION_API_KEY.trim()

    val model: String
        get() = BuildConfig.VISION_MODEL.trim().ifBlank { "gpt-4o-mini" }

    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && baseUrl.isNotBlank()
}

class FridgeVisionClient(
    private val http: OkHttpClient = defaultClient,
) {
    suspend fun recognize(jpegBytes: ByteArray): List<FridgeVisionFood> = withContext(Dispatchers.IO) {
        if (!FridgeVisionConfig.isConfigured) throw FridgeVisionException.NotConfigured()
        if (jpegBytes.isEmpty()) throw FridgeVisionException.Empty()

        val imageB64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val body = JSONObject()
            .put("model", FridgeVisionConfig.model)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put(
                            "content",
                            JSONArray()
                                .put(
                                    JSONObject()
                                        .put("type", "text")
                                        .put("text", PROMPT),
                                )
                                .put(
                                    JSONObject()
                                        .put("type", "image_url")
                                        .put(
                                            "image_url",
                                            JSONObject().put(
                                                "url",
                                                "data:image/jpeg;base64,$imageB64",
                                            ),
                                        ),
                                ),
                        ),
                ),
            )
            .put("temperature", 0.1)
            .toString()

        val request = Request.Builder()
            .url("${FridgeVisionConfig.baseUrl}/chat/completions")
            .header("Authorization", "Bearer ${FridgeVisionConfig.apiKey}")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(JSON_MEDIA))
            .build()

        val responseBody = await(http.newCall(request))
        val content = extractContent(responseBody)
        val foods = FridgeVisionParser.parse(content)
        if (foods.isEmpty()) throw FridgeVisionException.Empty()
        foods
    }

    private fun extractContent(raw: String): String {
        val root = runCatching { JSONObject(raw) }.getOrElse {
            throw FridgeVisionException.Api("识别服务返回无法解析")
        }
        if (root.has("error")) {
            val err = root.optJSONObject("error")
            val msg = err?.optString("message").orEmpty().ifBlank { "识别服务报错" }
            throw FridgeVisionException.Api(msg)
        }
        val choices = root.optJSONArray("choices")
            ?: throw FridgeVisionException.Api("识别服务没有返回结果")
        if (choices.length() == 0) throw FridgeVisionException.Api("识别服务没有返回结果")
        val message = choices.getJSONObject(0).optJSONObject("message")
        val content = message?.optString("content").orEmpty()
        if (content.isBlank()) throw FridgeVisionException.Api("识别结果为空")
        return content
    }

    private suspend fun await(call: Call): String =
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (cont.isActive) {
                            cont.resumeWithException(
                                FridgeVisionException.Network(e.message ?: "网络异常"),
                            )
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.use { res ->
                            val text = res.body?.string().orEmpty()
                            if (!cont.isActive) return
                            if (!res.isSuccessful) {
                                val apiMsg = runCatching {
                                    JSONObject(text).optJSONObject("error")?.optString("message")
                                }.getOrNull().orEmpty()
                                cont.resumeWithException(
                                    FridgeVisionException.Api(
                                        apiMsg.ifBlank { "识别失败（HTTP ${res.code}）" },
                                    ),
                                )
                            } else {
                                cont.resume(text)
                            }
                        }
                    }
                },
            )
        }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val defaultClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        private val PROMPT = """
你是家庭冰箱食材识别助手。请只根据图片识别家常食材/饮品/调料。
要求：
1. 只返回 JSON 数组，不要其他说明文字。
2. 每项字段：name（中文常用名）、unit（如个/克/瓶/盒）、amount（数字，不确定可省略）、confidence（0~1）。
3. 名称用中文家常叫法，例如鸡蛋、番茄、五花肉、大葱；不要英文。
4. 不要输出人物、家具、电器、文字海报、纯包装材质等非食材。
5. 看不清就省略，不要编造；最多 8 项。
示例：[{"name":"鸡蛋","unit":"个","amount":6,"confidence":0.92}]
""".trimIndent()
    }
}
