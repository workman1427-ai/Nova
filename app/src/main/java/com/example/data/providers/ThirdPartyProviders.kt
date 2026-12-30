package com.example.data.providers

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "ThirdPartyProviders"

enum class AiChatProvider(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val envVarName: String,
    val defaultModel: String,
    val endpoint: String = "",
) {
    GEMINI(
        id = "gemini",
        displayName = "Gemini (Firebase AI Logic)",
        shortLabel = "Gemini",
        envVarName = "Firebase App Check",
        defaultModel = "Firebase AI Logic",
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        shortLabel = "OpenAI",
        envVarName = "OPENAI_API_KEY",
        defaultModel = "gpt-4o-mini",
        endpoint = "https://api.openai.com/v1/chat/completions",
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        shortLabel = "Claude",
        envVarName = "ANTHROPIC_API_KEY",
        defaultModel = "claude-3-5-sonnet-latest",
        endpoint = "https://api.anthropic.com/v1/messages",
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        shortLabel = "DeepSeek",
        envVarName = "DEEPSEEK_API_KEY",
        defaultModel = "deepseek-chat",
        endpoint = "https://api.deepseek.com/chat/completions",
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        shortLabel = "Groq",
        envVarName = "GROQ_API_KEY",
        defaultModel = "llama-3.3-70b-versatile",
        endpoint = "https://api.groq.com/openai/v1/chat/completions",
    ),
    XAI(
        id = "xai",
        displayName = "xAI Grok",
        shortLabel = "Grok",
        envVarName = "XAI_API_KEY",
        defaultModel = "grok-2-latest",
        endpoint = "https://api.x.ai/v1/chat/completions",
    ),
    MISTRAL(
        id = "mistral",
        displayName = "Mistral AI",
        shortLabel = "Mistral",
        envVarName = "MISTRAL_API_KEY",
        defaultModel = "mistral-small-latest",
        endpoint = "https://api.mistral.ai/v1/chat/completions",
    ),
    PERPLEXITY(
        id = "perplexity",
        displayName = "Perplexity",
        shortLabel = "Perplexity",
        envVarName = "PERPLEXITY_API_KEY",
        defaultModel = "sonar",
        endpoint = "https://api.perplexity.ai/chat/completions",
    ),
    COHERE(
        id = "cohere",
        displayName = "Cohere",
        shortLabel = "Cohere",
        envVarName = "COHERE_API_KEY",
        defaultModel = "command-r-plus-08-2024",
        endpoint = "https://api.cohere.com/v2/chat",
    ),
    TOGETHER(
        id = "together",
        displayName = "Together AI",
        shortLabel = "Together",
        envVarName = "TOGETHER_API_KEY",
        defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        endpoint = "https://api.together.xyz/v1/chat/completions",
    ),
    HUGGINGFACE(
        id = "huggingface",
        displayName = "Hugging Face",
        shortLabel = "HF Router",
        envVarName = "HUGGINGFACE_API_KEY",
        defaultModel = "meta-llama/Llama-3.3-70B-Instruct",
        endpoint = "https://router.huggingface.co/v1/chat/completions",
    );

    companion object {
        fun fromId(id: String): AiChatProvider =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

object ProviderKeys {
    val openAiKey: String get() = BuildConfig.OPENAI_API_KEY.trim()
    val anthropicKey: String get() = BuildConfig.ANTHROPIC_API_KEY.trim()
    val deepSeekKey: String get() = BuildConfig.DEEPSEEK_API_KEY.trim()
    val groqKey: String get() = BuildConfig.GROQ_API_KEY.trim()
    val xAiKey: String get() = BuildConfig.XAI_API_KEY.trim()
    val mistralKey: String get() = BuildConfig.MISTRAL_API_KEY.trim()
    val perplexityKey: String get() = BuildConfig.PERPLEXITY_API_KEY.trim()
    val cohereKey: String get() = BuildConfig.COHERE_API_KEY.trim()
    val togetherKey: String get() = BuildConfig.TOGETHER_API_KEY.trim()
    val huggingFaceKey: String get() = BuildConfig.HUGGINGFACE_API_KEY.trim()
    val searchApiKey: String get() = BuildConfig.SEARCH_API_KEY.trim()
    val elevenLabsKey: String get() = BuildConfig.ELEVENLABS_API_KEY.trim()
    val supabaseKey: String get() = BuildConfig.SUPABASE_API_KEY.trim()
    val cloudinaryKey: String get() = BuildConfig.CLOUDINARY_API_KEY.trim()

    private fun configured(value: String): Boolean =
        value.isNotEmpty() && !value.startsWith("YOUR_")

    val isOpenAiConfigured: Boolean get() = configured(openAiKey)
    val isAnthropicConfigured: Boolean get() = configured(anthropicKey)
    val isDeepSeekConfigured: Boolean get() = configured(deepSeekKey)
    val isGroqConfigured: Boolean get() = configured(groqKey)
    val isXAiConfigured: Boolean get() = configured(xAiKey)
    val isMistralConfigured: Boolean get() = configured(mistralKey)
    val isPerplexityConfigured: Boolean get() = configured(perplexityKey)
    val isCohereConfigured: Boolean get() = configured(cohereKey)
    val isTogetherConfigured: Boolean get() = configured(togetherKey)
    val isHuggingFaceConfigured: Boolean get() = configured(huggingFaceKey)
    val isSearchApiConfigured: Boolean get() = configured(searchApiKey)
    val isElevenLabsConfigured: Boolean get() = configured(elevenLabsKey)
    val isSupabaseConfigured: Boolean get() = configured(supabaseKey)
    val isCloudinaryConfigured: Boolean get() = configured(cloudinaryKey)

    fun keyFor(provider: AiChatProvider): String = when (provider) {
        AiChatProvider.GEMINI -> ""
        AiChatProvider.OPENAI -> openAiKey
        AiChatProvider.ANTHROPIC -> anthropicKey
        AiChatProvider.DEEPSEEK -> deepSeekKey
        AiChatProvider.GROQ -> groqKey
        AiChatProvider.XAI -> xAiKey
        AiChatProvider.MISTRAL -> mistralKey
        AiChatProvider.PERPLEXITY -> perplexityKey
        AiChatProvider.COHERE -> cohereKey
        AiChatProvider.TOGETHER -> togetherKey
        AiChatProvider.HUGGINGFACE -> huggingFaceKey
    }

    fun isConfigured(provider: AiChatProvider): Boolean =
        provider == AiChatProvider.GEMINI || configured(keyFor(provider))
}

data class WebSearchResult(
    val title: String,
    val link: String,
    val snippet: String,
    val source: String,
)

class ThirdPartyProviders {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun chatWithProvider(
        provider: AiChatProvider,
        history: List<Pair<String, String>>,
        userPrompt: String,
        systemPrompt: String,
    ): String {
        if (provider == AiChatProvider.GEMINI) {
            throw IllegalArgumentException("Gemini requests use Firebase AI Logic.")
        }
        val key = ProviderKeys.keyFor(provider)
        if (!ProviderKeys.isConfigured(provider)) {
            throw IllegalStateException(
                "${provider.displayName} API key is not configured. Add ${provider.envVarName} in the Secrets panel in AI Studio."
            )
        }
        return when (provider) {
            AiChatProvider.ANTHROPIC -> chatWithAnthropic(key, provider, history, userPrompt, systemPrompt)
            AiChatProvider.COHERE -> chatWithCohere(key, provider, history, userPrompt, systemPrompt)
            else -> chatOpenAiCompatible(key, provider, history, userPrompt, systemPrompt)
        }
    }

    private suspend fun chatOpenAiCompatible(
        apiKey: String,
        provider: AiChatProvider,
        history: List<Pair<String, String>>,
        userPrompt: String,
        systemPrompt: String,
    ): String = withContext(Dispatchers.IO) {
        val messagesJson = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(14).forEach { (role, text) ->
                put(JSONObject().put("role", role).put("content", text))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val bodyJson = JSONObject().apply {
            put("model", provider.defaultModel)
            put("messages", messagesJson)
            put("temperature", 0.7)
        }

        val request = Request.Builder()
            .url(provider.endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        executeAndParse(provider.displayName, request) { raw ->
            val parsed = JSONObject(raw)
            parsed.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()
        }
    }

    private suspend fun chatWithAnthropic(
        apiKey: String,
        provider: AiChatProvider,
        history: List<Pair<String, String>>,
        userPrompt: String,
        systemPrompt: String,
    ): String = withContext(Dispatchers.IO) {
        val messagesJson = JSONArray().apply {
            history.takeLast(14).forEach { (role, text) ->
                val cleanRole = if (role == "assistant") "assistant" else "user"
                put(JSONObject().put("role", cleanRole).put("content", text))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val bodyJson = JSONObject().apply {
            put("model", provider.defaultModel)
            put("max_tokens", 1024)
            put("system", systemPrompt)
            put("messages", messagesJson)
        }

        val request = Request.Builder()
            .url(provider.endpoint)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        executeAndParse(provider.displayName, request) { raw ->
            val content = JSONObject(raw).optJSONArray("content") ?: return@executeAndParse ""
            buildString {
                for (i in 0 until content.length()) {
                    val block = content.optJSONObject(i) ?: continue
                    if (block.optString("type") == "text") {
                        append(block.optString("text"))
                    }
                }
            }.trim()
        }
    }

    private suspend fun chatWithCohere(
        apiKey: String,
        provider: AiChatProvider,
        history: List<Pair<String, String>>,
        userPrompt: String,
        systemPrompt: String,
    ): String = withContext(Dispatchers.IO) {
        val messagesJson = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(14).forEach { (role, text) ->
                put(JSONObject().put("role", role).put("content", text))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val bodyJson = JSONObject().apply {
            put("model", provider.defaultModel)
            put("messages", messagesJson)
        }

        val request = Request.Builder()
            .url(provider.endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        executeAndParse(provider.displayName, request) { raw ->
            val content = JSONObject(raw)
                .optJSONObject("message")
                ?.optJSONArray("content") ?: return@executeAndParse ""
            buildString {
                for (i in 0 until content.length()) {
                    val block = content.optJSONObject(i) ?: continue
                    if (block.optString("type") == "text") {
                        append(block.optString("text"))
                    }
                }
            }.trim()
        }
    }

    private fun executeAndParse(
        providerName: String,
        request: Request,
        parser: (String) -> String,
    ): String {
        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = try {
                        val json = JSONObject(raw)
                        json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                            ?: json.optString("message").takeIf { it.isNotBlank() }
                            ?: json.optString("error").takeIf { it.isNotBlank() && !it.startsWith("{") }
                    } catch (_: Exception) {
                        null
                    } ?: "HTTP ${response.code}"
                    throw IllegalStateException("$providerName request failed: $msg")
                }
                val reply = parser(raw)
                if (reply.isBlank()) {
                    throw IllegalStateException("$providerName returned an empty reply.")
                }
                return reply
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$providerName call failed", e)
            throw e
        }
    }

    suspend fun searchWeb(
        query: String,
        maxResults: Int = 8,
    ): List<WebSearchResult> = withContext(Dispatchers.IO) {
        val key = ProviderKeys.searchApiKey
        if (!ProviderKeys.isSearchApiConfigured) {
            throw IllegalStateException("SearchAPI key is not configured. Add SEARCH_API_KEY in the Secrets panel in AI Studio.")
        }
        val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://www.searchapi.io/api/v1/search?engine=google&q=$encodedQuery&api_key=${URLEncoder.encode(key, "UTF-8")}"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = try {
                        JSONObject(raw).optString("error").takeIf { it.isNotBlank() }
                    } catch (_: Exception) {
                        null
                    } ?: "HTTP ${response.code}"
                    throw IllegalStateException("SearchAPI request failed: $msg")
                }
                val json = JSONObject(raw)
                val organic = json.optJSONArray("organic_results") ?: return@use emptyList()
                val out = mutableListOf<WebSearchResult>()
                val count = minOf(organic.length(), maxResults)
                for (i in 0 until count) {
                    val item = organic.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val link = item.optString("link").trim()
                    if (title.isEmpty() || link.isEmpty()) continue
                    out.add(
                        WebSearchResult(
                            title = title,
                            link = link,
                            snippet = item.optString("snippet").trim(),
                            source = item.optString("source").ifBlank { link.removePrefix("https://").substringBefore("/") }
                        )
                    )
                }
                out
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "SearchAPI call failed", e)
            throw e
        }
    }

    suspend fun synthesizeElevenLabsSpeech(
        text: String,
        voiceId: String = "21m00Tcm4TlvDq8ikWAM",
        modelId: String = "eleven_multilingual_v2",
    ): ByteArray = withContext(Dispatchers.IO) {
        val key = ProviderKeys.elevenLabsKey
        if (!ProviderKeys.isElevenLabsConfigured) {
            throw IllegalStateException("ElevenLabs API key is not configured. Add ELEVENLABS_API_KEY in the Secrets panel in AI Studio.")
        }

        val cleanText = text.replace(Regex("[*#`_~]"), "").trim().take(2400)
        val payload = JSONObject().apply {
            put("text", cleanText)
            put("model_id", modelId)
            put(
                "voice_settings",
                JSONObject().apply {
                    put("stability", 0.45)
                    put("similarity_boost", 0.78)
                    put("style", 0.35)
                }
            )
        }

        val request = Request.Builder()
            .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
            .addHeader("xi-api-key", key)
            .addHeader("Accept", "audio/mpeg")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty()
                    val detail = try {
                        JSONObject(errBody).optJSONObject("detail")?.optString("message")
                            ?.takeIf { it.isNotBlank() }
                    } catch (_: Exception) {
                        null
                    } ?: "HTTP ${response.code}"
                    throw IllegalStateException("ElevenLabs synthesis failed: $detail")
                }
                val bytes = response.body?.bytes()
                    ?: throw IllegalStateException("ElevenLabs returned empty audio.")
                if (bytes.isEmpty()) {
                    throw IllegalStateException("ElevenLabs returned empty audio.")
                }
                bytes
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "ElevenLabs call failed", e)
            throw e
        }
    }
}
