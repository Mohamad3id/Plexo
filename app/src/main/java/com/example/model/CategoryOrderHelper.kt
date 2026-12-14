package com.example.model

import com.example.data.local.ProfileCategoryConfigEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import java.util.Locale

data class CategoryDisplayConfig(
    val categoryName: String,
    val sortOrder: Int,
    val isHidden: Boolean,
    val itemCount: Int,
)

enum class CatalogSortMode {
    SERVER_ORDER,
    LATEST_ADDED,
    ALPHABETICAL,
    TOP_RATED,
}

enum class CatalogQuickFilter {
    ALL,
    FAVORITES,
    LATEST,
}

object CategoryOrderHelper {

    private val kidsAnimeStrongKeywords = listOf(
        "أطفال", "اطفال", "طفل", "انيمي", "أنيمي", "انمي", "أنمي",
        "انميشن", "أنميشن", "كارتون", "كرتون", "رسوم متحركة", "رسوم", "ديزني", "بيكسار", "سبيستون", "سبيس تون",
        "براعم", "توم وجيري", "نيكلوديون", "ماجد", "كراميش", "طيور الجنة", "سمسم", "تلفزيون جيم", "قناة جيم", "جيم",
        "mbc3", "mbc 3", "cn arabic", "cn arabia", "jeem", "baraem", "nick jr", "baby tv", "boomerang",
        "kids", "kid", "children", "child", "anime", "animation", "animated", "crunchyroll", "studio ghibli",
        "cartoon", "toon", "toons", "disney", "pixar", "spacetoon", "nickelodeon", "dreamworks", "illumination",
        "cartoon network", "junior", "baby", "manga", "shonen", "otaku",
    )

    private val kidsAnimeStrictItemKeywords = listOf(
        "أطفال", "اطفال", "انيمي", "أنيمي", "انمي", "أنمي", "انميشن", "أنميشن",
        "كارتون", "كرتون", "رسوم متحركة", "ديزني", "بيكسار", "سبيستون", "سبيس تون",
        "براعم", "طيور الجنة", "ماجد", "كراميش", "غامبول", "سبونج بوب", "ناروتو", "ون بيس",
        "كونان", "دراغون بول", "بوكيمون", "توم وجيري", "تلفزيون جيم", "قناة جيم",
        "kids", "children", "anime", "animation", "animated", "cartoon", "toon", "toons",
        "disney", "pixar", "spacetoon", "mbc3", "mbc 3", "jeem", "baraem",
        "spongebob", "gumball", "naruto", "one piece", "dragon ball", "pokemon",
        "detective conan", "studio ghibli", "dreamworks", "tom and jerry", "nickelodeon", "nick jr", "crunchyroll",
    )

    private val kidsBlockedKeywords = listOf(
        "رعب", "horror", "جريمة", "crime", "إثارة", "اثارة", "thriller",
        "18+", "+18", "adults", "adult", "للكبار", "سياس", "أخبار", "اخبار",
        "news", "حرب", "war", "مصارع", "wwe", "ufc", "كازينو", "casino", "xxx",
    )

    private val kidsConflictingCategoryKeywords = listOf(
        "أكشن", "اكشن", "action", "دراما", "drama", "عائلي", "عائلة", "family",
        "رعب", "horror", "جريمة", "crime", "رياض", "sport", "وثائق", "documentary",
        "وثائقي", "أخبار", "news", "سياس", "كوميدي", "comedy", "رومانسي", "romance",
    )

    private val sportsStrongKeywords = listOf(
        // Arabic core & spelling variations (normalized with ة->ه & أ/إ/آ->ا)
        "رياض", "رياضه", "رياضي", "رياضيه", "كوره", "كره القدم", "كره السله", "تنس", "التنس",
        "مصارعه", "ملاكمه", "سباق", "فورمولا", "بطوله", "الدوري", "دوري", "كاس", "الكاس", "اولمبي",
        "بي ان سبورت", "بين سبورت", "بي ان ماكس", "بين ماكس", "بي ان اكسترا", "بين اكسترا",
        "السعوديه الرياضيه", "ابوظبي الرياضيه", "ابو ظبي الرياضيه",
        "دبي الرياضيه", "الشارقه الرياضيه", "الكويت الرياضيه", "عمان الرياضيه", "البحرين الرياضيه",
        "المغربيه الرياضيه", "الرابعه الرياضيه", "العراقيه الرياضيه", "الوطنيه الرياضيه",
        "الجزائريه الرياضيه", "التونسيه الرياضيه", "الاردنيه الرياضيه", "الشبابيه",
        "اون تايم سبورت", "اون تايم", "تايم سبورت", "النيل للرياضه", "الملاعب", "ستاد", "المباريات",
        "تود", "ثامانيه", "ثمانيه", "شاهد سبورت", "شاهد رياضه", "اس اس سي", "دوري روشن", "الدوري السعودي",
        "سبورت",
        // English & international sports channels + unspaced IPTV names
        "sport", "sports",
        "bein sport", "beinsport", "bein sports", "beinsports", "bein max", "beinmax",
        "bein xtra", "beinxtra", "bein extra", "bein afcon", "bein hd", "bein 4k",
        "bein 1", "bein 2", "bein 3", "bein 4", "bein 5", "bein 6", "bein 7", "bein 8", "bein 9",
        "bein1", "bein2", "bein3", "bein4", "bein5", "bein6", "bein7", "bein8", "bein9",
        "ssc", "ssc sport", "ssc extra", "tod", "thmanyah", "thamanyah", "shahid sport",
        "ad sports", "adsport", "abu dhabi sport", "dubai sport",
        "alkass", "al kass", "ontime sport", "on time sport", "time sport",
        "sharjah sport", "kuwait sport", "bahrain sport", "oman sport",
        "arriadia", "al maghribia sport", "al rabiaa sport", "al iraqiya sport",
        "sky sport", "skysport", "bt sport", "tnt sport", "espn", "fox sport", "foxsport",
        "dazn", "starzplay sport", "eurosport", "euro sport",
        "arena sport", "arenasport", "supersport", "super sport", "viaplay", "setanta",
        "match tv", "match football", "match premier", "cosmote sport", "nova sport",
        "eleven sport", "movistar sport", "m+ liga", "m+ deportes", "la liga tv", "laligatv",
        "ziggo sport", "canal+ sport", "canal plus sport", "rmc sport", "l'equipe", "lequipe",
        "sportklub", "sport klub", "sport1", "sport 1", "sport2", "sport 2", "sport tv", "sporttv",
        "polsat sport", "digisport", "digi sport", "prima sport", "orange sport", "telekom sport",
        "rts sport", "tvp sport", "cbs sport", "nbc sport", "fs1", "fs2", "tsn", "sportsnet",
        "tudn", "tyc sport", "goltv", "gol tv", "gol play",
        "star sport", "sony ten", "sony sport", "ten sport", "willow", "ptv sport", "a sport",
        "geosuper", "geo super", "optus sport", "stan sport", "kayosport", "kayo sport",
        "premier sport", "laola", "ppv",
        "nba", "nfl", "mlb", "nhl", "ufc", "wwe", "boxing", "wrestling",
        "formula", "f1", "motogp", "racing", "motorsport", "fifa", "uefa", "premier league",
        "la liga", "champions league", "serie a", "bundesliga", "ligue 1", "football", "soccer",
        "basketball", "tennis", "atp", "wta", "golf", "cricket", "athletics", "stadium",
    )

