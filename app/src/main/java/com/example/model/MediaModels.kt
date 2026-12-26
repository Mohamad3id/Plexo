package com.example.model

enum class AuthMethod {
    USERNAME_PASSWORD,
    ACTIVATION_CODE_12,
    M3U_PLAYLIST,
    XTREAM_SERVER,
}

enum class MediaType {
    LIVE,
    MOVIE,
    SERIES,
}

enum class PicturePreset(
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val sharpnessBoost: Float,
) {
    STANDARD(0f, 1.0f, 1.0f, 0f),
    VIVID_CINEMA(0.04f, 1.15f, 1.22f, 0.35f),
    ULTRA_SHARP_LIVE(0.06f, 1.24f, 1.16f, 0.75f),
    SPORT_MOTION(0.08f, 1.18f, 1.28f, 0.60f),
    ULTRA_HDR(0.05f, 1.28f, 1.32f, 1.0f),
}

enum class AppLanguage {
    SYSTEM,
    ARABIC,
    ENGLISH,
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    PAUSED,
}

enum class OriginRegion {
    ALL,
    ARABIC,
    FOREIGN,
    ASIAN,
    INDIAN,
    TURKISH,
}

enum class PlayerEngineMode {
    AUTO,
    ULTRA_4K,
    EXOPLAYER,
    VLC,
    SYSTEM,
}

enum class WeatherCondition {
    CLEAR,
    CLOUDY,
    FOG,
    RAIN,
    STORM,
    SNOW,
}

data class WeatherInfo(
    val city: String,
    val country: String,
    val temperatureC: Int,
    val condition: WeatherCondition,
    val timezoneId: String = "",
    val fetchedAtMs: Long = System.currentTimeMillis(),
)

data class MediaItem(
    val id: String,
    val serverId: Long,
    val title: String,
    val originalTitle: String,
    val groupKey: String,
    val categoryName: String,
    val type: MediaType,
    val streamUrl: String,
    val posterUrl: String,
    val backdropUrl: String,
    val overview: String,
    val overviewAr: String = "",
    val genres: List<String>,
    val year: Int,
    val rating: Double,
    val durationMinutes: Int,
    val qualityLabel: String,
    val audioLanguages: List<String>,
    val subtitleLanguages: List<String>,
    val cast: List<String>,
    val director: String,
    val addedTimestamp: Long,
    val seriesId: String = "",
    val containerExtension: String = "mp4",
    val serverOrder: Int = 0,
    val trailerUrl: String = "",
)

data class ServerVersion(
    val mediaId: String,
    val title: String,
    val categoryName: String,
    val qualityBadge: String,
    val audioLabel: String,
    val containerFormat: String,
    val streamUrl: String,
    val resolutionRank: Int,
    val posterUrl: String = "",
    val languageCode: String = "",
    val languageFlag: String = "",
    val languageLabel: String = "",
    val matchReason: String = "",
)

data class EpisodeItem(
    val id: String,
    val seriesId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String,
    val durationMinutes: Int,
    val streamUrl: String,
    val stillUrl: String,
    val qualityLabel: String = "FHD 1080p",
)

data class PersonCredits(
    val personName: String,
    val isDirector: Boolean,
    val works: List<MediaItem>,
    val photoUrl: String = "",
    val bio: String = "",
    val isLoadingProfile: Boolean = false,
    val newlyAddedCount: Int = 0,
)

data class PlaybackConfig(
    val mediaId: String,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val isLive: Boolean,
    val posterUrl: String,
    val resumePositionMs: Long = 0L,
    val mediaType: MediaType = MediaType.MOVIE,
    val isOffline: Boolean = false,
    val seriesId: String = "",
    val nextEpisodeTitle: String? = null,
    val nextEpisodeUrl: String? = null,
    val nextEpisodeId: String? = null,
    val isTrailerPreview: Boolean = false,
    val qualityLabel: String = "",
)

