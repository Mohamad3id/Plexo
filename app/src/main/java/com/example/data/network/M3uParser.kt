package com.example.data.network

import com.example.data.local.EpisodeEntity
import com.example.data.local.MediaItemEntity
import com.example.model.MediaType
import java.util.Locale

object MediaGroupingUtils {
    private val noiseWords = hashSetOf(
        "8k", "4320p", "4k", "uhd", "2160p", "fhd", "1080p", "hd", "720p",
        "sd", "480p", "hevc", "h265", "x265", "x264", "bluray", "web", "dl",
        "webrip", "multi", "dual", "sub", "dub", "dubbed", "subbed",
        "ar", "arb", "ara", "arabic", "en", "eng", "english", "us", "uk",
        "fr", "fra", "fre", "french", "vf", "vff", "vfi", "vostfr", "truefrench",
        "de", "ger", "german", "deutsch", "es", "esp", "spa", "spanish", "latino", "castellano",
        "it", "ita", "italian", "tr", "tur", "turkish", "ru", "rus", "russian",
        "pt", "por", "portuguese", "hi", "hin", "hindi", "nl", "dut", "dutch",
        "pl", "pol", "polish", "kr", "kor", "korean", "jp", "jpn", "japanese",
        "cn", "chi", "chinese", "fa", "per", "persian", "farsi", "ku", "kurdish",
        "مترجم", "مترجمة", "مدبلج", "مدبلجة", "نسخة", "عالية",
        "عربي", "عربية", "فرنسي", "فرنسية", "الماني", "ألماني", "المانية", "ألمانية",
        "اسباني", "إسباني", "ايطالي", "إيطالي", "تركي", "تركية", "روسي", "روسية",
        "هندي", "هندية", "انجليزي", "إنجليزي", "انكليزي", "كوري", "ياباني", "صيني",
    )

    data class DetectedVersionLanguage(
        val code: String,
        val flagEmoji: String,
        val labelAr: String,
        val labelEn: String,
    )

    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit()

    private fun hasWordToken(lower: String, token: String): Boolean {
        val tLen = token.length
        val sLen = lower.length
        var idx = 0
        while (idx <= sLen - tLen) {
            val found = lower.indexOf(token, idx)
            if (found < 0) return false
            val beforeOk = found == 0 || !isWordChar(lower[found - 1])
            val afterPos = found + tLen
            val afterOk = afterPos >= sLen || !isWordChar(lower[afterPos])
            if (beforeOk && afterOk) return true
            idx = found + 1
        }
        return false
    }

    private fun hasQualityHintChar(s: String): Boolean {
        for (i in 0 until s.length) {
            when (s[i]) {
                'k', 'K', 'h', 'H', 's', 'S', 'p', 'P', '2', '3', '4', '7', '8', '0' -> return true
            }
        }
        return false
    }

