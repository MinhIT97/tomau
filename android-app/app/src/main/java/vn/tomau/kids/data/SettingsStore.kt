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

    private object GlobalKeys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val LANGUAGE = stringPreferencesKey("language")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val VOICE_STYLE = stringPreferencesKey("voice_style")
        val PREFERRED_VI_VOICE = stringPreferencesKey("preferred_vi_voice")
        val PREFERRED_EN_VOICE = stringPreferencesKey("preferred_en_voice")
        val EYE_REST_MIN = intPreferencesKey("eye_rest_minutes")
        val PREVIEW_TET_EVENT = booleanPreferencesKey("preview_tet_event")
    }

    private fun pk(profileId: String, name: String): String =
        if (profileId == KidProfile.CAT.id) name else "${profileId}_$name"

    private fun sKey(p: String, name: String) = stringPreferencesKey(pk(p, name))
    private fun bKey(p: String, name: String) = booleanPreferencesKey(pk(p, name))
    private fun iKey(p: String, name: String) = intPreferencesKey(pk(p, name))
    private fun ssKey(p: String, name: String) = stringSetPreferencesKey(pk(p, name))

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val pid = prefs[GlobalKeys.ACTIVE_PROFILE_ID]?.let { KidProfile.fromId(it).id } ?: KidProfile.CAT.id

        val ageMode = prefs[sKey(pid, "age_mode")]?.let {
            runCatching { AgeMode.valueOf(it) }.getOrNull()
        } ?: AgeMode.TODDLER_2_4

        val language = prefs[GlobalKeys.LANGUAGE]?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.BILINGUAL

        val voiceStyle = prefs[GlobalKeys.VOICE_STYLE]?.let {
            runCatching { VoiceStyle.valueOf(it) }.getOrNull()
        } ?: VoiceStyle.NATURAL

        val colorTheme = prefs[sKey(pid, "selected_color_theme")]?.let {
            runCatching { ColorThemePack.valueOf(it) }.getOrNull()
        } ?: ColorThemePack.CLASSIC

        val artFrame = prefs[sKey(pid, "selected_frame")]?.let {
            runCatching { ArtworkFrame.valueOf(it) }.getOrNull()
        } ?: ArtworkFrame.NONE

        AppSettings(
            activeProfileId = pid,
            ageMode = ageMode,
            language = language,
            soundEnabled = prefs[GlobalKeys.SOUND_ENABLED] ?: true,
            voiceEnabled = prefs[GlobalKeys.VOICE_ENABLED] ?: true,
            voiceStyle = voiceStyle,
            preferredViVoiceName = prefs[GlobalKeys.PREFERRED_VI_VOICE] ?: "",
            preferredEnVoiceName = prefs[GlobalKeys.PREFERRED_EN_VOICE] ?: "",
            smartBumperEnabled = prefs[bKey(pid, "smart_bumper")] ?: true,
            eyeRestMinutes = prefs[GlobalKeys.EYE_REST_MIN] ?: 20,
            customMixedColors = decodeCustomColors(prefs[sKey(pid, "custom_colors_json")]),
            favoritePageIds = prefs[ssKey(pid, "favorite_pages")] ?: emptySet(),
            likedShowcaseIds = prefs[ssKey(pid, "liked_showcase")] ?: emptySet(),
            cheerCounts = decodeIntMap(prefs[sKey(pid, "cheers_json")]),
            userShowcasePosts = decodeUserPosts(prefs[sKey(pid, "user_posts_json")]),
            completedPageIds = prefs[ssKey(pid, "completed_pages")] ?: emptySet(),
            unlockedBadgeIds = prefs[ssKey(pid, "unlocked_badges")] ?: emptySet(),
            questWinsCount = prefs[iKey(pid, "quest_wins")] ?: 0,
            colorByNumberWinsCount = prefs[iKey(pid, "number_wins")] ?: 0,
            mixedColorsCount = prefs[iKey(pid, "mixed_count")] ?: 0,
            stickerUsedCount = prefs[iKey(pid, "sticker_count")] ?: 0,
            unlockedSpecialPageIds = prefs[ssKey(pid, "unlocked_special_pages")] ?: emptySet(),
            unlockAllPages = prefs[bKey(pid, "unlock_all_pages")] ?: false,
            previewTetEvent = prefs[GlobalKeys.PREVIEW_TET_EVENT] ?: false,
            starKeys = prefs[iKey(pid, "star_keys")] ?: 0,
            bonusPuzzlePieces = decodeIntMap(prefs[sKey(pid, "bonus_puzzle_pieces_json")]),
            forceUnlockedPageIds = prefs[ssKey(pid, "force_unlocked_pages")] ?: emptySet(),
            dailyQuestDate = prefs[sKey(pid, "daily_quest_date")] ?: "",
            dailyRewardClaimedDate = prefs[sKey(pid, "daily_reward_claimed_date")] ?: "",
            dailyStartCompletedCount = prefs[iKey(pid, "daily_start_completed")] ?: 0,
            dailyStartQuestWins = prefs[iKey(pid, "daily_start_quest")] ?: 0,
            dailyStartNumberWins = prefs[iKey(pid, "daily_start_number")] ?: 0,
            dailyStartMixedCount = prefs[iKey(pid, "daily_start_mixed")] ?: 0,
            dailyStartStickerCount = prefs[iKey(pid, "daily_start_sticker")] ?: 0,
            selectedColorTheme = colorTheme,
            selectedFrame = artFrame
        )
    }

    private fun activePid(prefs: Preferences): String =
        prefs[GlobalKeys.ACTIVE_PROFILE_ID]?.let { KidProfile.fromId(it).id } ?: KidProfile.CAT.id

    suspend fun switchProfile(profileId: String) {
        val valid = KidProfile.fromId(profileId).id
        context.dataStore.edit { it[GlobalKeys.ACTIVE_PROFILE_ID] = valid }
    }

    suspend fun setAgeMode(mode: AgeMode) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            prefs[sKey(pid, "age_mode")] = mode.name
        }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[GlobalKeys.LANGUAGE] = lang.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[GlobalKeys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[GlobalKeys.VOICE_ENABLED] = enabled }
    }

    suspend fun setVoiceStyle(style: VoiceStyle) {
        context.dataStore.edit { it[GlobalKeys.VOICE_STYLE] = style.name }
    }

    suspend fun setPreferredViVoice(voiceName: String) {
        context.dataStore.edit { it[GlobalKeys.PREFERRED_VI_VOICE] = voiceName }
    }

    suspend fun setPreferredEnVoice(voiceName: String) {
        context.dataStore.edit { it[GlobalKeys.PREFERRED_EN_VOICE] = voiceName }
    }

    suspend fun setSmartBumper(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            prefs[bKey(pid, "smart_bumper")] = enabled
        }
    }

    suspend fun setEyeRestMinutes(minutes: Int) {
        context.dataStore.edit { it[GlobalKeys.EYE_REST_MIN] = minutes }
    }

    suspend fun setPreviewTetEvent(enabled: Boolean) {
        context.dataStore.edit { it[GlobalKeys.PREVIEW_TET_EVENT] = enabled }
    }

    suspend fun setColorTheme(theme: ColorThemePack) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            prefs[sKey(pid, "selected_color_theme")] = theme.name
        }
    }

    suspend fun setArtworkFrame(frame: ArtworkFrame) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            prefs[sKey(pid, "selected_frame")] = frame.name
        }
    }

    suspend fun toggleFavoritePage(pageId: String): Boolean {
        var nowFav = false
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = ssKey(pid, "favorite_pages")
            val current = (prefs[key] ?: emptySet()).toMutableSet()
            nowFav = if (current.contains(pageId)) {
                current.remove(pageId)
                false
            } else {
                current.add(pageId)
                true
            }
            prefs[key] = current
        }
        return nowFav
    }

    suspend fun toggleLikeShowcase(showcaseId: String): Boolean {
        var nowLiked = false
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = ssKey(pid, "liked_showcase")
            val current = (prefs[key] ?: emptySet()).toMutableSet()
            nowLiked = if (current.contains(showcaseId)) {
                current.remove(showcaseId)
                false
            } else {
                current.add(showcaseId)
                true
            }
            prefs[key] = current
        }
        return nowLiked
    }

    suspend fun addCheer(showcaseId: String) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = sKey(pid, "cheers_json")
            val map = decodeIntMap(prefs[key]).toMutableMap()
            map[showcaseId] = (map[showcaseId] ?: 0) + 1
            prefs[key] = encodeIntMap(map)
        }
    }

    suspend fun addUserShowcasePost(entry: ShowcaseEntry) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = sKey(pid, "user_posts_json")
            val list = decodeUserPosts(prefs[key]).toMutableList()
            list.removeAll { it.id == entry.id }
            list.add(0, entry)
            prefs[key] = encodeUserPosts(list.take(30))
        }
    }

    suspend fun removeUserShowcasePost(postId: String) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = sKey(pid, "user_posts_json")
            val list = decodeUserPosts(prefs[key]).toMutableList()
            if (list.removeAll { it.id == postId }) {
                prefs[key] = encodeUserPosts(list)
            }
        }
    }

    suspend fun addCustomMixedColor(item: ColorItem) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val cKey = sKey(pid, "custom_colors_json")
            val mKey = iKey(pid, "mixed_count")
            val current = decodeCustomColors(prefs[cKey]).toMutableList()
            current.removeAll { it.id == item.id }
            current.add(0, item.copy(isCustom = true))
            val trimmed = current.take(8)
            prefs[cKey] = encodeCustomColors(trimmed)
            prefs[mKey] = (prefs[mKey] ?: 0) + 1
        }
    }

    suspend fun markPageCompleted(pageId: String) {
        if (pageId == ColoringPagesRepository.freeDrawPage.id) return
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = ssKey(pid, "completed_pages")
            val current = (prefs[key] ?: emptySet()).toMutableSet()
            current.add(pageId)
            prefs[key] = current
        }
    }

    suspend fun recordQuestWin() {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = iKey(pid, "quest_wins")
            prefs[key] = (prefs[key] ?: 0) + 1
        }
    }

    suspend fun recordColorByNumberWin() {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = iKey(pid, "number_wins")
            prefs[key] = (prefs[key] ?: 0) + 1
        }
    }

    suspend fun recordStickerUsed() {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = iKey(pid, "sticker_count")
            prefs[key] = (prefs[key] ?: 0) + 1
        }
    }

    suspend fun unlockBadges(badgeIds: Set<String>) {
        if (badgeIds.isEmpty()) return
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = ssKey(pid, "unlocked_badges")
            val current = (prefs[key] ?: emptySet()).toMutableSet()
            current.addAll(badgeIds)
            prefs[key] = current
        }
    }

    suspend fun unlockSpecialPage(pageId: String) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val key = ssKey(pid, "unlocked_special_pages")
            val current = (prefs[key] ?: emptySet()).toMutableSet()
            current.add(pageId)
            prefs[key] = current
        }
    }

    suspend fun setUnlockAllPages(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            prefs[bKey(pid, "unlock_all_pages")] = enabled
        }
    }

    suspend fun syncDailyQuestDate(todayIso: String) {
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val dateKey = sKey(pid, "daily_quest_date")
            if (prefs[dateKey] != todayIso) {
                prefs[dateKey] = todayIso
                prefs[iKey(pid, "daily_start_completed")] = (prefs[ssKey(pid, "completed_pages")] ?: emptySet()).size
                prefs[iKey(pid, "daily_start_quest")] = prefs[iKey(pid, "quest_wins")] ?: 0
                prefs[iKey(pid, "daily_start_number")] = prefs[iKey(pid, "number_wins")] ?: 0
                prefs[iKey(pid, "daily_start_mixed")] = prefs[iKey(pid, "mixed_count")] ?: 0
                prefs[iKey(pid, "daily_start_sticker")] = prefs[iKey(pid, "sticker_count")] ?: 0
            }
        }
    }

    suspend fun claimDailyReward(todayIso: String): Boolean {
        var granted = false
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val claimedKey = sKey(pid, "daily_reward_claimed_date")
            if (prefs[claimedKey] != todayIso) {
                val starKey = iKey(pid, "star_keys")
                prefs[starKey] = (prefs[starKey] ?: 0) + 1
                prefs[claimedKey] = todayIso
                granted = true
            }
        }
        return granted
    }

    suspend fun spendStarKeyUnlockPage(pageId: String): Boolean {
        var spent = false
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val starKey = iKey(pid, "star_keys")
            val keysCount = prefs[starKey] ?: 0
            if (keysCount > 0) {
                val fKey = ssKey(pid, "force_unlocked_pages")
                val set = (prefs[fKey] ?: emptySet()).toMutableSet()
                if (set.add(pageId)) {
                    prefs[fKey] = set
                    prefs[starKey] = keysCount - 1
                    spent = true
                }
            }
        }
        return spent
    }

    suspend fun spendStarKeyAddBonusPiece(category: PageCategory): Boolean {
        var spent = false
        context.dataStore.edit { prefs ->
            val pid = activePid(prefs)
            val starKey = iKey(pid, "star_keys")
            val keysCount = prefs[starKey] ?: 0
            if (keysCount > 0) {
                val bKey = sKey(pid, "bonus_puzzle_pieces_json")
                val map = decodeIntMap(prefs[bKey]).toMutableMap()
                map[category.name] = (map[category.name] ?: 0) + 1
                prefs[bKey] = encodeIntMap(map)
                prefs[starKey] = keysCount - 1
                spent = true
            }
        }
        return spent
    }

    suspend fun clearCustomColors() {
        val suffixes = listOf(
            "custom_colors_json", "user_posts_json", "liked_showcase",
            "favorite_pages", "cheers_json", "completed_pages",
            "unlocked_badges", "quest_wins", "number_wins",
            "mixed_count", "sticker_count", "unlocked_special_pages",
            "star_keys", "bonus_puzzle_pieces_json", "force_unlocked_pages",
            "daily_quest_date", "daily_reward_claimed_date",
            "daily_start_completed", "daily_start_quest",
            "daily_start_number", "daily_start_mixed", "daily_start_sticker",
            "selected_color_theme", "selected_frame", "unlock_all_pages"
        )
        context.dataStore.edit { prefs ->
            prefs.remove(GlobalKeys.PREVIEW_TET_EVENT)
            prefs.remove(GlobalKeys.VOICE_STYLE)
            prefs.remove(GlobalKeys.PREFERRED_VI_VOICE)
            prefs.remove(GlobalKeys.PREFERRED_EN_VOICE)
            KidProfile.entries.forEach { profile ->
                val pid = profile.id
                suffixes.forEach { suffix ->
                    prefs.remove(sKey(pid, suffix))
                    prefs.remove(ssKey(pid, suffix))
                    prefs.remove(iKey(pid, suffix))
                    prefs.remove(bKey(pid, suffix))
                }
            }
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

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeIntMap(json: String?): Map<String, Int> {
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
