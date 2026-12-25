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
    private object Keys {
        val IS_ARABIC = booleanPreferencesKey("is_arabic")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val USER_ROLE = stringPreferencesKey("user_role")
        val SELECTED_TRACK = stringPreferencesKey("selected_track")
        val TARGET_EXAM_DATE = longPreferencesKey("target_exam_date")
        val PRO_PLAN = stringPreferencesKey("pro_plan")
        val PRO_EXPIRES = longPreferencesKey("pro_expires")
        val DAILY_AI_COUNT = intPreferencesKey("daily_ai_count")
        val DAILY_AI_DATE = stringPreferencesKey("daily_ai_date")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val STREAK_DAYS = intPreferencesKey("streak_days")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { p ->
        val today = todayKey()
        val storedDate = p[Keys.DAILY_AI_DATE].orEmpty()
        UserPrefsState(
            isArabic = p[Keys.IS_ARABIC] ?: true,
            darkTheme = p[Keys.DARK_THEME] ?: false,
            role = UserRole.fromCode(p[Keys.USER_ROLE]),
            selectedTrack = p[Keys.SELECTED_TRACK] ?: "YEMEN_SANAA",
            targetExamDateEpoch = p[Keys.TARGET_EXAM_DATE] ?: 0L,
            proPlan = p[Keys.PRO_PLAN] ?: "FREE",
            proExpiresAtEpoch = p[Keys.PRO_EXPIRES] ?: 0L,
            dailyAiCount = if (storedDate == today) (p[Keys.DAILY_AI_COUNT] ?: 0) else 0,
            dailyAiDateKey = today,
            lastSyncEpochMs = p[Keys.LAST_SYNC] ?: 0L,
            streakDays = p[Keys.STREAK_DAYS] ?: 1
        )
    }

    suspend fun setArabic(isArabic: Boolean) {
        context.dataStore.edit { it[Keys.IS_ARABIC] = isArabic }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setRole(role: UserRole) {
        context.dataStore.edit { it[Keys.USER_ROLE] = role.code }
    }

    suspend fun setSelectedTrack(trackCode: String) {
        context.dataStore.edit { it[Keys.SELECTED_TRACK] = trackCode }
    }

    suspend fun setTargetExamDate(epochMs: Long) {
        context.dataStore.edit { it[Keys.TARGET_EXAM_DATE] = epochMs }
    }

    suspend fun setProEntitlement(plan: String, expiresAtEpoch: Long) {
        context.dataStore.edit {
            it[Keys.PRO_PLAN] = plan
            it[Keys.PRO_EXPIRES] = expiresAtEpoch
        }
    }

    suspend fun incrementDailyAiCount() {
        val today = todayKey()
        context.dataStore.edit {
            val prevDate = it[Keys.DAILY_AI_DATE].orEmpty()
            val prevCount = if (prevDate == today) (it[Keys.DAILY_AI_COUNT] ?: 0) else 0
            it[Keys.DAILY_AI_DATE] = today
            it[Keys.DAILY_AI_COUNT] = prevCount + 1
        }
    }

    suspend fun syncDailyAiCountFromServer(serverCount: Int) {
        val today = todayKey()
        context.dataStore.edit {
            val prevDate = it[Keys.DAILY_AI_DATE].orEmpty()
            val localCount = if (prevDate == today) (it[Keys.DAILY_AI_COUNT] ?: 0) else 0
            it[Keys.DAILY_AI_DATE] = today
            it[Keys.DAILY_AI_COUNT] = maxOf(localCount, serverCount.coerceAtLeast(0))
        }
    }

    suspend fun setLastSync(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC] = epochMs }
    }

    suspend fun setStreakDays(days: Int) {
        context.dataStore.edit { it[Keys.STREAK_DAYS] = days }
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
