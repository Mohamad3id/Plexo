package com.example.data.network

import com.example.data.local.MediaItemEntity
import com.example.model.MediaType
import java.util.Locale

object MediaGroupingUtils {
    private val qualityPatterns = listOf(
        Regex("\\b(8k|4320p)\\b", RegexOption.IGNORE_CASE) to "8K UHD",
        Regex("\\b(4k|uhd|2160p)\\b", RegexOption.IGNORE_CASE) to "4K UHD",
        Regex("\\b(fhd|1080p|full\\s*hd)\\b", RegexOption.IGNORE_CASE) to "FHD 1080p",
        Regex("\\b(hd|720p)\\b", RegexOption.IGNORE_CASE) to "HD 720p",
        Regex("\\b(sd|480p|360p)\\b", RegexOption.IGNORE_CASE) to "SD 480p",
        Regex("\\b(hevc|h265|x265)\\b", RegexOption.IGNORE_CASE) to "FHD HEVC",
    )

    private val noiseRegex = Regex(
        """(\[.*?]|\(.*?\)|\b(8k|4320p|4k|uhd|2160p|fhd|1080p|hd|720p|sd|480p|hevc|h265|x265|x264|bluray|web-dl|webrip|multi|dual|sub|dub|ar|en|fr|مترجم|مدبلج|جودة عالية|نسخة)\b)""",
        RegexOption.IGNORE_CASE
    )

    fun extractQuality(title: String, category: String = ""): String {
        val combined = "$title $category"
        for ((regex, label) in qualityPatterns) {
            if (regex.containsMatchIn(combined)) return label
        }
        return "HD 720p"
    }

    fun formatResolutionLabel(width: Int, height: Int): String {
        val major = maxOf(width, height)
        val minor = minOf(width, height)
        return when {
            minor >= 4320 || major >= 7680 -> "8K UHD"
            minor >= 2160 || major >= 3840 -> "4K UHD"
            minor >= 1440 || major >= 2560 -> "2K QHD"
            minor >= 1080 || major >= 1920 -> "1080p FHD"
            minor >= 720 || major >= 1280 -> "720p HD"
            minor >= 480 || major >= 854 -> "480p SD"
            minor > 0 -> "${minor}p SD"
            else -> "HD 720p"
        }
    }

    fun qualityRank(quality: String): Int = when {
        quality.contains("8K", ignoreCase = true) || quality.contains("4320", ignoreCase = true) -> 5
        quality.contains("4K", ignoreCase = true) || quality.contains("UHD", ignoreCase = true) || quality.contains("2160", ignoreCase = true) -> 4
        quality.contains("2K", ignoreCase = true) || quality.contains("QHD", ignoreCase = true) || quality.contains("1440", ignoreCase = true) -> 3
        quality.contains("FHD", ignoreCase = true) || quality.contains("1080", ignoreCase = true) -> 3
        quality.contains("HD", ignoreCase = true) || quality.contains("720", ignoreCase = true) -> 2
        else -> 1
    }

    fun extractAudioLabel(title: String, category: String, isArabicPreferred: Boolean): String {
        val combined = "$title $category".lowercase(Locale.ROOT)
        return when {
            combined.contains("multi") || combined.contains("متعددة") || combined.contains("dual") ->
                if (isArabicPreferred) "متعدد اللغات (عربي / إنجليزي)" else "Multi-Audio (AR / EN)"
            combined.contains("مدبلج") || combined.contains("dub") ->
                if (isArabicPreferred) "مدبلج للعربية" else "Arabic Dubbed"
            combined.contains("مترجم") || combined.contains("sub") ->
                if (isArabicPreferred) "صوت أصلي + ترجمة عربية" else "Original + AR Sub"
            else ->
                if (isArabicPreferred) "صوت أصلي" else "Original Audio"
        }
    }

    fun normalizeGroupKey(title: String): String {
        val cleaned = noiseRegex.replace(title, " ")
            .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase(Locale.ROOT)
        return cleaned.ifBlank { title.trim().lowercase(Locale.ROOT) }
    }