    fun extractQuality(title: String, category: String = ""): String {
        if (!hasQualityHintChar(title) && (category.isEmpty() || !hasQualityHintChar(category))) {
            return ""
        }
        val combined = if (category.isEmpty()) title else "$title $category"
        val lower = combined.lowercase(Locale.ROOT)
        if (!lower.contains('k') && !lower.contains("hd") && !lower.contains("sd") &&
            !lower.contains('p') && !lower.contains("hevc") && !lower.contains("265")
        ) {
            return ""
        }
        return when {
            hasWordToken(lower, "8k") || hasWordToken(lower, "4320p") -> "8K UHD"
            hasWordToken(lower, "4k") || hasWordToken(lower, "uhd") || hasWordToken(lower, "2160p") -> "4K UHD"
            hasWordToken(lower, "fhd") || hasWordToken(lower, "1080p") ||
                lower.contains("full hd") || lower.contains("full  hd") -> "FHD 1080p"
            hasWordToken(lower, "hd") || hasWordToken(lower, "720p") -> "HD 720p"
            hasWordToken(lower, "sd") || hasWordToken(lower, "480p") || hasWordToken(lower, "360p") -> "SD 480p"
            hasWordToken(lower, "hevc") || hasWordToken(lower, "h265") || hasWordToken(lower, "x265") -> "FHD HEVC"
            else -> ""
        }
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

    fun formatVerifiedPosterResolution(width: Int, height: Int): String {
        val major = maxOf(width, height)
        val minor = minOf(width, height)
        return when {
            minor >= 4320 || major >= 7680 -> "8K • 4320p"
            minor >= 2160 || major >= 3840 -> "4K • 2160p"
            minor >= 1440 || major >= 2560 -> "2K • 1440p"
            minor >= 1080 || major >= 1920 -> "1080p FHD"
            minor >= 720 || major >= 1280 -> "720p HD"
            minor >= 480 || major >= 854 -> "480p SD"
            minor > 0 -> "${minor}p"
            else -> ""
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

    fun detectVersionLanguage(
        title: String,
        category: String = "",
        audioLanguages: List<String> = emptyList(),
    ): DetectedVersionLanguage {
        val combined = "$title $category".lowercase(Locale.ROOT)
        val titleLower = title.lowercase(Locale.ROOT)
        val catLower = category.lowercase(Locale.ROOT)
        val audioCodes = audioLanguages.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()

        fun hasAnyWord(text: String, vararg tokens: String): Boolean =
            tokens.any { hasWordToken(text, it) }

        fun hasAnySub(text: String, vararg subs: String): Boolean =
            subs.any { text.contains(it) }

        return when {
            hasAnyWord(titleLower, "multi", "dual") || hasAnySub(titleLower, "متعدد اللغات", "متعددة اللغات") ||
                hasAnyWord(catLower, "multi", "dual") || hasAnySub(catLower, "متعددة", "متعدد") ->
                DetectedVersionLanguage("MULTI", "🌐", "متعدد اللغات", "Multi-Language")

            hasAnyWord(titleLower, "vf", "vff", "vfi", "vostfr", "truefrench", "french", "fr", "fra", "fre") ||
                hasAnySub(titleLower, "فرنسي", "فرنسية", "fr-", "fr|", "|fr", "[fr]", "(fr)") ||
                hasAnyWord(catLower, "french", "fr", "vf", "vostfr", "truefrench", "fra") ||
                hasAnySub(catLower, "فرنسي", "فرنسية", "fr -", "fr |") ->
                DetectedVersionLanguage("FR", "🇫🇷", "النسخة الفرنسية", "French")

            hasAnyWord(titleLower, "de", "ger", "german", "deutsch") ||
                hasAnySub(titleLower, "الماني", "ألماني", "المانية", "ألمانية", "de-", "de|", "|de", "[de]", "(de)") ||
                hasAnyWord(catLower, "german", "deutsch", "de", "ger") ||
                hasAnySub(catLower, "الماني", "ألماني", "المانية", "de -", "de |") ->
                DetectedVersionLanguage("DE", "🇩🇪", "النسخة الألمانية", "German")

            hasAnyWord(titleLower, "es", "esp", "spa", "spanish", "latino", "castellano") ||
                hasAnySub(titleLower, "اسباني", "إسباني", "اسبانيه", "es-", "es|", "|es", "[es]", "(es)") ||
                hasAnyWord(catLower, "spanish", "es", "esp", "spa", "latino", "castellano") ||
                hasAnySub(catLower, "اسباني", "إسباني") ->
                DetectedVersionLanguage("ES", "🇪🇸", "النسخة الإسبانية", "Spanish")

            hasAnyWord(titleLower, "it", "ita", "italian") ||
                hasAnySub(titleLower, "ايطالي", "إيطالي", "it-", "it|", "|it", "[it]", "(it)") ||
                hasAnyWord(catLower, "italian", "it", "ita") ||
                hasAnySub(catLower, "ايطالي", "إيطالي") ->
                DetectedVersionLanguage("IT", "🇮🇹", "النسخة الإيطالية", "Italian")

            hasAnyWord(titleLower, "tr", "tur", "turkish") ||
                hasAnySub(titleLower, "تركي", "تركية", "tr-", "tr|", "|tr", "[tr]", "(tr)") ||
                hasAnyWord(catLower, "turkish", "tr", "tur") ||
                hasAnySub(catLower, "تركي", "تركية") ->
                DetectedVersionLanguage("TR", "🇹🇷", "النسخة التركية", "Turkish")

            hasAnyWord(titleLower, "ru", "rus", "russian") ||
                hasAnySub(titleLower, "روسي", "روسية", "[ru]", "(ru)") ||
                hasAnyWord(catLower, "russian", "ru", "rus") ||
                hasAnySub(catLower, "روسي", "روسية") ->
                DetectedVersionLanguage("RU", "🇷🇺", "النسخة الروسية", "Russian")

            hasAnyWord(titleLower, "pt", "por", "portuguese", "ptbr", "br") ||
                hasAnySub(titleLower, "برتغالي", "برتغالية", "[pt]", "(pt)") ||
                hasAnyWord(catLower, "portuguese", "pt", "por", "brazil") ||
                hasAnySub(catLower, "برتغالي") ->
                DetectedVersionLanguage("PT", "🇵🇹", "النسخة البرتغالية", "Portuguese")

            hasAnyWord(titleLower, "hi", "hin", "hindi", "bollywood") ||
                hasAnySub(titleLower, "هندي", "هندية", "بوليوود", "[hi]", "(hi)") ||
                hasAnyWord(catLower, "hindi", "hin", "bollywood", "indian") ||
                hasAnySub(catLower, "هندي", "هندية", "بوليوود") ->
                DetectedVersionLanguage("HI", "🇮🇳", "النسخة الهندية", "Hindi")

            hasAnyWord(titleLower, "nl", "dut", "dutch", "netherlands") ||
                hasAnySub(titleLower, "هولندي", "هولندية", "[nl]", "(nl)") ||
                hasAnyWord(catLower, "dutch", "nl", "dut") ||
                hasAnySub(catLower, "هولندي") ->
                DetectedVersionLanguage("NL", "🇳🇱", "النسخة الهولندية", "Dutch")

            hasAnyWord(titleLower, "pl", "pol", "polish") ||
                hasAnySub(titleLower, "بولندي", "بولندية", "[pl]", "(pl)") ||
                hasAnyWord(catLower, "polish", "pl", "pol") ||
                hasAnySub(catLower, "بولندي") ->
                DetectedVersionLanguage("PL", "🇵🇱", "النسخة البولندية", "Polish")

            hasAnyWord(titleLower, "kr", "kor", "korean", "kdrama") ||
                hasAnySub(titleLower, "كوري", "كورية", "[kr]", "(kr)") ||
                hasAnyWord(catLower, "korean", "kr", "kor", "kdrama") ||
                hasAnySub(catLower, "كوري", "كورية") ->
                DetectedVersionLanguage("KO", "🇰🇷", "النسخة الكورية", "Korean")

            hasAnyWord(titleLower, "jp", "jpn", "japanese") ||
                hasAnySub(titleLower, "ياباني", "يابانية", "[jp]", "(jp)") ||
                hasAnyWord(catLower, "japanese", "jp", "jpn") ||
                hasAnySub(catLower, "ياباني", "يابانية") ->
                DetectedVersionLanguage("JA", "🇯🇵", "النسخة اليابانية", "Japanese")

            hasAnyWord(titleLower, "cn", "chi", "chinese", "mandarin") ||
                hasAnySub(titleLower, "صيني", "صينية", "[cn]", "(cn)") ||
                hasAnyWord(catLower, "chinese", "cn", "chi") ||
                hasAnySub(catLower, "صيني", "صينية") ->
                DetectedVersionLanguage("ZH", "🇨🇳", "النسخة الصينية", "Chinese")

            hasAnyWord(titleLower, "fa", "per", "persian", "farsi") ||
                hasAnySub(titleLower, "فارسي", "فارسية", "[fa]", "(fa)") ||
                hasAnyWord(catLower, "persian", "farsi", "fa") ||
                hasAnySub(catLower, "فارسي") ->
                DetectedVersionLanguage("FA", "🇮🇷", "النسخة الفارسية", "Persian")

            hasAnyWord(titleLower, "ar", "arb", "ara", "arabic") ||
                hasAnySub(titleLower, "عربي", "عربية", "مدبلج", "مترجم", "ar-", "ar|", "|ar", "[ar]", "(ar)") ||
                hasAnyWord(catLower, "ar", "arb", "ara", "arabic") ||
                hasAnySub(catLower, "عربي", "عربية", "مدبلج", "مترجم", "ar -", "ar |") ||
                combined.any { it in '\u0600'..'\u06FF' } ->
                DetectedVersionLanguage("AR", "🇸🇦", "النسخة العربية", "Arabic")

            hasAnyWord(titleLower, "en", "eng", "english", "uk", "us") ||
                hasAnySub(titleLower, "انجليزي", "إنجليزي", "انكليزي", "en-", "en|", "|en", "[en]", "(en)") ||
                hasAnyWord(catLower, "english", "eng", "en", "uk", "us", "usa") ||
                hasAnySub(catLower, "انجليزي", "إنجليزي", "اجنبي", "أجنبي") ->
                DetectedVersionLanguage("EN", "🇬🇧", "النسخة الإنجليزية", "English")

            "fr" in audioCodes -> DetectedVersionLanguage("FR", "🇫🇷", "النسخة الفرنسية", "French")
            "de" in audioCodes -> DetectedVersionLanguage("DE", "🇩🇪", "النسخة الألمانية", "German")
            "es" in audioCodes -> DetectedVersionLanguage("ES", "🇪🇸", "النسخة الإسبانية", "Spanish")
            "it" in audioCodes -> DetectedVersionLanguage("IT", "🇮🇹", "النسخة الإيطالية", "Italian")
            "tr" in audioCodes -> DetectedVersionLanguage("TR", "🇹🇷", "النسخة التركية", "Turkish")
            "ar" in audioCodes && "en" !in audioCodes -> DetectedVersionLanguage("AR", "🇸🇦", "النسخة العربية", "Arabic")
            "en" in audioCodes && "ar" !in audioCodes -> DetectedVersionLanguage("EN", "🇬🇧", "النسخة الإنجليزية", "English")
            else -> DetectedVersionLanguage("", "🎬", "النسخة الأصلية", "Original")
        }
    }

    fun normalizePosterKey(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.length < 10) return ""
        return clean
            .substringBefore('?')
            .substringBefore('#')
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .trimEnd('/')
            .lowercase(Locale.ROOT)
    }

    fun extractAudioLabel(title: String, category: String, isArabicPreferred: Boolean): String {
        val combined = "$title $category".lowercase(Locale.ROOT)
        val lang = detectVersionLanguage(title, category)
        val langName = if (isArabicPreferred) lang.labelAr else lang.labelEn
        return when {
            combined.contains("multi") || combined.contains("متعددة") || combined.contains("dual") ->
                if (isArabicPreferred) "متعدد اللغات" else "Multi-Audio"
            combined.contains("مدبلج") || combined.contains("dub") ->
                if (lang.code.isNotEmpty() && lang.code != "AR") {
                    if (isArabicPreferred) "مدبلج • $langName" else "Dubbed • $langName"
                } else {
                    if (isArabicPreferred) "مدبلج للعربية" else "Arabic Dubbed"
                }
            combined.contains("vostfr") ->
                if (isArabicPreferred) "مترجم للفرنسية (VOSTFR)" else "French Sub (VOSTFR)"
            combined.contains("مترجم") || combined.contains("sub") ->
                if (isArabicPreferred) "صوت أصلي + ترجمة" else "Original + Sub"
            lang.code.isNotEmpty() -> langName
            else ->
                if (isArabicPreferred) "صوت أصلي" else "Original Audio"
        }
    }

    private val groupKeyScratch = object : ThreadLocal<Pair<StringBuilder, StringBuilder>>() {
        override fun initialValue(): Pair<StringBuilder, StringBuilder> =
            StringBuilder(64) to StringBuilder(24)
    }

    fun normalizeGroupKey(title: String): String {
        val len = title.length
        if (len == 0) return ""
        val scratch = groupKeyScratch.get()!!
        val out = scratch.first
        val token = scratch.second
        out.setLength(0)
        token.setLength(0)
        var bracketDepth = 0
        var parenDepth = 0

        fun flushToken() {
            if (token.isEmpty()) return
            val tok = token.toString()
            token.setLength(0)
            if (tok == "جودة" || tok in noiseWords) return
            if (out.isNotEmpty()) out.append(' ')
            out.append(tok)
        }

        for (i in 0 until len) {
            val c = title[i]
            when {
                c == '[' -> {
                    flushToken()
                    bracketDepth++
                }
                c == ']' && bracketDepth > 0 -> bracketDepth--
                c == '(' -> {
                    flushToken()
                    parenDepth++
                }
                c == ')' && parenDepth > 0 -> parenDepth--
                bracketDepth > 0 || parenDepth > 0 -> Unit
                c.isLetterOrDigit() -> token.append(c.lowercaseChar())
                else -> flushToken()
            }
        }
        flushToken()
        return if (out.isNotEmpty()) out.toString() else title.trim().lowercase(Locale.ROOT)
    }

    fun extractYear(title: String, fallbackYear: Int = 2024): Int {
        val len = title.length
        if (len < 4 || (!title.contains("19") && !title.contains("20"))) return fallbackYear
        var i = 0
        while (i <= len - 4) {
            val c0 = title[i]
            val c1 = title[i + 1]
            if ((c0 == '1' && c1 == '9') || (c0 == '2' && c1 == '0')) {
                val c2 = title[i + 2]
                val c3 = title[i + 3]
                val c2Valid = if (c0 == '1') c2 in '0'..'9' else c2 in '0'..'2'
                if (c2Valid && c3 in '0'..'9') {
                    val beforeOk = i == 0 || !isWordChar(title[i - 1])
                    val afterIdx = i + 4
                    val afterOk = afterIdx >= len || !isWordChar(title[afterIdx])
                    if (beforeOk && afterOk) {
                        return (c0 - '0') * 1000 + (c1 - '0') * 100 + (c2 - '0') * 10 + (c3 - '0')
                    }
                }
            }
            i++
        }
        return fallbackYear
    }
}

data class M3uParseResult(
    val mediaItems: List<MediaItemEntity>,
    val episodes: List<EpisodeEntity>,
    val totalCount: Int,
)

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val seasonEpisodeRegex = Regex(
        """(?i)(?:^|[\s._\-\[(])s(?:eason)?\s*0?(\d{1,2})\s*[\s._\-]*e(?:p(?:isode)?)?\s*0?(\d{1,3})\b"""
    )
    private val episodeOnlyRegex = Regex(
        """(?i)(?:^|[\s._\-\[(])(?:ep(?:isode)?|ح|حلقة|الحلقة)\s*0?(\d{1,3})\b"""
    )
    private val allowedSchemes = listOf(
        "http://", "https://", "rtmp://", "rtmps://", "rtsp://",
        "udp://", "rtp://", "mms://", "mmsh://", "file://", "content://"
    )

    fun isValidStreamUrl(rawUrl: String): Boolean {
        val clean = sanitizeLine(rawUrl)
        if (clean.isEmpty() || clean.startsWith("<") || clean.startsWith("{") || clean.startsWith("[")) {
            return false
        }
        val lower = clean.lowercase(Locale.ROOT)
        return allowedSchemes.any { lower.startsWith(it) } && !lower.contains(" ")
    }

    private fun sanitizeLine(raw: String): String =
        raw.replace("\uFEFF", "")
            .replace("\u200E", "")
            .replace("\u200F", "")
            .trim()

    private fun extractCommaTitle(metaLine: String): String {
        var inDouble = false
        var inSingle = false
        for (i in metaLine.indices) {
            val ch = metaLine[i]
            when {
                ch == '"' && !inSingle -> inDouble = !inDouble
                ch == '\'' && !inDouble -> inSingle = !inSingle
                ch == ',' && !inDouble && !inSingle -> {
                    return if (i + 1 < metaLine.length) metaLine.substring(i + 1).trim() else ""
                }
            }
        }
        return ""
    }

    private fun extractStreamExtension(url: String, type: MediaType): String {
        val withoutQuery = url.substringBefore('?').substringBefore('#')
        val lastSegment = withoutQuery.substringAfterLast('/', "")
        val dotExt = if ('.' in lastSegment) {
            lastSegment.substringAfterLast('.').trim().lowercase(Locale.ROOT)
        } else ""
        return when {
            dotExt.length in 2..6 && dotExt.all { it.isLetterOrDigit() } -> dotExt
            type == MediaType.LIVE -> "ts"
            else -> "mp4"
        }
    }

    fun parse(
        content: String,
        serverId: Long,
    ): List<MediaItemEntity> {
        val res = parseStream(content.reader().buffered(), serverId)
        return res.mediaItems
    }

    fun parseWithEpisodes(
        content: String,
        serverId: Long,
    ): M3uParseResult = parseStream(content.reader().buffered(), serverId)

    fun parseStream(
        reader: java.io.BufferedReader,
        serverId: Long,
        onEpisodeBatchReady: ((List<EpisodeEntity>) -> Unit)? = null,
        onBatchReady: ((List<MediaItemEntity>) -> Unit)? = null,
    ): M3uParseResult {
        val allResults = if (onBatchReady == null) mutableListOf<MediaItemEntity>() else null
        val chunk = if (onBatchReady != null) ArrayList<MediaItemEntity>(300) else null
        var flushStage = 0

        val seriesParents = LinkedHashMap<String, MediaItemEntity>()
        val seriesEpisodes = ArrayList<EpisodeEntity>(if (onEpisodeBatchReady != null) 1024 else 256)
        val seenEpisodeIds = if (onEpisodeBatchReady == null) HashSet<String>() else null
        val attrs = HashMap<String, String>(16)

        var currentMeta: String? = null
        var currentExtGrp: String? = null
        var index = 0
        var totalEntries = 0
        val baseNow = System.currentTimeMillis()

        fun emitItem(item: MediaItemEntity) {
            totalEntries++
            if (allResults != null) {
                allResults.add(item)
            } else if (chunk != null && onBatchReady != null) {
                chunk.add(item)
                val threshold = when (flushStage) {
                    0 -> 120
                    1 -> 1_500
                    else -> 8_000
                }
                if (chunk.size >= threshold) {
                    if (flushStage < 2) flushStage++
                    onBatchReady(chunk.toList())
                    chunk.clear()
                }
            }
        }

        fun emitEpisode(ep: EpisodeEntity) {
            if (onEpisodeBatchReady != null) {
                seriesEpisodes.add(ep)
                if (seriesEpisodes.size >= 1000) {
                    onEpisodeBatchReady(seriesEpisodes.toList())
                    seriesEpisodes.clear()
                }
            } else if (seenEpisodeIds != null && seenEpisodeIds.add(ep.id)) {
                seriesEpisodes.add(ep)
            }
        }

        reader.useLines { seq ->
            for (rawLine in seq) {
                val line = sanitizeLine(rawLine)
                if (line.isEmpty()) continue

                if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                    currentMeta = line
                    currentExtGrp = null
                } else if (line.startsWith("#EXTGRP:", ignoreCase = true)) {
                    val grp = line.substringAfter(':', "").trim()
                    if (grp.isNotEmpty()) currentExtGrp = grp
                } else if (!line.startsWith("#")) {
                    val meta = currentMeta
                    val extGrp = currentExtGrp
                    currentMeta = null
                    currentExtGrp = null

                    if (!isValidStreamUrl(line)) continue

                    attrs.clear()
                    if (meta != null) {
                        attrRegex.findAll(meta).forEach { match ->
                            val key = match.groupValues[1].lowercase(Locale.ROOT)
                            val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
                            attrs[key] = value
                        }
                    }
                    val commaName = meta?.let { extractCommaTitle(it) }.orEmpty()
                    val rawTitle = (commaName.takeIf { it.isNotBlank() }
                        ?: attrs["tvg-name"]?.takeIf { it.isNotBlank() }
                        ?: "Stream #${index + 1}").take(220)
                    val category = (attrs["group-title"]?.takeIf { it.isNotBlank() }
                        ?: extGrp?.takeIf { it.isNotBlank() }
                        ?: "General").take(120)
                    val logo = attrs["tvg-logo"].orEmpty().trim()
                    val type = inferType(line, category, rawTitle)
                    val quality = MediaGroupingUtils.extractQuality(rawTitle, category)
                    val year = MediaGroupingUtils.extractYear(rawTitle)
                    val ext = extractStreamExtension(line, type)
                    val addedTs = baseNow - (index * 1000L)

                    if (type == MediaType.SERIES) {
                        val seMatch = seasonEpisodeRegex.find(rawTitle)
                        val epOnlyMatch = if (seMatch == null) episodeOnlyRegex.find(rawTitle) else null
                        val seasonNum = seMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val epNum = seMatch?.groupValues?.get(2)?.toIntOrNull()?.coerceAtLeast(1)
                            ?: epOnlyMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1)
                            ?: 1
                        val cleanedSeriesTitle = when {
                            seMatch != null -> rawTitle.removeRange(seMatch.range).trim(' ', '-', '_', '|', ':')
                            epOnlyMatch != null -> rawTitle.removeRange(epOnlyMatch.range).trim(' ', '-', '_', '|', ':')
                            else -> rawTitle
                        }.ifBlank { rawTitle }
                        val seriesGroupKey = MediaGroupingUtils.normalizeGroupKey(cleanedSeriesTitle)
                        val seriesId = "m3u_series_${serverId}_${seriesGroupKey.hashCode()}"

                        if (!seriesParents.containsKey(seriesId)) {
                            seriesParents[seriesId] = MediaItemEntity(
                                id = seriesId,
                                serverId = serverId,
                                title = cleanedSeriesTitle,
                                originalTitle = cleanedSeriesTitle,
                                groupKey = seriesGroupKey,
                                categoryName = category,
                                type = MediaType.SERIES.name,
                                streamUrl = "",
                                posterUrl = logo,
                                backdropUrl = logo,
                                overview = "Imported from M3U playlist ($category) • $quality",
                                overviewAr = "تم الاستيراد من قائمة M3U ($category) • الجودة: $quality",
                                genresCsv = inferGenresFromCategory(category).joinToString(","),
                                year = year,
                                rating = 7.8,
                                durationMinutes = 45,
                                qualityLabel = quality,
                                audioLanguagesCsv = if (category.contains("multi", true) || category.contains("متعددة")) "ar,en" else "en",
                                subtitleLanguagesCsv = "ar,en",
                                castCsv = "",
                                director = "",
                                addedTimestamp = addedTs,
                                seriesId = seriesId,
                                containerExtension = ext,
                                serverOrder = index,
                            )
                        }
                        val epId = "m3u_ep_${serverId}_${seriesId.hashCode()}_s${seasonNum}_e${epNum}_$index"
                        emitEpisode(
                            EpisodeEntity(
                                id = epId,
                                serverId = serverId,
                                seriesId = seriesId,
                                seasonNumber = seasonNum,
                                episodeNumber = epNum,
                                title = rawTitle,
                                overview = category,
                                durationMinutes = 45,
                                streamUrl = line,
                                stillUrl = logo,
                                qualityLabel = quality,
                            )
                        )
                    } else {
                        val groupKey = MediaGroupingUtils.normalizeGroupKey(rawTitle)
                        val entity = MediaItemEntity(
                            id = "m3u_${serverId}_${index}_${rawTitle.hashCode()}",
                            serverId = serverId,
                            title = rawTitle,
                            originalTitle = rawTitle,
                            groupKey = groupKey,
                            categoryName = category,
                            type = type.name,
                            streamUrl = line,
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
                            addedTimestamp = addedTs,
                            seriesId = "",
                            containerExtension = ext,
                            serverOrder = index,
                        )
                        emitItem(entity)
                    }
                    index++
                }
            }
        }

