package io.github.miaiplus

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** One saved model configuration. The flat SharedPreferences keys stay the single source the host reads. */
internal data class ModelProfile(
    val name: String,
    val endpoint: String,
    val apiKey: String,
    val model: String,
    val api: String,
    val reasoning: String,
    val enabled: Boolean,
)

/**
 * Named configuration profiles.
 *
 * Profiles live under their own JSON key; activating one copies it into the flat keys
 * (`globalModel` / `endpoint` / `apiKey` / `model` / `api` / `reasoning`) that
 * [BridgeProvider] exposes to the XiaoAi process. That keeps the host side unchanged.
 */
internal object ProfileStore {
    private const val PROFILES = "profiles"
    private const val ACTIVE = "activeProfile"

    fun loadAll(prefs: SharedPreferences): List<ModelProfile> {
        val raw = prefs.getString(PROFILES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val name = item.optString("name")
                    if (name.isBlank()) continue
                    add(
                        ModelProfile(
                            name = name,
                            endpoint = item.optString("endpoint"),
                            apiKey = item.optString("apiKey"),
                            model = item.optString("model"),
                            api = item.optString("api", "auto").ifBlank { "auto" },
                            reasoning = item.optString("reasoning", "default").ifBlank { "default" },
                            enabled = item.optBoolean("enabled", true),
                        ),
                    )
                }
            }
        } catch (broken: Throwable) {
            emptyList()
        }
    }

    fun saveAll(prefs: SharedPreferences, profiles: List<ModelProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(
                JSONObject()
                    .put("name", profile.name)
                    .put("endpoint", profile.endpoint)
                    .put("apiKey", profile.apiKey)
                    .put("model", profile.model)
                    .put("api", profile.api)
                    .put("reasoning", profile.reasoning)
                    .put("enabled", profile.enabled),
            )
        }
        prefs.edit().putString(PROFILES, array.toString()).apply()
    }

    fun activeName(prefs: SharedPreferences): String = prefs.getString(ACTIVE, "").orEmpty()

    fun setActive(prefs: SharedPreferences, name: String) {
        prefs.edit().putString(ACTIVE, name).apply()
    }

    /** Copies a profile into the flat keys the host bridge reads, then marks it active. */
    fun activate(prefs: SharedPreferences, profile: ModelProfile) {
        prefs.edit()
            .putBoolean("globalModel", profile.enabled)
            .putString("endpoint", profile.endpoint)
            .putString("apiKey", profile.apiKey)
            .putString("model", profile.model)
            .putString("api", profile.api)
            .putString("reasoning", profile.reasoning)
            .apply()
        setActive(prefs, profile.name)
    }

    /** Inserts or replaces by name; returns the new list in save order. */
    fun upsert(profiles: List<ModelProfile>, profile: ModelProfile): List<ModelProfile> {
        val kept = profiles.filterNot { it.name == profile.name }
        return kept + profile
    }

    fun remove(profiles: List<ModelProfile>, name: String): List<ModelProfile> =
        profiles.filterNot { it.name == name }
}