data class EpgProgram(
    val id: String,
    val channelId: String,
    val title: String,
    val description: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
) {
    fun isCurrentAt(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs in startTimeMs until endTimeMs

    fun progressAt(nowMs: Long = System.currentTimeMillis()): Float {
        val span = (endTimeMs - startTimeMs).coerceAtLeast(1L)
        return ((nowMs - startTimeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

data class ChannelEpgSummary(
    val current: EpgProgram? = null,
    val next: EpgProgram? = null,
    val upcoming: List<EpgProgram> = emptyList(),
)

data class ServerSpeedReport(
    val latencyMs: Long? = null,
    val isTesting: Boolean = false,
    val isReachable: Boolean = true,
    val checkedAtMs: Long = 0L,
)

enum class SubtitleColorOption(val argb: Int) {
    WHITE(0xFFFFFFFF.toInt()),
    GOLD(0xFFF5B841.toInt()),
    YELLOW(0xFFFFEB3B.toInt()),
    CYAN(0xFF38BDF8.toInt()),
}

data class SubtitleStyleConfig(
    val fontSizeSp: Float = 18f,
    val colorOption: SubtitleColorOption = SubtitleColorOption.WHITE,
)

data class AppUpdateInfo(
    val currentVersionName: String,
    val currentVersionCode: Int,
    val latestVersionName: String,
    val latestVersionCode: Int?,
    val releaseTag: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val assetUpdatedAtMs: Long,
    val releaseFingerprint: String,
    val isUpdateAvailable: Boolean,
)

enum class RemoteColorButton {
    RED,
    GREEN,
    YELLOW,
    BLUE,
}

enum class RemoteColorAction {
    OPEN_LIVE_TV,
    OPEN_MOVIES,
    OPEN_SERIES,
    OPEN_FAVORITES,
    TOGGLE_FAVORITE,
    OPEN_SEARCH,
    OPEN_SETTINGS,
    SWITCH_PLAYER_ENGINE,
    TOGGLE_LANGUAGE,
    REFRESH_SERVER,
    SWITCH_SERVER,
    OPEN_QR_PAIRING,
    NONE,
}

data class RemoteColorShortcutsConfig(
    val red: RemoteColorAction = RemoteColorAction.OPEN_LIVE_TV,
    val green: RemoteColorAction = RemoteColorAction.TOGGLE_FAVORITE,
    val yellow: RemoteColorAction = RemoteColorAction.OPEN_SEARCH,
    val blue: RemoteColorAction = RemoteColorAction.OPEN_SETTINGS,
) {
    fun actionFor(button: RemoteColorButton): RemoteColorAction = when (button) {
        RemoteColorButton.RED -> red
        RemoteColorButton.GREEN -> green
        RemoteColorButton.YELLOW -> yellow
        RemoteColorButton.BLUE -> blue
    }

    fun withAction(button: RemoteColorButton, action: RemoteColorAction): RemoteColorShortcutsConfig = when (button) {
        RemoteColorButton.RED -> copy(red = action)
        RemoteColorButton.GREEN -> copy(green = action)
        RemoteColorButton.YELLOW -> copy(yellow = action)
        RemoteColorButton.BLUE -> copy(blue = action)
    }
}

enum class PlexoProfileMode {
    ORIGINAL,
    KIDS,
    SPORTS,
    CUSTOM;

    companion object {
        fun resolve(raw: String?, isKidsFallback: Boolean): PlexoProfileMode {
            val matched = entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
            return when {
                matched != null -> matched
                isKidsFallback -> KIDS
                else -> ORIGINAL
            }
        }
    }
}

enum class SportCategory {
    ALL,
    FOOTBALL,
    BASKETBALL,
    MOTORSPORT,
    TENNIS,
    COMBAT,
}

@kotlinx.serialization.Serializable
data class FollowedTeam(
    val teamId: String,
    val teamName: String,
    val teamNameAr: String = "",
    val logoUrl: String = "",
    val sportSlug: String = "soccer",
    val leagueSlug: String = "eng.1",
    val leagueName: String = "",
) {
    fun displayName(isArabic: Boolean): String =
        if (isArabic) teamNameAr.ifBlank { teamName } else teamName.ifBlank { teamNameAr }
}

data class TeamStatMetric(
    val label: String,
    val value: String,
)

data class TeamScheduleItem(
    val eventId: String,
    val title: String,
    val leagueName: String,
    val dateLabel: String,
    val statusBadge: String,
    val scoreLine: String,
    val homeTeamName: String = "",
    val awayTeamName: String = "",
    val homeTeamLogo: String = "",
    val awayTeamLogo: String = "",
    val isCompleted: Boolean = false,
    val isLiveNow: Boolean = false,
)

data class TeamDetailsUiState(
    val team: FollowedTeam,
    val isLoading: Boolean = false,
    val recordSummary: String = "",
    val standingSummary: String = "",
    val stats: List<TeamStatMetric> = emptyList(),
    val upcomingMatches: List<TeamScheduleItem> = emptyList(),
    val recentResults: List<TeamScheduleItem> = emptyList(),
    val errorMessage: String? = null,
)

data class WorldSportsEvent(
    val id: String,
    val category: SportCategory,
    val leagueName: String,
    val title: String,
    val subtitle: String,
    val statusBadge: String,
    val isLiveNow: Boolean,
    val startTimeMs: Long,
    val scoreSummary: String = "",
    val venue: String = "",
    val homeTeamId: String = "",
    val awayTeamId: String = "",
    val homeTeamName: String = "",
    val awayTeamName: String = "",
    val homeTeamNameEn: String = "",
    val awayTeamNameEn: String = "",
    val homeTeamLogo: String = "",
    val awayTeamLogo: String = "",
    val homeScore: String = "",
    val awayScore: String = "",
    val homeRecord: String = "",
    val awayRecord: String = "",
    val sportSlug: String = "",
    val leagueSlug: String = "",
    val isArabEvent: Boolean = false,
    val isCompleted: Boolean = false,
    val isTodayEvent: Boolean = false,
    val broadcastNetworks: List<String> = emptyList(),
)

enum class PlexoAppTheme {
    NETFLIX_CINEMA,
    PRIME_VIDEO,
    SHAHID_VIP,
    DISNEY_PLUS,
    CRIMSON_CINEMA,
    EMERALD_MATRIX,
    ROYAL_GOLD_LUXE,
    OCEAN_SAPPHIRE,
    AMETHYST_NEON,
    SLATE_MONO,
    KIDS_WONDERLAND,
    SPORTS_ARENA,
    SYMBOL_VERTICAL,
    MODERN_CINEMA,
}

enum class ServerUpdateInterval(val hours: Int) {
    MANUAL_ONLY(0),
    EVERY_6_HOURS(6),
    EVERY_12_HOURS(12),
    EVERY_24_HOURS(24),
}

@kotlinx.serialization.Serializable
data class HomeSectionVisibility(
    val showWeatherClock: Boolean = true,
    val showQuickAccess: Boolean = true,
    val showHeroSpotlight: Boolean = true,
    val showContinueWatching: Boolean = true,
    val showPickedMovies: Boolean = true,
    val showPickedSeries: Boolean = true,
    val showFavorites: Boolean = true,
    val showSportsHub: Boolean = true,
    val showSportsQuickNav: Boolean = true,
) {
    fun enabledCount(): Int = listOf(
        showWeatherClock,
        showQuickAccess,
        showHeroSpotlight,
        showContinueWatching,
        showPickedMovies,
        showPickedSeries,
        showFavorites,
        showSportsHub,
        showSportsQuickNav,
    ).count { it }

    companion object {
        const val TOTAL_SECTIONS = 9
    }
}

@kotlinx.serialization.Serializable
enum class AntiBlockMode {
    OFF,
    DOH_ANTI_BLOCK,
    CUSTOM_PROXY,
}

@kotlinx.serialization.Serializable
enum class DohProvider(
    val labelAr: String,
    val labelEn: String,
    val host: String,
    val queryUrl: String,
    val bootstrapIps: List<String>,
) {
    CLOUDFLARE(
        labelAr = "Cloudflare 1.1.1.1",
        labelEn = "Cloudflare 1.1.1.1",
        host = "cloudflare-dns.com",
        queryUrl = "https://cloudflare-dns.com/dns-query",
        bootstrapIps = listOf("1.1.1.1", "1.0.0.1"),
    ),
    GOOGLE(
        labelAr = "Google 8.8.8.8",
        labelEn = "Google 8.8.8.8",
        host = "dns.google",
        queryUrl = "https://dns.google/resolve",
        bootstrapIps = listOf("8.8.8.8", "8.8.4.4"),
    ),
    QUAD9(
        labelAr = "Quad9 9.9.9.9",
        labelEn = "Quad9 9.9.9.9",
        host = "dns.quad9.net",
        queryUrl = "https://dns.quad9.net:5053/dns-query",
        bootstrapIps = listOf("9.9.9.9", "149.112.112.112"),
    ),
    ADGUARD(
        labelAr = "AdGuard DNS",
        labelEn = "AdGuard DNS",
        host = "dns.adguard-dns.com",
        queryUrl = "https://dns.adguard-dns.com/resolve",
        bootstrapIps = listOf("94.140.14.14", "94.140.15.15"),
    ),
}

@kotlinx.serialization.Serializable
enum class ProxyProtocol {
    SOCKS5,
    HTTP,
}

@kotlinx.serialization.Serializable
data class NetworkProtectionConfig(
    val mode: AntiBlockMode = AntiBlockMode.DOH_ANTI_BLOCK,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val proxyProtocol: ProxyProtocol = ProxyProtocol.SOCKS5,
    val proxyHost: String = "",
    val proxyPort: Int = 1080,
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val bypassLocalAddresses: Boolean = true,
) {
    val isProxyConfigured: Boolean
        get() = mode == AntiBlockMode.CUSTOM_PROXY &&
            proxyHost.trim().isNotEmpty() &&
            proxyPort in 1..65535
}

data class NetworkProtectionStatus(
    val isSystemVpnActive: Boolean = false,
    val isTesting: Boolean = false,
    val lastTestOk: Boolean? = null,
    val lastLatencyMs: Long = 0L,
    val lastExitIp: String = "",
    val lastCountryCode: String = "",
    val lastMessageAr: String = "",
    val lastMessageEn: String = "",
)

