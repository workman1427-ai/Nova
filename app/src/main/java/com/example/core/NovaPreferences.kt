package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_settings")

data class NovaSettings(
    val languageCode: String = "auto",
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.05f,
    val autoSpeakReplies: Boolean = true,
    val continuousVoiceMode: Boolean = false,
    val requireActionApproval: Boolean = true,
    val safeBrowsingStrict: Boolean = true,
    val voiceOrbStyle: String = "avatar", // "avatar" or "orb"
    val aiProvider: String = "gemini", // "gemini" (Firebase AI Logic) or "openai"
    val useElevenLabsVoice: Boolean = true, // uses ElevenLabs automatically when ELEVENLABS_API_KEY is configured
)

class NovaPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice_mode")
        val REQUIRE_APPROVAL = booleanPreferencesKey("require_action_approval")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing_strict")
        val VOICE_VISUAL = stringPreferencesKey("voice_visual_mode")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val USE_ELEVENLABS = booleanPreferencesKey("use_elevenlabs_voice")
    }

    val settings: Flow<NovaSettings> = context.novaDataStore.data.map { prefs ->
        NovaSettings(
            languageCode = prefs[Keys.LANGUAGE] ?: "auto",
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.05f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            continuousVoiceMode = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            requireActionApproval = prefs[Keys.REQUIRE_APPROVAL] ?: true,
            safeBrowsingStrict = prefs[Keys.SAFE_BROWSING] ?: true,
            voiceOrbStyle = prefs[Keys.VOICE_VISUAL] ?: "avatar",
            aiProvider = prefs[Keys.AI_PROVIDER] ?: "gemini",
            useElevenLabsVoice = prefs[Keys.USE_ELEVENLABS] ?: true,
        )
    }

    suspend fun setLanguage(code: String) {
        context.novaDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.novaDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setVoicePitch(pitch: Float) {
        context.novaDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setContinuousVoice(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setRequireApproval(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.REQUIRE_APPROVAL] = enabled }
    }

    suspend fun setSafeBrowsing(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.SAFE_BROWSING] = enabled }
    }

    suspend fun setVoiceVisualMode(mode: String) {
        context.novaDataStore.edit { it[Keys.VOICE_VISUAL] = mode }
    }

    suspend fun setAiProvider(provider: String) {
        val valid = com.example.data.providers.AiChatProvider.fromId(provider).id
        context.novaDataStore.edit { it[Keys.AI_PROVIDER] = valid }
    }

    suspend fun setUseElevenLabsVoice(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.USE_ELEVENLABS] = enabled }
    }
}
