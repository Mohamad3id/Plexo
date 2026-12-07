package com.example.data.translation

import com.example.model.MediaItem
import com.example.model.MediaType
import java.util.Locale

data class LocalizedMediaMetadata(
    val title: String,
    val overview: String,
    val genres: List<String>,
    val releaseLabel: String,
    val directorLabel: String,
    val castLabel: String,
    val isUsingCloudAiTranslation: Boolean,
    val noticeMessage: String?,
)

interface MetadataTranslationRepository {
    suspend fun localizeMetadata(item: MediaItem, targetArabic: Boolean): LocalizedMediaMetadata
}

/**
 * Local bilingual metadata translator that converts genres, categories, labels, and
 * generates clean Arabic film/series synopses when server feeds provide only English metadata.
 */
class LocalMetadataTranslator : MetadataTranslationRepository {

    override suspend fun localizeMetadata(item: MediaItem, targetArabic: Boolean): LocalizedMediaMetadata {
        val localizedGenres = translateGenres(item.genres, targetArabic)
        val localizedOverview = buildDisplaySynopsis(item, targetArabic)

        return LocalizedMediaMetadata(
            title = item.title,
            overview = localizedOverview,
            genres = localizedGenres,
            releaseLabel = if (targetArabic) "سنة الإصدار: ${item.year}" else "Release Year: ${item.year}",
            directorLabel = if (targetArabic) "المخرج: ${item.director.ifBlank { "غير محدد" }}" else "Director: ${item.director.ifBlank { "Unknown" }}",
            castLabel = if (targetArabic) "طاقم التمثيل" else "Cast & Stars",
            isUsingCloudAiTranslation = false,
            noticeMessage = null,
        )
    }

    companion object {
        private val genreMapAr = mapOf(
            "action" to "أكشن",
            "drama" to "دراما",
            "horror" to "رعب",
            "sci-fi" to "خيال علمي",
            "science fiction" to "خيال علمي",
            "adventure" to "مغامرة",
            "comedy" to "كوميديا",
            "family" to "عائلي",
            "crime" to "جريمة",
            "documentary" to "وثائقي",
            "sports" to "رياضة",
            "movies" to "أفلام",
            "movie" to "أفلام",
            "series" to "مسلسلات",
            "entertainment" to "ترفيه",
            "news" to "أخبار",
            "kids" to "أطفال",
            "children" to "أطفال",
            "anime" to "أنيمي",
            "animation" to "رسوم متحركة",
            "cartoon" to "كرتون",
            "thriller" to "إثارة",
            "mystery" to "غموض",
            "fantasy" to "فانتازيا",
            "romance" to "رومانسي",
            "war" to "حرب",
            "history" to "تاريخي",
            "biography" to "سيرة ذاتية",
            "music" to "موسيقى",
            "musical" to "موسيقي",
            "western" to "ويسترن",
            "sport" to "رياضة",
            "reality" to "واقعي",
            "talk" to "برامج حوارية",
            "arabic" to "عربي",
            "english" to "أجنبي",
            "foreign" to "أجنبي",
            "hollywood" to "هوليوود",
            "turkish" to "تركي",
            "indian" to "هندي",
            "bollywood" to "بوليوود",
            "asian" to "آسيوي",
            "korean" to "كوري",
            "japanese" to "ياباني",
            "chinese" to "صيني",
            "live" to "بث مباشر",
            "live tv" to "بث مباشر",
            "4k" to "4K فائق الدقة",
        )

        private val phraseTokensAr = listOf(
            "arabic" to "عربي",
            "english" to "أجنبي",
            "foreign" to "أجنبي",
            "turkish" to "تركي",
            "indian" to "هندي",
            "bollywood" to "بوليوود",
            "asian" to "آسيوي",
            "korean" to "كوري",
            "action" to "أكشن",
            "drama" to "دراما",
            "horror" to "رعب",
            "comedy" to "كوميديا",
            "thriller" to "إثارة",
            "romance" to "رومانسي",
            "adventure" to "مغامرة",
            "sci-fi" to "خيال علمي",
            "science fiction" to "خيال علمي",
            "crime" to "جريمة",
            "mystery" to "غموض",
            "fantasy" to "فانتازيا",
            "family" to "عائلي",
            "documentary" to "وثائقي",
            "anime" to "أنيمي",
            "animation" to "رسوم متحركة",
            "kids" to "أطفال",
            "sports" to "رياضة",
            "sport" to "رياضة",
            "movies" to "أفلام",
            "series" to "مسلسلات",
            "new releases" to "أحدث الإضافات",
            "latest" to "الأحدث",
            "multi-audio" to "متعدد اللغات",
            "subtitled" to "مترجم",
            "dubbed" to "مدبلج",
        )

        fun translateGenres(genres: List<String>, targetArabic: Boolean): List<String> {
            return genres.map { g ->
                if (!targetArabic) return@map g
                val trimmed = g.trim()
                val lower = trimmed.lowercase(Locale.ROOT)
                genreMapAr[lower] ?: translateLabel(trimmed, true)
            }
        }

        fun translateLabel(raw: String, targetArabic: Boolean): String {
            val clean = raw.trim()
            if (!targetArabic || clean.isEmpty() || containsArabic(clean)) return clean
            var out = clean
            phraseTokensAr.forEach { (en, ar) ->
                out = out.replace(Regex("\\b${Regex.escape(en)}\\b", RegexOption.IGNORE_CASE), ar)
            }
            return out
        }

        fun buildDisplaySynopsis(item: MediaItem, targetArabic: Boolean): String {
            val localizedGenres = translateGenres(item.genres, targetArabic)
            val raw = if (targetArabic) {
                when {
                    item.overviewAr.isNotBlank() -> item.overviewAr
                    containsArabic(item.overview) -> item.overview
                    else -> buildArabicSummary(item, localizedGenres)
                }
            } else {
                item.overview.ifBlank { item.overviewAr }
            }
            return raw.ifBlank {
                if (targetArabic) "عمل متاح للمشاهدة الآن عبر سيرفرات Plexo بجودة عالية."
                else "Available to stream now on Plexo servers."
            }
        }

        private fun buildArabicSummary(item: MediaItem, arabicGenres: List<String>): String {
            val typeWord = when (item.type) {
                MediaType.MOVIE -> "فيلم"
                MediaType.SERIES -> "مسلسل"
                MediaType.LIVE -> "قناة بث مباشر"
            }
            val genreText = arabicGenres.take(3).joinToString(" و").ifBlank {
                translateLabel(item.categoryName, true).ifBlank { "متنوع" }
            }
            val parts = mutableListOf<String>()
            parts += "$typeWord ${item.title} ضمن تصنيف $genreText"
            if (item.year > 1900) {
                parts += "إصدار عام ${item.year}"
            }
            if (item.durationMinutes > 0) {
                parts += "بمدة ${item.durationMinutes} دقيقة"
            }
            parts += "متوفر بجودة ${item.qualityLabel}"
            if (item.director.isNotBlank()) {
                parts += "من إخراج ${item.director}"
            }
            if (item.cast.isNotEmpty()) {
                parts += "وبمشاركة نخبة من النجوم: ${item.cast.take(3).joinToString("، ")}"
            }
            return parts.joinToString(" • ") + "."
        }

        private fun containsArabic(text: String): Boolean {
            return text.any { ch -> ch in '\u0600'..'\u06FF' }
        }
    }
}
