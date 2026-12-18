package com.nuvio.app.features.streams

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * The watching profiles (Français, Arabe...) and each one's own settings, sent with the account
 * settings. Only the first profile's favorites used to be sent: the others stayed on the phone and
 * were lost on a new install.
 */
internal object LinkProfilesSync {
    /** Name of the entry in the stream settings sent to the account. */
    const val PAYLOAD_KEY = "link_profiles_v1"

    private const val PROFILES_KEY = "stream_profiles_v2"
    private const val DEFAULT_KEY = "stream_profile_default_v1"
    private const val SUBTITLES_KEY = "stream_profile_subtitles_v1"

    /** Settings kept per profile, under "<base>_<profile id>" (the first profile has the old storage). */
    private val perProfileBases = listOf(
        "pinned_stream_sources",
        "stream_disabled_sources",
        "stream_language_preferences",
        "stream_favorites_only_v1",
    )

    fun export(): JsonObject {
        StreamProfileRepository.ensureLoaded()
        val ids = StreamProfileRepository.profiles.value.map { it.id }
        return buildJsonObject {
            listOf(PROFILES_KEY, DEFAULT_KEY, SUBTITLES_KEY).forEach { key ->
                BingeGroupCacheStorage.load(key)?.let { put(key, JsonPrimitive(it)) }
            }
            ids.filter { it != StreamProfile.LEGACY_ID }.forEach { id ->
                perProfileBases.forEach { base ->
                    val key = "${base}_$id"
                    BingeGroupCacheStorage.load(key)?.let { put(key, JsonPrimitive(it)) }
                }
            }
        }
    }

    /** Puts the account's profiles on this phone; nothing changes when the account has none yet. */
    fun apply(payload: JsonObject?) {
        if (payload == null || payload.isEmpty()) return
        payload.forEach { (key, value) ->
            val text = runCatching { value.jsonPrimitive.contentOrNull }.getOrNull() ?: return@forEach
            val allowed = key == PROFILES_KEY || key == DEFAULT_KEY || key == SUBTITLES_KEY ||
                perProfileBases.any { key.startsWith("${it}_") }
            if (allowed) BingeGroupCacheStorage.save(key, text)
        }
        StreamProfileRepository.onProfileChanged()
    }
}
