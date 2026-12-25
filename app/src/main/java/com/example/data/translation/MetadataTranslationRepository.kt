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
        private val WHITESPACE_REGEX = Regex("\\s+")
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

        private val bilingualPairs: List<Pair<String, String>> = listOf(
            // Genres & Categories
            "action" to "أكشن",
            "drama" to "دراما",
            "horror" to "رعب",
            "comedy" to "كوميدي",
            "comedy" to "كوميديا",
            "romance" to "رومانسي",
            "thriller" to "إثارة",
            "mystery" to "غموض",
            "adventure" to "مغامرة",
            "fantasy" to "فانتازيا",
            "sci-fi" to "خيال علمي",
            "documentary" to "وثائقي",
            "crime" to "جريمة",
            "kids" to "أطفال",
            "children" to "أطفال",
            "anime" to "أنيمي",
            "cartoon" to "كرتون",
            "sports" to "رياضة",
            "sport" to "رياضة",
            "news" to "أخبار",
            "movies" to "أفلام",
            "movie" to "فيلم",
            "series" to "مسلسلات",
            "live" to "بث مباشر",
            "family" to "عائلي",
            "war" to "حرب",
            "history" to "تاريخي",
            "arabic" to "عربي",
            "english" to "أجنبي",
            "turkish" to "تركي",
            "indian" to "هندي",
            "bollywood" to "بوليوود",
            "asian" to "آسيوي",
            "korean" to "كوري",
            "japanese" to "ياباني",
            // Networks & Channels
            "mbc" to "إم بي سي",
            "mbc" to "ام بي سي",
            "bein" to "بي إن",
            "bein" to "بي ان",
            "rotana" to "روتانا",
            "osn" to "أو إس إن",
            "shahid" to "شاهد",
            "netflix" to "نتفليكس",
            "spacetoon" to "سبيستون",
            "spacetoon" to "سبيس تون",
            "al jazeera" to "الجزيرة",
            "al arabiya" to "العربية",
            // Popular Movies, Franchises & Keywords
            "batman" to "باتمان",
            "spider-man" to "سبايدر مان",
            "spider" to "سبايدر",
            "superman" to "سوبرمان",
            "avatar" to "أفاتار",
            "joker" to "جوكر",
            "matrix" to "ماتريكس",
            "gladiator" to "جلادياتور",
            "inception" to "إنسبشن",
            "interstellar" to "إنترستيلر",
            "titanic" to "تايتانيك",
            "john wick" to "جون ويك",
            "fast" to "سريع",
            "furious" to "غاضب",
            "avengers" to "أفنجرز",
            "godzilla" to "جودزيلا",
            "dune" to "كثيب",
            "oppenheimer" to "أوبنهايمر",
            "barbie" to "باربي",
            "frozen" to "فروزن",
            "lion king" to "الأسد الملك",
            "king" to "ملك",
            "love" to "حب",
            "night" to "ليل",
            "dark" to "مظلم",
            "shadow" to "ظل",
            "blood" to "دم",
            "desert" to "صحراء",
            "space" to "فضاء",
            "world" to "عالم",
            "star" to "نجم",
            "mission" to "مهمة",
            "mission impossible" to "مهمة مستحيلة",
            // Popular Actors & Directors
            "tom cruise" to "توم كروز",
            "jason statham" to "جيسون ستاثام",
            "jackie chan" to "جاكي شان",
            "keanu reeves" to "كيانو ريفز",
            "will smith" to "ويل سميث",
            "brad pitt" to "براد بيت",
            "leonardo dicaprio" to "ليوناردو دي كابريو",
            "leonardo dicaprio" to "ليوناردو ديكابريو",
            "robert downey" to "روبرت داوني",
            "johnny depp" to "جوني ديب",
            "dwayne johnson" to "دواين جونسون",
            "vin diesel" to "فين ديزل",
            "denzel washington" to "دينزل واشنطن",
            "al pacino" to "آل باتشينو",
            "morgan freeman" to "مورغان فريمان",
            "christopher nolan" to "كريستوفر نولان",
            "quentin tarantino" to "كوينتن تارانتينو",
            "scarlett johansson" to "سكارليت جوهانسون",
            "angelina jolie" to "أنجلينا جولي",
            "tom hardy" to "توم هاردي",
            "cillian murphy" to "كيليان مورفي",
            "matthew mcconaughey" to "ماثيو ماكونهي",
            "ryan gosling" to "رايان غوسلينغ",
            "ryan reynolds" to "رايان رينولدز",
            "chris hemsworth" to "كريس هيمسورث",
            "hugh jackman" to "هيو جاكمان",
            "liam neeson" to "ليام نيسون",
            "arnold schwarzenegger" to "أرنولد شوارزنيغر",
            "sylvester stallone" to "سيلفستر ستالون",
            "shah rukh khan" to "شاروخان",
            "salman khan" to "سلمان خان",
            "aamir khan" to "عامر خان",
            "adel imam" to "عادل إمام",
            "mohamed ramadan" to "محمد رمضان",
            "ahmed helmy" to "أحمد حلمي",
            "karim abdel aziz" to "كريم عبد العزيز",
            "tamer hosny" to "تامر حسني",
            "youssef el sherif" to "يوسف الشريف",
            "ahmed ezz" to "أحمد عز",
            "mona zaki" to "منى زكي",
            "nabil shuail" to "نبيل شعيل",
            "taim hasan" to "تيم حسن",
            "kosai khauli" to "قصي خولي",
            "burak ozcivit" to "بوراك أوزجيفيت",
            "kivanc tatlitug" to "كيفانش تاتليتوغ",
            "thriller" to "اثاره",
            "thriller" to "تشويق",
            "sci-fi" to "خيال",
            "psychological" to "نفسي",
            "mystery" to "غموض",
            "horror" to "رعب",
            "comedy" to "كوميديا",
            "comedy" to "كوميدي",
            "comedy" to "مضحك",
            "romantic" to "رومانسي",
            "animation" to "رسوم متحركه",
            "anime" to "انمي",
            "syrian" to "سوري",
            "egyptian" to "مصري",
            "gulf" to "خليجي",
        )

        private val stopWordsNormalized = setOf(
            "اقترح", "لي", "ابحث", "عن", "اريد", "عاوز", "ابغي", "ابغا", "ابي", "ممكن",
            "افضل", "احسن", "اجمل", "اقوي", "جديد", "تقييم", "تقييمه", "تقيم", "فوق",
            "اعلي", "اكثر", "من", "في", "علي", "او", "و", "مع", "الي", "الى", "للسهره",
            "ممتع", "قصير", "مشوق", "جدا", "فيلم", "افلام", "مسلسل", "مسلسلات", "قناه",
            "قنوات", "بث", "مباشر", "شاهد", "مشاهده", "اليوم", "الليله", "اعطني", "هات",
            "suggest", "recommend", "find", "me", "give", "show", "a", "an", "the", "with",
            "rated", "rating", "above", "over", "more", "than", "best", "top", "good", "great",
            "movie", "movies", "film", "films", "series", "shows", "starring", "featuring",
            "for", "tonight", "short", "gripping", "fun", "suspenseful", "and", "or", "in",
            "of", "to", "that", "is", "are", "watch",
        )

        private val enToArLookup: Map<String, List<String>> by lazy {
            bilingualPairs.groupBy({ it.first }, { it.second })
        }

        private val arToEnLookup: Map<String, List<String>> by lazy {
            bilingualPairs.groupBy({ normalizeArabic(it.second) }, { it.first })
        }

        fun normalizeArabic(text: String): String {
            if (text.isEmpty()) return ""
            val sb = StringBuilder(text.length)
            for (ch in text.lowercase(Locale.ROOT)) {
                when (ch) {
                    in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ى' -> sb.append('ي')
                    'ة' -> sb.append('ه')
                    'ؤ' -> sb.append('و')
                    'ئ' -> sb.append('ي')
                    else -> sb.append(ch)
                }
            }
            return sb.toString().trim()
        }

        /**
         * Maps both Arabic and Latin words into a shared consonant phonetic skeleton so names
         * typed in either script match across Arabic and English catalogs.
         */
        fun canonicalPhoneticSkeleton(text: String): String {
            val clean = normalizeArabic(text)
                .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ")
                .trim()
            if (clean.isEmpty()) return ""
            val words = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
            return words.joinToString(" ") { word ->
                val out = StringBuilder(word.length)
                var i = 0
                while (i < word.length) {
                    val ch = word[i]
                    val next = word.getOrNull(i + 1)
                    when {
                        // English digraphs
                        ch == 's' && next == 'h' -> { out.append('S'); i += 2 }
                        ch == 'c' && next == 'h' -> { out.append('j'); i += 2 }
                        ch == 't' && next == 'h' -> { out.append('t'); i += 2 }
                        ch == 'p' && next == 'h' -> { out.append('f'); i += 2 }
                        ch == 'k' && next == 'h' -> { out.append('k'); i += 2 }
                        ch == 'g' && next == 'h' -> { i += 2 }
                        ch == 'q' && next == 'u' -> { out.append('k'); i += 2 }
                        // Arabic chars -> shared phonetic alphabet
                        ch == 'ب' || ch == 'پ' -> { out.append('b'); i++ }
                        ch == 'ت' || ch == 'ط' || ch == 'ث' -> { out.append('t'); i++ }
                        ch == 'ج' -> { out.append('j'); i++ }
                        ch == 'ح' || ch == 'ه' -> { if (i == 0) out.append('h'); i++ }
                        ch == 'خ' -> { out.append('k'); i++ }
                        ch == 'د' || ch == 'ض' -> { out.append('d'); i++ }
                        ch == 'ر' -> { out.append('r'); i++ }
                        ch == 'ز' || ch == 'ذ' || ch == 'ظ' -> { out.append('z'); i++ }
                        ch == 'س' || ch == 'ص' -> { out.append('s'); i++ }
                        ch == 'ش' -> { out.append('S'); i++ }
                        ch == 'ع' -> { i++ }
                        ch == 'غ' -> { out.append('g'); i++ }
                        ch == 'ف' || ch == 'ڤ' -> { out.append('f'); i++ }
                        ch == 'ق' || ch == 'ك' -> { out.append('k'); i++ }
                        ch == 'ل' -> { out.append('l'); i++ }
                        ch == 'م' -> { out.append('m'); i++ }
                        ch == 'ن' -> { out.append('n'); i++ }
                        ch == 'و' -> { if (i == 0) out.append('w'); i++ }
                        ch == 'ي' -> { if (i == 0) out.append('y'); i++ }
                        ch == 'ا' -> { i++ }
                        // Latin chars -> shared phonetic alphabet
                        ch == 'b' || ch == 'p' -> { out.append('b'); i++ }
                        ch == 'c' -> {
                            val soft = next == 'e' || next == 'i' || next == 'y'
                            out.append(if (soft) 's' else 'k')
                            i++
                        }
                        ch == 'd' -> { out.append('d'); i++ }
                        ch == 'f' || ch == 'v' -> { out.append('f'); i++ }
                        ch == 'g' || ch == 'j' -> { out.append('j'); i++ }
                        ch == 'h' -> { if (i == 0) out.append('h'); i++ }
                        ch == 'k' || ch == 'q' -> { out.append('k'); i++ }
                        ch == 'l' -> { out.append('l'); i++ }
                        ch == 'm' -> { out.append('m'); i++ }
                        ch == 'n' -> { out.append('n'); i++ }
                        ch == 'r' -> { out.append('r'); i++ }
                        ch == 's' -> {
                            // In English names like Cruise / Jason, post-vocalic s often sounds like s or z;
                            // normalize single s to s (Arabic ز/س difference handled in token check too)
                            out.append('s'); i++
                        }
                        ch == 't' -> { out.append('t'); i++ }
                        ch == 'w' -> { if (i == 0) out.append('w'); i++ }
                        ch == 'x' -> { out.append("ks"); i++ }
                        ch == 'y' -> { if (i == 0) out.append('y'); i++ }
                        ch == 'z' -> { out.append('s'); i++ }
                        ch in '0'..'9' -> { out.append(ch); i++ }
                        else -> i++
                    }
                }
                // Collapse consecutive duplicate consonants and unify z/s inside skeleton
                val dedup = StringBuilder(out.length)
                for (c in out) {
                    val normC = if (c == 'z') 's' else c
                    if (dedup.isEmpty() || dedup.last() != normC) {
                        dedup.append(normC)
                    }
                }
                dedup.toString()
            }.trim()
        }

        fun expandBilingualQueries(query: String): List<String> {
            val clean = query.trim()
            if (clean.isEmpty()) return emptyList()
            val lower = clean.lowercase(Locale.ROOT)
            val normAr = normalizeArabic(clean)
            val variants = linkedSetOf(lower, normAr)

            enToArLookup[lower]?.forEach { variants += normalizeArabic(it) }
            arToEnLookup[normAr]?.forEach { variants += it.lowercase(Locale.ROOT) }

            val tokens = normAr.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
            if (tokens.size > 1) {
                tokens.forEach { tok ->
                    enToArLookup[tok]?.forEach { variants += normalizeArabic(it) }
                    arToEnLookup[tok]?.forEach { variants += it.lowercase(Locale.ROOT) }
                }
            }
            return variants.filter { it.isNotBlank() }.toList()
        }

        enum class QueryScript {
            ARABIC,
            LATIN,
            NEUTRAL,
        }

        fun detectQueryScript(query: String): QueryScript {
            var checked = 0
            var arCount = 0
            var latinCount = 0
            for (ch in query) {
                if (ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF') {
                    arCount++
                    checked++
                } else if (ch.isLetter()) {
                    latinCount++
                    checked++
                }
                if (checked >= 2) break
            }
            return when {
                arCount > 0 && arCount >= latinCount -> QueryScript.ARABIC
                latinCount > 0 -> QueryScript.LATIN
                else -> QueryScript.NEUTRAL
            }
        }

        fun itemScriptPriority(item: MediaItem, queryScript: QueryScript): Int {
            if (queryScript == QueryScript.NEUTRAL) return 0
            val title = item.title
            var hasAr = false
            var hasLatin = false
            for (ch in title) {
                if (ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF') {
                    hasAr = true
                    break
                } else if (ch.isLetter()) {
                    hasLatin = true
                }
            }
            return when (queryScript) {
                QueryScript.ARABIC -> if (hasAr) 0 else 1
                QueryScript.LATIN -> if (!hasAr && hasLatin) 0 else 1
                QueryScript.NEUTRAL -> 0
            }
        }

        fun personScriptPriority(rawName: String, queryScript: QueryScript): Int {
            if (queryScript == QueryScript.NEUTRAL) return 0
            val hasAr = containsArabic(rawName)
            return when (queryScript) {
                QueryScript.ARABIC -> if (hasAr) 0 else 1
                QueryScript.LATIN -> if (!hasAr) 0 else 1
                QueryScript.NEUTRAL -> 0
            }
        }

        data class CompiledSearchQuery(
            val rawClean: String,
            val expandedVariants: List<String>,
            val tokenVariantGroups: List<List<String>>,
            val phoneticTokens: List<String>,
            val yearQuery: Int?,
            val ratingQuery: Double?,
            val script: QueryScript = detectQueryScript(rawClean),
        ) {
            fun scorePrepared(doc: PreparedSearchDoc): Int {
                if (rawClean.isEmpty()) return 1
                if (ratingQuery != null && tokenVariantGroups.isNotEmpty() && doc.item.rating > 0.0 && doc.item.rating < ratingQuery) {
                    return 0
                }
                var score = 0
                val lowerQ = expandedVariants.firstOrNull().orEmpty()
                val normQ = expandedVariants.getOrNull(1) ?: lowerQ

                // Exact or prefix title boost
                if (doc.lowerTitle == lowerQ || doc.normTitle == normQ) {
                    score += 1000
                } else if (doc.lowerTitle.startsWith(lowerQ) || doc.normTitle.startsWith(normQ)) {
                    score += 550
                } else if (doc.lowerTitle.contains(lowerQ) || doc.normTitle.contains(normQ)) {
                    score += 350
                }

                // Bilingual synonym / translated variant match on title vs people vs category/genre
                for (q in expandedVariants) {
                    if (doc.normTitle.contains(q) || doc.lowerTitle.contains(q)) {
                        score += 240
                        break
                    } else if (doc.normText.contains(q) || doc.lowerText.contains(q)) {
                        val inPeople = doc.item.director.contains(q, ignoreCase = true) ||
                            doc.item.cast.any { it.contains(q, ignoreCase = true) }
                        score += if (inPeople) 160 else 110
                        break
                    }
                }

                // Multi-word tokenized matching (supports natural phrases like "أكشن وإثارة" or "توم كروز")
                if (tokenVariantGroups.isNotEmpty()) {
                    var matchedGroups = 0
                    var titleMatchedGroups = 0
                    var peopleMatchedGroups = 0
                    for (group in tokenVariantGroups) {
                        var hitTitle = false
                        var hitText = false
                        for (v in group) {
                            if (doc.lowerTitle.contains(v) || doc.normTitle.contains(v)) {
                                hitTitle = true
                                hitText = true
                                break
                            }
                            if (doc.lowerText.contains(v) || doc.normText.contains(v)) {
                                hitText = true
                            }
                        }
                        if (hitText) {
                            matchedGroups++
                            if (hitTitle) titleMatchedGroups++
                            if (doc.item.director.isNotBlank() && group.any { doc.item.director.contains(it, ignoreCase = true) }) {
                                peopleMatchedGroups++
                            } else if (doc.item.cast.any { c -> group.any { c.contains(it, ignoreCase = true) } }) {
                                peopleMatchedGroups++
                            }
                        }
                    }
                    val required = when {
                        tokenVariantGroups.size == 1 -> 1
                        tokenVariantGroups.size == 2 -> 2
                        else -> ((tokenVariantGroups.size + 1) / 2).coerceAtLeast(2)
                    }
                    if (matchedGroups >= required) {
                        score += matchedGroups * 95 + titleMatchedGroups * 80 + peopleMatchedGroups * 70
                        if (matchedGroups == tokenVariantGroups.size) score += 160
                    } else if (tokenVariantGroups.size == 2 && matchedGroups == 1 && score == 0) {
                        // Allow single-token partial match with lower weight if two tokens are joined (e.g. "أكشن إثارة")
                        score += 55 + titleMatchedGroups * 40 + peopleMatchedGroups * 35
                    }
                }

                if (yearQuery != null && doc.item.year == yearQuery) {
                    score += 180
                }
                if (ratingQuery != null &&
                    (doc.formattedRating.contains(rawClean) || doc.item.rating >= ratingQuery)
                ) {
                    score += 110
                }

                if (score > 0) return score

                // Lazy phonetic check only on items that missed fast substring/bilingual match
                if (phoneticTokens.isEmpty()) return 0
                val titleSkel = doc.phoneticTitleCompact ?: canonicalPhoneticSkeleton(doc.item.title).replace(" ", "")
                if (titleSkel.length >= 3 && phoneticTokens.all { tok -> titleSkel.contains(tok) }) {
                    return 90
                }
                return 0
            }

            fun scorePerson(person: PreparedPersonDoc): Int {
                if (rawClean.isEmpty()) return (person.workCount * 10).coerceAtLeast(1)
                val lowerQ = expandedVariants.firstOrNull().orEmpty()
                val normQ = expandedVariants.getOrNull(1) ?: lowerQ
                if (person.lowerName == lowerQ || person.normName == normQ) {
                    return 1000 + person.workCount
                }
                if (person.lowerName.startsWith(lowerQ) || person.normName.startsWith(normQ)) {
                    return 600 + person.workCount
                }
                for (q in expandedVariants) {
                    if (person.lowerName.contains(q) || person.normName.contains(q)) {
                        return 320 + person.workCount
                    }
                }
                if (tokenVariantGroups.isNotEmpty()) {
                    val matched = tokenVariantGroups.count { grp ->
                        grp.any { v -> person.lowerName.contains(v) || person.normName.contains(v) }
                    }
                    if (matched == tokenVariantGroups.size || matched >= 2) {
                        return 260 + matched * 40 + person.workCount
                    }
                }
                if (phoneticTokens.isNotEmpty()) {
                    val personSkel = person.phoneticCompact.ifEmpty {
                        canonicalPhoneticSkeleton(person.rawName).replace(" ", "")
                    }
                    if (personSkel.length >= 3 && phoneticTokens.all { tok -> personSkel.contains(tok) }) {
                        return 140 + person.workCount
                    }
                }
                return 0
            }

            fun matchesPrepared(doc: PreparedSearchDoc): Boolean = scorePrepared(doc) > 0

            fun matchesItem(item: MediaItem): Boolean {
                if (rawClean.isEmpty()) return true
                if (ratingQuery != null && tokenVariantGroups.isNotEmpty() && item.rating > 0.0 && item.rating < ratingQuery) {
                    return false
                }
                if (yearQuery != null && item.year == yearQuery) return true
                if (ratingQuery != null &&
                    (String.format(Locale.US, "%.1f", item.rating).contains(rawClean) || item.rating >= ratingQuery)
                ) return true
                val direct = matchesField(item.title) ||
                    matchesField(item.originalTitle) ||
                    matchesField(item.categoryName) ||
                    matchesField(item.director) ||
                    item.cast.any { matchesField(it) } ||
                    item.genres.any { matchesField(it) }
                if (direct) return true
                if (tokenVariantGroups.isEmpty()) return false
                val matched = tokenVariantGroups.count { grp ->
                    grp.any { v ->
                        item.title.contains(v, ignoreCase = true) ||
                            item.originalTitle.contains(v, ignoreCase = true) ||
                            item.categoryName.contains(v, ignoreCase = true) ||
                            item.director.contains(v, ignoreCase = true) ||
                            item.cast.any { it.contains(v, ignoreCase = true) } ||
                            item.genres.any { it.contains(v, ignoreCase = true) } ||
                            normalizeArabic(item.title).contains(v)
                    }
                }
                val required = if (tokenVariantGroups.size <= 1) 1 else ((tokenVariantGroups.size + 1) / 2).coerceAtLeast(1)
                return matched >= required
            }

            fun matchesField(candidate: String): Boolean {
                if (rawClean.isEmpty()) return true
                if (candidate.isBlank()) return false
                val normCand = normalizeArabic(candidate)
                val lowerCand = candidate.lowercase(Locale.ROOT)
                for (q in expandedVariants) {
                    if (normCand.contains(q) || lowerCand.contains(q)) return true
                }
                if (phoneticTokens.isEmpty()) return false
                val candSkeleton = canonicalPhoneticSkeleton(candidate).replace(" ", "")
                if (candSkeleton.length < 3) return false
                return phoneticTokens.all { tok -> candSkeleton.contains(tok) }
            }
        }

        data class PreparedSearchDoc(
            val item: MediaItem,
            val lowerTitle: String,
            val normTitle: String,
            val lowerText: String,
            val normText: String,
            val phoneticTitleCompact: String?,
            val formattedRating: String,
        )

        data class PreparedPersonDoc(
            val rawName: String,
            val displayNameAr: String,
            val displayNameEn: String,
            val lowerName: String,
            val normName: String,
            val phoneticCompact: String,
            val isDirector: Boolean,
            val workCount: Int,
            val mediaTypes: Set<MediaType>,
        ) {
            fun displayName(isArabic: Boolean): String {
                val cached = if (isArabic) displayNameAr else displayNameEn
                return cached.ifEmpty { translateBilingualName(rawName, targetArabic = isArabic) }
            }
        }

        data class PreparedCatalogSearchIndex(
            val sourceCount: Int = 0,
            val docs: List<PreparedSearchDoc> = emptyList(),
            val people: List<PreparedPersonDoc> = emptyList(),
        )

        private val ratingHintRegex = Regex("(?:فوق|اعلى\\s+من|اكثر\\s+من|تقييمه?|above|over|rated|>=?|\\+)\\s*(\\d(?:\\.\\d)?)|(\\d(?:\\.\\d)?)\\s*\\+", RegexOption.IGNORE_CASE)
        private val embeddedYearRegex = Regex("\\b(19[6-9]\\d|20[0-3]\\d)\\b")

        fun extractCoreKeywords(query: String): List<String> {
            val cleaned = query
                .replace(Regex("[؟?!.,،:;\"'()\\[\\]]+"), " ")
                .trim()
            if (cleaned.isEmpty()) return emptyList()
            val rawTokens = cleaned.split(WHITESPACE_REGEX)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            val filtered = rawTokens.filter { tok ->
                val norm = normalizeArabic(tok)
                val strippedWaw = if (norm.startsWith("و") && norm.length >= 3) norm.drop(1) else norm
                norm.length >= 2 &&
                    norm !in stopWordsNormalized &&
                    strippedWaw !in stopWordsNormalized &&
                    norm.toDoubleOrNull() == null
            }
            return filtered.ifEmpty { rawTokens }
        }

        fun compileSearchQuery(query: String): CompiledSearchQuery {
            val clean = query.trim()
            if (clean.isEmpty()) {
                return CompiledSearchQuery("", emptyList(), emptyList(), emptyList(), null, null)
            }
            val keywords = extractCoreKeywords(clean)
            val expanded = linkedSetOf<String>()
            expanded.addAll(expandBilingualQueries(clean))
            if (keywords.isNotEmpty()) {
                val joinedCore = keywords.joinToString(" ")
                expanded.addAll(expandBilingualQueries(joinedCore))
            }

            val tokenGroups = keywords.map { rawTok ->
                val normTok = normalizeArabic(rawTok)
                val subClean = if (normTok.startsWith("و") && normTok.length >= 4 && !rawTok.equals("war", true)) {
                    normTok.drop(1)
                } else {
                    normTok
                }
                val grp = linkedSetOf<String>()
                grp += rawTok.lowercase(Locale.ROOT)
                grp += normTok
                if (subClean != normTok) grp += subClean
                enToArLookup[rawTok.lowercase(Locale.ROOT)]?.forEach { grp += normalizeArabic(it) }
                arToEnLookup[normTok]?.forEach { grp += it.lowercase(Locale.ROOT) }
                arToEnLookup[subClean]?.forEach { grp += it.lowercase(Locale.ROOT) }
                grp.filter { it.length >= 2 }.toList()
            }.filter { it.isNotEmpty() }

            val pTokens = canonicalPhoneticSkeleton(keywords.joinToString(" ").ifBlank { clean })
                .split(' ')
                .filter { it.length >= 3 }
            val yearVal = if (clean.length == 4) clean.toIntOrNull() else embeddedYearRegex.find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val directNumVal = clean.toDoubleOrNull()?.takeIf { it in 1.0..10.0 && clean.length <= 4 }
            val hintNumVal = ratingHintRegex.find(normalizeArabic(clean))?.let { m ->
                (m.groupValues[1].ifBlank { m.groupValues[2] }).toDoubleOrNull()
            }?.takeIf { it in 1.0..10.0 }
            val numVal = directNumVal ?: hintNumVal

            return CompiledSearchQuery(
                rawClean = clean,
                expandedVariants = expanded.toList(),
                tokenVariantGroups = tokenGroups,
                phoneticTokens = pTokens,
                yearQuery = yearVal,
                ratingQuery = numVal,
            )
        }

        fun prepareSearchIndex(items: List<MediaItem>): List<PreparedSearchDoc> {
            val computePhonetic = items.size <= 400
            val includeOverviews = items.size <= 12_000
            return items.map { item ->
                val rawTitle = if (item.originalTitle.isNotBlank() && item.originalTitle != item.title) {
                    "${item.title} ${item.originalTitle}"
                } else {
                    item.title
                }
                val realOv = if (includeOverviews) item.overview.takeUnless { isSyntheticOverview(it, item.categoryName) }.orEmpty() else ""
                val realOvAr = if (includeOverviews) item.overviewAr.takeUnless { isSyntheticOverview(it, item.categoryName) }.orEmpty() else ""
                val hasExtraMeta = item.categoryName.isNotBlank() ||
                    item.director.isNotBlank() ||
                    item.cast.isNotEmpty() ||
                    item.genres.isNotEmpty() ||
                    realOv.isNotBlank() ||
                    realOvAr.isNotBlank()
                val rawMeta = if (!hasExtraMeta) {
                    rawTitle
                } else {
                    buildString(96) {
                        append(rawTitle)
                        if (item.categoryName.isNotBlank()) append(' ').append(item.categoryName)
                        if (item.director.isNotBlank()) append(' ').append(item.director)
                        if (item.cast.isNotEmpty()) {
                            for (c in item.cast) append(' ').append(c)
                        }
                        if (item.genres.isNotEmpty()) {
                            for (g in item.genres) append(' ').append(g)
                        }
                        if (realOvAr.isNotBlank()) append(' ').append(realOvAr)
                        if (realOv.isNotBlank()) append(' ').append(realOv)
                    }
                }
                val lowerTitle = rawTitle.lowercase(Locale.ROOT)
                val normTitleRaw = normalizeArabic(rawTitle)
                val normTitle = if (normTitleRaw == lowerTitle) lowerTitle else normTitleRaw
                val lowerText = if (rawMeta === rawTitle) lowerTitle else rawMeta.lowercase(Locale.ROOT)
                val normText = if (rawMeta === rawTitle) {
                    normTitle
                } else {
                    val nt = normalizeArabic(rawMeta)
                    if (nt == lowerText) lowerText else nt
                }
                val ratingInt = (item.rating * 10.0).toInt()
                PreparedSearchDoc(
                    item = item,
                    lowerTitle = lowerTitle,
                    normTitle = normTitle,
                    lowerText = lowerText,
                    normText = normText,
                    phoneticTitleCompact = if (computePhonetic) canonicalPhoneticSkeleton(rawTitle).replace(" ", "") else null,
                    formattedRating = "${ratingInt / 10}.${ratingInt % 10}",
                )
            }
        }

        fun prepareCatalogSearchIndex(items: List<MediaItem>): PreparedCatalogSearchIndex {
            if (items.isEmpty()) return PreparedCatalogSearchIndex()
            val docs = prepareSearchIndex(items)
            val personMap = HashMap<String, Triple<String, Boolean, Pair<HashSet<String>, HashSet<MediaType>>>>()
            for (item in items) {
                if (item.type == MediaType.LIVE) continue
                val dir = item.director.trim()
                if (dir.isNotEmpty()) {
                    val key = dir.lowercase(Locale.ROOT)
                    val existing = personMap.getOrPut(key) {
                        Triple(dir, true, HashSet<String>(4) to HashSet<MediaType>(2))
                    }
                    existing.third.first.add(item.groupKey)
                    existing.third.second.add(item.type)
                    if (!existing.second) {
                        personMap[key] = Triple(existing.first, true, existing.third)
                    }
                }
                for (actorRaw in item.cast) {
                    val actor = actorRaw.trim()
                    if (actor.isNotEmpty()) {
                        val key = actor.lowercase(Locale.ROOT)
                        val existing = personMap.getOrPut(key) {
                            Triple(actor, false, HashSet<String>(4) to HashSet<MediaType>(2))
                        }
                        existing.third.first.add(item.groupKey)
                        existing.third.second.add(item.type)
                    }
                }
            }
            val sortedEntries = personMap.values.sortedByDescending { it.third.first.size }
            val people = sortedEntries.map { (rawName, isDir, sets) ->
                val lower = rawName.lowercase(Locale.ROOT)
                PreparedPersonDoc(
                    rawName = rawName,
                    displayNameAr = "",
                    displayNameEn = "",
                    lowerName = lower,
                    normName = normalizeArabic(rawName),
                    phoneticCompact = "",
                    isDirector = isDir,
                    workCount = sets.first.size,
                    mediaTypes = sets.second.toSet(),
                )
            }
            return PreparedCatalogSearchIndex(
                sourceCount = items.size,
                docs = docs,
                people = people,
            )
        }

        fun matchesBilingualText(candidate: String, query: String): Boolean {
            return compileSearchQuery(query).matchesField(candidate)
        }

        fun matchesBilingualSearch(item: MediaItem, query: String): Boolean {
            return compileSearchQuery(query).matchesItem(item)
        }

        fun matchesBilingualPerson(personName: String, query: String): Boolean {
            return compileSearchQuery(query).matchesField(personName)
        }

        fun translateBilingualName(rawName: String, targetArabic: Boolean): String {
            val clean = rawName.trim()
            if (clean.isEmpty()) return clean
            val isArInput = containsArabic(clean)
            if (targetArabic) {
                if (isArInput) return clean
                val direct = enToArLookup[clean.lowercase(Locale.ROOT)]?.firstOrNull()
                if (direct != null) return "$direct ($clean)"
                val words = clean.split(WHITESPACE_REGEX)
                val translatedWords = words.map { w ->
                    enToArLookup[w.lowercase(Locale.ROOT)]?.firstOrNull() ?: transliterateLatinWordToArabic(w)
                }
                val arGuess = translatedWords.joinToString(" ").trim()
                return if (arGuess.isNotBlank() && arGuess != clean) "$arGuess ($clean)" else clean
            } else {
                if (!isArInput) return clean
                val direct = arToEnLookup[normalizeArabic(clean)]?.firstOrNull()
                if (direct != null) {
                    val titled = direct.split(' ').joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                    return "$titled ($clean)"
                }
                val enGuess = clean.split(WHITESPACE_REGEX)
                    .joinToString(" ") { transliterateArabicWordToLatin(it) }
                    .trim()
                return if (enGuess.isNotBlank() && enGuess != clean) "$enGuess ($clean)" else clean
            }
        }

        private fun transliterateLatinWordToArabic(word: String): String {
            if (word.isEmpty() || containsArabic(word)) return word
            val lower = word.lowercase(Locale.ROOT)
            enToArLookup[lower]?.firstOrNull()?.let { return it }
            val sb = StringBuilder(word.length)
            var i = 0
            while (i < lower.length) {
                val ch = lower[i]
                val next = lower.getOrNull(i + 1)
                when {
                    ch == 's' && next == 'h' -> { sb.append('ش'); i += 2 }
                    ch == 'c' && next == 'h' -> { sb.append("تش"); i += 2 }
                    ch == 't' && next == 'h' -> { sb.append('ث'); i += 2 }
                    ch == 'k' && next == 'h' -> { sb.append('خ'); i += 2 }
                    ch == 'p' && next == 'h' -> { sb.append('ف'); i += 2 }
                    ch == 'o' && next == 'o' -> { sb.append('و'); i += 2 }
                    ch == 'e' && next == 'e' -> { sb.append('ي'); i += 2 }
                    ch == 'a' -> { if (i == 0) sb.append('أ') else sb.append('ا'); i++ }
                    ch == 'b' || ch == 'p' -> { sb.append('ب'); i++ }
                    ch == 'c' -> { sb.append(if (next in listOf('e', 'i', 'y')) 'س' else 'ك'); i++ }
                    ch == 'd' -> { sb.append('د'); i++ }
                    ch == 'e' -> { if (i == 0) sb.append('إ'); i++ }
                    ch == 'f' || ch == 'v' -> { sb.append('ف'); i++ }
                    ch == 'g' || ch == 'j' -> { sb.append('ج'); i++ }
                    ch == 'h' -> { sb.append('ه'); i++ }
                    ch == 'i' || ch == 'y' -> { sb.append(if (i == 0) 'إ' else 'ي'); i++ }
                    ch == 'k' || ch == 'q' -> { sb.append('ك'); i++ }
                    ch == 'l' -> { sb.append('ل'); i++ }
                    ch == 'm' -> { sb.append('م'); i++ }
                    ch == 'n' -> { sb.append('ن'); i++ }
                    ch == 'o' || ch == 'u' -> { sb.append('و'); i++ }
                    ch == 'r' -> { sb.append('ر'); i++ }
                    ch == 's' -> { sb.append('س'); i++ }
                    ch == 't' -> { sb.append('ت'); i++ }
                    ch == 'w' -> { sb.append('و'); i++ }
                    ch == 'x' -> { sb.append("كس"); i++ }
                    ch == 'z' -> { sb.append('ز'); i++ }
                    else -> i++
                }
            }
            return sb.toString().ifBlank { word }
        }

        private fun transliterateArabicWordToLatin(word: String): String {
            if (word.isEmpty() || !containsArabic(word)) return word
            val norm = normalizeArabic(word)
            arToEnLookup[norm]?.firstOrNull()?.let { matched ->
                return matched.split(' ').joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
            }
            val sb = StringBuilder(word.length)
            for (ch in norm) {
                sb.append(
                    when (ch) {
                        'ا' -> "a"
                        'ب' -> "b"
                        'ت', 'ط' -> "t"
                        'ث' -> "th"
                        'ج' -> "j"
                        'ح', 'ه' -> "h"
                        'خ' -> "kh"
                        'د', 'ض' -> "d"
                        'ذ', 'ز', 'ظ' -> "z"
                        'ر' -> "r"
                        'س', 'ص' -> "s"
                        'ش' -> "sh"
                        'ع' -> "a"
                        'غ' -> "gh"
                        'ف' -> "f"
                        'ق', 'ك' -> "k"
                        'ل' -> "l"
                        'م' -> "m"
                        'ن' -> "n"
                        'و' -> "o"
                        'ي' -> "i"
                        else -> if (ch.isLetterOrDigit()) ch.toString() else ""
                    }
                )
            }
            return sb.toString().replaceFirstChar { it.uppercase() }.ifBlank { word }
        }

        fun isSyntheticOverview(text: String, categoryName: String = ""): Boolean {
            val clean = text.trim()
            if (clean.isEmpty()) return true
            if (clean.startsWith("Available to stream", ignoreCase = true) ||
                clean.startsWith("عمل متاح للمشاهدة")
            ) return true
            if (clean.contains("• الجودة:") && clean.length < 110) return true
            val cat = categoryName.trim()
            if (cat.isNotEmpty() && clean.startsWith(cat, ignoreCase = true) && clean.contains("•") && clean.length < 95) {
                return true
            }
            return false
        }

        private val genreInferenceKeywords: List<Pair<List<String>, Pair<String, String>>> = listOf(
            listOf("action", "أكشن", "اكشن", "قتال") to ("Action" to "أكشن"),
            listOf("drama", "دراما", "درامي") to ("Drama" to "دراما"),
            listOf("horror", "رعب", "مرعب") to ("Horror" to "رعب"),
            listOf("comedy", "كوميديا", "كوميدي") to ("Comedy" to "كوميديا"),
            listOf("thriller", "إثارة", "اثارة", "تشويق") to ("Thriller" to "إثارة"),
            listOf("sci-fi", "science fiction", "خيال علمي") to ("Sci-Fi" to "خيال علمي"),
            listOf("romance", "رومانسي", "رومانسية", "حب") to ("Romance" to "رومانسي"),
            listOf("crime", "جريمة", "جرائم", "مافيا") to ("Crime" to "جريمة"),
            listOf("adventure", "مغامرة", "مغامرات") to ("Adventure" to "مغامرة"),
            listOf("mystery", "غموض", "غامض") to ("Mystery" to "غموض"),
            listOf("fantasy", "فانتازيا", "خيال") to ("Fantasy" to "فانتازيا"),
            listOf("animation", "anime", "cartoon", "أنيمي", "انمي", "كرتون", "أطفال", "kids") to ("Animation" to "أنيمي"),
            listOf("family", "عائلي", "عائلية") to ("Family" to "عائلي"),
            listOf("documentary", "وثائقي", "وثائقية") to ("Documentary" to "وثائقي"),
            listOf("war", "حرب", "حربي") to ("War" to "حرب"),
            listOf("history", "historical", "تاريخي", "تاريخ") to ("History" to "تاريخي"),
            listOf("sport", "sports", "رياضة", "رياضي") to ("Sports" to "رياضة"),
        )

        fun inferGenresFromText(rawText: String, targetArabic: Boolean): List<String> {
            val clean = rawText.trim()
            if (clean.isEmpty()) return emptyList()
            val lower = clean.lowercase(Locale.ROOT)
            val norm = normalizeArabic(clean)
            val found = LinkedHashSet<String>(3)
            for ((triggers, labels) in genreInferenceKeywords) {
                val matched = triggers.any { trigger ->
                    if (containsArabic(trigger)) norm.contains(normalizeArabic(trigger))
                    else Regex("\\b${Regex.escape(trigger)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)
                }
                if (matched) {
                    found += if (targetArabic) labels.second else labels.first
                    if (found.size >= 3) break
                }
            }
            return found.toList()
        }

        fun resolveCardGenreBadges(item: MediaItem, targetArabic: Boolean): List<String> {
            val genericNonGenreLabels = setOf(
                "general", "عام", "vod", "movies", "movie", "series", "أفلام", "مسلسلات",
                "all", "الكل", "4k", "fhd", "hd", "sd", "uhd", "hevc",
            )
            val translated = translateGenres(item.genres, targetArabic)
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.lowercase(Locale.ROOT) !in genericNonGenreLabels }
                .distinct()
            if (translated.isNotEmpty()) return translated.take(2)
            val inferred = inferGenresFromText("${item.categoryName} ${item.title} ${item.overview}", targetArabic)
            if (inferred.isNotEmpty()) return inferred.take(2)
            return emptyList()
        }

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
            val realOverviewAr = item.overviewAr.trim().takeUnless { isSyntheticOverview(it, item.categoryName) }.orEmpty()
            val realOverviewEn = item.overview.trim().takeUnless { isSyntheticOverview(it, item.categoryName) }.orEmpty()
            val raw = if (targetArabic) {
                when {
                    realOverviewAr.isNotBlank() -> realOverviewAr
                    containsArabic(realOverviewEn) -> realOverviewEn
                    realOverviewEn.isNotBlank() -> "${buildArabicSummary(item, localizedGenres)}\n\n$realOverviewEn"
                    else -> buildArabicSummary(item, localizedGenres)
                }
            } else {
                realOverviewEn.ifBlank { realOverviewAr }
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
