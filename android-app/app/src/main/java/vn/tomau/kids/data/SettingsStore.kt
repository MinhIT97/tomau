package vn.tomau.kids.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "betapto_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val AGE_MODE = stringPreferencesKey("age_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val SMART_BUMPER = booleanPreferencesKey("smart_bumper")
        val EYE_REST_MIN = intPreferencesKey("eye_rest_minutes")
        val CUSTOM_COLORS_JSON = stringPreferencesKey("custom_colors_json")
        val FAVORITE_PAGES = stringSetPreferencesKey("favorite_pages")
        val LIKED_SHOWCASE = stringSetPreferencesKey("liked_showcase")
        val CHEERS_JSON = stringPreferencesKey("cheers_json")
        val USER_POSTS_JSON = stringPreferencesKey("user_posts_json")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val ageMode = prefs[Keys.AGE_MODE]?.let {
            runCatching { AgeMode.valueOf(it) }.getOrNull()
        } ?: AgeMode.TODDLER_2_4

        val language = prefs[Keys.LANGUAGE]?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.BILINGUAL

        AppSettings(
            ageMode = ageMode,
            language = language,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            smartBumperEnabled = prefs[Keys.SMART_BUMPER] ?: true,
            eyeRestMinutes = prefs[Keys.EYE_REST_MIN] ?: 20,
            customMixedColors = decodeCustomColors(prefs[Keys.CUSTOM_COLORS_JSON]),
            favoritePageIds = prefs[Keys.FAVORITE_PAGES] ?: emptySet(),
            likedShowcaseIds = prefs[Keys.LIKED_SHOWCASE] ?: emptySet(),
            cheerCounts = decodeCheers(prefs[Keys.CHEERS_JSON]),
            userShowcasePosts = decodeUserPosts(prefs[Keys.USER_POSTS_JSON])
        )
    }

    suspend fun setAgeMode(mode: AgeMode) {
        context.dataStore.edit { it[Keys.AGE_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
    }

    suspend fun setSmartBumper(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SMART_BUMPER] = enabled }
    }

    suspend fun setEyeRestMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.EYE_REST_MIN] = minutes }
    }

    suspend fun toggleFavoritePage(pageId: String): Boolean {
        var nowFav = false
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_PAGES] ?: emptySet()).toMutableSet()
            nowFav = if (current.contains(pageId)) {
                current.remove(pageId)
                false
            } else {
                current.add(pageId)
                true
            }
            prefs[Keys.FAVORITE_PAGES] = current
        }
        return nowFav
    }

    suspend fun toggleLikeShowcase(showcaseId: String): Boolean {
        var nowLiked = false
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.LIKED_SHOWCASE] ?: emptySet()).toMutableSet()
            nowLiked = if (current.contains(showcaseId)) {
                current.remove(showcaseId)
                false
            } else {
                current.add(showcaseId)
                true
            }
            prefs[Keys.LIKED_SHOWCASE] = current
        }
        return nowLiked
    }

    suspend fun addCheer(showcaseId: String) {
        context.dataStore.edit { prefs ->
            val map = decodeCheers(prefs[Keys.CHEERS_JSON]).toMutableMap()
            map[showcaseId] = (map[showcaseId] ?: 0) + 1
            prefs[Keys.CHEERS_JSON] = encodeCheers(map)
        }
    }

    suspend fun addUserShowcasePost(entry: ShowcaseEntry) {
        context.dataStore.edit { prefs ->
            val list = decodeUserPosts(prefs[Keys.USER_POSTS_JSON]).toMutableList()
            list.removeAll { it.id == entry.id }
            list.add(0, entry)
            prefs[Keys.USER_POSTS_JSON] = encodeUserPosts(list.take(30))
        }
    }

    suspend fun addCustomMixedColor(item: ColorItem) {
        context.dataStore.edit { prefs ->
            val current = decodeCustomColors(prefs[Keys.CUSTOM_COLORS_JSON]).toMutableList()
            current.removeAll { it.nameVi == item.nameVi && it.nameEn == item.nameEn }
            current.add(0, item.copy(isCustom = true))
            val trimmed = current.take(8)
            prefs[Keys.CUSTOM_COLORS_JSON] = encodeCustomColors(trimmed)
        }
    }

    suspend fun clearCustomColors() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_COLORS_JSON)
            prefs.remove(Keys.USER_POSTS_JSON)
            prefs.remove(Keys.LIKED_SHOWCASE)
            prefs.remove(Keys.FAVORITE_PAGES)
            prefs.remove(Keys.CHEERS_JSON)
        }
    }

    private fun encodeCustomColors(items: List<ColorItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("argb", colorToLong(item.color))
            obj.put("nameVi", item.nameVi)
            obj.put("nameEn", item.nameEn)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeCustomColors(json: String?): List<ColorItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val argb = obj.getLong("argb")
                    add(
                        ColorItem(
                            id = obj.optString("id", "mix_$i"),
                            color = longToColor(argb),
                            nameVi = obj.optString("nameVi", "Màu pha"),
                            nameEn = obj.optString("nameEn", "Mix"),
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCheers(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeCheers(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.getInt(k))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeUserPosts(posts: List<ShowcaseEntry>): String {
        val arr = JSONArray()
        posts.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("pageId", p.pageId)
            obj.put("authorName", p.authorName)
            obj.put("avatarEmoji", p.avatarEmoji)
            obj.put("avatarBgHex", p.avatarBgHex)
            obj.put("baseLikes", p.baseLikes)
            obj.put("createdAtMillis", p.createdAtMillis)
            obj.put("customImagePath", p.customImagePath ?: "")
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeUserPosts(json: String?): List<ShowcaseEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.optString("customImagePath", "")
                    if (path.isNotBlank() && java.io.File(path).exists()) {
                        add(
                            ShowcaseEntry(
                                id = obj.getString("id"),
                                pageId = obj.getString("pageId"),
                                authorName = obj.optString("authorName", "Bé Họa Sĩ"),
                                avatarEmoji = obj.optString("avatarEmoji", "🐱"),
                                avatarBgHex = obj.optLong("avatarBgHex", 0xFFFFE0B2L),
                                style = null,
                                baseLikes = obj.optInt("baseLikes", 1),
                                createdAtMillis = obj.optLong("createdAtMillis", 0L),
                                customImagePath = path,
                                isUserPost = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun colorToLong(color: Color): Long {
            val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
            val r = (color.red * 255f).toInt().coerceIn(0, 255)
            val g = (color.green * 255f).toInt().coerceIn(0, 255)
            val b = (color.blue * 255f).toInt().coerceIn(0, 255)
            return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()) and 0xFFFFFFFFL
        }

        fun longToColor(argb: Long): Color {
            val a = ((argb shr 24) and 0xFF) / 255f
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            return Color(red = r, green = g, blue = b, alpha = a)
        }

        const val PRIVACY_POLICY_URL = "https://tomau.minhnv.work/privacy-policy.html"
    }
}
