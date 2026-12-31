package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "smilesleep_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultTimerMinutes: Int = 45,
    val defaultFadeOutSeconds: Int = 60,
    val loopMode: LoopMode = LoopMode.ONE,
    val pauseOnCall: Boolean = true,
    val autoWakeAfterTimer: Boolean = false,
    val lastTrackId: Long = -1L,
    val masterMusicVolume: Float = 0.85f,
    val lastMixerJson: String = """{"rain":0.65,"brown":0.25}""",
    val notificationsPrompted: Boolean = false,
    val userDisplayName: String = "Sleeper",
    val welcomeNotificationSeeded: Boolean = false,
    val bedtimeReminderEnabled: Boolean = true,
    val bedtimeHour: Int = 22,
    val bedtimeMinute: Int = 0,
    val fajrReminderEnabled: Boolean = true,
    val lastSeenStoryMs: Long = 0L,
    val bookmarkedStoryIds: Set<String> = emptySet(),
    val notifiedApprovedRecIds: Set<String> = emptySet(),
    val lastDailyCheckInDay: Long = 0L,
    val lastStreakDay: Long = 0L,
    val xpReadStoryIds: Set<String> = emptySet(),
    val userXp: Long = 0L,
    val userStreakDays: Int = 0,
    val lastKnownLevel: Int = 1,
    val hasSeenNavGuide: Boolean = false,
    val dailySleepJson: String = "{}",
    val activeSleepStartMs: Long = 0L,
    val activeSleepSource: String = "",
    val lastLowSleepAlertDate: String = "",
    val prayerMasterEnabled: Boolean = false,
    val prayerAdhanEnabledSet: Set<String> = emptySet(),
    val prayerUseAutoLocation: Boolean = true,
    val prayerLatitude: Double? = null,
    val prayerLongitude: Double? = null,
    val prayerCityName: String = "",
    val prayerCalcMethodId: String = "MWL",
    val prayerAsrSchoolId: String = "SHAFI",
    val prayerReciterId: String = "alafasy",
    val prayerCustomAudioPath: String = "",
    val prayerCustomAudioTitle: String = "",
    val prayerVibrate: Boolean = true,
    val prayerPersistentNotifEnabled: Boolean = false,
    val prayerPreReminderEnabled: Boolean = false,
    val prayerPreReminderMinutes: Int = 15,
    val prayerPreReminderLang: String = "bn",
    val alarmChallengesJson: String = "{}",
    val alarmForceClosePinHash: String = "",
    val alarmForceClosePinSalt: String = "",
    val notifiedApprovedBugIds: Set<String> = emptySet(),
    val planType: String = "free",
    val aiCredits: Int = FREE_AI_CREDITS,
    val proExpiresAtMs: Long = 0L,
    val creditsResetAtMs: Long = 0L,
    val adsWatchedForPro: Int = 0,
    val preferredCountryCode: String = "",
    val paymentMethodLabel: String = "",
    val proPaletteId: String = AppColorPalette.OCEAN_BLUE.id,
    val notifiedApprovedCreditOrderIds: Set<String> = emptySet(),
    val notifiedProGiftIds: Set<String> = emptySet(),
    val arenaWallpaperId: String = ArenaWallpaperStyle.CALM_SKY.id,
    val customArenaWallpaperPath: String = "",
    val notifiedArenaMsgIds: Set<String> = emptySet(),
    val selectedLoungeCountryCode: String = "",
    val xpHistoryJson: String = "[]",
    val joinedEventIds: Set<String> = emptySet(),
    val dreamGuardJson: String = "",
    val notificationsBaselineMs: Long = 0L,
    val seenNotifKeys: Set<String> = emptySet(),
    val lastMentionAllDay: String = "",
    val skyLanternsJson: String = "[]",
    val sleepMoodJson: String = "{}",
    val arenaLastReadJson: String = "{}",
    val activeAccountScope: String = "guest",
    val updateDownloadedVersionCode: Int = 0,
    val updateDownloadedVersionName: String = "",
    val updateDownloadedReleaseTag: String = "",
    val updateDownloadedApkPath: String = "",
    val updateDownloadedSizeBytes: Long = 0L,
    val updateDismissedTag: String = "",
    val updateLastNotifiedTag: String = "",
    val updateLastAutoPublishedTag: String = "",
    val updateLastSeenInstalledCode: Int = 0,
    val alarmVolumePercent: Int = 90,
    val roboWelcomedRooms: Set<String> = emptySet(),
    val roboPrivateMessagesJson: String = "[]",
    val arenaModWarnings: Int = 0,
    val arenaModStrikes: Int = 0,
    val arenaModBlockUntilMs: Long = 0L,
    val arenaModPermBlocked: Boolean = false,
    val arenaModUnblockRequested: Boolean = false,
    val arenaModLastBlockedAtMs: Long = 0L,
    val roboNotifiedEventIds: Set<String> = emptySet(),
    val roboNotifiedUpdateTags: Set<String> = emptySet(),
    val homeWeatherAnimationEnabled: Boolean = true,
    val preSleepTasksJson: String = "[]",
    val sleepModeActive: Boolean = false,
    val sleepModeMinimized: Boolean = false,
    val sleepModeType: String = "MAIN",
    val sleepModeStartedAtMs: Long = 0L,
    val sleepModeTargetMinutes: Int = 480,
    val sleepModeAlarmId: Long = 0L,
    val sleepModeBackupAlarmIdsCsv: String = "",
    val sleepModeMusicVolume: Float = 0.85f,
    val sleepModeWakeNote: String = "",
    val sleepTemplatesJson: String = "[]",
    val homeServerCode: String = "",
    val homeServerJoinedAtMs: Long = 0L,
    val homeServerSwitchTimestampsJson: String = "[]",
    val homeServerSwitchAdsWatched: Int = 0,
    val autoReplyEnabled: Boolean = false,
    val autoReplyText: String = "",
    val autoReplyImageUrl: String = "",
    val autoReplyCooldownsJson: String = "{}",
    val surveyVisitedPages: Set<String> = emptySet(),
    val surveyCompleted: Boolean = false,
    val surveyDismissed: Boolean = false,
    val ambientAtmosphereMusicEnabled: Boolean = false,
    val arenaWisdomPromoDismissed: Boolean = false,
    val dismissedAdIds: Set<String> = emptySet(),
    val acknowledgedLoungeCountryCode: String = "",
    val travelCitiesCacheJson: String = "{}",
    val travelCurrentCityByCountryJson: String = "{}",
    val travelOwnedCarIds: Set<String> = emptySet(),
    val travelCarFuelJson: String = "{}",
    val travelSelectedCarId: String = "",
    val travelActiveJourneyJson: String = "",
    val seenRoboBroadcastIds: Set<String> = emptySet(),
    val seenAdminNotificationIds: Set<String> = emptySet(),
    val paymentControlsJson: String = "",
) {
    fun todaySleepMinutes(nowMs: Long = System.currentTimeMillis()): Int =
        todaySleepMinutesFromJson(dailySleepJson, nowMs)

    fun averageSleepMinutes(): Int = averageSleepMinutesFromJson(dailySleepJson)

    fun sleepTrackedDays(): Int = parseDailySleepMap(dailySleepJson).size

    fun toEntitlement(): UserEntitlement = UserEntitlement(
        planType = planType,
        aiCredits = aiCredits,
        proExpiresAtMs = proExpiresAtMs,
        creditsResetAtMs = creditsResetAtMs,
        adsWatched = adsWatchedForPro,
        paymentMethod = paymentMethodLabel,
        countryCode = preferredCountryCode,
    )
}

class PreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_TIMER_MIN = intPreferencesKey("default_timer_min")
        val DEFAULT_FADE_SEC = intPreferencesKey("default_fade_sec")
        val LOOP_MODE = stringPreferencesKey("loop_mode")
        val PAUSE_ON_CALL = booleanPreferencesKey("pause_on_call")
        val AUTO_WAKE = booleanPreferencesKey("auto_wake_after_timer")
        val LAST_TRACK_ID = longPreferencesKey("last_track_id")
        val MASTER_VOLUME = floatPreferencesKey("master_music_volume")
        val LAST_MIXER_JSON = stringPreferencesKey("last_mixer_json")
        val NOTIF_PROMPTED = booleanPreferencesKey("notif_prompted")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val WELCOME_NOTIF_SEEDED = booleanPreferencesKey("welcome_notif_seeded")
        val BEDTIME_REMINDER_ENABLED = booleanPreferencesKey("bedtime_reminder_enabled")
        val BEDTIME_HOUR = intPreferencesKey("bedtime_hour")
        val BEDTIME_MINUTE = intPreferencesKey("bedtime_minute")
        val FAJR_REMINDER_ENABLED = booleanPreferencesKey("fajr_reminder_enabled")
        val LAST_SEEN_STORY_MS = longPreferencesKey("last_seen_story_ms")
        val BOOKMARKED_STORY_IDS = stringPreferencesKey("bookmarked_story_ids")
        val NOTIFIED_APPROVED_REC_IDS = stringPreferencesKey("notified_approved_rec_ids")
        val LAST_DAILY_CHECK_IN_DAY = longPreferencesKey("last_daily_check_in_day")
        val LAST_STREAK_DAY = longPreferencesKey("last_streak_day")
        val XP_READ_STORY_IDS = stringPreferencesKey("xp_read_story_ids")
        val USER_XP = longPreferencesKey("user_xp")
        val USER_STREAK_DAYS = intPreferencesKey("user_streak_days")
        val LAST_KNOWN_LEVEL = intPreferencesKey("last_known_level")
        val HAS_SEEN_NAV_GUIDE = booleanPreferencesKey("has_seen_nav_guide")
        val DAILY_SLEEP_JSON = stringPreferencesKey("daily_sleep_json")
        val ACTIVE_SLEEP_START_MS = longPreferencesKey("active_sleep_start_ms")
        val ACTIVE_SLEEP_SOURCE = stringPreferencesKey("active_sleep_source")
        val LAST_LOW_SLEEP_ALERT_DATE = stringPreferencesKey("last_low_sleep_alert_date")
        val PRAYER_MASTER_ENABLED = booleanPreferencesKey("prayer_master_enabled")
        val PRAYER_ADHAN_SET = stringPreferencesKey("prayer_adhan_set")
        val PRAYER_USE_AUTO_LOCATION = booleanPreferencesKey("prayer_use_auto_location")
        val PRAYER_LATITUDE = doublePreferencesKey("prayer_latitude")
        val PRAYER_LONGITUDE = doublePreferencesKey("prayer_longitude")
        val PRAYER_CITY_NAME = stringPreferencesKey("prayer_city_name")
        val PRAYER_CALC_METHOD = stringPreferencesKey("prayer_calc_method")
        val PRAYER_ASR_SCHOOL = stringPreferencesKey("prayer_asr_school")
        val PRAYER_RECITER_ID = stringPreferencesKey("prayer_reciter_id")
        val PRAYER_CUSTOM_AUDIO_PATH = stringPreferencesKey("prayer_custom_audio_path")
        val PRAYER_CUSTOM_AUDIO_TITLE = stringPreferencesKey("prayer_custom_audio_title")
        val PRAYER_VIBRATE = booleanPreferencesKey("prayer_vibrate")
        val PRAYER_PERSISTENT_NOTIF = booleanPreferencesKey("prayer_persistent_notif_enabled")
        val PRAYER_PRE_REMINDER_ENABLED = booleanPreferencesKey("prayer_pre_reminder_enabled")
        val PRAYER_PRE_REMINDER_MINUTES = intPreferencesKey("prayer_pre_reminder_minutes")
        val PRAYER_PRE_REMINDER_LANG = stringPreferencesKey("prayer_pre_reminder_lang")
        val ALARM_CHALLENGES_JSON = stringPreferencesKey("alarm_challenges_json")
        val ALARM_FORCE_CLOSE_PIN_HASH = stringPreferencesKey("alarm_force_close_pin_hash")
        val ALARM_FORCE_CLOSE_PIN_SALT = stringPreferencesKey("alarm_force_close_pin_salt")
        val NOTIFIED_APPROVED_BUG_IDS = stringPreferencesKey("notified_approved_bug_ids")
        val PLAN_TYPE = stringPreferencesKey("sub_plan_type")
        val AI_CREDITS = intPreferencesKey("sub_ai_credits")
        val PRO_EXPIRES_AT_MS = longPreferencesKey("sub_pro_expires_at_ms")
        val CREDITS_RESET_AT_MS = longPreferencesKey("sub_credits_reset_at_ms")
        val ADS_WATCHED_FOR_PRO = intPreferencesKey("sub_ads_watched")
        val PREFERRED_COUNTRY_CODE = stringPreferencesKey("sub_country_code")
        val PAYMENT_METHOD_LABEL = stringPreferencesKey("sub_payment_method")
        val PRO_PALETTE_ID = stringPreferencesKey("pro_palette_id")
        val NOTIFIED_CREDIT_ORDER_IDS = stringPreferencesKey("notified_credit_order_ids")
        val NOTIFIED_PRO_GIFT_IDS = stringPreferencesKey("notified_pro_gift_ids")
        val ARENA_WALLPAPER_ID = stringPreferencesKey("arena_wallpaper_id")
        val CUSTOM_ARENA_WALLPAPER_PATH = stringPreferencesKey("custom_arena_wallpaper_path")
        val NOTIFIED_ARENA_MSG_IDS = stringPreferencesKey("notified_arena_msg_ids")
        val SELECTED_LOUNGE_COUNTRY_CODE = stringPreferencesKey("arena_lounge_country_code")
        val XP_HISTORY_JSON = stringPreferencesKey("xp_history_json")
        val JOINED_EVENT_IDS = stringPreferencesKey("arena_joined_event_ids")
        val DREAM_GUARD_JSON = stringPreferencesKey("dream_guard_stats_json")
        val NOTIF_BASELINE_MS = longPreferencesKey("notif_baseline_ms")
        val SEEN_NOTIF_KEYS = stringPreferencesKey("seen_notif_keys")
        val LAST_MENTION_ALL_DAY = stringPreferencesKey("last_mention_all_day")
        val SKY_LANTERNS_JSON = stringPreferencesKey("sky_lanterns_json")
        val ACTIVE_ACCOUNT_SCOPE = stringPreferencesKey("active_account_scope")
        val UPDATE_DL_VERSION_CODE = intPreferencesKey("update_dl_version_code")
        val UPDATE_DL_VERSION_NAME = stringPreferencesKey("update_dl_version_name")
        val UPDATE_DL_RELEASE_TAG = stringPreferencesKey("update_dl_release_tag")
        val UPDATE_DL_APK_PATH = stringPreferencesKey("update_dl_apk_path")
        val UPDATE_DL_SIZE_BYTES = longPreferencesKey("update_dl_size_bytes")
        val UPDATE_DISMISSED_TAG = stringPreferencesKey("update_dismissed_tag")
        val UPDATE_LAST_NOTIFIED_TAG = stringPreferencesKey("update_last_notified_tag")
        val UPDATE_LAST_AUTO_PUBLISHED_TAG = stringPreferencesKey("update_last_auto_published_tag")
        val UPDATE_LAST_SEEN_INSTALLED_CODE = intPreferencesKey("update_last_seen_installed_code")
        val ALARM_VOLUME_PERCENT = intPreferencesKey("alarm_volume_percent")

        fun dailySleepKey(scope: String) = stringPreferencesKey("daily_sleep_json_${sanitizeScope(scope)}")
        fun activeSleepStartKey(scope: String) = longPreferencesKey("active_sleep_start_ms_${sanitizeScope(scope)}")
        fun activeSleepSourceKey(scope: String) = stringPreferencesKey("active_sleep_source_${sanitizeScope(scope)}")
        fun lastLowSleepAlertKey(scope: String) = stringPreferencesKey("last_low_sleep_alert_date_${sanitizeScope(scope)}")
        fun sleepMoodKey(scope: String) = stringPreferencesKey("sleep_mood_json_${sanitizeScope(scope)}")
        fun skyLanternsKey(scope: String) = stringPreferencesKey("sky_lanterns_json_${sanitizeScope(scope)}")
        fun arenaLastReadKey(scope: String) = stringPreferencesKey("arena_last_read_json_${sanitizeScope(scope)}")
        fun roboWelcomedRoomsKey(scope: String) = stringPreferencesKey("robo_welcomed_rooms_${sanitizeScope(scope)}")
        fun roboPrivateMessagesKey(scope: String) = stringPreferencesKey("robo_private_msgs_${sanitizeScope(scope)}")
        fun arenaModWarningsKey(scope: String) = intPreferencesKey("arena_mod_warnings_${sanitizeScope(scope)}")
        fun arenaModStrikesKey(scope: String) = intPreferencesKey("arena_mod_strikes_${sanitizeScope(scope)}")
        fun arenaModBlockUntilKey(scope: String) = longPreferencesKey("arena_mod_block_until_${sanitizeScope(scope)}")
        fun arenaModPermBlockedKey(scope: String) = booleanPreferencesKey("arena_mod_perm_blocked_${sanitizeScope(scope)}")
        fun arenaModUnblockReqKey(scope: String) = booleanPreferencesKey("arena_mod_unblock_req_${sanitizeScope(scope)}")
        fun arenaModLastBlockedKey(scope: String) = longPreferencesKey("arena_mod_last_blocked_${sanitizeScope(scope)}")
        fun roboNotifiedEventsKey(scope: String) = stringPreferencesKey("robo_notified_events_${sanitizeScope(scope)}")
        fun roboNotifiedUpdatesKey(scope: String) = stringPreferencesKey("robo_notified_updates_${sanitizeScope(scope)}")
        val HOME_WEATHER_ANIM_ENABLED = booleanPreferencesKey("home_weather_anim_enabled")
        fun preSleepTasksKey(scope: String) = stringPreferencesKey("pre_sleep_tasks_json_${sanitizeScope(scope)}")
        val SLEEP_MODE_ACTIVE = booleanPreferencesKey("sleep_mode_active")
        val SLEEP_MODE_MINIMIZED = booleanPreferencesKey("sleep_mode_minimized")
        val SLEEP_MODE_TYPE = stringPreferencesKey("sleep_mode_type")
        val SLEEP_MODE_STARTED_AT_MS = longPreferencesKey("sleep_mode_started_at_ms")
        val SLEEP_MODE_TARGET_MIN = intPreferencesKey("sleep_mode_target_min")
        val SLEEP_MODE_ALARM_ID = longPreferencesKey("sleep_mode_alarm_id")
        val SLEEP_MODE_BACKUP_ALARM_IDS_CSV = stringPreferencesKey("sleep_mode_backup_alarm_ids_csv")
        val SLEEP_MODE_MUSIC_VOLUME = floatPreferencesKey("sleep_mode_music_volume")
        val SLEEP_MODE_WAKE_NOTE = stringPreferencesKey("sleep_mode_wake_note")
        fun sleepTemplatesKey(scope: String) = stringPreferencesKey("sleep_templates_json_${sanitizeScope(scope)}")
        fun homeServerCodeKey(scope: String) = stringPreferencesKey("home_server_code_${sanitizeScope(scope)}")
        fun homeServerJoinedAtKey(scope: String) = longPreferencesKey("home_server_joined_at_${sanitizeScope(scope)}")
        fun homeServerSwitchTimestampsKey(scope: String) = stringPreferencesKey("home_server_switch_ts_${sanitizeScope(scope)}")
        fun homeServerSwitchAdsKey(scope: String) = intPreferencesKey("home_server_switch_ads_${sanitizeScope(scope)}")
        fun autoReplyEnabledKey(scope: String) = booleanPreferencesKey("auto_reply_enabled_${sanitizeScope(scope)}")
        fun autoReplyTextKey(scope: String) = stringPreferencesKey("auto_reply_text_${sanitizeScope(scope)}")
        fun autoReplyImageUrlKey(scope: String) = stringPreferencesKey("auto_reply_image_url_${sanitizeScope(scope)}")
        fun autoReplyCooldownsKey(scope: String) = stringPreferencesKey("auto_reply_cooldowns_${sanitizeScope(scope)}")
        fun surveyVisitedPagesKey(scope: String) = stringPreferencesKey("survey_visited_pages_${sanitizeScope(scope)}")
        fun surveyCompletedKey(scope: String) = booleanPreferencesKey("survey_completed_${sanitizeScope(scope)}")
        fun surveyDismissedKey(scope: String) = booleanPreferencesKey("survey_dismissed_${sanitizeScope(scope)}")
        val AMBIENT_ATMOSPHERE_MUSIC_ENABLED = booleanPreferencesKey("ambient_atmosphere_music_enabled")
        val ARENA_WISDOM_PROMO_DISMISSED = booleanPreferencesKey("arena_wisdom_promo_dismissed")
        val DISMISSED_AD_IDS = stringPreferencesKey("dismissed_ad_ids")
        fun acknowledgedLoungeCountryKey(scope: String) = stringPreferencesKey("arena_ack_lounge_cc_${sanitizeScope(scope)}")
        val TRAVEL_CITIES_CACHE_JSON = stringPreferencesKey("travel_cities_cache_json")
        fun travelCurrentCityMapKey(scope: String) = stringPreferencesKey("travel_current_city_map_${sanitizeScope(scope)}")
        fun travelOwnedCarIdsKey(scope: String) = stringPreferencesKey("travel_owned_cars_${sanitizeScope(scope)}")
        fun travelCarFuelMapKey(scope: String) = stringPreferencesKey("travel_car_fuel_map_${sanitizeScope(scope)}")
        fun travelSelectedCarIdKey(scope: String) = stringPreferencesKey("travel_selected_car_id_${sanitizeScope(scope)}")
        fun travelActiveJourneyKey(scope: String) = stringPreferencesKey("travel_active_journey_${sanitizeScope(scope)}")
        fun seenRoboBroadcastIdsKey(scope: String) = stringPreferencesKey("seen_robo_broadcast_ids_${sanitizeScope(scope)}")
        fun seenAdminNotificationIdsKey(scope: String) = stringPreferencesKey("seen_admin_notif_ids_${sanitizeScope(scope)}")
        val PAYMENT_CONTROLS_JSON = stringPreferencesKey("payment_controls_json")

        private fun sanitizeScope(raw: String): String =
            raw.trim().ifBlank { "guest" }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            defaultTimerMinutes = prefs[Keys.DEFAULT_TIMER_MIN] ?: 45,
            defaultFadeOutSeconds = prefs[Keys.DEFAULT_FADE_SEC] ?: 60,
            loopMode = runCatching {
                LoopMode.valueOf(prefs[Keys.LOOP_MODE] ?: LoopMode.ONE.name)
            }.getOrDefault(LoopMode.ONE),
            pauseOnCall = prefs[Keys.PAUSE_ON_CALL] ?: true,
            autoWakeAfterTimer = prefs[Keys.AUTO_WAKE] ?: false,
            lastTrackId = prefs[Keys.LAST_TRACK_ID] ?: -1L,
            masterMusicVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f,
            lastMixerJson = prefs[Keys.LAST_MIXER_JSON] ?: """{"rain":0.65,"brown":0.25}""",
            notificationsPrompted = prefs[Keys.NOTIF_PROMPTED] ?: false,
            userDisplayName = prefs[Keys.DISPLAY_NAME] ?: "Sleeper",
            welcomeNotificationSeeded = prefs[Keys.WELCOME_NOTIF_SEEDED] ?: false,
            bedtimeReminderEnabled = prefs[Keys.BEDTIME_REMINDER_ENABLED] ?: true,
            bedtimeHour = prefs[Keys.BEDTIME_HOUR] ?: 22,
            bedtimeMinute = prefs[Keys.BEDTIME_MINUTE] ?: 0,
            fajrReminderEnabled = prefs[Keys.FAJR_REMINDER_ENABLED] ?: true,
            lastSeenStoryMs = prefs[Keys.LAST_SEEN_STORY_MS] ?: 0L,
            bookmarkedStoryIds = prefs[Keys.BOOKMARKED_STORY_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            notifiedApprovedRecIds = prefs[Keys.NOTIFIED_APPROVED_REC_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            lastDailyCheckInDay = prefs[Keys.LAST_DAILY_CHECK_IN_DAY] ?: 0L,
            lastStreakDay = prefs[Keys.LAST_STREAK_DAY] ?: 0L,
            xpReadStoryIds = prefs[Keys.XP_READ_STORY_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            userXp = prefs[Keys.USER_XP] ?: 0L,
            userStreakDays = prefs[Keys.USER_STREAK_DAYS] ?: 0,
            lastKnownLevel = prefs[Keys.LAST_KNOWN_LEVEL] ?: 1,
            hasSeenNavGuide = prefs[Keys.HAS_SEEN_NAV_GUIDE] ?: false,
            dailySleepJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.dailySleepKey(scope)] ?: "{}"
            },
            activeSleepStartMs = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.activeSleepStartKey(scope)] ?: 0L
            },
            activeSleepSource = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.activeSleepSourceKey(scope)] ?: ""
            },
            lastLowSleepAlertDate = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.lastLowSleepAlertKey(scope)] ?: ""
            },
            prayerMasterEnabled = prefs[Keys.PRAYER_MASTER_ENABLED] ?: false,
            prayerAdhanEnabledSet = prefs[Keys.PRAYER_ADHAN_SET]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            prayerUseAutoLocation = prefs[Keys.PRAYER_USE_AUTO_LOCATION] ?: true,
            prayerLatitude = prefs[Keys.PRAYER_LATITUDE],
            prayerLongitude = prefs[Keys.PRAYER_LONGITUDE],
            prayerCityName = prefs[Keys.PRAYER_CITY_NAME] ?: "",
            prayerCalcMethodId = prefs[Keys.PRAYER_CALC_METHOD] ?: "MWL",
            prayerAsrSchoolId = prefs[Keys.PRAYER_ASR_SCHOOL] ?: "SHAFI",
            prayerReciterId = prefs[Keys.PRAYER_RECITER_ID] ?: AdhanReciters.DEFAULT_RECITER_ID,
            prayerCustomAudioPath = prefs[Keys.PRAYER_CUSTOM_AUDIO_PATH] ?: "",
            prayerCustomAudioTitle = prefs[Keys.PRAYER_CUSTOM_AUDIO_TITLE] ?: "",
            prayerVibrate = prefs[Keys.PRAYER_VIBRATE] ?: true,
            prayerPersistentNotifEnabled = prefs[Keys.PRAYER_PERSISTENT_NOTIF] ?: false,
            prayerPreReminderEnabled = prefs[Keys.PRAYER_PRE_REMINDER_ENABLED] ?: false,
            prayerPreReminderMinutes = (prefs[Keys.PRAYER_PRE_REMINDER_MINUTES] ?: 15).coerceIn(1, 60),
            prayerPreReminderLang = prefs[Keys.PRAYER_PRE_REMINDER_LANG] ?: "bn",
            alarmChallengesJson = prefs[Keys.ALARM_CHALLENGES_JSON] ?: "{}",
            alarmForceClosePinHash = prefs[Keys.ALARM_FORCE_CLOSE_PIN_HASH] ?: "",
            alarmForceClosePinSalt = prefs[Keys.ALARM_FORCE_CLOSE_PIN_SALT] ?: "",
            notifiedApprovedBugIds = prefs[Keys.NOTIFIED_APPROVED_BUG_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            planType = prefs[Keys.PLAN_TYPE] ?: "free",
            aiCredits = prefs[Keys.AI_CREDITS] ?: FREE_AI_CREDITS,
            proExpiresAtMs = prefs[Keys.PRO_EXPIRES_AT_MS] ?: 0L,
            creditsResetAtMs = prefs[Keys.CREDITS_RESET_AT_MS] ?: 0L,
            adsWatchedForPro = prefs[Keys.ADS_WATCHED_FOR_PRO] ?: 0,
            preferredCountryCode = prefs[Keys.PREFERRED_COUNTRY_CODE] ?: "",
            paymentMethodLabel = prefs[Keys.PAYMENT_METHOD_LABEL] ?: "",
            proPaletteId = prefs[Keys.PRO_PALETTE_ID] ?: AppColorPalette.OCEAN_BLUE.id,
            notifiedApprovedCreditOrderIds = prefs[Keys.NOTIFIED_CREDIT_ORDER_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            notifiedProGiftIds = prefs[Keys.NOTIFIED_PRO_GIFT_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            arenaWallpaperId = prefs[Keys.ARENA_WALLPAPER_ID] ?: ArenaWallpaperStyle.CALM_SKY.id,
            customArenaWallpaperPath = prefs[Keys.CUSTOM_ARENA_WALLPAPER_PATH] ?: "",
            notifiedArenaMsgIds = prefs[Keys.NOTIFIED_ARENA_MSG_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            selectedLoungeCountryCode = prefs[Keys.SELECTED_LOUNGE_COUNTRY_CODE] ?: "",
            xpHistoryJson = prefs[Keys.XP_HISTORY_JSON] ?: "[]",
            joinedEventIds = prefs[Keys.JOINED_EVENT_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            dreamGuardJson = prefs[Keys.DREAM_GUARD_JSON] ?: "",
            notificationsBaselineMs = prefs[Keys.NOTIF_BASELINE_MS] ?: 0L,
            seenNotifKeys = prefs[Keys.SEEN_NOTIF_KEYS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            lastMentionAllDay = prefs[Keys.LAST_MENTION_ALL_DAY] ?: "",
            skyLanternsJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.skyLanternsKey(scope)]
                    ?: if (scope == "guest") (prefs[Keys.SKY_LANTERNS_JSON] ?: "[]") else "[]"
            },
            sleepMoodJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.sleepMoodKey(scope)] ?: "{}"
            },
            arenaLastReadJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaLastReadKey(scope)] ?: "{}"
            },
            activeAccountScope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest",
            updateDownloadedVersionCode = prefs[Keys.UPDATE_DL_VERSION_CODE] ?: 0,
            updateDownloadedVersionName = prefs[Keys.UPDATE_DL_VERSION_NAME] ?: "",
            updateDownloadedReleaseTag = prefs[Keys.UPDATE_DL_RELEASE_TAG] ?: "",
            updateDownloadedApkPath = prefs[Keys.UPDATE_DL_APK_PATH] ?: "",
            updateDownloadedSizeBytes = prefs[Keys.UPDATE_DL_SIZE_BYTES] ?: 0L,
            updateDismissedTag = prefs[Keys.UPDATE_DISMISSED_TAG] ?: "",
            updateLastNotifiedTag = prefs[Keys.UPDATE_LAST_NOTIFIED_TAG] ?: "",
            updateLastAutoPublishedTag = prefs[Keys.UPDATE_LAST_AUTO_PUBLISHED_TAG] ?: "",
            updateLastSeenInstalledCode = prefs[Keys.UPDATE_LAST_SEEN_INSTALLED_CODE] ?: 0,
            alarmVolumePercent = (prefs[Keys.ALARM_VOLUME_PERCENT] ?: 90).coerceIn(15, 100),
            roboWelcomedRooms = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.roboWelcomedRoomsKey(scope)]
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    ?.toSet()
                    ?: emptySet()
            },
            roboPrivateMessagesJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.roboPrivateMessagesKey(scope)] ?: "[]"
            },
            arenaModWarnings = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaModWarningsKey(scope)] ?: 0
            },
            arenaModStrikes = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaModStrikesKey(scope)] ?: 0
            },
            arenaModBlockUntilMs = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaModBlockUntilKey(scope)] ?: 0L
            },
            arenaModPermBlocked = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaModPermBlockedKey(scope)] ?: false
            },
            arenaModUnblockRequested = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaModUnblockReqKey(scope)] ?: false
            },
            arenaModLastBlockedAtMs = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.arenaModLastBlockedKey(scope)] ?: 0L
            },
            roboNotifiedEventIds = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.roboNotifiedEventsKey(scope)]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
            },
            roboNotifiedUpdateTags = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.roboNotifiedUpdatesKey(scope)]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
            },
            homeWeatherAnimationEnabled = prefs[Keys.HOME_WEATHER_ANIM_ENABLED] ?: true,
            preSleepTasksJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.preSleepTasksKey(scope)] ?: "[]"
            },
            sleepModeActive = prefs[Keys.SLEEP_MODE_ACTIVE] ?: false,
            sleepModeMinimized = prefs[Keys.SLEEP_MODE_MINIMIZED] ?: false,
            sleepModeType = prefs[Keys.SLEEP_MODE_TYPE] ?: "MAIN",
            sleepModeStartedAtMs = prefs[Keys.SLEEP_MODE_STARTED_AT_MS] ?: 0L,
            sleepModeTargetMinutes = (prefs[Keys.SLEEP_MODE_TARGET_MIN] ?: 480).coerceIn(10, 960),
            sleepModeAlarmId = prefs[Keys.SLEEP_MODE_ALARM_ID] ?: 0L,
            sleepModeBackupAlarmIdsCsv = prefs[Keys.SLEEP_MODE_BACKUP_ALARM_IDS_CSV] ?: "",
            sleepModeMusicVolume = (prefs[Keys.SLEEP_MODE_MUSIC_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            sleepModeWakeNote = prefs[Keys.SLEEP_MODE_WAKE_NOTE] ?: "",
            sleepTemplatesJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.sleepTemplatesKey(scope)] ?: "[]"
            },
            homeServerCode = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.homeServerCodeKey(scope)] ?: ""
            },
            homeServerJoinedAtMs = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.homeServerJoinedAtKey(scope)] ?: 0L
            },
            homeServerSwitchTimestampsJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.homeServerSwitchTimestampsKey(scope)] ?: "[]"
            },
            homeServerSwitchAdsWatched = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                (prefs[Keys.homeServerSwitchAdsKey(scope)] ?: 0).coerceIn(0, 3)
            },
            autoReplyEnabled = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.autoReplyEnabledKey(scope)] ?: false
            },
            autoReplyText = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.autoReplyTextKey(scope)] ?: ""
            },
            autoReplyImageUrl = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.autoReplyImageUrlKey(scope)] ?: ""
            },
            autoReplyCooldownsJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.autoReplyCooldownsKey(scope)] ?: "{}"
            },
            surveyVisitedPages = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.surveyVisitedPagesKey(scope)]
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    ?.toSet()
                    ?: emptySet()
            },
            surveyCompleted = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.surveyCompletedKey(scope)] ?: false
            },
            surveyDismissed = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.surveyDismissedKey(scope)] ?: false
            },
            ambientAtmosphereMusicEnabled = prefs[Keys.AMBIENT_ATMOSPHERE_MUSIC_ENABLED] ?: false,
            arenaWisdomPromoDismissed = prefs[Keys.ARENA_WISDOM_PROMO_DISMISSED] ?: false,
            dismissedAdIds = prefs[Keys.DISMISSED_AD_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            acknowledgedLoungeCountryCode = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.acknowledgedLoungeCountryKey(scope)] ?: ""
            },
            travelCitiesCacheJson = prefs[Keys.TRAVEL_CITIES_CACHE_JSON] ?: "{}",
            travelCurrentCityByCountryJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.travelCurrentCityMapKey(scope)] ?: "{}"
            },
            travelOwnedCarIds = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.travelOwnedCarIdsKey(scope)]
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    ?.toSet()
                    ?: emptySet()
            },
            travelCarFuelJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.travelCarFuelMapKey(scope)] ?: "{}"
            },
            travelSelectedCarId = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.travelSelectedCarIdKey(scope)] ?: ""
            },
            travelActiveJourneyJson = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.travelActiveJourneyKey(scope)] ?: ""
            },
            seenRoboBroadcastIds = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.seenRoboBroadcastIdsKey(scope)]
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    ?.toSet()
                    ?: emptySet()
            },
            seenAdminNotificationIds = run {
                val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
                prefs[Keys.seenAdminNotificationIdsKey(scope)]
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    ?.toSet()
                    ?: emptySet()
            },
            paymentControlsJson = prefs[Keys.PAYMENT_CONTROLS_JSON] ?: "",
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultTimerMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_TIMER_MIN] = minutes }
    }

    suspend fun setDefaultFadeOutSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_FADE_SEC] = seconds }
    }

    suspend fun setLoopMode(mode: LoopMode) {
        context.dataStore.edit { it[Keys.LOOP_MODE] = mode.name }
    }

    suspend fun setPauseOnCall(pause: Boolean) {
        context.dataStore.edit { it[Keys.PAUSE_ON_CALL] = pause }
    }

    suspend fun setAutoWakeAfterTimer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_WAKE] = enabled }
    }

    suspend fun setLastTrackId(id: Long) {
        context.dataStore.edit { it[Keys.LAST_TRACK_ID] = id }
    }

    suspend fun setMasterMusicVolume(volume: Float) {
        context.dataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setLastMixerJson(json: String) {
        context.dataStore.edit { it[Keys.LAST_MIXER_JSON] = json }
    }

    suspend fun setNotificationsPrompted(prompted: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_PROMPTED] = prompted }
    }

    suspend fun setDisplayName(name: String) {
        context.dataStore.edit { it[Keys.DISPLAY_NAME] = name.trim().ifEmpty { "Sleeper" } }
    }

    suspend fun setWelcomeNotificationSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.WELCOME_NOTIF_SEEDED] = seeded }
    }

    suspend fun setBedtimeReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BEDTIME_REMINDER_ENABLED] = enabled }
    }

    suspend fun setBedtimeTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.BEDTIME_HOUR] = hour.coerceIn(0, 23)
            it[Keys.BEDTIME_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setFajrReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FAJR_REMINDER_ENABLED] = enabled }
    }

    suspend fun setLastSeenStoryMs(ms: Long) {
        context.dataStore.edit { it[Keys.LAST_SEEN_STORY_MS] = ms }
    }

    suspend fun toggleBookmarkedStoryId(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKED_STORY_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            prefs[Keys.BOOKMARKED_STORY_IDS] = current.joinToString(",")
        }
    }

    suspend fun markRecommendationNotified(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_APPROVED_REC_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(id)
            prefs[Keys.NOTIFIED_APPROVED_REC_IDS] = current.joinToString(",")
        }
    }

    suspend fun setLastDailyCheckInDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.LAST_DAILY_CHECK_IN_DAY] = epochDay }
    }

    suspend fun setLastStreakDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.LAST_STREAK_DAY] = epochDay }
    }

    suspend fun markStoryXpEarned(storyId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.XP_READ_STORY_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(storyId)
            prefs[Keys.XP_READ_STORY_IDS] = current.joinToString(",")
        }
    }

    suspend fun addUserXpAndStreak(xpDelta: Long, streakDays: Int? = null): Pair<Long, Int> {
        var resultXp = 0L
        var resultLevel = 1
        context.dataStore.edit { prefs ->
            val currentXp = prefs[Keys.USER_XP] ?: 0L
            val nextXp = (currentXp + xpDelta).coerceAtLeast(0L)
            prefs[Keys.USER_XP] = nextXp
            if (streakDays != null) {
                prefs[Keys.USER_STREAK_DAYS] = streakDays.coerceAtLeast(0)
            }
            resultXp = nextXp
            resultLevel = sleepLevelForXp(nextXp)
            prefs[Keys.LAST_KNOWN_LEVEL] = resultLevel
        }
        return resultXp to resultLevel
    }

    suspend fun setActiveAccountScope(uid: String?) {
        val normalized = uid?.trim()?.takeIf { it.isNotEmpty() } ?: "guest"
        context.dataStore.edit {
            it[Keys.ACTIVE_ACCOUNT_SCOPE] = normalized
        }
    }

    suspend fun setActiveSleepStart(startMs: Long, source: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.activeSleepStartKey(scope)] = startMs.coerceAtLeast(0L)
            prefs[Keys.activeSleepSourceKey(scope)] = source.take(80)
        }
    }

    suspend fun recordDailySleepMinutes(dateKey: String, deltaMinutes: Int): Triple<Int, Int, String> {
        var todayTotal = 0
        var avgTotal = 0
        var dailyJson = "{}"
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.dailySleepKey(scope)
            val map = parseDailySleepMap(prefs[key] ?: "{}").toMutableMap()
            val updatedDay = ((map[dateKey] ?: 0) + deltaMinutes).coerceIn(0, 1440)
            if (updatedDay > 0) {
                map[dateKey] = updatedDay
            }
            val encoded = encodeDailySleepMap(map)
            prefs[key] = encoded
            dailyJson = encoded
            val parsed = parseDailySleepMap(encoded)
            todayTotal = parsed[dateKey] ?: updatedDay
            avgTotal = if (parsed.isEmpty()) 0 else (parsed.values.sum().toDouble() / parsed.size).toInt()
        }
        return Triple(todayTotal, avgTotal, dailyJson)
    }

    suspend fun markLowSleepAlertDate(dateKey: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.lastLowSleepAlertKey(scope)] = dateKey
        }
    }

    suspend fun setSleepMoodForDate(dateKey: String, moodId: String): String {
        var updatedJson = "{}"
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.sleepMoodKey(scope)
            val obj = runCatching { org.json.JSONObject(prefs[key] ?: "{}") }.getOrElse { org.json.JSONObject() }
            if (moodId.isBlank()) obj.remove(dateKey) else obj.put(dateKey, moodId.take(24))
            // Keep last 45 entries
            val keys = obj.keys().asSequence().toList().sorted()
            if (keys.size > 45) {
                keys.take(keys.size - 45).forEach { obj.remove(it) }
            }
            updatedJson = obj.toString()
            prefs[key] = updatedJson
        }
        return updatedJson
    }

    suspend fun mergeCloudSleepData(
        cloudDailyJson: String,
        cloudMoodJson: String,
    ): Pair<String, String> {
        var finalDaily = "{}"
        var finalMood = "{}"
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val dailyKey = Keys.dailySleepKey(scope)
            val moodKey = Keys.sleepMoodKey(scope)
            val localDaily = prefs[dailyKey] ?: "{}"
            val localMood = prefs[moodKey] ?: "{}"
            finalDaily = mergeDailySleepMapsJson(localDaily, cloudDailyJson)
            finalMood = mergeSleepMoodMapsJson(localMood, cloudMoodJson)
            if (finalDaily != localDaily) {
                prefs[dailyKey] = finalDaily
            }
            if (finalMood != localMood) {
                prefs[moodKey] = finalMood
            }
        }
        return finalDaily to finalMood
    }

    suspend fun setLastKnownLevel(level: Int) {
        context.dataStore.edit { it[Keys.LAST_KNOWN_LEVEL] = level }
    }

    suspend fun setHasSeenNavGuide(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_NAV_GUIDE] = seen }
    }

    suspend fun setPrayerMasterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_MASTER_ENABLED] = enabled }
    }

    suspend fun setPrayerAdhanEnabledSet(keys: Set<String>) {
        context.dataStore.edit { it[Keys.PRAYER_ADHAN_SET] = keys.joinToString(",") }
    }

    suspend fun setPrayerLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        useAutoLocation: Boolean,
    ) {
        context.dataStore.edit {
            it[Keys.PRAYER_LATITUDE] = latitude
            it[Keys.PRAYER_LONGITUDE] = longitude
            it[Keys.PRAYER_CITY_NAME] = cityName.trim()
            it[Keys.PRAYER_USE_AUTO_LOCATION] = useAutoLocation
        }
    }

    suspend fun setPrayerCalcMethod(methodId: String) {
        context.dataStore.edit { it[Keys.PRAYER_CALC_METHOD] = methodId }
    }

    suspend fun setPrayerAsrSchool(schoolId: String) {
        context.dataStore.edit { it[Keys.PRAYER_ASR_SCHOOL] = schoolId }
    }

    suspend fun setPrayerReciterId(reciterId: String) {
        context.dataStore.edit { it[Keys.PRAYER_RECITER_ID] = reciterId }
    }

    suspend fun setPrayerCustomAudio(path: String, title: String) {
        context.dataStore.edit {
            it[Keys.PRAYER_CUSTOM_AUDIO_PATH] = path
            it[Keys.PRAYER_CUSTOM_AUDIO_TITLE] = title
            it[Keys.PRAYER_RECITER_ID] = AdhanReciters.CUSTOM_RECITER_ID
        }
    }

    suspend fun setPrayerVibrate(vibrate: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_VIBRATE] = vibrate }
    }

    suspend fun setPrayerPersistentNotifEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_PERSISTENT_NOTIF] = enabled }
    }

    suspend fun setPrayerPreReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_PRE_REMINDER_ENABLED] = enabled }
    }

    suspend fun setPrayerPreReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.PRAYER_PRE_REMINDER_MINUTES] = minutes.coerceIn(1, 60) }
    }

    suspend fun setPrayerPreReminderLang(langCode: String) {
        context.dataStore.edit { it[Keys.PRAYER_PRE_REMINDER_LANG] = langCode.trim().lowercase().ifBlank { "bn" } }
    }

    suspend fun setAlarmChallengesJson(json: String) {
        context.dataStore.edit { it[Keys.ALARM_CHALLENGES_JSON] = json.ifBlank { "{}" } }
    }

    suspend fun setAlarmForceClosePin(hash: String, salt: String) {
        context.dataStore.edit {
            it[Keys.ALARM_FORCE_CLOSE_PIN_HASH] = hash
            it[Keys.ALARM_FORCE_CLOSE_PIN_SALT] = salt
        }
    }

    suspend fun markBugReportNotified(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_APPROVED_BUG_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(id)
            prefs[Keys.NOTIFIED_APPROVED_BUG_IDS] = current.toList().takeLast(100).joinToString(",")
        }
    }

    suspend fun saveEntitlement(entitlement: UserEntitlement) {
        context.dataStore.edit {
            it[Keys.PLAN_TYPE] = entitlement.planType
            it[Keys.AI_CREDITS] = entitlement.aiCredits.coerceAtLeast(0)
            it[Keys.PRO_EXPIRES_AT_MS] = entitlement.proExpiresAtMs.coerceAtLeast(0L)
            it[Keys.CREDITS_RESET_AT_MS] = entitlement.creditsResetAtMs.coerceAtLeast(0L)
            it[Keys.ADS_WATCHED_FOR_PRO] = entitlement.adsWatched.coerceIn(0, ADS_REQUIRED_FOR_PRO_MONTH)
            it[Keys.PREFERRED_COUNTRY_CODE] = entitlement.countryCode.take(8)
            it[Keys.PAYMENT_METHOD_LABEL] = entitlement.paymentMethod.take(60)
        }
    }

    suspend fun setProPaletteId(paletteId: String) {
        context.dataStore.edit { it[Keys.PRO_PALETTE_ID] = AppColorPalette.byId(paletteId).id }
    }

    suspend fun markCreditOrderNotified(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_CREDIT_ORDER_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(id)
            prefs[Keys.NOTIFIED_CREDIT_ORDER_IDS] = current.toList().takeLast(100).joinToString(",")
        }
    }

    suspend fun markProGiftNotified(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_PRO_GIFT_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(id)
            prefs[Keys.NOTIFIED_PRO_GIFT_IDS] = current.toList().takeLast(120).joinToString(",")
        }
    }

    suspend fun setArenaWallpaperId(wallpaperId: String) {
        val cleanId = when {
            wallpaperId == CUSTOM_GALLERY_WALLPAPER_ID -> CUSTOM_GALLERY_WALLPAPER_ID
            wallpaperId.startsWith(CLOUD_WALLPAPER_PREFIX) && wallpaperId.length > CLOUD_WALLPAPER_PREFIX.length -> wallpaperId
            else -> ArenaWallpaperStyle.byId(wallpaperId).id
        }
        context.dataStore.edit { it[Keys.ARENA_WALLPAPER_ID] = cleanId }
    }

    suspend fun setCustomArenaWallpaperPath(path: String) {
        context.dataStore.edit { it[Keys.CUSTOM_ARENA_WALLPAPER_PATH] = path.trim() }
    }

    suspend fun markArenaMsgNotified(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_ARENA_MSG_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(id)
            prefs[Keys.NOTIFIED_ARENA_MSG_IDS] = current.toList().takeLast(120).joinToString(",")
        }
    }

    suspend fun setSelectedLoungeCountryCode(countryCode: String) {
        context.dataStore.edit {
            it[Keys.SELECTED_LOUNGE_COUNTRY_CODE] = normalizeLoungeCountryCode(countryCode).uppercase()
        }
    }

    suspend fun appendXpHistory(entry: XpHistoryEntry) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                org.json.JSONArray(prefs[Keys.XP_HISTORY_JSON] ?: "[]")
            }.getOrDefault(org.json.JSONArray())
            val obj = org.json.JSONObject().apply {
                put("id", entry.id)
                put("sourceTitle", entry.sourceTitle.take(80))
                put("xpDelta", entry.xpDelta)
                put("category", entry.category.take(24))
                put("timestampMs", entry.timestampMs)
            }
            val next = org.json.JSONArray()
            next.put(obj)
            val maxItems = minOf(current.length(), 39)
            for (i in 0 until maxItems) {
                next.put(current.get(i))
            }
            prefs[Keys.XP_HISTORY_JSON] = next.toString()
        }
    }

    suspend fun markEventJoined(eventId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.JOINED_EVENT_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(eventId)
            prefs[Keys.JOINED_EVENT_IDS] = current.joinToString(",")
        }
    }

    suspend fun saveDreamGuardStats(stats: DreamGuardStats) {
        val json = org.json.JSONObject().apply {
            put("pureSleepMinutes", stats.pureSleepMinutes.coerceAtLeast(0))
            put("dreamCoins", stats.dreamCoins.coerceAtLeast(0))
            put("bestNightMinutes", stats.bestNightMinutes.coerceAtLeast(0))
            put("guardianLevel", stats.guardianLevel.coerceIn(1, 100))
            put("moonLanternLv", stats.moonLanternLv.coerceIn(1, 10))
            put("rainShieldLv", stats.rainShieldLv.coerceIn(0, 10))
            put("lullabyChimeLv", stats.lullabyChimeLv.coerceIn(0, 10))
            put("warmBlanketLv", stats.warmBlanketLv.coerceIn(0, 10))
            put("burstCharges", stats.burstCharges.coerceIn(0, 99))
            put("freezeCharges", stats.freezeCharges.coerceIn(0, 99))
            put("hint5050Charges", stats.hint5050Charges.coerceIn(0, 99))
            put("shieldCharges", stats.shieldCharges.coerceIn(0, 99))
            put("peekCharges", stats.peekCharges.coerceIn(0, 99))
            put("coinBoostCharges", stats.coinBoostCharges.coerceIn(0, 99))
        }.toString()
        context.dataStore.edit { it[Keys.DREAM_GUARD_JSON] = json }
    }

    suspend fun saveNotificationSyncState(baselineMs: Long, seenKeys: Set<String>) {
        val bounded = seenKeys.toList().takeLast(300)
        context.dataStore.edit {
            it[Keys.NOTIF_BASELINE_MS] = baselineMs.coerceAtLeast(0L)
            it[Keys.SEEN_NOTIF_KEYS] = bounded.joinToString(",")
        }
    }

    suspend fun markNotifKeysSeen(keys: Collection<String>, defaultBaselineMs: Long = System.currentTimeMillis()) {
        if (keys.isEmpty()) return
        context.dataStore.edit { prefs ->
            if ((prefs[Keys.NOTIF_BASELINE_MS] ?: 0L) <= 0L) {
                prefs[Keys.NOTIF_BASELINE_MS] = defaultBaselineMs
            }
            val current = prefs[Keys.SEEN_NOTIF_KEYS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.addAll(keys.filter { it.isNotBlank() })
            prefs[Keys.SEEN_NOTIF_KEYS] = current.toList().takeLast(300).joinToString(",")
        }
    }

    suspend fun setLastMentionAllDay(dayKey: String) {
        context.dataStore.edit { it[Keys.LAST_MENTION_ALL_DAY] = dayKey.trim() }
    }

    suspend fun setSkyLanternsJson(json: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.skyLanternsKey(scope)] = json
        }
    }

    suspend fun markArenaChatRead(chatId: String, timestampMs: Long) {
        if (chatId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.arenaLastReadKey(scope)
            val obj = runCatching {
                org.json.JSONObject(prefs[key] ?: "{}")
            }.getOrDefault(org.json.JSONObject())
            val prev = obj.optLong(chatId, 0L)
            if (timestampMs > prev) {
                obj.put(chatId, timestampMs)
                prefs[key] = obj.toString()
            }
        }
    }

    suspend fun clearEntitlementForLogout() {
        context.dataStore.edit {
            it[Keys.PLAN_TYPE] = "free"
            it[Keys.AI_CREDITS] = 0
            it[Keys.PRO_EXPIRES_AT_MS] = 0L
            it[Keys.CREDITS_RESET_AT_MS] = 0L
            it[Keys.ADS_WATCHED_FOR_PRO] = 0
            it[Keys.PAYMENT_METHOD_LABEL] = ""
            it[Keys.PRO_PALETTE_ID] = AppColorPalette.OCEAN_BLUE.id
        }
    }

    suspend fun saveDownloadedUpdate(
        versionCode: Int,
        versionName: String,
        releaseTag: String,
        apkPath: String,
        sizeBytes: Long,
    ) {
        context.dataStore.edit {
            it[Keys.UPDATE_DL_VERSION_CODE] = versionCode
            it[Keys.UPDATE_DL_VERSION_NAME] = versionName
            it[Keys.UPDATE_DL_RELEASE_TAG] = releaseTag
            it[Keys.UPDATE_DL_APK_PATH] = apkPath
            it[Keys.UPDATE_DL_SIZE_BYTES] = sizeBytes
        }
    }

    suspend fun clearDownloadedUpdate() {
        context.dataStore.edit {
            it[Keys.UPDATE_DL_VERSION_CODE] = 0
            it[Keys.UPDATE_DL_VERSION_NAME] = ""
            it[Keys.UPDATE_DL_RELEASE_TAG] = ""
            it[Keys.UPDATE_DL_APK_PATH] = ""
            it[Keys.UPDATE_DL_SIZE_BYTES] = 0L
        }
    }

    suspend fun setUpdateDismissedTag(tag: String) {
        context.dataStore.edit { it[Keys.UPDATE_DISMISSED_TAG] = tag.trim() }
    }

    suspend fun setUpdateLastNotifiedTag(tag: String) {
        context.dataStore.edit { it[Keys.UPDATE_LAST_NOTIFIED_TAG] = tag.trim() }
    }

    suspend fun setUpdateLastAutoPublishedTag(tag: String) {
        context.dataStore.edit { it[Keys.UPDATE_LAST_AUTO_PUBLISHED_TAG] = tag.trim() }
    }

    suspend fun setUpdateLastSeenInstalledCode(code: Int) {
        context.dataStore.edit { it[Keys.UPDATE_LAST_SEEN_INSTALLED_CODE] = code }
    }

    suspend fun setAlarmVolumePercent(percent: Int) {
        context.dataStore.edit { it[Keys.ALARM_VOLUME_PERCENT] = percent.coerceIn(15, 100) }
    }

    suspend fun markRoboWelcomedRoom(chatId: String) {
        if (chatId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.roboWelcomedRoomsKey(scope)
            val current = prefs[key]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(chatId)
            prefs[key] = current.toList().takeLast(200).joinToString(",")
        }
    }

    suspend fun setRoboPrivateMessagesJson(json: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.roboPrivateMessagesKey(scope)] = json.ifBlank { "[]" }
        }
    }

    suspend fun updateArenaModerationState(
        warnings: Int,
        strikes: Int,
        blockUntilMs: Long,
        permBlocked: Boolean,
        unblockRequested: Boolean,
        lastBlockedAtMs: Long,
    ) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.arenaModWarningsKey(scope)] = warnings.coerceAtLeast(0)
            prefs[Keys.arenaModStrikesKey(scope)] = strikes.coerceAtLeast(0)
            prefs[Keys.arenaModBlockUntilKey(scope)] = blockUntilMs.coerceAtLeast(0L)
            prefs[Keys.arenaModPermBlockedKey(scope)] = permBlocked
            prefs[Keys.arenaModUnblockReqKey(scope)] = unblockRequested
            prefs[Keys.arenaModLastBlockedKey(scope)] = lastBlockedAtMs.coerceAtLeast(0L)
        }
    }

    suspend fun setArenaModUnblockRequested(requested: Boolean) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.arenaModUnblockReqKey(scope)] = requested
        }
    }

    suspend fun markRoboEventNotified(eventId: String) {
        if (eventId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.roboNotifiedEventsKey(scope)
            val current = prefs[key]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            current.add(eventId)
            prefs[key] = current.toList().takeLast(120).joinToString(",")
        }
    }

    suspend fun markRoboUpdateNotified(tag: String) {
        if (tag.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.roboNotifiedUpdatesKey(scope)
            val current = prefs[key]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            current.add(tag)
            prefs[key] = current.toList().takeLast(80).joinToString(",")
        }
    }

    suspend fun setHomeWeatherAnimationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HOME_WEATHER_ANIM_ENABLED] = enabled }
    }

    suspend fun setPreSleepTasksJson(json: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.preSleepTasksKey(scope)] = json.ifBlank { "[]" }
        }
    }

    suspend fun setSleepModeState(
        active: Boolean,
        type: String = "MAIN",
        startedAtMs: Long = 0L,
        targetMinutes: Int = 480,
        alarmId: Long = 0L,
        wakeNote: String = "",
        minimized: Boolean = false,
        backupAlarmIdsCsv: String = "",
        musicVolume: Float = 0.85f,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SLEEP_MODE_ACTIVE] = active
            prefs[Keys.SLEEP_MODE_MINIMIZED] = if (active) minimized else false
            prefs[Keys.SLEEP_MODE_TYPE] = if (type == "NAP") "NAP" else "MAIN"
            prefs[Keys.SLEEP_MODE_STARTED_AT_MS] = startedAtMs.coerceAtLeast(0L)
            prefs[Keys.SLEEP_MODE_TARGET_MIN] = targetMinutes.coerceIn(10, 960)
            prefs[Keys.SLEEP_MODE_ALARM_ID] = alarmId.coerceAtLeast(0L)
            prefs[Keys.SLEEP_MODE_BACKUP_ALARM_IDS_CSV] = backupAlarmIdsCsv.trim().take(240)
            prefs[Keys.SLEEP_MODE_MUSIC_VOLUME] = musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SLEEP_MODE_WAKE_NOTE] = wakeNote.trim().take(300)
        }
    }

    suspend fun setSleepModeMinimized(minimized: Boolean) {
        context.dataStore.edit { prefs ->
            val isActive = prefs[Keys.SLEEP_MODE_ACTIVE] ?: false
            prefs[Keys.SLEEP_MODE_MINIMIZED] = isActive && minimized
        }
    }

    suspend fun setSleepModeAlarmChain(primaryId: Long, backupIds: List<Long>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SLEEP_MODE_ALARM_ID] = primaryId.coerceAtLeast(0L)
            prefs[Keys.SLEEP_MODE_BACKUP_ALARM_IDS_CSV] = backupIds.filter { it > 0L && it != primaryId }.distinct().joinToString(",")
        }
    }

    suspend fun setSleepTemplatesJson(json: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.sleepTemplatesKey(scope)] = json.ifBlank { "[]" }
        }
    }

    suspend fun setHomeServerSelection(countryCode: String, joinedAtMs: Long) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.homeServerCodeKey(scope)] = countryCode.trim().uppercase().take(8)
            prefs[Keys.homeServerJoinedAtKey(scope)] = joinedAtMs.coerceAtLeast(0L)
        }
    }

    suspend fun setHomeServerSwitchTimestamps(timestamps: List<Long>) {
        val arr = org.json.JSONArray()
        timestamps.sorted().takeLast(20).forEach { arr.put(it) }
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.homeServerSwitchTimestampsKey(scope)] = arr.toString()
        }
    }

    suspend fun setHomeServerSwitchAdsWatched(count: Int) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.homeServerSwitchAdsKey(scope)] = count.coerceIn(0, 3)
        }
    }

    suspend fun setAutoReplyConfig(enabled: Boolean, message: String, imageUrl: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.autoReplyEnabledKey(scope)] = enabled
            prefs[Keys.autoReplyTextKey(scope)] = message.trim().take(500)
            prefs[Keys.autoReplyImageUrlKey(scope)] = imageUrl.trim().take(500)
        }
    }

    suspend fun recordAutoReplySent(senderUid: String, sentAtMs: Long = System.currentTimeMillis()) {
        if (senderUid.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.autoReplyCooldownsKey(scope)
            val obj = runCatching { org.json.JSONObject(prefs[key] ?: "{}") }.getOrDefault(org.json.JSONObject())
            obj.put(senderUid, sentAtMs)
            // Keep at most 150 recent senders
            val keys = obj.keys().asSequence().toList()
            if (keys.size > 150) {
                keys.sortedBy { obj.optLong(it, 0L) }
                    .take(keys.size - 150)
                    .forEach { obj.remove(it) }
            }
            prefs[key] = obj.toString()
        }
    }

    suspend fun recordSurveyVisitedPage(pageKey: String) {
        if (pageKey.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.surveyVisitedPagesKey(scope)
            val current = prefs[key]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            current.add(pageKey.trim().take(40))
            prefs[key] = current.toList().takeLast(30).joinToString(",")
        }
    }

    suspend fun setSurveyCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.surveyCompletedKey(scope)] = completed
        }
    }

    suspend fun setSurveyDismissed(dismissed: Boolean) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.surveyDismissedKey(scope)] = dismissed
        }
    }

    suspend fun setAmbientAtmosphereMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AMBIENT_ATMOSPHERE_MUSIC_ENABLED] = enabled
        }
    }

    suspend fun setArenaWisdomPromoDismissed(dismissed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ARENA_WISDOM_PROMO_DISMISSED] = dismissed
        }
    }

    suspend fun dismissAdId(adId: String) {
        val clean = adId.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_AD_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.DISMISSED_AD_IDS] = current.toList().takeLast(100).joinToString(",")
        }
    }

    suspend fun setAcknowledgedLoungeCountryCode(countryCode: String) {
        val normalized = normalizeLoungeCountryCode(countryCode).uppercase()
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.acknowledgedLoungeCountryKey(scope)] = normalized
        }
    }

    suspend fun cacheCitiesForCountry(countryCode: String, cities: List<CitySpec>) {
        val code = countryCode.trim().uppercase()
        if (code.isBlank() || cities.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = CityTravelCatalog.parseCityCacheMap(prefs[Keys.TRAVEL_CITIES_CACHE_JSON] ?: "{}").toMutableMap()
            current[code] = cities
            prefs[Keys.TRAVEL_CITIES_CACHE_JSON] = CityTravelCatalog.encodeCityCacheMap(current)
        }
    }

    suspend fun setCurrentCityForCountry(countryCode: String, cityName: String) {
        val code = countryCode.trim().uppercase()
        val cleanCity = cityName.trim()
        if (code.isBlank() || cleanCity.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.travelCurrentCityMapKey(scope)
            val current = CityTravelCatalog.parseCurrentCityByCountry(prefs[key] ?: "{}").toMutableMap()
            current[code] = cleanCity
            prefs[key] = CityTravelCatalog.encodeCurrentCityByCountry(current)
        }
    }

    suspend fun addOwnedTravelCar(carId: String, initialFuelPercent: Double = 100.0) {
        val cleanId = carId.trim()
        if (cleanId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val ownedKey = Keys.travelOwnedCarIdsKey(scope)
            val currentOwned = prefs[ownedKey]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            currentOwned.add(cleanId)
            prefs[ownedKey] = currentOwned.joinToString(",")

            val fuelKey = Keys.travelCarFuelMapKey(scope)
            val fuelMap = CityTravelCatalog.parseCarFuelMap(prefs[fuelKey] ?: "{}").toMutableMap()
            if (!fuelMap.containsKey(cleanId)) {
                fuelMap[cleanId] = initialFuelPercent.coerceIn(0.0, 100.0)
                prefs[fuelKey] = CityTravelCatalog.encodeCarFuelMap(fuelMap)
            }
            prefs[Keys.travelSelectedCarIdKey(scope)] = cleanId
        }
    }

    suspend fun setSelectedTravelCarId(carId: String) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.travelSelectedCarIdKey(scope)] = carId.trim()
        }
    }

    suspend fun setCarFuelPercent(carId: String, newPercent: Double) {
        val cleanId = carId.trim()
        if (cleanId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val fuelKey = Keys.travelCarFuelMapKey(scope)
            val fuelMap = CityTravelCatalog.parseCarFuelMap(prefs[fuelKey] ?: "{}").toMutableMap()
            fuelMap[cleanId] = newPercent.coerceIn(0.0, 100.0)
            prefs[fuelKey] = CityTravelCatalog.encodeCarFuelMap(fuelMap)
        }
    }

    suspend fun setActiveCityJourney(journey: ActiveCityJourney?) {
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            prefs[Keys.travelActiveJourneyKey(scope)] = journey?.toJson()?.toString().orEmpty()
        }
    }

    suspend fun markActiveJourneyArrivalNotified(journeyId: String) {
        if (journeyId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.travelActiveJourneyKey(scope)
            val current = ActiveCityJourney.fromJsonString(prefs[key] ?: "") ?: return@edit
            if (current.id == journeyId && !current.arrivalNotified) {
                prefs[key] = current.copy(arrivalNotified = true).toJson().toString()
            }
        }
    }

    suspend fun markActiveJourneyOutOfFuelNotified(journeyId: String) {
        if (journeyId.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.travelActiveJourneyKey(scope)
            val current = ActiveCityJourney.fromJsonString(prefs[key] ?: "") ?: return@edit
            if (current.id == journeyId && !current.outOfFuelNotified) {
                prefs[key] = current.copy(outOfFuelNotified = true).toJson().toString()
            }
        }
    }

    suspend fun markRoboBroadcastSeen(id: String) {
        if (id.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.seenRoboBroadcastIdsKey(scope)
            val set = prefs[key]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            set.add(id.trim())
            prefs[key] = set.toList().takeLast(200).joinToString(",")
        }
    }

    suspend fun markAdminNotificationSeen(id: String) {
        if (id.isBlank()) return
        context.dataStore.edit { prefs ->
            val scope = prefs[Keys.ACTIVE_ACCOUNT_SCOPE] ?: "guest"
            val key = Keys.seenAdminNotificationIdsKey(scope)
            val set = prefs[key]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            set.add(id.trim())
            prefs[key] = set.toList().takeLast(200).joinToString(",")
        }
    }

    suspend fun setPaymentControlsJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PAYMENT_CONTROLS_JSON] = json
        }
    }
}

fun parseArenaLastReadMap(json: String): Map<String, Long> {
    if (json.isBlank() || json == "{}") return emptyMap()
    return runCatching {
        val obj = org.json.JSONObject(json)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) put(k, v)
            }
        }
    }.getOrDefault(emptyMap())
}

