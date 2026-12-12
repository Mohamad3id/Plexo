package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.network.InternetSpeedReport
import com.example.data.network.InternetSpeedService
import com.example.localization.PlexoStrings
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibrantViolet
import kotlinx.coroutines.launch

@Composable
fun InternetSpeedScreen(
    strings: PlexoStrings,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isTesting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var report by remember { mutableStateOf<InternetSpeedReport?>(null) }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(260),
        label = "speed_test_progress",
    )

    val triggerTest: () -> Unit = {
        if (!isTesting) {
            scope.launch {
                isTesting = true
                progress = 0.05f
                report = InternetSpeedService.runSpeedTest(context) { p ->
                    progress = p
                }
                isTesting = false
            }
        }
    }

    LaunchedEffect(Unit) {
        triggerTest()
    }

    Surface(
        color = ObsidianBlack,
        modifier = Modifier
            .fillMaxSize()
            .testTag("internet_speed_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(MidnightSurface, ObsidianBlack, ObsidianBlack)
                    )
                )
                .systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Bar with Back Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MidnightSurface.copy(alpha = 0.85f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElevatedSlate)
                        .tvFocusHighlight(CircleShape, borderColor = LiveEmerald)
                        .testTag("speed_test_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backLabel,
                        tint = TextPrimary,
                    )
                }

                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = ElectricSky,
                    modifier = Modifier.size(28.dp),
                )

                Text(
                    text = strings.internetSpeedTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Speed Gauge Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            report?.supports4kUhd == true -> LiveEmerald
                            report?.errorMessage != null -> ErrorRose
                            else -> ElectricSky.copy(alpha = 0.7f)
                        },
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val downVal = report?.downloadMbps ?: 0.0
                        Text(
                            text = if (isTesting && downVal <= 0.0) {
                                if (strings.isArabic) "جاري الفحص..." else "Measuring..."
                            } else {
                                String.format("%.1f Mbps", downVal)
                            },
                            style = MaterialTheme.typography.displaySmall,
                            color = if (report?.supports4kUhd == true) LiveEmerald else ElectricSky,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = strings.downloadSpeedLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )

                        if (isTesting) {
                            LinearProgressIndicator(
                                progress = { animatedProgress.coerceIn(0f, 1f) },
                                color = LiveEmerald,
                                trackColor = ElevatedSlate,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            report?.let { currentReport ->
                                Surface(
                                    color = if (currentReport.supports4kUhd) LiveEmerald.copy(alpha = 0.16f) else RoyalGold.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (currentReport.supports4kUhd) LiveEmerald else RoyalGold,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = if (currentReport.supports4kUhd) LiveEmerald else RoyalGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (strings.isArabic) currentReport.readinessLabelAr else currentReport.readinessLabelEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = triggerTest,
                            enabled = !isTesting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PlexoCrimson,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(14.dp))
                                .testTag("retest_speed_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.retestSpeedAction,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // 2x2 Metrics Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SpeedMetricCard(
                        icon = Icons.Default.CloudDownload,
                        label = strings.downloadSpeedLabel,
                        value = report?.let { String.format("%.1f Mbps", it.downloadMbps) } ?: "-",
                        accent = LiveEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    SpeedMetricCard(
                        icon = Icons.Default.CloudUpload,
                        label = strings.uploadSpeedLabel,
                        value = report?.let { String.format("%.1f Mbps", it.uploadMbps) } ?: "-",
                        accent = ElectricSky,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SpeedMetricCard(
                        icon = Icons.Default.NetworkCheck,
                        label = strings.pingLatencyLabel,
                        value = report?.let { "${it.pingMs} ms" } ?: "-",
                        accent = RoyalGold,
                        modifier = Modifier.weight(1f),
                    )
                    SpeedMetricCard(
                        icon = Icons.Default.Speed,
                        label = strings.jitterLabel,
                        value = report?.let { "${it.jitterMs} ms" } ?: "-",
                        accent = VibrantViolet,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Detailed Network & ISP Info
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Router, contentDescription = null, tint = RoyalGold)
                            Text(
                                text = strings.ispNetworkLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        NetworkInfoRow(
                            label = if (strings.isArabic) "نوع الاتصال" else "Connection Type",
                            value = report?.transportType ?: "-",
                        )
                        NetworkInfoRow(
                            label = if (strings.isArabic) "سرعة الربط القصوى (الراوتر)" else "Link Bandwidth (Down / Up)",
                            value = report?.let { "${it.linkDownstreamMbps} / ${it.linkUpstreamMbps} Mbps" } ?: "-",
                        )
                        NetworkInfoRow(
                            label = if (strings.isArabic) "مزود الإنترنت (ISP)" else "ISP Provider",
                            value = report?.ispName ?: "-",
                        )
                        NetworkInfoRow(
                            label = if (strings.isArabic) "الموقع" else "Location",
                            value = report?.cityCountry ?: "-",
                        )
                        NetworkInfoRow(
                            label = if (strings.isArabic) "عنوان IP العام" else "Public IP",
                            value = report?.publicIp ?: "-",
                            icon = Icons.Default.Public,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NetworkInfoRow(
    label: String,
    value: String,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
