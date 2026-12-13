package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.PlexoAppTheme

enum class ThemeNavPlacement {
    TOP_PILL,
    BOTTOM_FLOAT_BAR,
    SIDE_RAIL,
}

enum class ThemeIconStyle {
    FILLED_CIRCLE,
    OUTLINED_FRAME,
    PILL_BADGE,
    SHARP_TILE,
}

enum class ThemeHomeLayout {
    CINEMA_BANNER_ROWS,
    COMPACT_TILES_GRID,
    SPOTLIGHT_SPLIT,
}

@Immutable
data class PlexoThemeSpec(
    val id: PlexoAppTheme,
    val titleAr: String,
    val titleEn: String,
    val shapeStyleAr: String,
    val shapeStyleEn: String,
    val navPlacement: ThemeNavPlacement,
    val iconStyle: ThemeIconStyle,
    val homeLayout: ThemeHomeLayout,
    val obsidianBlack: Color,
    val midnightSurface: Color,
    val elevatedSlate: Color,
    val surfaceHighlight: Color,
    val primary: Color,
    val primaryDark: Color,
    val secondary: Color,
    val tertiary: Color,
    val emerald: Color,
    val sky: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderSubtle: Color,
    val errorRose: Color,
    val warningAmber: Color,
    val shapes: Shapes,
    val badgeLabel: String = "4K",
    val brandGlowTop: Color = primary,
    val iconOnlyNavButtons: Boolean = false,
) {
    fun toColorScheme(): ColorScheme = darkColorScheme(
        primary = primary,
        onPrimary = textPrimary,
        primaryContainer = primaryDark,
        onPrimaryContainer = textPrimary,
        secondary = secondary,
        onSecondary = obsidianBlack,
        secondaryContainer = elevatedSlate,
        onSecondaryContainer = secondary,
        tertiary = sky,
        onTertiary = obsidianBlack,
        background = obsidianBlack,
        onBackground = textPrimary,
        surface = midnightSurface,
        onSurface = textPrimary,
        surfaceVariant = elevatedSlate,
        onSurfaceVariant = textSecondary,
        surfaceContainerLow = midnightSurface,
        surfaceContainer = elevatedSlate,
        surfaceContainerHigh = surfaceHighlight,
        outline = borderSubtle,
        error = errorRose,
        onError = textPrimary,
    )
}

