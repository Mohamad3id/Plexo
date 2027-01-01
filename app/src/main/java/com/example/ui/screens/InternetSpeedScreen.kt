package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.network.InternetSpeedReport
import com.example.data.network.InternetSpeedService
import com.example.data.network.SpeedTestLiveUpdate
import com.example.data.network.SpeedTestStage
import com.example.localization.PlexoStrings
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaStyle
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibrantViolet
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ln

@Composable
fun InternetSpeedScreen(
    strings: PlexoStrings,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isTesting by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var live by remember { mutableStateOf(SpeedTestLiveUpdate()) }
    var report by remember { mutableStateOf<InternetSpeedReport?>(null) }

    val triggerTest: () -> Unit = {
        activeJob?.cancel()
        val job = scope.launch {
            isTesting = true
            report = null
            live = SpeedTestLiveUpdate(stage = SpeedTestStage.PING, progress = 0.04f)
            val result = InternetSpeedService.runSpeedTest(context) { update ->
                live = update
            }
            report = result
            isTesting = false
        }
        activeJob = job
    }

    LaunchedEffect(Unit) {
        triggerTest()
    }
    DisposableEffect(Unit) {
        onDispose {
            activeJob?.cancel()
        }
    }

    val displayedGaugeMbps = when {
        isTesting && live.stage == SpeedTestStage.UPLOAD -> live.currentMbps
        isTesting && live.stage == SpeedTestStage.DOWNLOAD -> live.currentMbps
        isTesting && live.downloadMbps > 0.0 -> live.downloadMbps
        else -> report?.downloadMbps ?: 0.0
    }
    val gaugeFractionTarget = speedToGaugeFraction(displayedGaugeMbps)
    val animatedGaugeFraction by animateFloatAsState(
        targetValue = gaugeFractionTarget,
        animationSpec = tween(220),
        label = "speed_gauge_sweep",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = if (isTesting) live.progress else if (report != null) 1f else 0f,
        animationSpec = tween(220),
        label = "speed_test_progress",
    )

    val stageAccent = when {
        isTesting && live.stage == SpeedTestStage.UPLOAD -> ElectricSky
        isTesting && live.stage == SpeedTestStage.PING -> RoyalGold
        report?.errorMessage != null -> ErrorRose
        report?.supports4kUhd == true -> LiveEmerald
        else -> LiveEmerald
    }
    val stageLabel = when {
        isTesting -> when (live.stage) {
            SpeedTestStage.PING -> if (strings.isArabic) "قياس زمن الاستجابة الحقيقي (Ping & Jitter)..." else "Measuring real latency (Ping & Jitter)..."
            SpeedTestStage.DOWNLOAD -> if (strings.isArabic) "قياس التحميل الفعلي (4 قنوات متوازية)..." else "Measuring real download (4 parallel streams)..."
            SpeedTestStage.UPLOAD -> if (strings.isArabic) "قياس الرفع الفعلي (3 قنوات متوازية)..." else "Measuring real upload (3 parallel streams)..."
            SpeedTestStage.INFO -> if (strings.isArabic) "جلب بيانات خادم الفحص والمزود..." else "Fetching edge server & ISP info..."
            else -> if (strings.isArabic) "جاري التحضير للفحص..." else "Preparing speed test..."
        }
        report != null -> if (strings.isArabic) "اكتمل الفحص الفعلي" else "Real measurement complete"
        else -> ""
    }

    val downDisplay = when {
        report != null -> String.format(Locale.US, "%.1f Mbps", report!!.downloadMbps)
        live.downloadMbps > 0.0 -> String.format(Locale.US, "%.1f Mbps", live.downloadMbps)
        else -> "—"
    }
    val upDisplay = when {
        report != null -> if (report!!.isUploadMeasured) String.format(Locale.US, "%.1f Mbps", report!!.uploadMbps) else "—"
        live.uploadMbps > 0.0 -> String.format(Locale.US, "%.1f Mbps", live.uploadMbps)
        else -> "—"
    }
    val pingDisplay = when {
        report != null && report!!.pingMs > 0L -> "${report!!.pingMs} ms"
        live.pingMs > 0L -> "${live.pingMs} ms"
        else -> "—"
    }
    val jitterDisplay = when {
        report != null && report!!.pingMs > 0L -> "${report!!.jitterMs} ms"
        live.pingMs > 0L -> "${live.jitterMs} ms"
        else -> "—"
    }

    val activeSparkline = when {
        isTesting && live.stage == SpeedTestStage.UPLOAD -> live.uploadSamples
        live.downloadSamples.isNotEmpty() -> live.downloadSamples
        else -> emptyList()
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
                    onClick = {
                        activeJob?.cancel()
                        onBack()
                    },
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
                // Hero Real Speedometer Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.5.dp, stageAccent.copy(alpha = 0.72f)),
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
                        Box(
                            modifier = Modifier.size(width = 220.dp, height = 148.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpeedArcGauge(
                                fraction = animatedGaugeFraction,
                                accentColor = stageAccent,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(top = 34.dp),
                            ) {
                                Text(
                                    text = if (isTesting && displayedGaugeMbps <= 0.0) {
                                        if (live.stage == SpeedTestStage.PING && live.pingMs > 0L) {
                                            "${live.pingMs} ms"
                                        } else {
                                            "—"
                                        }
                                    } else {
                                        String.format(Locale.US, "%.1f", displayedGaugeMbps)
                                    },
                                    style = MaterialTheme.typography.displaySmall,
                                    color = stageAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = when {
                                        isTesting && live.stage == SpeedTestStage.PING -> "PING"
                                        isTesting && live.stage == SpeedTestStage.UPLOAD -> "Mbps ↑"
                                        else -> "Mbps ↓"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Text(
                            text = stageLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = stageAccent,
                            fontWeight = FontWeight.SemiBold,
                        )

                        if (activeSparkline.size >= 2) {
                            ThroughputSparkline(
                                samples = activeSparkline,
                                accentColor = stageAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                            )
                        }

                        if (isTesting) {
                            LinearProgressIndicator(
                                progress = { animatedProgress.coerceIn(0f, 1f) },
                                color = stageAccent,
                                trackColor = ElevatedSlate,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            report?.let { currentReport ->
                                val badgeColor = when {
                                    currentReport.errorMessage != null -> ErrorRose
                                    currentReport.supports4kUhd -> LiveEmerald
                                    else -> RoyalGold
                                }
                                Surface(
                                    color = badgeColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, badgeColor),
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
                                            tint = badgeColor,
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

                        AquaButton(
                            onClick = triggerTest,
                            enabled = !isTesting,
                            style = AquaStyle.OCEAN,
                            modifier = Modifier.testTag("retest_speed_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.retestSpeedAction,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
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
                        value = downDisplay,
                        subValue = report?.takeIf { it.peakDownloadMbps > 0.0 }?.let {
                            if (strings.isArabic) "الذروة: ${String.format(Locale.US, "%.1f Mbps", it.peakDownloadMbps)}"
                            else "Peak: ${String.format(Locale.US, "%.1f Mbps", it.peakDownloadMbps)}"
                        },
                        accent = LiveEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    SpeedMetricCard(
                        icon = Icons.Default.CloudUpload,
                        label = strings.uploadSpeedLabel,
                        value = upDisplay,
                        subValue = report?.let {
                            if (it.isUploadMeasured) {
                                if (strings.isArabic) "الذروة: ${String.format(Locale.US, "%.1f Mbps", it.peakUploadMbps)}"
                                else "Peak: ${String.format(Locale.US, "%.1f Mbps", it.peakUploadMbps)}"
                            } else {
                                if (strings.isArabic) "تعذر قياس الرفع" else "Upload unavailable"
                            }
                        },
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
                        value = pingDisplay,
                        subValue = report?.takeIf { it.minPingMs > 0L }?.let {
                            if (strings.isArabic) "الأدنى: ${it.minPingMs} ms" else "Min: ${it.minPingMs} ms"
                        },
                        accent = RoyalGold,
                        modifier = Modifier.weight(1f),
                    )
                    SpeedMetricCard(
                        icon = Icons.Default.Speed,
                        label = strings.jitterLabel,
                        value = jitterDisplay,
                        subValue = report?.let {
                            val totalBytes = it.bytesDownloaded + it.bytesUploaded
                            if (totalBytes > 0L) {
                                if (strings.isArabic) "البيانات: ${InternetSpeedService.formatMegabytes(totalBytes)}"
                                else "Data: ${InternetSpeedService.formatMegabytes(totalBytes)}"
                            } else null
                        },
                        accent = VibrantViolet,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Detailed Network, Server & ISP Info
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
                            label = if (strings.isArabic) "خادم الفحص" else "Test Server",
                            value = report?.testServerLabel ?: "Cloudflare Edge",
                            icon = Icons.Default.Dns,
                        )
                        NetworkInfoRow(
                            label = if (strings.isArabic) "نوع الاتصال" else "Connection Type",
                            value = report?.transportType ?: "-",
                        )
                        NetworkInfoRow(
                            label = if (strings.isArabic) "سرعة الربط القصوى (الراوتر)" else "Router Link Rate (Down / Up)",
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

/**
 * Logarithmic mapping so both 10 Mbps and 500 Mbps connections render meaningfully on the arc gauge.
 */
private fun speedToGaugeFraction(mbps: Double): Float {
    if (mbps <= 0.0) return 0f
    return (ln(1.0 + mbps) / ln(1.0 + 500.0)).toFloat().coerceIn(0f, 1f)
}

@Composable
private fun SpeedArcGauge(
    fraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = ElevatedSlate
    Canvas(modifier = modifier) {
        val strokeWidth = 16.dp.toPx()
        val inset = strokeWidth / 2f + 4.dp.toPx()
        val arcSize = Size(
            width = (size.width - inset * 2f).coerceAtLeast(10f),
            height = (size.width - inset * 2f).coerceAtLeast(10f),
        )
        val topLeft = Offset(inset, inset)
        val startAngle = 150f
        val fullSweep = 240f
        drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = fullSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        val activeSweep = fullSweep * fraction.coerceIn(0f, 1f)
        if (activeSweep > 0.5f) {
            drawArc(
                brush = Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.65f), accentColor)),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun ThroughputSparkline(
    samples: List<Double>,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (samples.size < 2) return@Canvas
        val maxVal = (samples.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
        val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
        val padY = 4.dp.toPx()
        val usableH = (size.height - padY * 2f).coerceAtLeast(4f)
        val linePath = Path()
        val fillPath = Path()
        samples.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height - padY - ((value / maxVal).toFloat().coerceIn(0f, 1f) * usableH)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)),
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun SpeedMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    subValue: String? = null,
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
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
            if (!subValue.isNullOrBlank()) {
                Text(text = subValue, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