    fun extractYear(title: String, fallbackYear: Int = 2024): Int {
        val match = Regex("\\b(19\\d{2}|20[0-2]\\d)\\b").find(title)
        return match?.value?.toIntOrNull() ?: fallbackYear
    }
}

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(
        content: String,
        serverId: Long,
    ): List<MediaItemEntity> {
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val results = mutableListOf<MediaItemEntity>()
        var currentMeta: String? = null
        var index = 0

        for (line in lines) {
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                currentMeta = line
            } else if (!line.startsWith("#")) {
                val url = line
                val meta = currentMeta
                currentMeta = null

                val attrs = mutableMapOf<String, String>()
                if (meta != null) {
                    attrRegex.findAll(meta).forEach { match ->
                        attrs[match.groupValues[1].lowercase(Locale.ROOT)] = match.groupValues[2]
                    }
                }
                val commaName = meta?.substringAfterLast(',', "")?.trim().orEmpty()
                val rawTitle = attrs["tvg-name"]?.takeIf { it.isNotBlank() }
                    ?: commaName.takeIf { it.isNotBlank() }
                    ?: "Stream #${index + 1}"
                val category = attrs["group-title"]?.takeIf { it.isNotBlank() } ?: "General"
                val logo = attrs["tvg-logo"].orEmpty()
                val type = inferType(url, category, rawTitle)
                val quality = MediaGroupingUtils.extractQuality(rawTitle, category)
                val year = MediaGroupingUtils.extractYear(rawTitle)
                val groupKey = MediaGroupingUtils.normalizeGroupKey(rawTitle)
                val ext = url.substringAfterLast('.', "m3u8").substringBefore('?').take(6)

                results.add(
                    MediaItemEntity(
                        id = "m3u_${serverId}_${index}_${rawTitle.hashCode()}",
                        serverId = serverId,
                        title = rawTitle,
                        originalTitle = rawTitle,
                        groupKey = groupKey,
                        categoryName = category,
                        type = type.name,
                        streamUrl = url,
                        posterUrl = logo,
                        backdropUrl = logo,
                        overview = "Imported from M3U playlist ($category) • $quality",
                        overviewAr = "تم الاستيراد من قائمة M3U ($category) • الجودة: $quality",
                        genresCsv = inferGenresFromCategory(category).joinToString(","),
                        year = year,
                        rating = 7.5,
                        durationMinutes = if (type == MediaType.LIVE) 0 else 115,
                        qualityLabel = quality,
                        audioLanguagesCsv = if (category.contains("multi", true) || category.contains("متعددة")) "ar,en" else "en",
                        subtitleLanguagesCsv = "ar,en",
                        castCsv = "",
                        director = "",
                        addedTimestamp = System.currentTimeMillis() - (index * 1000L),
                        seriesId = if (type == MediaType.SERIES) "m3u_series_${groupKey.hashCode()}" else "",
                        containerExtension = ext,
                        serverOrder = index,
                    )
                )
                index++
            }
        }
        return results
    }

    private fun inferType(url: String, category: String, title: String): MediaType {
        val c = "$category $title".lowercase(Locale.ROOT)
        val u = url.lowercase(Locale.ROOT)
        return when {
            u.contains("/series/") || c.contains("series") || c.contains("مسلسل") ||
                Regex("\\bS\\d{1,2}E\\d{1,2}\\b", RegexOption.IGNORE_CASE).containsMatchIn(title) -> MediaType.SERIES
            u.contains("/movie/") || c.contains("movie") || c.contains("vod") ||
                c.contains("أفلام") || c.contains("افلام") || u.endsWith(".mp4") || u.endsWith(".mkv") -> MediaType.MOVIE
            else -> MediaType.LIVE
        }
    }

    private fun inferGenresFromCategory(category: String): List<String> {
        val c = category.lowercase(Locale.ROOT)
        val genres = mutableListOf<String>()
        if (c.contains("action") || c.contains("أكشن") || c.contains("اكشن")) genres.add("Action")
        if (c.contains("drama") || c.contains("دراما")) genres.add("Drama")
        if (c.contains("horror") || c.contains("رعب")) genres.add("Horror")
        if (c.contains("comedy") || c.contains("كوميديا")) genres.add("Comedy")
        if (c.contains("sci") || c.contains("خيال")) genres.add("Sci-Fi")
        if (c.contains("sport") || c.contains("رياض")) genres.add("Sports")
        if (c.contains("news") || c.contains("أخبار") || c.contains("اخبار")) genres.add("News")
        if (c.contains("kids") || c.contains("أطفال") || c.contains("اطفال")) genres.add("Family")
        if (c.contains("doc") || c.contains("وثائق")) genres.add("Documentary")
        if (genres.isEmpty()) genres.add(category.take(24))
        return genres
    }
}
