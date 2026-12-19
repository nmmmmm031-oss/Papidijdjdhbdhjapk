package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mishmish_prefs")

enum class AiEngineMode { GEMINI, OPENAI_BACKEND }
enum class RobotMood { FRIENDLY, FUNNY, WISE, CALM, ENERGETIC }
enum class RobotColorTheme(val hexBody: Long, val hexGlow: Long, val nameAr: String, val nameEn: String) {
    CYBER_NAVY(0xFF1A2B50, 0xFF00E5FF, "كحلي سايبِر", "Cyber Navy"),
    PEARL_CYAN(0xFF284866, 0xFF38F9D7, "لؤلؤي سيان", "Pearl Cyan"),
    ROYAL_VIOLET(0xFF2D1E52, 0xFFA855F7, "بنفسجي ملكي", "Royal Violet"),
    SOLAR_GOLD(0xFF3D301C, 0xFFFFC107, "ذهبي شمسي", "Solar Gold"),
}

enum class RobotHat(val minLevel: Int, val nameAr: String, val nameEn: String) {
    NONE(1, "بدون", "None"),
    ANTENNA_ORB(1, "أنتينا نجمية", "Star Antenna"),
    CAP(1, "كاب مودرن", "Cyber Cap"),
    CROWN(2, "تاج الأبطال", "Champion Crown"),
    HEADSET(3, "سماعة DJ", "Neon Headset"),
    WIZARD(4, "طاقية حكيم", "Wizard Hat"),
}

enum class RobotOutfit(val minLevel: Int, val nameAr: String, val nameEn: String) {
    CORE(1, "الدرع الأساسي", "Core Armor"),
    SCARF(1, "كوفية مشمش", "Cozy Scarf"),
    CAPE(2, "عباءة بطل", "Hero Cape"),
    HOODIE(3, "هودي فضائي", "Space Hoodie"),
}

enum class RoomTheme(val minLevel: Int, val nameAr: String, val nameEn: String) {
    CAIRO_NIGHT(1, "ليلة قاهرية", "Cairo Night"),
    NEON_LAB(1, "معمل نيون", "Neon Lab"),
    COSY_LOUNGE(2, "صالة دافية", "Cozy Lounge"),
}