    private val sportsNonSportsChannelExclusions = listOf(
        "bein movies", "bein series", "bein drama", "bein gourmet", "bein box office", "bein lifestyle",
        "بي ان موفيز", "بي ان سيريز", "بي ان دراما",
    )

    private val sportsBlockedAdultKeywords = listOf("18+", "+18", "adults", "adult", "للكبار", "xxx")

    // Tokens that must only match whole words/tokens so short codes like "f1", "kid", "war", "tod" never leak across unrelated words
    private val wordBoundaryKeywords = setOf(
        "f1", "ssc", "nba", "nfl", "mlb", "nhl", "ufc", "wwe", "atp", "wta", "espn", "dazn",
        "fifa", "uefa", "kid", "kids", "child", "toon", "toons", "war", "adult", "adults",
        "news", "sport", "mbc3", "jeem", "جيم", "سباق", "دوري", "كاس", "كأس",
        "tod", "تود", "tsn", "fs1", "fs2", "ppv", "ستاد", "تنس", "سبورت", "willow",
    )

    private data class CompiledKeywordMatcher(
        val substringRegex: Regex?,
        val boundaryRegex: Regex?,
    ) {
        fun matches(text: String, normalizedText: String): Boolean {
            if (text.isEmpty()) return false
            if (substringRegex != null) {
                if (substringRegex.containsMatchIn(text)) return true
                if (normalizedText !== text && substringRegex.containsMatchIn(normalizedText)) return true
            }
            if (boundaryRegex != null) {
                if (boundaryRegex.containsMatchIn(text)) return true
                if (normalizedText !== text && boundaryRegex.containsMatchIn(normalizedText)) return true
            }
            return false
        }
    }

