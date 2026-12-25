package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pharmapath_prefs")

data class UserPrefsState(
    val isArabic: Boolean = true,
    val darkTheme: Boolean = false,
    val role: UserRole = UserRole.CANDIDATE,
    val selectedTrack: String = "YEMEN_SANAA",
    val targetExamDateEpoch: Long = 0L,
    val proPlan: String = "FREE",
    val proExpiresAtEpoch: Long = 0L,
    val dailyAiCount: Int = 0,
    val dailyAiDateKey: String = "",
    val lastSyncEpochMs: Long = 0L,
    val streakDays: Int = 1
) {
    val isProActive: Boolean
        get() = proPlan != "FREE" && (proExpiresAtEpoch == 0L || proExpiresAtEpoch > System.currentTimeMillis())
}

class PreferencesManager(private val context: Context) {
    private object GlobalKeys {
        val IS_ARABIC = booleanPreferencesKey("is_arabic")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LEGACY_CLAIMED_BY_UID = stringPreferencesKey("legacy_owner_claimed_uid")

        // Legacy unscoped keys (read once during migration to per-UID keys)
        val LEGACY_USER_ROLE = stringPreferencesKey("user_role")
        val LEGACY_SELECTED_TRACK = stringPreferencesKey("selected_track")
        val LEGACY_TARGET_EXAM_DATE = longPreferencesKey("target_exam_date")
        val LEGACY_PRO_PLAN = stringPreferencesKey("pro_plan")
        val LEGACY_PRO_EXPIRES = longPreferencesKey("pro_expires")
        val LEGACY_DAILY_AI_COUNT = intPreferencesKey("daily_ai_count")
        val LEGACY_DAILY_AI_DATE = stringPreferencesKey("daily_ai_date")
        val LEGACY_LAST_SYNC = longPreferencesKey("last_sync")
        val LEGACY_STREAK_DAYS = intPreferencesKey("streak_days")
    }

    private class ScopedKeys(uid: String) {
        private val prefix = "u_${uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)}_"
        val USER_ROLE = stringPreferencesKey("${prefix}user_role")
        val SELECTED_TRACK = stringPreferencesKey("${prefix}selected_track")
        val TARGET_EXAM_DATE = longPreferencesKey("${prefix}target_exam_date")
        val PRO_PLAN = stringPreferencesKey("${prefix}pro_plan")
        val PRO_EXPIRES = longPreferencesKey("${prefix}pro_expires")
        val DAILY_AI_COUNT = intPreferencesKey("${prefix}daily_ai_count")
        val DAILY_AI_DATE = stringPreferencesKey("${prefix}daily_ai_date")
        val LAST_SYNC = longPreferencesKey("${prefix}last_sync")
        val STREAK_DAYS = intPreferencesKey("${prefix}streak_days")
    }

    /**
     * Global UI preferences used on pre-auth screens (language & dark theme only).
     */
    val globalUiPrefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { p ->
        UserPrefsState(
            isArabic = p[GlobalKeys.IS_ARABIC] ?: true,
            darkTheme = p[GlobalKeys.DARK_THEME] ?: false
        )
    }

    /**
     * Strictly per-UID preferences, Pro entitlement, daily AI quota counter, and sync timestamps.
     * Prevents cross-account state leakage when user A signs out and user B signs in on the same device.
     */
    fun prefsFlowForUser(uid: String): Flow<UserPrefsState> {
        val k = ScopedKeys(uid)
        return context.dataStore.data.map { p ->
            val today = todayUtcKey()
            val storedDate = p[k.DAILY_AI_DATE].orEmpty()
            UserPrefsState(
                isArabic = p[GlobalKeys.IS_ARABIC] ?: true,
                darkTheme = p[GlobalKeys.DARK_THEME] ?: false,
                role = UserRole.fromCode(p[k.USER_ROLE]),
                selectedTrack = p[k.SELECTED_TRACK] ?: "YEMEN_SANAA",
                targetExamDateEpoch = p[k.TARGET_EXAM_DATE] ?: 0L,
                proPlan = p[k.PRO_PLAN] ?: "FREE",
                proExpiresAtEpoch = p[k.PRO_EXPIRES] ?: 0L,
                dailyAiCount = if (storedDate == today) (p[k.DAILY_AI_COUNT] ?: 0) else 0,
                dailyAiDateKey = today,
                lastSyncEpochMs = p[k.LAST_SYNC] ?: 0L,
                streakDays = p[k.STREAK_DAYS] ?: 1
            )
        }
    }

