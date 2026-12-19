package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class CityPreset(
    val nameAr: String,
    val nameEn: String,
    val lat: Double,
    val lng: Double,
)

data class PrayerSchedule(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val fajrMillis: Long,
    val dhuhrMillis: Long,
    val asrMillis: Long,
    val maghribMillis: Long,
    val ishaMillis: Long,
    val nextPrayerNameAr: String,
    val nextPrayerNameEn: String,
    val nextPrayerTime: String,
    val methodNoteAr: String,
    val methodNoteEn: String,
)

object PrayerTimeCalculator {
    val presetCities = listOf(
        CityPreset("القاهرة", "Cairo", 30.0444, 31.2357),
        CityPreset("الإسكندرية", "Alexandria", 31.2001, 29.9187),
        CityPreset("الجيزة", "Giza", 30.0131, 31.2089),
        CityPreset("المنصورة", "Mansoura", 31.0409, 31.3785),
        CityPreset("الأقصر", "Luxor", 25.6872, 32.6396),
        CityPreset("أسوان", "Aswan", 24.0889, 32.8998),
        CityPreset("مكة المكرمة", "Makkah", 21.3891, 39.8579),
        CityPreset("الرياض", "Riyadh", 24.7136, 46.6753),
        CityPreset("دبي", "Dubai", 25.2048, 55.2708),
        CityPreset("عمّان", "Amman", 31.9539, 35.9106),
    )

    val methods = listOf(
        "EGYPT" to ("الهيئة المصرية العامة للمساحة" to "Egyptian General Authority"),
        "MWL" to ("رابطة العالم الإسلامي" to "Muslim World League"),
        "UMM_AL_QURA" to ("أم القرى (مكة)" to "Umm Al-Qura (Makkah)"),
        "ISNA" to ("ISNA (أمريكا الشمالية)" to "ISNA (North America)"),
    )

    fun calculateToday(
        lat: Double,
        lng: Double,
        method: String,
        calendar: Calendar = Calendar.getInstance(),
        timeZoneHours: Double = TimeZone.getDefault().getOffset(calendar.timeInMillis) / 3_600_000.0,
    ): PrayerSchedule {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val jd = julianDate(year, month, day) - lng / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqt = q / 15.0 - fixHour(ra)

        val dhuhr = fixHour(12.0 + timeZoneHours - lng / 15.0 - eqt)

        val (fajrAngle, ishaAngle, ishaOffsetMin) = when (method) {
            "EGYPT" -> Triple(19.5, 17.5, 0)
            "MWL" -> Triple(18.0, 17.0, 0)
            "UMM_AL_QURA" -> Triple(18.5, 0.0, 90)
            "ISNA" -> Triple(15.0, 15.0, 0)
            else -> Triple(19.5, 17.5, 0)
        }

        val sunrise = dhuhr - hourAngle(lat, decl, 0.833)
        val maghrib = dhuhr + hourAngle(lat, decl, 0.833)
        val fajr = dhuhr - hourAngle(lat, decl, fajrAngle)
        val asr = dhuhr + asrAngle(lat, decl, factor = 1.0) // Shafi'i / Standard
        val isha = if (ishaOffsetMin > 0) maghrib + ishaOffsetMin / 60.0 else dhuhr + hourAngle(lat, decl, ishaAngle)

        val nowMs = calendar.timeInMillis
        val fajrMs = hourToMillis(calendar, fajr)
        val dhuhrMs = hourToMillis(calendar, dhuhr)
        val asrMs = hourToMillis(calendar, asr)
        val maghribMs = hourToMillis(calendar, maghrib)
        val ishaMs = hourToMillis(calendar, isha)

        val slots = listOf(
            Triple(fajrMs, "الفجر" to "Fajr", formatHour(fajr)),
            Triple(dhuhrMs, "الظهر" to "Dhuhr", formatHour(dhuhr)),
            Triple(asrMs, "العصر" to "Asr", formatHour(asr)),
            Triple(maghribMs, "المغرب" to "Maghrib", formatHour(maghrib)),
            Triple(ishaMs, "العشاء" to "Isha", formatHour(isha)),
        )
        val next = slots.firstOrNull { it.first > nowMs } ?: Triple(
            fajrMs + 86_400_000L,
            "الفجر (غداً)" to "Fajr (Tomorrow)",
            formatHour(fajr),
        )

        val methodLabels = methods.firstOrNull { it.first == method }?.second
            ?: ("الهيئة المصرية العامة للمساحة" to "Egyptian General Authority")

        return PrayerSchedule(
            fajr = formatHour(fajr),
            sunrise = formatHour(sunrise),
            dhuhr = formatHour(dhuhr),
            asr = formatHour(asr),
            maghrib = formatHour(maghrib),
            isha = formatHour(isha),
            fajrMillis = fajrMs,
            dhuhrMillis = dhuhrMs,
            asrMillis = asrMs,
            maghribMillis = maghribMs,
            ishaMillis = ishaMs,
            nextPrayerNameAr = next.second.first,
            nextPrayerNameEn = next.second.second,
            nextPrayerTime = next.third,
            methodNoteAr = "حساب فلكي محلي (${methodLabels.first}) • قد يختلف دقيقة أو دقيقتين عن المسجد المحلي.",
            methodNoteEn = "On-device astronomical math (${methodLabels.second}) • may vary by 1-2 min from local mosque.",
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hourAngle(lat: Double, decl: Double, angleDeg: Double): Double {
        val num = -sinDeg(angleDeg) - sinDeg(lat) * sinDeg(decl)
        val den = cosDeg(lat) * cosDeg(decl)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return acosDeg(ratio) / 15.0
    }

    private fun asrAngle(lat: Double, decl: Double, factor: Double): Double {
        val target = -atanDeg(1.0 / (factor + tan(Math.toRadians(kotlin.math.abs(lat - decl)))))
        return hourAngle(lat, decl, target)
    }

    private fun hourToMillis(base: Calendar, hour: Double): Long {
        val normalized = fixHour(hour)
        val h = floor(normalized).toInt()
        val m = floor((normalized - h) * 60.0 + 0.5).toInt()
        return (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, h % 24)
            set(Calendar.MINUTE, m % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun formatHour(hour: Double): String {
        val norm = fixHour(hour)
        val totalMin = floor(norm * 60.0 + 0.5).toInt() % (24 * 60)
        val h24 = totalMin / 60
        val m = totalMin % 60
        val period = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(java.util.Locale.US, "%d:%02d %s", h12, m, period)
    }

    private fun fixAngle(a: Double): Double = (a % 360.0 + 360.0) % 360.0
    private fun fixHour(h: Double): Double = (h % 24.0 + 24.0) % 24.0
    private fun sinDeg(d: Double) = sin(d * PI / 180.0)
    private fun cosDeg(d: Double) = cos(d * PI / 180.0)
    private fun asinDeg(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun acosDeg(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun atanDeg(x: Double) = atan(x) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
}