object PlexoThemeCatalog {
    val netflixCinema = PlexoThemeSpec(
        id = PlexoAppTheme.NETFLIX_CINEMA,
        titleAr = "موديل نتفليكس (Netflix)",
        titleEn = "Netflix Studio",
        shapeStyleAr = "شريط علوي • سينما حمراء وحواف حادة",
        shapeStyleEn = "Top Bar • Bold Cinema Red",
        navPlacement = ThemeNavPlacement.TOP_PILL,
        iconStyle = ThemeIconStyle.FILLED_CIRCLE,
        homeLayout = ThemeHomeLayout.CINEMA_BANNER_ROWS,
        obsidianBlack = Color(0xFF0A0A0D),
        midnightSurface = Color(0xFF141418),
        elevatedSlate = Color(0xFF1E1E24),
        surfaceHighlight = Color(0xFF2B2B34),
        primary = Color(0xFFE50914),
        primaryDark = Color(0xFFB20710),
        secondary = Color(0xFFF5F5F1),
        tertiary = Color(0xFFE50914),
        emerald = Color(0xFF22C55E),
        sky = Color(0xFFE5E7EB),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB3B3B8),
        textMuted = Color(0xFF73737C),
        borderSubtle = Color(0xFF2E2E38),
        errorRose = Color(0xFFFF4D6D),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = RoundedCornerShape(4.dp),
            medium = RoundedCornerShape(8.dp),
            large = RoundedCornerShape(12.dp),
            extraLarge = RoundedCornerShape(18.dp),
        ),
        badgeLabel = "N • 4K",
        brandGlowTop = Color(0xFFE50914),
    )

    val primeVideo = PlexoThemeSpec(
        id = PlexoAppTheme.PRIME_VIDEO,
        titleAr = "موديل برايم فيديو (Prime Video)",
        titleEn = "Prime Video",
        shapeStyleAr = "شريط علوي • أزرق برايم وبانر عريض",
        shapeStyleEn = "Top Bar • Prime Azure Spotlight",
        navPlacement = ThemeNavPlacement.TOP_PILL,
        iconStyle = ThemeIconStyle.OUTLINED_FRAME,
        homeLayout = ThemeHomeLayout.SPOTLIGHT_SPLIT,
        obsidianBlack = Color(0xFF0B1117),
        midnightSurface = Color(0xFF0F171E),
        elevatedSlate = Color(0xFF1A242F),
        surfaceHighlight = Color(0xFF253445),
        primary = Color(0xFF00A8E1),
        primaryDark = Color(0xFF007EB9),
        secondary = Color(0xFFFF9900),
        tertiary = Color(0xFF38BDF8),
        emerald = Color(0xFF10E09A),
        sky = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF2F6FA),
        textSecondary = Color(0xFF9FB1C3),
        textMuted = Color(0xFF637689),
        borderSubtle = Color(0xFF2B3C4E),
        errorRose = Color(0xFFFB7185),
        warningAmber = Color(0xFFFF9900),
        shapes = Shapes(
            small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(14.dp),
            extraLarge = RoundedCornerShape(20.dp),
        ),
        badgeLabel = "PRIME",
        brandGlowTop = Color(0xFF00A8E1),
    )

    val shahidVip = PlexoThemeSpec(
        id = PlexoAppTheme.SHAHID_VIP,
        titleAr = "موديل شاهد VIP (Shahid)",
        titleEn = "Shahid VIP",
        shapeStyleAr = "شريط سفلي • أخضر شاهد وبنفسجي VIP",
        shapeStyleEn = "Bottom Float • Shahid VIP Aura",
        navPlacement = ThemeNavPlacement.BOTTOM_FLOAT_BAR,
        iconStyle = ThemeIconStyle.PILL_BADGE,
        homeLayout = ThemeHomeLayout.SPOTLIGHT_SPLIT,
        obsidianBlack = Color(0xFF070C18),
        midnightSurface = Color(0xFF0E1629),
        elevatedSlate = Color(0xFF16213D),
        surfaceHighlight = Color(0xFF223158),
        primary = Color(0xFF00E5A3),
        primaryDark = Color(0xFF00B884),
        secondary = Color(0xFFFBBF24),
        tertiary = Color(0xFF8B5CF6),
        emerald = Color(0xFF00E5A3),
        sky = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFA7B7D4),
        textMuted = Color(0xFF67799E),
        borderSubtle = Color(0xFF293B66),
        errorRose = Color(0xFFFF4D6D),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(30.dp),
        ),
        badgeLabel = "VIP",
        brandGlowTop = Color(0xFF00E5A3),
    )

    val disneyPlus = PlexoThemeSpec(
        id = PlexoAppTheme.DISNEY_PLUS,
        titleAr = "موديل ديزني+ (Disney+)",
        titleEn = "Disney+ Starlight",
        shapeStyleAr = "قائمة جانبية • أزرق نجمي وشبكة حديثة",
        shapeStyleEn = "Side Rail • Starlight Glass Grid",
        navPlacement = ThemeNavPlacement.SIDE_RAIL,
        iconStyle = ThemeIconStyle.PILL_BADGE,
        homeLayout = ThemeHomeLayout.COMPACT_TILES_GRID,
        obsidianBlack = Color(0xFF040714),
        midnightSurface = Color(0xFF0B1228),
        elevatedSlate = Color(0xFF131E3E),
        surfaceHighlight = Color(0xFF1D2D5A),
        primary = Color(0xFF0063E5),
        primaryDark = Color(0xFF004BB5),
        secondary = Color(0xFF1CE7FF),
        tertiary = Color(0xFF60A5FA),
        emerald = Color(0xFF1CE7FF),
        sky = Color(0xFF93C5FD),
        textPrimary = Color(0xFFF9F9F9),
        textSecondary = Color(0xFFCACACA),
        textMuted = Color(0xFF7B88A8),
        borderSubtle = Color(0xFF283B6E),
        errorRose = Color(0xFFFB7185),
        warningAmber = Color(0xFFFBBF24),
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(26.dp),
        ),
        badgeLabel = "D+ 4K",
        brandGlowTop = Color(0xFF0063E5),
    )

    val crimsonCinema = PlexoThemeSpec(
        id = PlexoAppTheme.CRIMSON_CINEMA,
        titleAr = "سينما كلاسيك (أحمر وذهبي)",
        titleEn = "Crimson Cinema",
        shapeStyleAr = "شريط علوي • أيقونات دائرية",
        shapeStyleEn = "Top Bar • Circle Icons",
        navPlacement = ThemeNavPlacement.TOP_PILL,
        iconStyle = ThemeIconStyle.FILLED_CIRCLE,
        homeLayout = ThemeHomeLayout.CINEMA_BANNER_ROWS,
        obsidianBlack = Color(0xFF060815),
        midnightSurface = Color(0xFF0E1426),
        elevatedSlate = Color(0xFF161F38),
        surfaceHighlight = Color(0xFF212E52),
        primary = Color(0xFFFF2E55),
        primaryDark = Color(0xFFD91642),
        secondary = Color(0xFFFFB830),
        tertiary = Color(0xFF8B5CF6),
        emerald = Color(0xFF10E09A),
        sky = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFA6B4CF),
        textMuted = Color(0xFF6B7B9C),
        borderSubtle = Color(0xFF293659),
        errorRose = Color(0xFFFF4D6D),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
    )

    val emeraldMatrix = PlexoThemeSpec(
        id = PlexoAppTheme.EMERALD_MATRIX,
        titleAr = "نيون زمردي (قائمة جانبية)",
        titleEn = "Emerald Matrix",
        shapeStyleAr = "شريط جانبي • شبكة مكثفة",
        shapeStyleEn = "Side Rail • Dense Grid",
        navPlacement = ThemeNavPlacement.SIDE_RAIL,
        iconStyle = ThemeIconStyle.SHARP_TILE,
        homeLayout = ThemeHomeLayout.COMPACT_TILES_GRID,
        obsidianBlack = Color(0xFF040B08),
        midnightSurface = Color(0xFF0A1914),
        elevatedSlate = Color(0xFF102820),
        surfaceHighlight = Color(0xFF183A2F),
        primary = Color(0xFF10E09A),
        primaryDark = Color(0xFF059669),
        secondary = Color(0xFF22D3EE),
        tertiary = Color(0xFF34D399),
        emerald = Color(0xFF10E09A),
        sky = Color(0xFF22D3EE),
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFF99C8B6),
        textMuted = Color(0xFF5F8D7B),
        borderSubtle = Color(0xFF1C4538),
        errorRose = Color(0xFFFB7185),
        warningAmber = Color(0xFFFBBF24),
        shapes = Shapes(
            small = RoundedCornerShape(3.dp),
            medium = RoundedCornerShape(6.dp),
            large = RoundedCornerShape(10.dp),
            extraLarge = RoundedCornerShape(14.dp),
        ),
    )

    val royalGoldLuxe = PlexoThemeSpec(
        id = PlexoAppTheme.ROYAL_GOLD_LUXE,
        titleAr = "فخامة ملكية (شريط سفلي عائم)",
        titleEn = "Royal Gold Luxe",
        shapeStyleAr = "شريط سفلي عائم • واجهة بارزة",
        shapeStyleEn = "Floating Bottom • Spotlight",
        navPlacement = ThemeNavPlacement.BOTTOM_FLOAT_BAR,
        iconStyle = ThemeIconStyle.OUTLINED_FRAME,
        homeLayout = ThemeHomeLayout.SPOTLIGHT_SPLIT,
        obsidianBlack = Color(0xFF0D0906),
        midnightSurface = Color(0xFF1A120B),
        elevatedSlate = Color(0xFF271C12),
        surfaceHighlight = Color(0xFF3A291A),
        primary = Color(0xFFF5B841),
        primaryDark = Color(0xFFD97706),
        secondary = Color(0xFFFFE082),
        tertiary = Color(0xFFF97316),
        emerald = Color(0xFF34D399),
        sky = Color(0xFFFCD34D),
        textPrimary = Color(0xFFFFFBF2),
        textSecondary = Color(0xFFD6C2A5),
        textMuted = Color(0xFF8C775C),
        borderSubtle = Color(0xFF473522),
        errorRose = Color(0xFFFB7185),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(34.dp),
        ),
    )

    val oceanSapphire = PlexoThemeSpec(
        id = PlexoAppTheme.OCEAN_SAPPHIRE,
        titleAr = "أزرق ياقوتي (جانبي كريستال)",
        titleEn = "Ocean Sapphire",
        shapeStyleAr = "شريط جانبي • شارات كريستال",
        shapeStyleEn = "Side Rail • Crystal Badges",
        navPlacement = ThemeNavPlacement.SIDE_RAIL,
        iconStyle = ThemeIconStyle.PILL_BADGE,
        homeLayout = ThemeHomeLayout.CINEMA_BANNER_ROWS,
        obsidianBlack = Color(0xFF040916),
        midnightSurface = Color(0xFF0B162D),
        elevatedSlate = Color(0xFF122347),
        surfaceHighlight = Color(0xFF1B3363),
        primary = Color(0xFF38BDF8),
        primaryDark = Color(0xFF0284C7),
        secondary = Color(0xFFFBBF24),
        tertiary = Color(0xFF6366F1),
        emerald = Color(0xFF10E09A),
        sky = Color(0xFF7DD3FC),
        textPrimary = Color(0xFFF0F9FF),
        textSecondary = Color(0xFFA2BDD9),
        textMuted = Color(0xFF647FA0),
        borderSubtle = Color(0xFF223C6D),
        errorRose = Color(0xFFF43F5E),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = CutCornerShape(5.dp),
            medium = CutCornerShape(11.dp),
            large = CutCornerShape(16.dp),
            extraLarge = CutCornerShape(22.dp),
        ),
    )

    val amethystNeon = PlexoThemeSpec(
        id = PlexoAppTheme.AMETHYST_NEON,
        titleAr = "بنفسجي نيون (كبسولة سفلية)",
        titleEn = "Amethyst Neon",
        shapeStyleAr = "شريط سفلي • بطاقات نيون",
        shapeStyleEn = "Bottom Capsule • Neon Tiles",
        navPlacement = ThemeNavPlacement.BOTTOM_FLOAT_BAR,
        iconStyle = ThemeIconStyle.FILLED_CIRCLE,
        homeLayout = ThemeHomeLayout.COMPACT_TILES_GRID,
        obsidianBlack = Color(0xFF0A0514),
        midnightSurface = Color(0xFF150B29),
        elevatedSlate = Color(0xFF21133E),
        surfaceHighlight = Color(0xFF311E59),
        primary = Color(0xFFA855F7),
        primaryDark = Color(0xFF7E22CE),
        secondary = Color(0xFFEC4899),
        tertiary = Color(0xFF38BDF8),
        emerald = Color(0xFF2DD4BF),
        sky = Color(0xFFC084FC),
        textPrimary = Color(0xFFFAF5FF),
        textSecondary = Color(0xFFC4B5DF),
        textMuted = Color(0xFF7E6AA8),
        borderSubtle = Color(0xFF3E266B),
        errorRose = Color(0xFFFB7185),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp),
        ),
    )

    val slateMono = PlexoThemeSpec(
        id = PlexoAppTheme.SLATE_MONO,
        titleAr = "تيتانيوم داكن (معماري علوي)",
        titleEn = "Titanium Minimal",
        shapeStyleAr = "شريط علوي • زوايا حادة بارزة",
        shapeStyleEn = "Top Pill • Architectural Split",
        navPlacement = ThemeNavPlacement.TOP_PILL,
        iconStyle = ThemeIconStyle.SHARP_TILE,
        homeLayout = ThemeHomeLayout.SPOTLIGHT_SPLIT,
        obsidianBlack = Color(0xFF08090B),
        midnightSurface = Color(0xFF121418),
        elevatedSlate = Color(0xFF1B1E24),
        surfaceHighlight = Color(0xFF272B33),
        primary = Color(0xFFE11D48),
        primaryDark = Color(0xFFBE123C),
        secondary = Color(0xFFE2E8F0),
        tertiary = Color(0xFF94A3B8),
        emerald = Color(0xFF10E09A),
        sky = Color(0xFF60A5FA),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB3B9C4),
        textMuted = Color(0xFF707784),
        borderSubtle = Color(0xFF323742),
        errorRose = Color(0xFFFF4D6D),
        warningAmber = Color(0xFFF59E0B),
        shapes = Shapes(
            small = RoundedCornerShape(2.dp),
            medium = RoundedCornerShape(4.dp),
            large = RoundedCornerShape(8.dp),
            extraLarge = RoundedCornerShape(12.dp),
        ),
    )

    val kidsWonderland = PlexoThemeSpec(
        id = PlexoAppTheme.KIDS_WONDERLAND,
        titleAr = "عالم الأطفال والأنيمي (Kids)",
        titleEn = "Kids & Anime Wonderland",
        shapeStyleAr = "شريط علوي • ألوان مرحة وحواف ناعمة",
        shapeStyleEn = "Top Bar • Playful Rounded Bubbles",
        navPlacement = ThemeNavPlacement.TOP_PILL,
        iconStyle = ThemeIconStyle.FILLED_CIRCLE,
        homeLayout = ThemeHomeLayout.COMPACT_TILES_GRID,
        obsidianBlack = Color(0xFF0A1428),
        midnightSurface = Color(0xFF112142),
        elevatedSlate = Color(0xFF1A315E),
        surfaceHighlight = Color(0xFF264580),
        primary = Color(0xFF00C2FF),
        primaryDark = Color(0xFF0284C7),
        secondary = Color(0xFFFFD166),
        tertiary = Color(0xFFFF6B9D),
        emerald = Color(0xFF06D6A0),
        sky = Color(0xFF67E8F9),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFBAE6FD),
        textMuted = Color(0xFF7DD3FC),
        borderSubtle = Color(0xFF38BDF8).copy(alpha = 0.45f),
        errorRose = Color(0xFFFF6B9D),
        warningAmber = Color(0xFFFFD166),
        shapes = Shapes(
            small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(34.dp),
        ),
        badgeLabel = "KIDS",
        brandGlowTop = Color(0xFF00C2FF),
    )

    val sportsArena = PlexoThemeSpec(
        id = PlexoAppTheme.SPORTS_ARENA,
        titleAr = "ملعب البطولات الرياضي (Sports)",
        titleEn = "Sports Stadium Arena",
        shapeStyleAr = "شريط علوي • عشب الاستاد وذهب البطولات",
        shapeStyleEn = "Top Bar • Stadium Pitch & Championship Gold",
        navPlacement = ThemeNavPlacement.TOP_PILL,
        iconStyle = ThemeIconStyle.SHARP_TILE,
        homeLayout = ThemeHomeLayout.SPOTLIGHT_SPLIT,
        obsidianBlack = Color(0xFF050B08),
        midnightSurface = Color(0xFF0B1811),
        elevatedSlate = Color(0xFF12261C),
        surfaceHighlight = Color(0xFF1B3A2B),
        primary = Color(0xFF00E676),
        primaryDark = Color(0xFF00B248),
        secondary = Color(0xFFFFC400),
        tertiary = Color(0xFF00B0FF),
        emerald = Color(0xFF00E676),
        sky = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFA7F3D0),
        textMuted = Color(0xFF6EE7B7),
        borderSubtle = Color(0xFF10B981).copy(alpha = 0.45f),
        errorRose = Color(0xFFFF4D6D),
        warningAmber = Color(0xFFFFC400),
        shapes = Shapes(
            small = RoundedCornerShape(4.dp),
            medium = RoundedCornerShape(8.dp),
            large = RoundedCornerShape(12.dp),
            extraLarge = RoundedCornerShape(16.dp),
        ),
        badgeLabel = "SPORT",
        brandGlowTop = Color(0xFF00E676),
    )

    val symbolVertical = PlexoThemeSpec(
        id = PlexoAppTheme.SYMBOL_VERTICAL,
        titleAr = "أيقونات عمودية (رموز فقط)",
        titleEn = "Vertical Symbols (Icon Only)",
        shapeStyleAr = "أزرار رئيسية عمودية • رموز فقط بدون نصوص",
        shapeStyleEn = "Vertical Main Buttons • Icon Symbols Only",
        navPlacement = ThemeNavPlacement.SIDE_RAIL,
        iconStyle = ThemeIconStyle.PILL_BADGE,
        homeLayout = ThemeHomeLayout.SPOTLIGHT_SPLIT,
        obsidianBlack = Color(0xFF06090F),
        midnightSurface = Color(0xFF0D1420),
        elevatedSlate = Color(0xFF142033),
        surfaceHighlight = Color(0xFF1F304A),
        primary = Color(0xFF00E5FF),
        primaryDark = Color(0xFF0099B8),
        secondary = Color(0xFFFF6B4A),
        tertiary = Color(0xFF10E09A),
        emerald = Color(0xFF10E09A),
        sky = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF9FB4CC),
        textMuted = Color(0xFF647B96),
        borderSubtle = Color(0xFF223654),
        errorRose = Color(0xFFFF4D6D),
        warningAmber = Color(0xFFFBBF24),
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        badgeLabel = "◈",
        brandGlowTop = Color(0xFF00E5FF),
        iconOnlyNavButtons = true,
    )

    val allThemes: List<PlexoThemeSpec> = listOf(
        netflixCinema,
        primeVideo,
        shahidVip,
        disneyPlus,
        crimsonCinema,
        emeraldMatrix,
        royalGoldLuxe,
        oceanSapphire,
        amethystNeon,
        slateMono,
        kidsWonderland,
        sportsArena,
        symbolVertical,
    )

    fun resolve(theme: PlexoAppTheme): PlexoThemeSpec = when (theme) {
        PlexoAppTheme.NETFLIX_CINEMA -> netflixCinema
        PlexoAppTheme.PRIME_VIDEO -> primeVideo
        PlexoAppTheme.SHAHID_VIP -> shahidVip
        PlexoAppTheme.DISNEY_PLUS -> disneyPlus
        PlexoAppTheme.CRIMSON_CINEMA -> crimsonCinema
        PlexoAppTheme.EMERALD_MATRIX -> emeraldMatrix
        PlexoAppTheme.ROYAL_GOLD_LUXE -> royalGoldLuxe
        PlexoAppTheme.OCEAN_SAPPHIRE -> oceanSapphire
        PlexoAppTheme.AMETHYST_NEON -> amethystNeon
        PlexoAppTheme.SLATE_MONO -> slateMono
        PlexoAppTheme.KIDS_WONDERLAND -> kidsWonderland
        PlexoAppTheme.SPORTS_ARENA -> sportsArena
        PlexoAppTheme.SYMBOL_VERTICAL -> symbolVertical
    }
}

val LocalPlexoPalette = compositionLocalOf { PlexoThemeCatalog.crimsonCinema }

val PlexoShapes = PlexoThemeCatalog.crimsonCinema.shapes

@Composable
fun PlexoTheme(
    appTheme: PlexoAppTheme = PlexoAppTheme.CRIMSON_CINEMA,
    content: @Composable () -> Unit,
) {
    val spec = PlexoThemeCatalog.resolve(appTheme)
    val colorScheme = remember(spec) { spec.toColorScheme() }
    CompositionLocalProvider(LocalPlexoPalette provides spec) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PlexoTypography,
            shapes = spec.shapes,
            content = content,
        )
    }
}
