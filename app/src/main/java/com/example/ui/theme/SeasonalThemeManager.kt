package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.PlexoAppTheme
import com.example.model.PlexoProfileMode
import java.util.Calendar
import kotlin.math.floor

enum class SeasonalOccasion(
    val titleAr: String,
    val titleEn: String,
    val greetingAr: String,
    val greetingEn: String,
    val badgeTextAr: String,
    val badgeTextEn: String,
    val emoji: String,
    val isReligious: Boolean,
    val obsidianTint: Color,
    val surfaceTint: Color,
    val elevatedTint: Color,
    val highlightTint: Color,
    val primaryAccent: Color,
    val primaryDarkAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val borderAccent: Color,
    val glowTop: Color,
    val particleColorA: Color,
    val particleColorB: Color,
) {
    NONE(
        titleAr = "التصميم الأساسي",
        titleEn = "Default Look",
        greetingAr = "",
        greetingEn = "",
        badgeTextAr = "",
        badgeTextEn = "",
        emoji = "✨",
        isReligious = false,
        obsidianTint = Color(0xFF03101D),
        surfaceTint = Color(0xFF071F33),
        elevatedTint = Color(0xFF0D304C),
        highlightTint = Color(0xFF15476E),
        primaryAccent = Color(0xFF00B4FF),
        primaryDarkAccent = Color(0xFF0066CC),
        secondaryAccent = Color(0xFF3DF5FF),
        tertiaryAccent = Color(0xFF8C42FF),
        borderAccent = Color(0xFF28B8E6),
        glowTop = Color(0xFF3DF5FF),
        particleColorA = Color.Transparent,
        particleColorB = Color.Transparent,
    ),
    RAMADAN(
        titleAr = "شهر رمضان المبارك",
        titleEn = "Ramadan Kareem",
        greetingAr = "رمضان كريم • مبارك عليكم الشهر",
        greetingEn = "Ramadan Kareem",
        badgeTextAr = "رمضان كريم",
        badgeTextEn = "RAMADAN",
        emoji = "🌙",
        isReligious = true,
        obsidianTint = Color(0xFF08071B),
        surfaceTint = Color(0xFF121034),
        elevatedTint = Color(0xFF1C194B),
        highlightTint = Color(0xFF292466),
        primaryAccent = Color(0xFFF5B841),
        primaryDarkAccent = Color(0xFFC27803),
        secondaryAccent = Color(0xFFFDE68A),
        tertiaryAccent = Color(0xFF8B5CF6),
        borderAccent = Color(0xFFD99B26),
        glowTop = Color(0xFFFDE68A),
        particleColorA = Color(0xFFFCD34D),
        particleColorB = Color(0xFFFB923C),
    ),
    EID_AL_FITR(
        titleAr = "عيد الفطر المبارك",
        titleEn = "Eid al-Fitr",
        greetingAr = "عيد فطر مبارك • كل عام وأنتم بخير",
        greetingEn = "Eid al-Fitr Mubarak",
        badgeTextAr = "عيد فطر مبارك",
        badgeTextEn = "EID MUBARAK",
        emoji = "✨",
        isReligious = true,
        obsidianTint = Color(0xFF041410),
        surfaceTint = Color(0xFF09251E),
        elevatedTint = Color(0xFF0F382E),
        highlightTint = Color(0xFF164D40),
        primaryAccent = Color(0xFF10B981),
        primaryDarkAccent = Color(0xFF047857),
        secondaryAccent = Color(0xFFFBBF24),
        tertiaryAccent = Color(0xFF34D399),
        borderAccent = Color(0xFFFBBF24),
        glowTop = Color(0xFFFDE68A),
        particleColorA = Color(0xFFFBBF24),
        particleColorB = Color(0xFF34D399),
    ),
    EID_AL_ADHA(
        titleAr = "عيد الأضحى المبارك",
        titleEn = "Eid al-Adha",
        greetingAr = "عيد أضحى مبارك • كل عام وأنتم بخير",
        greetingEn = "Eid al-Adha Mubarak",
        badgeTextAr = "عيد أضحى مبارك",
        badgeTextEn = "EID ADHA",
        emoji = "🌟",
        isReligious = true,
        obsidianTint = Color(0xFF091218),
        surfaceTint = Color(0xFF11212B),
        elevatedTint = Color(0xFF1A3240),
        highlightTint = Color(0xFF254557),
        primaryAccent = Color(0xFFF59E0B),
        primaryDarkAccent = Color(0xFFB45309),
        secondaryAccent = Color(0xFF2DD4BF),
        tertiaryAccent = Color(0xFFFDE047),
        borderAccent = Color(0xFFF59E0B),
        glowTop = Color(0xFF2DD4BF),
        particleColorA = Color(0xFFFCD34D),
        particleColorB = Color(0xFF2DD4BF),
    ),
    ISLAMIC_NEW_YEAR(
        titleAr = "رأس السنة الهجرية",
        titleEn = "Islamic New Year",
        greetingAr = "عام هجري سعيد ومبارك",
        greetingEn = "Happy Hijri New Year",
        badgeTextAr = "عام هجري سعيد",
        badgeTextEn = "HIJRI 1448",
        emoji = "🕌",
        isReligious = true,
        obsidianTint = Color(0xFF061020),
        surfaceTint = Color(0xFF0D203B),
        elevatedTint = Color(0xFF163156),
        highlightTint = Color(0xFF1F4270),
        primaryAccent = Color(0xFF2DD4BF),
        primaryDarkAccent = Color(0xFF0F766E),
        secondaryAccent = Color(0xFFFCD34D),
        tertiaryAccent = Color(0xFF60A5FA),
        borderAccent = Color(0xFF2DD4BF),
        glowTop = Color(0xFFFCD34D),
        particleColorA = Color(0xFFFCD34D),
        particleColorB = Color(0xFF5EEAD4),
    ),
    PROPHET_BIRTHDAY(
        titleAr = "المولد النبوي الشريف",
        titleEn = "Mawlid al-Nabi",
        greetingAr = "كل عام وأنتم بخير • ذكرى المولد النبوي",
        greetingEn = "Mawlid al-Nabi Mubarak",
        badgeTextAr = "المولد النبوي",
        badgeTextEn = "MAWLID",
        emoji = "☪️",
        isReligious = true,
        obsidianTint = Color(0xFF051812),
        surfaceTint = Color(0xFF0B2B21),
        elevatedTint = Color(0xFF124031),
        highlightTint = Color(0xFF1A5743),
        primaryAccent = Color(0xFF22C55E),
        primaryDarkAccent = Color(0xFF15803D),
        secondaryAccent = Color(0xFFFACC15),
        tertiaryAccent = Color(0xFF6EE7B7),
        borderAccent = Color(0xFFFACC15),
        glowTop = Color(0xFFFACC15),
        particleColorA = Color(0xFFFDE047),
        particleColorB = Color(0xFF4ADE80),
    ),
    NEW_YEAR(
        titleAr = "رأس السنة الميلادية",
        titleEn = "New Year",
        greetingAr = "سنة ميلادية سعيدة • كل عام وأنتم بخير",
        greetingEn = "Happy New Year",
        badgeTextAr = "عام سعيد",
        badgeTextEn = "NEW YEAR",
        emoji = "🎆",
        isReligious = false,
        obsidianTint = Color(0xFF050819),
        surfaceTint = Color(0xFF0C1432),
        elevatedTint = Color(0xFF15224D),
        highlightTint = Color(0xFF1E326D),
        primaryAccent = Color(0xFFFFD166),
        primaryDarkAccent = Color(0xFFD97706),
        secondaryAccent = Color(0xFF38BDF8),
        tertiaryAccent = Color(0xFFE879F9),
        borderAccent = Color(0xFFFFD166),
        glowTop = Color(0xFFFFE599),
        particleColorA = Color(0xFFFFD166),
        particleColorB = Color(0xFF7DD3FC),
    ),
    CHRISTMAS(
        titleAr = "موسم الأعياد والشتاء",
        titleEn = "Festive Holidays",
        greetingAr = "موسم أعياد سعيد ومبهج",
        greetingEn = "Happy Holidays",
        badgeTextAr = "موسم الأعياد",
        badgeTextEn = "HOLIDAYS",
        emoji = "🎄",
        isReligious = false,
        obsidianTint = Color(0xFF0F0911),
        surfaceTint = Color(0xFF1C121D),
        elevatedTint = Color(0xFF2B1C28),
        highlightTint = Color(0xFF3D2736),
        primaryAccent = Color(0xFFE11D48),
        primaryDarkAccent = Color(0xFF9F1239),
        secondaryAccent = Color(0xFFFDE047),
        tertiaryAccent = Color(0xFF10B981),
        borderAccent = Color(0xFF10B981),
        glowTop = Color(0xFFFDE047),
        particleColorA = Color(0xFFF8FAFC),
        particleColorB = Color(0xFFFDE047),
    ),
    WINTER(
        titleAr = "فصل الشتاء",
        titleEn = "Winter",
        greetingAr = "أجواء الشتاء السينمائية",
        greetingEn = "Winter Cinema",
        badgeTextAr = "شتاء",
        badgeTextEn = "WINTER",
        emoji = "❄️",
        isReligious = false,
        obsidianTint = Color(0xFF05111F),
        surfaceTint = Color(0xFF0B223A),
        elevatedTint = Color(0xFF123456),
        highlightTint = Color(0xFF1B4A78),
        primaryAccent = Color(0xFF38BDF8),
        primaryDarkAccent = Color(0xFF0284C7),
        secondaryAccent = Color(0xFFCCFBF1),
        tertiaryAccent = Color(0xFF818CF8),
        borderAccent = Color(0xFF7DD3FC),
        glowTop = Color(0xFFBAE6FD),
        particleColorA = Color(0xFFE0F2FE),
        particleColorB = Color(0xFF7DD3FC),
    ),
    SPRING(
        titleAr = "فصل الربيع",
        titleEn = "Spring",
        greetingAr = "إطلالة الربيع المشرقة",
        greetingEn = "Spring Bloom",
        badgeTextAr = "ربيع",
        badgeTextEn = "SPRING",
        emoji = "🌸",
        isReligious = false,
        obsidianTint = Color(0xFF0A1416),
        surfaceTint = Color(0xFF132527),
        elevatedTint = Color(0xFF1D383A),
        highlightTint = Color(0xFF284C4E),
        primaryAccent = Color(0xFFF472B6),
        primaryDarkAccent = Color(0xFFDB2777),
        secondaryAccent = Color(0xFF34D399),
        tertiaryAccent = Color(0xFFFDE68A),
        borderAccent = Color(0xFFF472B6),
        glowTop = Color(0xFFF9A8D4),
        particleColorA = Color(0xFFFBCFE8),
        particleColorB = Color(0xFF6EE7B7),
    ),
    SUMMER(
        titleAr = "فصل الصيف",
        titleEn = "Summer",
        greetingAr = "صيف مشمس ومشاهدة بلا حدود",
        greetingEn = "Summer Vibes",
        badgeTextAr = "صيف",
        badgeTextEn = "SUMMER",
        emoji = "☀️",
        isReligious = false,
        obsidianTint = Color(0xFF041421),
        surfaceTint = Color(0xFF09263C),
        elevatedTint = Color(0xFF0F3B58),
        highlightTint = Color(0xFF185175),
        primaryAccent = Color(0xFFF59E0B),
        primaryDarkAccent = Color(0xFFD97706),
        secondaryAccent = Color(0xFF22D3EE),
        tertiaryAccent = Color(0xFFFDE047),
        borderAccent = Color(0xFF22D3EE),
        glowTop = Color(0xFFFDE047),
        particleColorA = Color(0xFFFDE047),
        particleColorB = Color(0xFF67E8F9),
    ),
    AUTUMN(
        titleAr = "فصل الخريف",
        titleEn = "Autumn",
        greetingAr = "دفء الخريف وليالي السينما",
        greetingEn = "Autumn Nights",
        badgeTextAr = "خريف",
        badgeTextEn = "AUTUMN",
        emoji = "🍂",
        isReligious = false,
        obsidianTint = Color(0xFF150C07),
        surfaceTint = Color(0xFF26160D),
        elevatedTint = Color(0xFF3A2214),
        highlightTint = Color(0xFF52301B),
        primaryAccent = Color(0xFFEA580C),
        primaryDarkAccent = Color(0xFFC2410C),
        secondaryAccent = Color(0xFFFBBF24),
        tertiaryAccent = Color(0xFFFB7185),
        borderAccent = Color(0xFFF59E0B),
        glowTop = Color(0xFFFBBF24),
        particleColorA = Color(0xFFFB923C),
        particleColorB = Color(0xFFFBBF24),
    );

    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun greeting(isArabic: Boolean): String = if (isArabic) greetingAr else greetingEn
    fun badgeText(isArabic: Boolean): String = if (isArabic) badgeTextAr else badgeTextEn

    fun logoBorderBrush(): Brush = Brush.linearGradient(
        listOf(glowTop, primaryAccent, secondaryAccent, tertiaryAccent)
    )
}

