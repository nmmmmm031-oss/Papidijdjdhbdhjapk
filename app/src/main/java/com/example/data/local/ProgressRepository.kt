package com.example.data.local

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProgressRepository(
    private val progressDao: ProgressDao,
    private val prefsRepo: PreferencesRepository,
) {
    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun ensureSeeded() {
        val achievements = listOf(
            AchievementEntity("first_chat", "أول دردشة", "First Chat", "اتكلمت مع مشمش لأول مرة", "Chatted with Mishmish for the first time", 50),
            AchievementEntity("ludo_champ", "بطل الليدو", "Ludo Champion", "كسبت مشمش في ماتش ليدو احترافي", "Defeated Mishmish Pro AI in Ludo", 150),
            AchievementEntity("story_teller", "راوي حكايات", "Storyteller", "أنشأت قصة تفاعلية مع مشمش", "Created an interactive story", 80),
            AchievementEntity("movie_director", "مخرج كرتون", "Cartoon Director", "خططت فيلم كرتون في الستوديو", "Created a cartoon storyboard project", 100),
            AchievementEntity("room_designer", "مهندس ديكور", "Room Designer", "عدّلت أوضة مشمش أو لبسه", "Customized Mishmish's room or outfit", 60),
            AchievementEntity("quiz_master", "عبقري التحديات", "Quiz Master", "خلصت تحدي أسئلة كامل", "Completed a full brain quiz challenge", 100),
            AchievementEntity("assistant_pro", "منظم محترف", "Organized Pro", "سجلت مهمة أو ملاحظة يومية", "Added a daily task or note", 40),
        )
        progressDao.seedAchievements(achievements)

        val day = todayKey()
        val missions = listOf(
            DailyMissionEntity("m_chat_$day", day, "اسأل مشمش سؤال النهارده", "Ask Mishmish a question", 40, target = 1),
            DailyMissionEntity("m_ludo_$day", day, "العب دور في الليدو", "Play a match of Ludo", 50, target = 1),
            DailyMissionEntity("m_story_$day", day, "اقرأ أو اعمل حكاية", "Read or generate a story", 45, target = 1),
            DailyMissionEntity("m_quiz_$day", day, "حل تحدي ذكاء سريع", "Complete a brain quiz", 60, target = 1),
        )
        progressDao.seedMissions(missions)
    }

    suspend fun awardAchievement(code: String) {
        val updated = progressDao.unlockAchievement(code)
        if (updated > 0) {
            val xp = when (code) {
                "ludo_champ" -> 150
                "movie_director", "quiz_master" -> 100
                "story_teller" -> 80
                "room_designer" -> 60
                "first_chat" -> 50
                else -> 40
            }
            prefsRepo.addXp(xp)
        }
    }

    suspend fun progressMission(prefix: String) {
        val id = "${prefix}_${todayKey()}"
        val mission = progressDao.getMission(id) ?: return
        if (mission.completed) return
        val nextProgress = mission.progress + 1
        val done = nextProgress >= mission.target
        progressDao.updateMission(mission.copy(progress = nextProgress, completed = done))
        if (done) prefsRepo.addXp(mission.xpReward)
    }
}