    private fun compileKeywordMatcher(keywords: List<String>): CompiledKeywordMatcher {
        val subs = LinkedHashSet<String>(keywords.size * 2)
        val bounds = LinkedHashSet<String>()
        for (kw in keywords) {
            val norm = normalizeArabicChars(kw)
            if (kw in wordBoundaryKeywords || norm in wordBoundaryKeywords) {
                bounds.add(kw)
                if (norm != kw) bounds.add(norm)
            } else {
                subs.add(kw)
                if (norm != kw) subs.add(norm)
            }
        }
        val subRegex = if (subs.isEmpty()) null else {
            val pattern = subs.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
            Regex(pattern, setOf(RegexOption.IGNORE_CASE))
        }
        val boundRegex = if (bounds.isEmpty()) null else {
            val pattern = "(?<![\\p{L}\\p{N}])(?:" +
                bounds.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } +
                ")(?![\\p{L}\\p{N}])"
            Regex(pattern, setOf(RegexOption.IGNORE_CASE))
        }
        return CompiledKeywordMatcher(subRegex, boundRegex)
    }

    private val kidsBlockedMatcher by lazy { compileKeywordMatcher(kidsBlockedKeywords) }
    private val kidsStrongMatcher by lazy { compileKeywordMatcher(kidsAnimeStrongKeywords) }
    private val kidsConflictingMatcher by lazy { compileKeywordMatcher(kidsConflictingCategoryKeywords) }
    private val kidsStrictMatcher by lazy { compileKeywordMatcher(kidsAnimeStrictItemKeywords) }
    private val sportsAdultBlockedMatcher by lazy { compileKeywordMatcher(sportsBlockedAdultKeywords) }
    private val sportsExclusionMatcher by lazy { compileKeywordMatcher(sportsNonSportsChannelExclusions) }
    private val sportsStrongMatcher by lazy { compileKeywordMatcher(sportsStrongKeywords) }

    private fun normalizeArabicChars(input: String): String {
        if (input.isEmpty()) return input
        var hasArabicSpecial = false
        for (i in input.indices) {
            val ch = input[i]
            if (ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ة' || ch == 'ى' || ch in '\u064B'..'\u065F' || ch == '\u0670') {
                hasArabicSpecial = true
                break
            }
        }
        if (!hasArabicSpecial) return input
        val sb = StringBuilder(input.length)
        for (i in input.indices) {
            when (val ch = input[i]) {
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                in '\u064B'..'\u065F', '\u0670' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun matchesText(text: String, matcher: CompiledKeywordMatcher): Boolean {
        if (text.isEmpty()) return false
        return matcher.matches(text, normalizeArabicChars(text))
    }

    private fun matchesGenres(genres: List<String>, matcher: CompiledKeywordMatcher): Boolean {
        if (genres.isEmpty()) return false
        for (i in genres.indices) {
            val g = genres[i]
            if (g.isNotEmpty() && matchesText(g, matcher)) return true
        }
        return false
    }

    private fun itemMatches(item: MediaItem, matcher: CompiledKeywordMatcher): Boolean {
        return matchesText(item.categoryName, matcher) ||
            matchesText(item.title, matcher) ||
            (item.originalTitle.isNotEmpty() && item.originalTitle != item.title && matchesText(item.originalTitle, matcher)) ||
            matchesGenres(item.genres, matcher)
    }

    private data class CachedCategoryClassification(
        val kidsBlocked: Boolean,
        val kidsStrong: Boolean,
        val kidsConflicting: Boolean,
        val kidsStrict: Boolean,
        val sportsAdultBlocked: Boolean,
        val sportsNonSportsExcluded: Boolean,
        val sportsStrong: Boolean,
    )

    private data class CachedGenreClassification(
        val kidsBlocked: Boolean,
        val kidsStrict: Boolean,
        val sportsAdultBlocked: Boolean,
        val sportsNonSportsExcluded: Boolean,
        val sportsStrong: Boolean,
    )

    private fun classifyCategory(category: String): CachedCategoryClassification {
        val norm = normalizeArabicChars(category)
        return CachedCategoryClassification(
            kidsBlocked = kidsBlockedMatcher.matches(category, norm),
            kidsStrong = kidsStrongMatcher.matches(category, norm),
            kidsConflicting = kidsConflictingMatcher.matches(category, norm),
            kidsStrict = kidsStrictMatcher.matches(category, norm),
            sportsAdultBlocked = sportsAdultBlockedMatcher.matches(category, norm),
            sportsNonSportsExcluded = sportsExclusionMatcher.matches(category, norm),
            sportsStrong = sportsStrongMatcher.matches(category, norm),
        )
    }

    private fun classifyGenres(genres: List<String>): CachedGenreClassification {
        return CachedGenreClassification(
            kidsBlocked = matchesGenres(genres, kidsBlockedMatcher),
            kidsStrict = matchesGenres(genres, kidsStrictMatcher),
            sportsAdultBlocked = matchesGenres(genres, sportsAdultBlockedMatcher),
            sportsNonSportsExcluded = matchesGenres(genres, sportsExclusionMatcher),
            sportsStrong = matchesGenres(genres, sportsStrongMatcher),
        )
    }

    fun isKidsAndAnimeItem(item: MediaItem): Boolean {
        if (itemMatches(item, kidsBlockedMatcher)) {
            return false
        }
        // Strictly exclude Sports items/channels from Kids & Anime mode so modes never overlap
        if (itemMatches(item, sportsStrongMatcher)) {
            return false
        }

        // Strict bouquet/category check: match Kids / Anime / Animation / Cartoon categories immediately.
        val catTrimmed = item.categoryName.trim()
        if (catTrimmed.isNotEmpty() && matchesText(catTrimmed, kidsStrongMatcher)) {
            return true
        }

        // If category exists and is an explicit adult/other genre bucket (e.g., Family Drama, Action, Horror), keep blocked.
        if (catTrimmed.isNotEmpty() && matchesText(catTrimmed, kidsConflictingMatcher)) {
            return false
        }

        // Catch Kids & Anime channels/movies/series inside general or unnamed buckets (e.g., "VIP", "أجنبي", "").
        return matchesGenres(item.genres, kidsStrictMatcher) ||
            matchesText(item.title, kidsStrictMatcher) ||
            (item.originalTitle.isNotEmpty() && item.originalTitle != item.title && matchesText(item.originalTitle, kidsStrictMatcher))
    }

    fun isSportsItem(item: MediaItem): Boolean {
        if (itemMatches(item, sportsAdultBlockedMatcher)) {
            return false
        }
        if (item.type == MediaType.LIVE && itemMatches(item, sportsExclusionMatcher)) {
            return false
        }
        // Strictly exclude Kids & Anime channels, cartoons, and anime so Kids content never enters Sports mode
        if (itemMatches(item, kidsStrictMatcher) ||
            matchesText(item.categoryName, kidsStrongMatcher)
        ) {
            return false
        }

        return itemMatches(item, sportsStrongMatcher)
    }

    private fun isKidsAndAnimeFast(
        item: MediaItem,
        catFlags: CachedCategoryClassification,
        genreFlags: CachedGenreClassification,
        normTitle: String,
        normOriginal: String,
    ): Boolean {
        if (catFlags.kidsBlocked || genreFlags.kidsBlocked ||
            kidsBlockedMatcher.matches(item.title, normTitle) ||
            (normOriginal.isNotEmpty() && kidsBlockedMatcher.matches(item.originalTitle, normOriginal))
        ) {
            return false
        }
        if (catFlags.sportsStrong || genreFlags.sportsStrong ||
            sportsStrongMatcher.matches(item.title, normTitle) ||
            (normOriginal.isNotEmpty() && sportsStrongMatcher.matches(item.originalTitle, normOriginal))
        ) {
            return false
        }
        if (catFlags.kidsStrong) return true
        if (catFlags.kidsConflicting) return false
        return genreFlags.kidsStrict ||
            kidsStrictMatcher.matches(item.title, normTitle) ||
            (normOriginal.isNotEmpty() && kidsStrictMatcher.matches(item.originalTitle, normOriginal))
    }

    private fun isSportsFast(
        item: MediaItem,
        catFlags: CachedCategoryClassification,
        genreFlags: CachedGenreClassification,
        normTitle: String,
        normOriginal: String,
    ): Boolean {
        if (catFlags.sportsAdultBlocked || genreFlags.sportsAdultBlocked ||
            sportsAdultBlockedMatcher.matches(item.title, normTitle) ||
            (normOriginal.isNotEmpty() && sportsAdultBlockedMatcher.matches(item.originalTitle, normOriginal))
        ) {
            return false
        }
        if (item.type == MediaType.LIVE && (
                catFlags.sportsNonSportsExcluded || genreFlags.sportsNonSportsExcluded ||
                    sportsExclusionMatcher.matches(item.title, normTitle) ||
                    (normOriginal.isNotEmpty() && sportsExclusionMatcher.matches(item.originalTitle, normOriginal))
                )
        ) {
            return false
        }
        if (catFlags.kidsStrong || catFlags.kidsStrict || genreFlags.kidsStrict ||
            kidsStrictMatcher.matches(item.title, normTitle) ||
            (normOriginal.isNotEmpty() && kidsStrictMatcher.matches(item.originalTitle, normOriginal))
        ) {
            return false
        }
        return catFlags.sportsStrong || genreFlags.sportsStrong ||
            sportsStrongMatcher.matches(item.title, normTitle) ||
            (normOriginal.isNotEmpty() && sportsStrongMatcher.matches(item.originalTitle, normOriginal))
    }

    fun parseCustomCategoriesCsv(csv: String): Set<String> {
        if (csv.isBlank()) return emptySet()
        return csv.split('|')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun encodeCustomCategoriesCsv(categories: Collection<String>): String {
        return categories
            .asSequence()
            .map { it.trim().replace("|", " ") }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("|")
    }

    fun resolveProfileMode(profile: UserProfileEntity?): PlexoProfileMode {
        if (profile == null) return PlexoProfileMode.ORIGINAL
        return PlexoProfileMode.resolve(profile.profileMode, profile.isKidsMode)
    }

    private fun filterWithModeFast(
        catalog: List<MediaItem>,
        isKids: Boolean,
        customPredicate: ((MediaItem) -> Boolean)? = null,
    ): List<MediaItem> {
        if (catalog.isEmpty()) return catalog
        val catCache = HashMap<String, CachedCategoryClassification>(256)
        val genreCache = HashMap<List<String>, CachedGenreClassification>(128)
        val out = ArrayList<MediaItem>(catalog.size / 6 + 64)
        for (i in catalog.indices) {
            val item = catalog[i]
            if (customPredicate != null && customPredicate(item)) {
                out.add(item)
                continue
            }
            val catTrimmed = item.categoryName.trim()
            val catFlags = catCache.getOrPut(catTrimmed) { classifyCategory(catTrimmed) }
            val genreFlags = genreCache.getOrPut(item.genres) { classifyGenres(item.genres) }
            val normTitle = normalizeArabicChars(item.title)
            val normOrig = if (item.originalTitle.isNotEmpty() && item.originalTitle != item.title) {
                normalizeArabicChars(item.originalTitle)
            } else {
                ""
            }
            val matched = if (isKids) {
                isKidsAndAnimeFast(item, catFlags, genreFlags, normTitle, normOrig)
            } else {
                isSportsFast(item, catFlags, genreFlags, normTitle, normOrig)
            }
            if (matched) out.add(item)
        }
        return out
    }

    fun filterForKidsProfile(
        catalog: List<MediaItem>,
        isKidsMode: Boolean,
    ): List<MediaItem> {
        if (!isKidsMode) return catalog
        return filterWithModeFast(catalog, isKids = true)
    }

    fun filterForSportsProfile(
        catalog: List<MediaItem>,
        isSportsMode: Boolean,
    ): List<MediaItem> {
        if (!isSportsMode) return catalog
        return filterWithModeFast(catalog, isKids = false)
    }

    fun filterForProfile(
        catalog: List<MediaItem>,
        profile: UserProfileEntity?,
    ): List<MediaItem> {
        if (profile == null || catalog.isEmpty()) return catalog
        val liveSet = parseCustomCategoriesCsv(profile.customLiveCategoriesCsv)
        val movieSet = parseCustomCategoriesCsv(profile.customMovieCategoriesCsv)
        val seriesSet = parseCustomCategoriesCsv(profile.customSeriesCategoriesCsv)
        val channelIdSet = parseCustomCategoriesCsv(profile.customChannelIdsCsv)
        val hasCustomOverrides = liveSet.isNotEmpty() || movieSet.isNotEmpty() || seriesSet.isNotEmpty() || channelIdSet.isNotEmpty()

        fun matchesCustomSelection(item: MediaItem): Boolean {
            if (item.id in channelIdSet) return true
            val cat = item.categoryName.trim()
            return when (item.type) {
                MediaType.LIVE -> cat in liveSet
                MediaType.MOVIE -> cat in movieSet
                MediaType.SERIES -> cat in seriesSet
            }
        }

        return when (resolveProfileMode(profile)) {
            PlexoProfileMode.ORIGINAL -> {
                if (!hasCustomOverrides) catalog else catalog.filter { matchesCustomSelection(it) }
            }
            PlexoProfileMode.KIDS -> {
                filterWithModeFast(
                    catalog = catalog,
                    isKids = true,
                    customPredicate = if (hasCustomOverrides) ::matchesCustomSelection else null,
                )
            }
            PlexoProfileMode.SPORTS -> {
                filterWithModeFast(
                    catalog = catalog,
                    isKids = false,
                    customPredicate = if (hasCustomOverrides) ::matchesCustomSelection else null,
                )
            }
            PlexoProfileMode.CUSTOM -> {
                if (!hasCustomOverrides) catalog else catalog.filter { matchesCustomSelection(it) }
            }
        }
    }

    private val arabicKeywords = listOf("عرب", "عربي", "مصري", "خليجي", "سوري", "لبناني", "شامي", "مغربي", "arabic", "arab", "egypt", "khaleeji", "rotana", "mbc", "shahid")
    private val asianKeywords = listOf("آسي", "اسيوي", "كوري", "ياباني", "صيني", "تايلندي", "asian", "korea", "korean", "kdrama", "japan", "japanese", "china", "chinese", "anime")
    private val indianKeywords = listOf("هند", "هندي", "بوليود", "بوليوود", "indian", "india", "hindi", "bollywood", "tamil", "telugu")
    private val turkishKeywords = listOf("ترك", "تركي", "مدبلج", "turkish", "turkey", "turk")

    fun detectOrigin(item: MediaItem): OriginRegion {
        val hay = "${item.categoryName} ${item.title} ${item.originalTitle} ${item.genres.joinToString(" ")} ${item.audioLanguages.joinToString(" ")}".lowercase(Locale.ROOT)
        return when {
            arabicKeywords.any { hay.contains(it) } || item.title.any { it in '\u0600'..'\u06FF' } -> OriginRegion.ARABIC
            indianKeywords.any { hay.contains(it) } -> OriginRegion.INDIAN
            asianKeywords.any { hay.contains(it) } -> OriginRegion.ASIAN
            turkishKeywords.any { hay.contains(it) } -> OriginRegion.TURKISH
            else -> OriginRegion.FOREIGN
        }
    }

    fun matchesOrigin(item: MediaItem, origin: OriginRegion): Boolean {
        if (origin == OriginRegion.ALL) return true
        val hay = "${item.categoryName} ${item.title} ${item.originalTitle} ${item.genres.joinToString(" ")} ${item.audioLanguages.joinToString(" ")}".lowercase(Locale.ROOT)
        return when (origin) {
            OriginRegion.ALL -> true
            OriginRegion.ARABIC -> arabicKeywords.any { hay.contains(it) } || item.title.any { it in '\u0600'..'\u06FF' }
            OriginRegion.ASIAN -> asianKeywords.any { hay.contains(it) }
            OriginRegion.INDIAN -> indianKeywords.any { hay.contains(it) }
            OriginRegion.TURKISH -> turkishKeywords.any { hay.contains(it) }
            OriginRegion.FOREIGN -> !arabicKeywords.any { hay.contains(it) } &&
                !asianKeywords.any { hay.contains(it) } &&
                !indianKeywords.any { hay.contains(it) } &&
                !turkishKeywords.any { hay.contains(it) } ||
                hay.contains("english") || hay.contains("foreign") || hay.contains("أجنبي") || hay.contains("اجنبي") || hay.contains("hollywood") || hay.contains("usa")
        }
    }

    private val genreKeywordMap: Map<String, List<String>> = mapOf(
        "drama" to listOf("drama", "dramatic", "دراما", "درامي", "تراجيد", "اجتماعي", "tragedy"),
        "horror" to listOf("horror", "scary", "slasher", "رعب", "مرعب", "مخيف"),
        "action" to listOf("action", "أكشن", "اكشن", "أكشين", "حركة", "قتال", "معارك", "إثارة وقتال"),
        "sci-fi" to listOf("sci-fi", "scifi", "sci fi", "science fiction", "خيال علمي", "الخيال العلمي", "فضاء"),
        "comedy" to listOf("comedy", "comic", "funny", "كوميديا", "كوميدي", "كوميد", "ساخر"),
        "adventure" to listOf("adventure", "مغامرة", "مغامرات", "مغامر"),
        "crime" to listOf("crime", "criminal", "detective", "gangster", "جريمة", "جرائم", "مافيا", "عصابات", "بوليسي"),
        "romance" to listOf("romance", "romantic", "love", "رومانسي", "رومانسية", "رومانس", "حب"),
        "family" to listOf("family", "عائلي", "عائلة", "اسري", "أسري"),
        "documentary" to listOf("documentary", "docu", "وثائقي", "وثائقية", "وثائقيات"),
        "kids" to listOf("kids", "kid", "children", "child", "أطفال", "اطفال", "طفل", "كرتون", "cartoon"),
        "anime" to listOf("anime", "animation", "animated", "أنيمي", "انيمي", "أنمي", "انمي", "رسوم متحركة"),
        "thriller" to listOf("thriller", "suspense", "mystery", "إثارة", "اثارة", "تشويق", "غموض"),
    )

    fun matchesGenre(item: MediaItem, genreFilter: String): Boolean {
        val clean = genreFilter.trim()
        if (clean.isEmpty() || clean.equals("ALL", ignoreCase = true)) return true
        val normalizedKey = clean.lowercase(Locale.ROOT)
        val synonyms = genreKeywordMap[normalizedKey] ?: listOf(normalizedKey)
        val hay = (
            item.genres +
                item.categoryName +
                item.genres.flatMap { g ->
                    val gl = g.trim().lowercase(Locale.ROOT)
                    genreKeywordMap.entries.firstOrNull { (_, kws) -> kws.any { gl.contains(it) } }?.value ?: emptyList()
                }
            ).joinToString(" | ").lowercase(Locale.ROOT)
        return synonyms.any { kw -> hay.contains(kw) }
    }

    fun applyCatalogSortAndFilter(
        items: List<MediaItem>,
        sortMode: CatalogSortMode,
        quickFilter: CatalogQuickFilter,
        favoriteIds: Set<String>,
        selectedCategory: String,
        allLabel: String,
        yearFilter: String = "ALL",
        minRating: Double = 0.0,
        originFilter: OriginRegion = OriginRegion.ALL,
        genreFilter: String = "ALL",
    ): List<MediaItem> {
        val filtered = items.filter { item ->
            val matchesCat = selectedCategory == allLabel || item.categoryName.trim() == selectedCategory
            val matchesQuick = when (quickFilter) {
                CatalogQuickFilter.ALL -> true
                CatalogQuickFilter.FAVORITES -> item.id in favoriteIds
                CatalogQuickFilter.LATEST -> true
            }
            val matchesYear = when (yearFilter) {
                "2024+" -> item.year >= 2024
                "2020-2023" -> item.year in 2020..2023
                "CLASSIC" -> item.year < 2020
                else -> true
            }
            val matchesRating = item.rating >= minRating
            val matchesOriginRegion = matchesOrigin(item, originFilter)
            val matchesGenreFilter = matchesGenre(item, genreFilter)
            matchesCat && matchesQuick && matchesYear && matchesRating && matchesOriginRegion && matchesGenreFilter
        }

        val effectiveSort = if (quickFilter == CatalogQuickFilter.LATEST && sortMode == CatalogSortMode.SERVER_ORDER) {
            CatalogSortMode.LATEST_ADDED
        } else {
            sortMode
        }

        val sorted = when (effectiveSort) {
            CatalogSortMode.SERVER_ORDER -> filtered.sortedBy { it.serverOrder }
            CatalogSortMode.LATEST_ADDED -> filtered.sortedWith(
                compareByDescending<MediaItem> { it.addedTimestamp }.thenBy { it.serverOrder }
            )
            CatalogSortMode.ALPHABETICAL -> filtered.sortedWith(
                compareBy<MediaItem> { it.title.lowercase(Locale.ROOT) }.thenBy { it.serverOrder }
            )
            CatalogSortMode.TOP_RATED -> filtered.sortedWith(
                compareByDescending<MediaItem> { it.rating }.thenByDescending { it.year }
            )
        }

        return if (quickFilter == CatalogQuickFilter.LATEST) sorted.take(40) else sorted
    }

    data class HistoryWatchSeed(
        val mediaId: String,
        val title: String,
    )

    fun buildPersonalizedRecommendations(
        visibleCatalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> = buildPersonalizedRecommendationsFromSeeds(
        visibleCatalog = visibleCatalog,
        historySeeds = watchHistory.map { HistoryWatchSeed(it.mediaId, it.title) },
        favoriteIds = favoriteIds,
        searchInterests = searchInterests,
        limit = limit,
    )

    fun buildPersonalizedRecommendationsFromSeeds(
        visibleCatalog: List<MediaItem>,
        historySeeds: List<HistoryWatchSeed>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> {
        if (visibleCatalog.isEmpty()) return emptyList()
        val hasNonLive = visibleCatalog.any { it.type != MediaType.LIVE }

        val watchedIds = HashSet<String>(historySeeds.size * 2 + 4)
        val historyTitles = ArrayList<String>(historySeeds.size)
        for (entry in historySeeds) {
            watchedIds.add(entry.mediaId)
            val trimmed = entry.title.trim()
            if (trimmed.isNotEmpty()) historyTitles.add(trimmed)
        }

        val seedGenres = HashSet<String>()
        val seedCategories = HashSet<String>()
        val seedPeople = HashSet<String>()
        if (favoriteIds.isNotEmpty() || watchedIds.isNotEmpty()) {
            for (seed in visibleCatalog) {
                if (seed.id !in favoriteIds && seed.id !in watchedIds) continue
                for (g in seed.genres) {
                    val trimmed = g.trim()
                    if (trimmed.isNotEmpty()) seedGenres.add(trimmed.lowercase(Locale.ROOT))
                }
                val cat = seed.categoryName.trim()
                if (cat.isNotEmpty()) seedCategories.add(cat.lowercase(Locale.ROOT))
                val dir = seed.director.trim()
                if (dir.isNotEmpty()) seedPeople.add(dir.lowercase(Locale.ROOT))
                for (actor in seed.cast) {
                    val a = actor.trim()
                    if (a.isNotEmpty()) seedPeople.add(a.lowercase(Locale.ROOT))
                }
            }
        }
        val cleanSearches = searchInterests.mapNotNull { it.trim().takeIf { s -> s.length >= 2 } }
        val hasSignals = seedGenres.isNotEmpty() || seedCategories.isNotEmpty() || seedPeople.isNotEmpty() || cleanSearches.isNotEmpty()

        // Fast bounded pre-filter when catalog is huge (30k-150k items) without copying the full list
        val stride = if (visibleCatalog.size > 4000 && !hasSignals) (visibleCatalog.size / 1800).coerceAtLeast(1) else 1
        if (!hasSignals) {
            val topCandidates = ArrayList<MediaItem>(64)
            var minRatingInTop = -1.0
            var idx = 0
            while (idx < visibleCatalog.size) {
                val item = visibleCatalog[idx]
                idx += stride
                if (hasNonLive && item.type == MediaType.LIVE) continue
                if (topCandidates.size < 48 || item.rating >= minRatingInTop) {
                    topCandidates.add(item)
                    if (topCandidates.size > 96) {
                        topCandidates.sortWith(compareByDescending<MediaItem> { it.rating }.thenByDescending { it.addedTimestamp })
                        while (topCandidates.size > 48) topCandidates.removeAt(topCandidates.lastIndex)
                        minRatingInTop = topCandidates.lastOrNull()?.rating ?: 0.0
                    }
                }
            }
            return topCandidates
                .sortedWith(compareByDescending<MediaItem> { it.rating }.thenByDescending { it.addedTimestamp })
                .distinctBy { it.groupKey }
                .take(limit)
        }

        val scoredTop = ArrayList<Pair<MediaItem, Double>>(256)
        val candidateCap = 2400
        var scanned = 0
        for (candidate in visibleCatalog) {
            if (hasNonLive && candidate.type == MediaType.LIVE) continue
            if (candidate.id in watchedIds) continue
            var alreadyWatchedTitle = false
            for (ht in historyTitles) {
                if (ht.startsWith(candidate.title, ignoreCase = true)) {
                    alreadyWatchedTitle = true
                    break
                }
            }
            if (alreadyWatchedTitle) continue

            var score = 0.0
            for (g in candidate.genres) {
                if (g.trim().lowercase(Locale.ROOT) in seedGenres) score += 4.5
            }
            if (candidate.categoryName.isNotBlank() &&
                candidate.categoryName.trim().lowercase(Locale.ROOT) in seedCategories
            ) {
                score += 2.5
            }
            if (candidate.director.isNotBlank() &&
                candidate.director.trim().lowercase(Locale.ROOT) in seedPeople
            ) {
                score += 3.5
            }
            for (actor in candidate.cast) {
                if (actor.trim().lowercase(Locale.ROOT) in seedPeople) score += 3.0
            }

            if (cleanSearches.isNotEmpty()) {
                cleanSearches.forEachIndexed { idx, term ->
                    val recencyWeight = ((cleanSearches.size - idx).toDouble() / cleanSearches.size.coerceAtLeast(1)) + 0.5
                    val hit = candidate.title.contains(term, ignoreCase = true) ||
                        (candidate.originalTitle.isNotEmpty() && candidate.originalTitle != candidate.title && candidate.originalTitle.contains(term, ignoreCase = true)) ||
                        candidate.categoryName.contains(term, ignoreCase = true) ||
                        candidate.director.contains(term, ignoreCase = true) ||
                        candidate.genres.any { it.contains(term, ignoreCase = true) } ||
                        candidate.cast.any { it.contains(term, ignoreCase = true) }
                    if (hit) score += 5.5 * recencyWeight
                }
            }

            if (candidate.id in favoriteIds) score += 1.5
            if (score > 0.0 || scoredTop.size < limit * 2) {
                score += (candidate.rating / 10.0)
                scoredTop.add(candidate to score)
                scanned++
                if (scoredTop.size >= candidateCap) {
                    scoredTop.sortByDescending { it.second }
                    while (scoredTop.size > limit * 4) scoredTop.removeAt(scoredTop.lastIndex)
                }
            }
            if (scanned >= candidateCap * 2 && scoredTop.size >= limit * 2) break
        }

        if (scoredTop.isEmpty()) {
            val fallback = ArrayList<MediaItem>(limit * 2)
            for (item in visibleCatalog) {
                if (hasNonLive && item.type == MediaType.LIVE) continue
                fallback.add(item)
                if (fallback.size >= limit * 2) break
            }
            return fallback
                .sortedWith(compareByDescending<MediaItem> { it.rating }.thenByDescending { it.addedTimestamp })
                .distinctBy { it.groupKey }
                .take(limit)
        }

        return scoredTop
            .sortedByDescending { it.second }
            .asSequence()
            .map { it.first }
            .distinctBy { it.groupKey }
            .take(limit)
            .toList()
    }

    fun buildPickedMovies(
        visibleCatalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> = buildPersonalizedRecommendations(
        visibleCatalog = visibleCatalog.filter { it.type == MediaType.MOVIE },
        watchHistory = watchHistory,
        favoriteIds = favoriteIds,
        searchInterests = searchInterests,
        limit = limit,
    )

    fun buildPickedSeries(
        visibleCatalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        favoriteIds: Set<String>,
        searchInterests: List<String>,
        limit: Int = 18,
    ): List<MediaItem> = buildPersonalizedRecommendations(
        visibleCatalog = visibleCatalog.filter { it.type == MediaType.SERIES },
        watchHistory = watchHistory,
        favoriteIds = favoriteIds,
        searchInterests = searchInterests,
        limit = limit,
    )

    fun latestAddedInCategory(
        items: List<MediaItem>,
        selectedCategory: String,
        allLabel: String,
        limit: Int = 15,
    ): List<MediaItem> {
        val scoped = if (selectedCategory == allLabel) {
            items
        } else {
            items.filter { it.categoryName.trim() == selectedCategory.trim() }
        }
        return scoped
            .sortedWith(compareByDescending<MediaItem> { it.addedTimestamp }.thenBy { it.serverOrder })
            .distinctBy { it.groupKey }
            .take(limit)
    }

    fun extractServerCategories(
        catalog: List<MediaItem>,
        mediaType: MediaType,
    ): List<String> {
        val minOrderByCat = HashMap<String, Int>(64)
        for (item in catalog) {
            if (item.type != mediaType || item.categoryName.isBlank()) continue
            val cat = item.categoryName.trim()
            val prev = minOrderByCat[cat]
            if (prev == null || item.serverOrder < prev) {
                minOrderByCat[cat] = item.serverOrder
            }
        }
        return minOrderByCat.entries
            .sortedBy { it.value }
            .map { it.key }
    }

    fun mergeCategoryConfigs(
        catalog: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        mediaType: MediaType,
    ): List<CategoryDisplayConfig> {
        val countsByCat = HashMap<String, Int>(64)
        val minOrderByCat = HashMap<String, Int>(64)
        for (item in catalog) {
            if (item.type != mediaType || item.categoryName.isBlank()) continue
            val cat = item.categoryName.trim()
            countsByCat[cat] = (countsByCat[cat] ?: 0) + 1
            val prevOrder = minOrderByCat[cat]
            if (prevOrder == null || item.serverOrder < prevOrder) {
                minOrderByCat[cat] = item.serverOrder
            }
        }
        val serverCategories = minOrderByCat.entries
            .sortedBy { it.value }
            .map { it.key }
        val configMap = configs
            .filter { it.mediaType == mediaType.name }
            .associateBy { it.categoryName }

        if (configMap.isEmpty()) {
            return serverCategories.mapIndexed { idx, name ->
                CategoryDisplayConfig(
                    categoryName = name,
                    sortOrder = idx,
                    isHidden = false,
                    itemCount = countsByCat[name] ?: 0,
                )
            }
        }

        val serverIndexMap = HashMap<String, Int>(serverCategories.size)
        serverCategories.forEachIndexed { index, name -> serverIndexMap[name] = index }
        return serverCategories
            .map { name ->
                val cfg = configMap[name]
                CategoryDisplayConfig(
                    categoryName = name,
                    sortOrder = cfg?.sortOrder ?: (10_000 + (serverIndexMap[name] ?: 0)),
                    isHidden = cfg?.isHidden ?: false,
                    itemCount = countsByCat[name] ?: 0,
                )
            }
            .sortedBy { it.sortOrder }
            .mapIndexed { index, cfg -> cfg.copy(sortOrder = index) }
    }

    fun orderedVisibleCategories(
        catalog: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
        mediaType: MediaType,
    ): List<String> {
        return mergeCategoryConfigs(catalog, configs, mediaType)
            .filter { !it.isHidden }
            .map { it.categoryName }
    }

    fun applyCategoryFilterAndOrder(
        catalog: List<MediaItem>,
        configs: List<ProfileCategoryConfigEntity>,
    ): List<MediaItem> {
        if (configs.isEmpty()) return catalog

        val configsByType = configs.groupBy { it.mediaType }
        if (configsByType.isEmpty()) return catalog

        val categoryIndexByType = MediaType.entries.associateWith { type ->
            val typeConfigs = configsByType[type.name].orEmpty()
            val serverCats = extractServerCategories(catalog, type)
            val serverIdx = serverCats.withIndex().associate { it.value to it.index }
            val cfgMap = typeConfigs.associateBy { it.categoryName }
            if (cfgMap.isEmpty()) {
                emptyMap()
            } else {
                serverCats
                    .sortedBy { name -> cfgMap[name]?.sortOrder ?: (10_000 + (serverIdx[name] ?: 0)) }
                    .withIndex()
                    .associate { it.value to it.index }
            }
        }

        val hiddenSetByType = MediaType.entries.associateWith { type ->
            configsByType[type.name].orEmpty()
                .filter { it.isHidden }
                .map { it.categoryName }
                .toSet()
        }

        val filtered = catalog.filter { item ->
            val hidden = hiddenSetByType[item.type].orEmpty()
            item.categoryName.trim() !in hidden
        }

        // Preserve exact serverOrder if no custom category ordering exists for that MediaType;
        // otherwise sort categories by user's sortOrder while strictly preserving serverOrder within each category.
        val hasCustomOrderByType = MediaType.entries.associateWith { type ->
            !configsByType[type.name].isNullOrEmpty()
        }

        val itemsByType = filtered.groupBy { it.type }
        val result = mutableListOf<MediaItem>()
        // Keep items grouped or interleaved cleanly in original catalog type pass while honoring per-type ordering
        val orderedIterators = MediaType.entries.associateWith { type ->
            val list = itemsByType[type].orEmpty()
            if (hasCustomOrderByType[type] == true) {
                val catOrder = categoryIndexByType[type].orEmpty()
                list.sortedWith(
                    compareBy<MediaItem> { catOrder[it.categoryName.trim()] ?: Int.MAX_VALUE }
                        .thenBy { it.serverOrder }
                ).iterator()
            } else {
                list.iterator()
            }
        }

        filtered.forEach { originalSlot ->
            val iter = orderedIterators[originalSlot.type]
            if (iter != null && iter.hasNext()) {
                result.add(iter.next())
            }
        }
        return result
    }

    fun isHistoryEntryWatched(entry: WatchHistoryEntity): Boolean {
        return entry.positionMs >= 5_000L || (entry.durationMs > 0L && entry.positionMs >= entry.durationMs)
    }

    fun resolveWatchedMediaIds(
        catalog: List<MediaItem>,
        watchHistory: List<WatchHistoryEntity>,
        dbWatchedSeriesIds: Set<String> = emptySet(),
    ): Set<String> {
        val watchedSeeds = watchHistory
            .asSequence()
            .filter(::isHistoryEntryWatched)
            .map { HistoryWatchSeed(it.mediaId, it.title) }
            .toList()
        return resolveWatchedMediaIdsFromSeeds(
            catalog = catalog,
            watchedSeeds = watchedSeeds,
            dbWatchedSeriesIds = dbWatchedSeriesIds,
        )
    }

    fun resolveWatchedMediaIdsFromSeeds(
        catalog: List<MediaItem>,
        watchedSeeds: List<HistoryWatchSeed>,
        dbWatchedSeriesIds: Set<String> = emptySet(),
    ): Set<String> {
        if (watchedSeeds.isEmpty()) return emptySet()

        val result = HashSet<String>(watchedSeeds.size * 2)
        val watchedTitlePrefixes = HashSet<String>()
        watchedSeeds.forEach { entry ->
            result.add(entry.mediaId)
            val sepIdx = entry.title.indexOf(" • ")
            if (sepIdx > 0) {
                watchedTitlePrefixes.add(entry.title.substring(0, sepIdx).trim())
            }
        }

        if (dbWatchedSeriesIds.isNotEmpty() || watchedTitlePrefixes.isNotEmpty()) {
            catalog.forEach { item ->
                if (item.type == MediaType.SERIES) {
                    if ((item.seriesId.isNotBlank() && item.seriesId in dbWatchedSeriesIds) ||
                        item.title.trim() in watchedTitlePrefixes
                    ) {
                        result.add(item.id)
                    }
                }
            }
        }
        return result
    }
}