    /**
     * Claims legacy pre-v5 unscoped preferences ONCE for the upgrading user.
     * Returns true ONLY if this UID was the first to claim legacy data.
     */
    suspend fun claimLegacyDataIfFirstUser(uid: String): Boolean {
        if (uid.isBlank()) return false
        var claimedNow = false
        context.dataStore.edit { p ->
            val existingOwner = p[GlobalKeys.LEGACY_CLAIMED_BY_UID]
            if (existingOwner == null) {
                p[GlobalKeys.LEGACY_CLAIMED_BY_UID] = uid
                val k = ScopedKeys(uid)
                p[GlobalKeys.LEGACY_USER_ROLE]?.let { p[k.USER_ROLE] = it }
                p[GlobalKeys.LEGACY_SELECTED_TRACK]?.let { p[k.SELECTED_TRACK] = it }
                p[GlobalKeys.LEGACY_TARGET_EXAM_DATE]?.let { p[k.TARGET_EXAM_DATE] = it }
                p[GlobalKeys.LEGACY_PRO_PLAN]?.let { p[k.PRO_PLAN] = it }
                p[GlobalKeys.LEGACY_PRO_EXPIRES]?.let { p[k.PRO_EXPIRES] = it }
                p[GlobalKeys.LEGACY_DAILY_AI_COUNT]?.let { p[k.DAILY_AI_COUNT] = it }
                p[GlobalKeys.LEGACY_DAILY_AI_DATE]?.let { p[k.DAILY_AI_DATE] = it }
                p[GlobalKeys.LEGACY_LAST_SYNC]?.let { p[k.LAST_SYNC] = it }
                p[GlobalKeys.LEGACY_STREAK_DAYS]?.let { p[k.STREAK_DAYS] = it }
                // Remove unscoped legacy keys after migration
                p.remove(GlobalKeys.LEGACY_USER_ROLE)
                p.remove(GlobalKeys.LEGACY_SELECTED_TRACK)
                p.remove(GlobalKeys.LEGACY_TARGET_EXAM_DATE)
                p.remove(GlobalKeys.LEGACY_PRO_PLAN)
                p.remove(GlobalKeys.LEGACY_PRO_EXPIRES)
                p.remove(GlobalKeys.LEGACY_DAILY_AI_COUNT)
                p.remove(GlobalKeys.LEGACY_DAILY_AI_DATE)
                p.remove(GlobalKeys.LEGACY_LAST_SYNC)
                p.remove(GlobalKeys.LEGACY_STREAK_DAYS)
                claimedNow = true
            }
        }
        return claimedNow
    }

    suspend fun setArabic(isArabic: Boolean) {
        context.dataStore.edit { it[GlobalKeys.IS_ARABIC] = isArabic }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[GlobalKeys.DARK_THEME] = dark }
    }

    suspend fun setRole(uid: String, role: UserRole) {
        val k = ScopedKeys(uid)
        context.dataStore.edit { it[k.USER_ROLE] = role.code }
    }

    suspend fun setSelectedTrack(uid: String, trackCode: String) {
        val k = ScopedKeys(uid)
        context.dataStore.edit { it[k.SELECTED_TRACK] = trackCode }
    }

    suspend fun setTargetExamDate(uid: String, epochMs: Long) {
        val k = ScopedKeys(uid)
        context.dataStore.edit { it[k.TARGET_EXAM_DATE] = epochMs }
    }

    suspend fun setProEntitlement(uid: String, plan: String, expiresAtEpoch: Long) {
        val k = ScopedKeys(uid)
        context.dataStore.edit {
            it[k.PRO_PLAN] = plan
            it[k.PRO_EXPIRES] = expiresAtEpoch
        }
    }

    suspend fun incrementDailyAiCount(uid: String) {
        val k = ScopedKeys(uid)
        val today = todayUtcKey()
        context.dataStore.edit {
            val prevDate = it[k.DAILY_AI_DATE].orEmpty()
            val prevCount = if (prevDate == today) (it[k.DAILY_AI_COUNT] ?: 0) else 0
            it[k.DAILY_AI_DATE] = today
            it[k.DAILY_AI_COUNT] = prevCount + 1
        }
    }

    suspend fun syncDailyAiCountFromServer(uid: String, serverCount: Int) {
        val k = ScopedKeys(uid)
        val today = todayUtcKey()
        context.dataStore.edit {
            val prevDate = it[k.DAILY_AI_DATE].orEmpty()
            val localCount = if (prevDate == today) (it[k.DAILY_AI_COUNT] ?: 0) else 0
            it[k.DAILY_AI_DATE] = today
            it[k.DAILY_AI_COUNT] = maxOf(localCount, serverCount.coerceAtLeast(0))
        }
    }

    suspend fun setLastSync(uid: String, epochMs: Long) {
        val k = ScopedKeys(uid)
        context.dataStore.edit { it[k.LAST_SYNC] = epochMs }
    }

    suspend fun setStreakDays(uid: String, days: Int) {
        val k = ScopedKeys(uid)
        context.dataStore.edit { it[k.STREAK_DAYS] = days }
    }

    private fun todayUtcKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())
}