/**
 * Pure Hijri (Islamic) calendar date (month 1..12, day 1..30).
 */
data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int,
)

object SeasonalThemeManager {
    const val MODE_AUTO = "AUTO"
    const val MODE_OFF = "OFF"

    /**
     * Converts a Gregorian date (year, month 1..12, day 1..31) into an approximate
     * tabular Islamic/Hijri date using the standard Kuwaiti algorithm (API 24+ & JVM safe).
     */
    fun gregorianToHijri(gYear: Int, gMonth: Int, gDay: Int): HijriDate {
        val m = if (gMonth <= 2) gMonth + 12 else gMonth
        val y = if (gMonth <= 2) gYear - 1 else gYear
        val a = y / 100
        val b = 2 - a + a / 4
        val jd = floor(365.25 * (y + 4716)).toLong() +
            floor(30.6001 * (m + 1)).toLong() +
            gDay + b - 1524L

        val l = jd - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l2 = l - 10631L * n + 354L
        val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) +
            (l2 / 5670L) * ((43L * l2) / 15238L)
        val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l3) / 709L).toInt().coerceIn(1, 12)
        val hDay = (l3 - (709L * hMonth) / 24L).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()
        return HijriDate(hYear, hMonth, hDay)
    }

    /**
     * Resolves the active seasonal or religious occasion for a given Gregorian date
     * (month is 1..12, day is 1..31). Priority: Religious holidays -> New Year / Holidays -> Season.
     */
    fun detectOccasion(gYear: Int, gMonth: Int, gDay: Int): SeasonalOccasion {
        val hijri = gregorianToHijri(gYear, gMonth, gDay)
        // 1. Major Islamic religious occasions
        when {
            hijri.month == 9 -> return SeasonalOccasion.RAMADAN
            hijri.month == 10 && hijri.day in 1..5 -> return SeasonalOccasion.EID_AL_FITR
            hijri.month == 12 && hijri.day in 8..14 -> return SeasonalOccasion.EID_AL_ADHA
            hijri.month == 1 && hijri.day in 1..3 -> return SeasonalOccasion.ISLAMIC_NEW_YEAR
            hijri.month == 3 && hijri.day in 11..13 -> return SeasonalOccasion.PROPHET_BIRTHDAY
        }

        // 2. Gregorian New Year & Festive Holiday season
        if ((gMonth == 12 && gDay >= 28) || (gMonth == 1 && gDay <= 4)) {
            return SeasonalOccasion.NEW_YEAR
        }
        if (gMonth == 12 && gDay in 18..27) {
            return SeasonalOccasion.CHRISTMAS
        }

        // 3. Astronomical/Meteorological seasons
        return when (gMonth) {
            12, 1, 2 -> SeasonalOccasion.WINTER
            3, 4, 5 -> SeasonalOccasion.SPRING
            6, 7, 8 -> SeasonalOccasion.SUMMER
            else -> SeasonalOccasion.AUTUMN
        }
    }

    fun detectCurrentOccasion(nowMs: Long = System.currentTimeMillis()): SeasonalOccasion {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return detectOccasion(
            gYear = cal.get(Calendar.YEAR),
            gMonth = cal.get(Calendar.MONTH) + 1,
            gDay = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * Resolves the effective [SeasonalOccasion] from the persisted setting string:
     * `"AUTO"` -> current date's occasion, `"OFF"` -> [SeasonalOccasion.NONE],
     * or an explicit enum name for live preview / pinning.
     */
    fun resolveActiveOccasion(
        settingValue: String,
        nowMs: Long = System.currentTimeMillis(),
    ): SeasonalOccasion {
        val clean = settingValue.trim().uppercase()
        return when (clean) {
            "", MODE_AUTO -> detectCurrentOccasion(nowMs)
            MODE_OFF, "NONE" -> SeasonalOccasion.NONE
            else -> SeasonalOccasion.entries.firstOrNull { it.name == clean }
                ?: detectCurrentOccasion(nowMs)
        }
    }

    /**
     * Applies the active occasion's colors smoothly onto the base [PlexoThemeSpec]
     * while preserving navigation placement, card shapes, and special Kids/Sports identities.
     */
    fun applyOccasionToTheme(
        base: PlexoThemeSpec,
        occasion: SeasonalOccasion,
        profileMode: PlexoProfileMode = PlexoProfileMode.ORIGINAL,
    ): PlexoThemeSpec {
        if (occasion == SeasonalOccasion.NONE) return base
        // Kids and Sports keep their signature base palette, while still showing the festive logo badge
        if (profileMode == PlexoProfileMode.KIDS || profileMode == PlexoProfileMode.SPORTS) {
            return base.copy(
                brandGlowTop = occasion.glowTop,
                badgeLabel = occasion.badgeTextEn.ifBlank { base.badgeLabel },
            )
        }
        return base.copy(
            obsidianBlack = occasion.obsidianTint,
            midnightSurface = occasion.surfaceTint,
            elevatedSlate = occasion.elevatedTint,
            surfaceHighlight = occasion.highlightTint,
            primary = occasion.primaryAccent,
            primaryDark = occasion.primaryDarkAccent,
            secondary = occasion.secondaryAccent,
            tertiary = occasion.tertiaryAccent,
            borderSubtle = occasion.borderAccent,
            brandGlowTop = occasion.glowTop,
            badgeLabel = occasion.badgeTextEn.ifBlank { base.badgeLabel },
        )
    }
}