data class UserPreferences(
    val isArabic: Boolean = true,
    val aiEngine: AiEngineMode = AiEngineMode.GEMINI,
    val openAiBackendUrl: String = "",
    val openAiAuthToken: String = "",
    val weatherApiUrl: String = "",
    val weatherApiKey: String = "",
    val wakeWordEnabled: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val batterySaverAnimations: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val robotMood: RobotMood = RobotMood.FRIENDLY,
    val robotColor: RobotColorTheme = RobotColorTheme.CYBER_NAVY,
    val robotHat: RobotHat = RobotHat.ANTENNA_ORB,
    val robotOutfit: RobotOutfit = RobotOutfit.CORE,
    val robotGlasses: Boolean = false,
    val roomTheme: RoomTheme = RoomTheme.CAIRO_NIGHT,
    val roomIsNight: Boolean = true,
    val roomLampOn: Boolean = true,
    val roomPlantVisible: Boolean = true,
    val roomSpeakerVisible: Boolean = true,
    val xpTotal: Int = 0,
    val ludoWins: Int = 0,
    val ludoBlueActive: Boolean = false,
    val ludoGreenActive: Boolean = false,
    val prayerCityName: String = "القاهرة",
    val prayerLat: Double = 30.0444,
    val prayerLng: Double = 31.2357,
    val prayerMethod: String = "EGYPT", // EGYPT, MWL, UMM_AL_QURA, ISNA
    val prayerRemindersEnabled: Boolean = true,
    val adhanAudioUri: String = "",
) {
    val level: Int get() = (xpTotal / 200) + 1
    val xpInCurrentLevel: Int get() = xpTotal % 200
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val IS_ARABIC = booleanPreferencesKey("is_arabic")
        val AI_ENGINE = stringPreferencesKey("ai_engine")
        val OPENAI_URL = stringPreferencesKey("openai_url")
        val OPENAI_TOKEN = stringPreferencesKey("openai_token")
        val WEATHER_URL = stringPreferencesKey("weather_url")
        val WEATHER_KEY = stringPreferencesKey("weather_key")
        val WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver_animations")
        val SOUND_FX = booleanPreferencesKey("sound_effects_enabled")
        val ROBOT_MOOD = stringPreferencesKey("robot_mood")
        val ROBOT_COLOR = stringPreferencesKey("robot_color")
        val ROBOT_HAT = stringPreferencesKey("robot_hat")
        val ROBOT_OUTFIT = stringPreferencesKey("robot_outfit")
        val ROBOT_GLASSES = booleanPreferencesKey("robot_glasses")
        val ROOM_THEME = stringPreferencesKey("room_theme")
        val ROOM_NIGHT = booleanPreferencesKey("room_is_night")
        val ROOM_LAMP = booleanPreferencesKey("room_lamp_on")
        val ROOM_PLANT = booleanPreferencesKey("room_plant_visible")
        val ROOM_SPEAKER = booleanPreferencesKey("room_speaker_visible")
        val XP_TOTAL = intPreferencesKey("xp_total")
        val LUDO_WINS = intPreferencesKey("ludo_wins")
        val LUDO_BLUE = booleanPreferencesKey("ludo_blue_active")
        val LUDO_GREEN = booleanPreferencesKey("ludo_green_active")
        val PRAYER_CITY = stringPreferencesKey("prayer_city")
        val PRAYER_LAT = doublePreferencesKey("prayer_lat")
        val PRAYER_LNG = doublePreferencesKey("prayer_lng")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val PRAYER_REMINDERS = booleanPreferencesKey("prayer_reminders")
        val ADHAN_URI = stringPreferencesKey("adhan_uri")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            isArabic = p[Keys.IS_ARABIC] ?: true,
            aiEngine = p[Keys.AI_ENGINE]?.let { runCatching { AiEngineMode.valueOf(it) }.getOrNull() }
                ?: AiEngineMode.GEMINI,
            openAiBackendUrl = p[Keys.OPENAI_URL] ?: "",
            openAiAuthToken = p[Keys.OPENAI_TOKEN] ?: "",
            weatherApiUrl = p[Keys.WEATHER_URL] ?: "",
            weatherApiKey = p[Keys.WEATHER_KEY] ?: "",
            wakeWordEnabled = p[Keys.WAKE_WORD] ?: false,
            autoSpeakReplies = p[Keys.AUTO_SPEAK] ?: true,
            batterySaverAnimations = p[Keys.BATTERY_SAVER] ?: false,
            soundEffectsEnabled = p[Keys.SOUND_FX] ?: true,
            robotMood = p[Keys.ROBOT_MOOD]?.let { runCatching { RobotMood.valueOf(it) }.getOrNull() }
                ?: RobotMood.FRIENDLY,
            robotColor = p[Keys.ROBOT_COLOR]?.let { runCatching { RobotColorTheme.valueOf(it) }.getOrNull() }
                ?: RobotColorTheme.CYBER_NAVY,
            robotHat = p[Keys.ROBOT_HAT]?.let { runCatching { RobotHat.valueOf(it) }.getOrNull() }
                ?: RobotHat.ANTENNA_ORB,
            robotOutfit = p[Keys.ROBOT_OUTFIT]?.let { runCatching { RobotOutfit.valueOf(it) }.getOrNull() }
                ?: RobotOutfit.CORE,
            robotGlasses = p[Keys.ROBOT_GLASSES] ?: false,
            roomTheme = p[Keys.ROOM_THEME]?.let { runCatching { RoomTheme.valueOf(it) }.getOrNull() }
                ?: RoomTheme.CAIRO_NIGHT,
            roomIsNight = p[Keys.ROOM_NIGHT] ?: true,
            roomLampOn = p[Keys.ROOM_LAMP] ?: true,
            roomPlantVisible = p[Keys.ROOM_PLANT] ?: true,
            roomSpeakerVisible = p[Keys.ROOM_SPEAKER] ?: true,
            xpTotal = p[Keys.XP_TOTAL] ?: 0,
            ludoWins = p[Keys.LUDO_WINS] ?: 0,
            ludoBlueActive = p[Keys.LUDO_BLUE] ?: false,
            ludoGreenActive = p[Keys.LUDO_GREEN] ?: false,
            prayerCityName = p[Keys.PRAYER_CITY] ?: "القاهرة",
            prayerLat = p[Keys.PRAYER_LAT] ?: 30.0444,
            prayerLng = p[Keys.PRAYER_LNG] ?: 31.2357,
            prayerMethod = p[Keys.PRAYER_METHOD] ?: "EGYPT",
            prayerRemindersEnabled = p[Keys.PRAYER_REMINDERS] ?: true,
            adhanAudioUri = p[Keys.ADHAN_URI] ?: "",
        )
    }

    suspend fun setArabic(enabled: Boolean) = context.dataStore.edit { it[Keys.IS_ARABIC] = enabled }
    suspend fun setAiEngine(mode: AiEngineMode) = context.dataStore.edit { it[Keys.AI_ENGINE] = mode.name }
    suspend fun setOpenAiConfig(url: String, token: String) = context.dataStore.edit {
        it[Keys.OPENAI_URL] = url.trim()
        it[Keys.OPENAI_TOKEN] = token.trim()
    }
    suspend fun setWeatherConfig(url: String, key: String) = context.dataStore.edit {
        it[Keys.WEATHER_URL] = url.trim()
        it[Keys.WEATHER_KEY] = key.trim()
    }
    suspend fun setWakeWord(enabled: Boolean) = context.dataStore.edit { it[Keys.WAKE_WORD] = enabled }
    suspend fun setAutoSpeak(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    suspend fun setBatterySaver(enabled: Boolean) = context.dataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    suspend fun setSoundFx(enabled: Boolean) = context.dataStore.edit { it[Keys.SOUND_FX] = enabled }
    suspend fun setRobotMood(mood: RobotMood) = context.dataStore.edit { it[Keys.ROBOT_MOOD] = mood.name }
    suspend fun setRobotColor(color: RobotColorTheme) = context.dataStore.edit { it[Keys.ROBOT_COLOR] = color.name }
    suspend fun setRobotHat(hat: RobotHat) = context.dataStore.edit { it[Keys.ROBOT_HAT] = hat.name }
    suspend fun setRobotOutfit(outfit: RobotOutfit) = context.dataStore.edit { it[Keys.ROBOT_OUTFIT] = outfit.name }
    suspend fun setRobotGlasses(enabled: Boolean) = context.dataStore.edit { it[Keys.ROBOT_GLASSES] = enabled }
    suspend fun setRoomTheme(theme: RoomTheme) = context.dataStore.edit { it[Keys.ROOM_THEME] = theme.name }
    suspend fun setRoomNight(isNight: Boolean) = context.dataStore.edit { it[Keys.ROOM_NIGHT] = isNight }
    suspend fun setRoomLamp(on: Boolean) = context.dataStore.edit { it[Keys.ROOM_LAMP] = on }
    suspend fun setRoomPlant(visible: Boolean) = context.dataStore.edit { it[Keys.ROOM_PLANT] = visible }
    suspend fun setRoomSpeaker(visible: Boolean) = context.dataStore.edit { it[Keys.ROOM_SPEAKER] = visible }
    suspend fun addXp(delta: Int) = context.dataStore.edit { it[Keys.XP_TOTAL] = (it[Keys.XP_TOTAL] ?: 0) + delta }
    suspend fun incrementLudoWins() = context.dataStore.edit { it[Keys.LUDO_WINS] = (it[Keys.LUDO_WINS] ?: 0) + 1 }
    suspend fun setLudoPlayers(blue: Boolean, green: Boolean) = context.dataStore.edit {
        it[Keys.LUDO_BLUE] = blue
        it[Keys.LUDO_GREEN] = green
    }
    suspend fun setPrayerLocation(city: String, lat: Double, lng: Double) = context.dataStore.edit {
        it[Keys.PRAYER_CITY] = city
        it[Keys.PRAYER_LAT] = lat
        it[Keys.PRAYER_LNG] = lng
    }
    suspend fun setPrayerMethod(method: String) = context.dataStore.edit { it[Keys.PRAYER_METHOD] = method }
    suspend fun setPrayerReminders(enabled: Boolean) = context.dataStore.edit { it[Keys.PRAYER_REMINDERS] = enabled }
    suspend fun setAdhanUri(uri: String) = context.dataStore.edit { it[Keys.ADHAN_URI] = uri }
}