        // Flush grouped series parents and remaining streamed episodes
        for (seriesItem in seriesParents.values) {
            emitItem(seriesItem)
        }
        if (onEpisodeBatchReady != null && seriesEpisodes.isNotEmpty()) {
            onEpisodeBatchReady(seriesEpisodes.toList())
            seriesEpisodes.clear()
        }
        if (chunk != null && onBatchReady != null && chunk.isNotEmpty()) {
            onBatchReady(chunk.toList())
            chunk.clear()
        }

        return M3uParseResult(
            mediaItems = allResults.orEmpty(),
            episodes = if (onEpisodeBatchReady != null) {
                emptyList()
            } else {
                seriesEpisodes.sortedWith(compareBy({ it.seriesId }, { it.seasonNumber }, { it.episodeNumber }, { it.id }))
            },
            totalCount = totalEntries,
        )
    }

    private val vodExtensions = listOf(".mp4", ".mkv", ".avi", ".m4v", ".mov", ".flv", ".wmv", ".webm")
    private val liveExtensions = listOf(".ts", ".m3u8", ".mpd")
    private val liveSchemes = listOf("rtmp://", "rtmps://", "rtsp://", "udp://", "rtp://", "mms://", "mmsh://")
    private val strongLiveTokens = listOf(
        "قنوات", "قناة", "بث مباشر", "مباشر", "راديو",
        "channel", "channels", "live tv", "radio", "bein", "mbc", "osn", "ssc", "rotana", "al jazeera", "sky sports", "fox sports"
    )

    private fun inferType(url: String, category: String, title: String): MediaType {
        val cat = category.lowercase(Locale.ROOT)
        val tit = title.lowercase(Locale.ROOT)
        val u = url.lowercase(Locale.ROOT).substringBefore('?').substringBefore('#')

        // 1. Definitive Xtream / server URL paths never lie
        if (u.contains("/series/")) return MediaType.SERIES
        if (u.contains("/movie/")) return MediaType.MOVIE
        if (u.contains("/live/")) return MediaType.LIVE

        // 2. Definitive VOD container extensions (.mp4, .mkv, .avi, etc.)
        if (vodExtensions.any { u.endsWith(it) }) {
            return if (seasonEpisodeRegex.containsMatchIn(title) ||
                cat.contains("series") || cat.contains("مسلسل") ||
                episodeOnlyRegex.containsMatchIn(title)
            ) {
                MediaType.SERIES
            } else {
                MediaType.MOVIE
            }
        }

        // 3. Definitive live broadcast extensions/protocols (.ts, .m3u8, rtmp, rtsp, udp, etc.)
        // Ensures live channels like "MBC Movies", "OSN Movies", "Fox Movies", "قنوات أفلام" stay in LIVE!
        if (liveExtensions.any { u.endsWith(it) } || liveSchemes.any { u.startsWith(it) }) {
            return MediaType.LIVE
        }

        // 4. Ambiguous/extensionless URLs: strong live-channel markers override movie/series words
        if (strongLiveTokens.any { cat.contains(it) || tit.contains(it) }) {
            return MediaType.LIVE
        }

        // 5. Category-driven classification only for clean VOD/Series folders
        if (cat.contains("series") || cat.contains("مسلسلات") || cat.contains("مسلسل") || cat.contains("tv show")) {
            return MediaType.SERIES
        }
        if (cat.contains("vod") || cat.contains("movie") || cat.contains("film") ||
            cat.contains("cinema") || cat.contains("أفلام") || cat.contains("افلام") ||
            cat.contains("فيلم") || cat.contains("فلم") || cat.contains("سينما")
        ) {
            return MediaType.MOVIE
        }

        // 6. Explicit S01E02 numbering in title indicates an episode
        if (seasonEpisodeRegex.containsMatchIn(title)) {
            return MediaType.SERIES
        }

        return MediaType.LIVE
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
        if (c.contains("kids") || c.contains("أطفال") || c.contains("اطفال") || c.contains("anime") || c.contains("أنيمي") || c.contains("انمي")) genres.add("Family")
        if (c.contains("doc") || c.contains("وثائق")) genres.add("Documentary")
        if (genres.isEmpty()) genres.add(category.take(24))
        return genres
    }
}
