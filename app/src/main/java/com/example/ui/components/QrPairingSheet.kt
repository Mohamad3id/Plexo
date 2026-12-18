package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.sync.QrMatrixData
import com.example.data.sync.QrSyncManager
import com.example.localization.PlexoStrings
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
import com.example.viewmodel.QrPairingUiState
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

enum class QrSheetTab {
    PAIR_SHOW, PAIR_SCAN, SHARE_APP
}

/**
 * Dedicated full-screen split-pane QR Pairing / Login / App Share screen:
 * Keeps razor-sharp QR Matrix framed on the side pane while scan, image-pick, copy, paste & controls sit beside it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrPairingSheet(
    strings: PlexoStrings,
    state: QrPairingUiState,
    isSignedIn: Boolean,
    initialTab: QrSheetTab = QrSheetTab.PAIR_SHOW,
    onImportPayload: (String) -> Unit,
    onPushToTv: (String) -> Unit,
    onRefreshQr: () -> Unit,
    onRefreshShareQr: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var activeTab by remember(initialTab, isSignedIn) {
        mutableStateOf(
            when {
                initialTab == QrSheetTab.SHARE_APP -> QrSheetTab.SHARE_APP
                !isSignedIn -> QrSheetTab.PAIR_SCAN
                else -> initialTab
            }
        )
    }
    var useWifiApkShare by remember(state.shareWifiUrl) { mutableStateOf(!state.shareWifiUrl.isNullOrBlank()) }
    var pastedPayload by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }
    var copiedShareFeedback by remember { mutableStateOf(false) }
    var imageScanError by remember { mutableStateOf<String?>(null) }
    var showOpenKeyboard by remember { mutableStateOf(false) }
    var showCameraScanner by remember { mutableStateOf(false) }
    val hasDeviceCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    // Ensure the proper QR session is active for both signed-in and signed-out states
    LaunchedEffect(activeTab, isSignedIn) {
        if (activeTab != QrSheetTab.PAIR_SCAN) {
            showCameraScanner = false
        }
        when (activeTab) {
            QrSheetTab.SHARE_APP -> if (state.shareOfficialQr == null) onRefreshShareQr()
            QrSheetTab.PAIR_SHOW, QrSheetTab.PAIR_SCAN -> {
                if (state.qrMatrix == null && !state.isBusy) {
                    onRefreshQr()
                }
            }
        }
    }

    val handleDecodedQrText: (String) -> Unit = { decodedText ->
        showCameraScanner = false
        pastedPayload = decodedText
        imageScanError = null
        if (isSignedIn && QrSyncManager.isTvReceiveEndpoint(decodedText)) {
            onPushToTv(decodedText)
        } else {
            onImportPayload(decodedText)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            imageScanError = null
            showOpenKeyboard = false
            showCameraScanner = true
        } else {
            imageScanError = if (strings.isArabic) {
                "يرجى منح إذن الكاميرا للمسح المباشر لرمز QR بكاميرا الهاتف"
            } else {
                "Please grant camera permission to scan QR codes with your phone camera"
            }
        }
    }

    val openPhoneCameraScanner: () -> Unit = {
        imageScanError = null
        if (!hasDeviceCamera) {
            imageScanError = if (strings.isArabic) {
                "هذا الجهاز لا يحتوي على كاميرا مدمجة. يمكنك مسح الرمز الجانبي بكاميرا هاتفك أو اختيار صورة QR."
            } else {
                "No built-in camera detected on this device. Scan the side QR with your phone camera or pick a QR image."
            }
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                showOpenKeyboard = false
                showCameraScanner = !showCameraScanner
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    // Zero-permission Photo Picker for scanning QR code images / screenshots
    val qrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                handleDecodedQrText(decoded)
            } else {
                imageScanError = if (strings.isArabic) {
                    "لم يتم العثور على رمز QR واضح في الصورة المختارة"
                } else {
                    "No readable QR code found in the selected image"
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        BackHandler {
            onDismiss()
        }

        Surface(
            color = ObsidianBlack,
            modifier = Modifier
                .fillMaxSize()
                .testTag("qr_split_screen"),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                val rootWidth = maxWidth
                val rootHeight = maxHeight
                val isWideHeader = rootWidth >= 780.dp
                val useSplitSideBySide = rootWidth >= 580.dp
                val qrSizeDp = minOf(
                    (rootHeight * 0.42f),
                    if (useSplitSideBySide) rootWidth * 0.28f else rootWidth * 0.56f
                ).coerceIn(136.dp, 210.dp)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val headerTitleRow: @Composable (Modifier) -> Unit = { titleMod ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = titleMod,
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(CircleShape)
                                    .testTag("qr_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (activeTab == QrSheetTab.SHARE_APP) Icons.Default.Share else Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (activeTab == QrSheetTab.SHARE_APP) strings.qrShareAppTitle else strings.qrPairingTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (activeTab == QrSheetTab.SHARE_APP) strings.qrShareAppSubtitle else strings.qrPairingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val headerTabsRow: @Composable () -> Unit = {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = activeTab == QrSheetTab.SHARE_APP,
                                    onClick = {
                                        activeTab = QrSheetTab.SHARE_APP
                                        onRefreshShareQr()
                                    },
                                    label = { Text(strings.qrShareAppTab, maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LiveEmerald,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("qr_tab_share_app"),
                                )
                            }
                            if (isSignedIn) {
                                item {
                                    FilterChip(
                                        selected = activeTab == QrSheetTab.PAIR_SHOW,
                                        onClick = {
                                            activeTab = QrSheetTab.PAIR_SHOW
                                            onRefreshQr()
                                        },
                                        label = { Text(strings.qrShowTab, maxLines = 1) },
                                        leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PlexoCrimson,
                                            selectedLabelColor = Color.White,
                                            containerColor = ElevatedSlate,
                                            labelColor = TextSecondary,
                                        ),
                                        modifier = Modifier
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag("qr_tab_show"),
                                    )
                                }
                            }
                            item {
                                FilterChip(
                                    selected = activeTab == QrSheetTab.PAIR_SCAN,
                                    onClick = { activeTab = QrSheetTab.PAIR_SCAN },
                                    label = { Text(strings.qrScanTab, maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("qr_tab_scan"),
                                )
                            }
                        }
                    }

                    if (isWideHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            headerTitleRow(Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(12.dp))
                            headerTabsRow()
                        }
                    } else {
                        headerTitleRow(Modifier.fillMaxWidth())
                        headerTabsRow()
                    }

                    // Split-screen body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {

                    val activeShareUrl = if (useWifiApkShare && !state.shareWifiUrl.isNullOrBlank()) {
                        state.shareWifiUrl
                    } else {
                        state.shareOfficialUrl
                    }
                    val activeShareMatrix = if (useWifiApkShare && state.shareWifiQr != null) {
                        state.shareWifiQr
                    } else {
                        state.shareOfficialQr
                    }

                    // Side Pane: Prominent QR Code Showcase Card
                    val qrSidePane: @Composable (Modifier) -> Unit = { mod ->
                        val matrixToShow = when (activeTab) {
                            QrSheetTab.SHARE_APP -> activeShareMatrix
                            QrSheetTab.PAIR_SHOW -> state.qrMatrix
                            QrSheetTab.PAIR_SCAN -> state.qrMatrix
                        }
                        val qrTestTag = when (activeTab) {
                            QrSheetTab.SHARE_APP -> "qr_share_app_canvas"
                            else -> "qr_code_canvas"
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(22.dp),
                            modifier = mod,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = when (activeTab) {
                                        QrSheetTab.SHARE_APP -> strings.qrShareAppTitle
                                        QrSheetTab.PAIR_SHOW -> strings.qrShowTab
                                        QrSheetTab.PAIR_SCAN -> if (isSignedIn) strings.qrShowTab else strings.qrLoginButton
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )

                                if (matrixToShow != null) {
                                    QrMatrixPreview(
                                        matrix = matrixToShow,
                                        sizeDp = qrSizeDp,
                                        testTag = qrTestTag,
                                    )
                                } else if (state.isBusy) {
                                    Box(
                                        modifier = Modifier.size(qrSizeDp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(color = RoyalGold)
                                    }
                                } else {
                                    Surface(
                                        color = ElevatedSlate,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.size(qrSizeDp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Icon(Icons.Default.WifiOff, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(38.dp))
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = if (strings.isArabic) {
                                                    "اتصل بشبكة Wi-Fi لإظهار رمز الربط أو استخدم الماسح الجانبي"
                                                } else {
                                                    "Connect to Wi-Fi for live QR or use scanner/paste panel"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }

                                if (state.pairingCode.isNotBlank() && activeTab != QrSheetTab.SHARE_APP) {
                                    Surface(
                                        color = PlexoCrimson.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, PlexoCrimson.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        val codeText = if (isSignedIn) {
                                            if (strings.isArabic) {
                                                "رمز الاقتران: ${state.pairingCode} • ${state.profileCount} ملفات"
                                            } else {
                                                "Pairing Code: ${state.pairingCode} • ${state.profileCount} Profiles"
                                            }
                                        } else {
                                            if (strings.isArabic) {
                                                "رمز التحقق للشاشة: ${state.pairingCode}"
                                            } else {
                                                "Screen PIN: ${state.pairingCode}"
                                            }
                                        }
                                        Text(
                                            text = codeText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }

                                if (activeTab == QrSheetTab.SHARE_APP) {
                                    Text(
                                        text = activeShareUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricSky,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                } else {
                                    if (!state.lanEndpoint.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Wifi, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (!isSignedIn) {
                                                    if (strings.isArabic) "امسحه بكاميرا الهاتف أو تطبيق Plexo للدخول فوراً"
                                                    else "Scan with phone camera or Plexo app to sign in"
                                                } else {
                                                    if (strings.isArabic) "خادم الربط المحلي نشط على Wi-Fi"
                                                    else "Local Wi-Fi Sync Active"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = LiveEmerald,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }

                                    TextButton(
                                        onClick = onRefreshQr,
                                        modifier = Modifier
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag("qr_refresh_button"),
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (strings.isArabic) "تحديث رمز QR" else "Refresh QR Code",
                                            color = RoyalGold,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Controls Pane: Camera / Image Picker / Paste / Copy / Share
                    val controlsSidePane: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (activeTab) {
                                QrSheetTab.SHARE_APP -> {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (!state.shareWifiUrl.isNullOrBlank()) {
                                            FilterChip(
                                                selected = useWifiApkShare,
                                                onClick = { useWifiApkShare = true },
                                                label = { Text(if (strings.isArabic) "نقل مباشر عبر Wi-Fi (APK)" else "Wi-Fi Direct APK") },
                                                leadingIcon = { Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = LiveEmerald.copy(alpha = 0.25f),
                                                    selectedLabelColor = LiveEmerald,
                                                    containerColor = ElevatedSlate,
                                                    labelColor = TextSecondary,
                                                ),
                                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                            )
                                        }
                                        FilterChip(
                                            selected = !useWifiApkShare || state.shareWifiUrl.isNullOrBlank(),
                                            onClick = { useWifiApkShare = false },
                                            label = { Text(if (strings.isArabic) "رابط التحميل الرسمي" else "Official Download Link") },
                                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalGold.copy(alpha = 0.25f),
                                                selectedLabelColor = RoyalGold,
                                                containerColor = ElevatedSlate,
                                                labelColor = TextSecondary,
                                            ),
                                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(activeShareUrl))
                                            copiedShareFeedback = true
                                        },
                                        border = BorderStroke(1.dp, ElectricSky),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("qr_share_copy_button"),
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (copiedShareFeedback) {
                                                if (strings.isArabic) "تم النسخ" else "Copied"
                                            } else strings.qrCopyLink,
                                            color = ElectricSky,
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val shareText = if (strings.isArabic) {
                                                "حمّل تطبيق Plexo للبث المباشر والأفلام والمسلسلات بدقة 4K:\n$activeShareUrl"
                                            } else {
                                                "Download Plexo 4K Media Platform:\n$activeShareUrl"
                                            }
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Plexo 4K App Download")
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, strings.shareLinkAction))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("qr_share_intent_button"),
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.shareLinkAction, color = Color.White)
                                    }
                                }

                                QrSheetTab.PAIR_SHOW -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                        shape = RoundedCornerShape(16.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = if (strings.isArabic) {
                                                    "خطوات الربط السريع عبر الكود:"
                                                } else {
                                                    "Quick QR Pairing Steps:"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = RoyalGold,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = if (strings.isArabic) {
                                                    "1. افتح Plexo على الهاتف أو التلفاز الآخر.\n2. اختر «الدخول والربط عبر رمز QR».\n3. امسح الرمز الظاهر في الجانب أو الصق رابط الربط لنقل حسابك وقوائمك ومستخدميك فوراً."
                                                } else {
                                                    "1. Open Plexo on your other phone or TV.\n2. Tap 'Pair & Sign In via Phone QR'.\n3. Scan the QR code shown on the side or paste the sync link to transfer accounts & playlists."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (state.deepLink.isNotBlank()) {
                                                clipboard.setText(AnnotatedString(state.deepLink))
                                                copiedFeedback = true
                                            }
                                        },
                                        border = BorderStroke(1.dp, ElectricSky),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("qr_copy_link_button"),
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (copiedFeedback) {
                                                if (strings.isArabic) "تم نسخ رابط الربط" else "Sync Link Copied"
                                            } else strings.qrCopyLink,
                                            color = ElectricSky,
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            activeTab = QrSheetTab.PAIR_SCAN
                                            openPhoneCameraScanner()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RoyalGold,
                                            contentColor = ObsidianBlack,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("qr_show_open_camera_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = if (strings.isArabic) "الاتصال بكاميرا الهاتف" else "Scan with Phone Camera",
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (strings.isArabic) "الاتصال والمسح بكاميرا الهاتف" else "Scan with Phone Camera",
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }

                                QrSheetTab.PAIR_SCAN -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text(
                                            text = if (!isSignedIn) {
                                                if (strings.isArabic) {
                                                    "• اضغط «مسح بكاميرا الهاتف» لتصوير رمز QR من جهاز آخر، أو امسح الرمز الجانبي بكاميرا هاتفك للدخول مباشرة."
                                                } else {
                                                    "• Tap 'Scan with Phone Camera' to scan another device's QR, or scan the side QR with your phone camera to send login."
                                                }
                                            } else {
                                                if (strings.isArabic) {
                                                    "• امسح رمز QR الظاهر على التلفاز بكاميرا الهاتف لإرسال حسابك وقوائمك فوراً، أو اختر صورة/الصق الرابط."
                                                } else {
                                                    "• Scan the TV's QR code with your phone camera to send your account & lists instantly, or pick an image / paste link."
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Button(
                                            onClick = openPhoneCameraScanner,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (showCameraScanner) ElevatedSlate else RoyalGold,
                                                contentColor = if (showCameraScanner) RoyalGold else ObsidianBlack,
                                            ),
                                            border = if (showCameraScanner) BorderStroke(1.dp, RoyalGold) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("qr_scan_camera_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (showCameraScanner) Icons.Default.Close else Icons.Default.CameraAlt,
                                                contentDescription = if (strings.isArabic) "الاتصال بكاميرا الهاتف" else "Scan with Phone Camera",
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (showCameraScanner) {
                                                    if (strings.isArabic) "إغلاق كاميرا المسح" else "Close Camera Scanner"
                                                } else {
                                                    if (strings.isArabic) "الاتصال والمسح بكاميرا الهاتف" else "Scan with Phone Camera"
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }

                                        AnimatedVisibility(visible = showCameraScanner) {
                                            QrCameraScannerPreview(
                                                strings = strings,
                                                onQrDecoded = handleDecodedQrText,
                                                onCameraError = { errMsg ->
                                                    imageScanError = errMsg
                                                    showCameraScanner = false
                                                },
                                                onClose = { showCameraScanner = false },
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                imageScanError = null
                                                qrImagePicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("qr_pick_image_button"),
                                        ) {
                                            Icon(Icons.Default.ImageSearch, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (strings.isArabic) "اختيار صورة QR من الجهاز" else "Pick QR Image",
                                                maxLines = 1,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { showOpenKeyboard = !showOpenKeyboard },
                                            border = BorderStroke(1.dp, RoyalGold),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp)),
                                        ) {
                                            Icon(
                                                imageVector = if (showOpenKeyboard) Icons.Default.KeyboardHide else Icons.Default.Keyboard,
                                                contentDescription = strings.openKeyboardLabel,
                                                tint = RoyalGold,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.openKeyboardLabel,
                                                color = RoyalGold,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    imageScanError?.takeIf { it.isNotBlank() }?.let { errText ->
                                        Text(
                                            text = errText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorRose,
                                        )
                                    }

                                    TvOkTextField(
                                        value = pastedPayload,
                                        onValueChange = { pastedPayload = it },
                                        label = if (strings.isArabic) "الصق رابط plexo://sync أو رابط Wi-Fi" else "Paste plexo://sync link or Wi-Fi URL",
                                        strings = strings,
                                        isTargetActive = showOpenKeyboard,
                                        useOpenVirtualKeyboard = showOpenKeyboard,
                                        testTag = "qr_payload_input",
                                    )

                                    AnimatedVisibility(visible = showOpenKeyboard) {
                                        OpenVirtualKeyboardPanel(
                                            strings = strings,
                                            numericOnly = false,
                                            onCharInput = { pastedPayload += it },
                                            onBackspace = { if (pastedPayload.isNotEmpty()) pastedPayload = pastedPayload.dropLast(1) },
                                            onClear = { pastedPayload = "" },
                                            onSubmitDone = {
                                                if (pastedPayload.isNotBlank()) onImportPayload(pastedPayload)
                                            },
                                            onHideKeyboard = { showOpenKeyboard = false },
                                        )
                                    }

                                    Button(
                                        onClick = { onImportPayload(pastedPayload) },
                                        enabled = pastedPayload.isNotBlank() && !state.isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("qr_import_button"),
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, tint = ObsidianBlack)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.qrImportHere, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                                    }

                                    if (isSignedIn) {
                                        OutlinedButton(
                                            onClick = { onPushToTv(pastedPayload) },
                                            enabled = pastedPayload.isNotBlank() && !state.isBusy,
                                            border = BorderStroke(1.dp, RoyalGold),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("qr_push_to_tv_button"),
                                        ) {
                                            Icon(Icons.Default.Send, contentDescription = null, tint = RoyalGold)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(strings.qrSendToTv, color = RoyalGold, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (state.isBusy) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (strings.isArabic) "جاري المزامنة والربط..." else "Syncing profiles & lists...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoyalGold,
                                    )
                                }
                            }

                            if (!state.statusMessage.isNullOrBlank()) {
                                Text(state.statusMessage, style = MaterialTheme.typography.bodyMedium, color = LiveEmerald)
                            }
                            if (!state.errorMessage.isNullOrBlank()) {
                                Text(state.errorMessage, style = MaterialTheme.typography.bodyMedium, color = ErrorRose)
                            }
                        }
                    }

                    if (useSplitSideBySide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            qrSidePane(
                                Modifier
                                    .weight(0.45f)
                                    .verticalScroll(rememberScrollState())
                            )
                            controlsSidePane(
                                Modifier
                                    .weight(0.55f)
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            qrSidePane(Modifier.fillMaxWidth())
                            controlsSidePane(Modifier.fillMaxWidth())
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrMatrixPreview(
    matrix: QrMatrixData,
    sizeDp: Dp = 210.dp,
    testTag: String,
) {
    val qrBitmap = remember(matrix) {
        val sz = matrix.size.coerceAtLeast(1)
        val pixels = IntArray(sz * sz) { idx ->
            if (matrix.modules[idx]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        Bitmap.createBitmap(pixels, sz, sz, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.padding(4.dp),
    ) {
        Image(
            bitmap = qrBitmap,
            contentDescription = "QR Code",
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .padding(14.dp)
                .size(sizeDp)
                .testTag(testTag),
        )
    }
}

private fun tryDecodeLuminance(reader: MultiFormatReader, source: com.google.zxing.LuminanceSource): String? {
    return try {
        val result = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
        result.text
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }
}

@Suppress("DEPRECATION")
private fun decodeQrFromUri(context: android.content.Context, uri: Uri): String? {
    return try {
        val rawBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.isMutableRequired = true
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val bmp = if (rawBmp.config != Bitmap.Config.ARGB_8888) {
            rawBmp.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            rawBmp
        }
        val maxDim = maxOf(bmp.width, bmp.height)
        val scaled = if (maxDim > 960) {
            val scale = 960f / maxDim
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
        } else {
            bmp
        }
        val intArray = IntArray(scaled.width * scaled.height)
        scaled.getPixels(intArray, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val source = RGBLuminanceSource(scaled.width, scaled.height, intArray)
        val reader = MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.CHARACTER_SET to "UTF-8",
                )
            )
        }
        tryDecodeLuminance(reader, source) ?: tryDecodeLuminance(reader, source.invert())
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun QrCameraScannerPreview(
    strings: PlexoStrings,
    onQrDecoded: (String) -> Unit,
    onCameraError: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.CHARACTER_SET to "UTF-8",
                )
            )
        }
    }
    var hasEmitted by remember { mutableStateOf(false) }
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundProvider?.unbindAll() }
            analysisExecutor.shutdownNow()
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.5.dp, RoyalGold),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qr_camera_preview_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (strings.isArabic) "وجّه كاميرا الهاتف نحو رمز QR" else "Point phone camera at the QR code",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (strings.isArabic) "إغلاق الكاميرا" else "Close camera",
                        tint = TextSecondary,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { imageAnalysis ->
                                        imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                            try {
                                                if (hasEmitted) return@setAnalyzer
                                                val plane = imageProxy.planes.firstOrNull() ?: return@setAnalyzer
                                                val buffer = plane.buffer
                                                val bytes = ByteArray(buffer.remaining())
                                                buffer.get(bytes)
                                                val source = PlanarYUVLuminanceSource(
                                                    bytes,
                                                    plane.rowStride,
                                                    imageProxy.height,
                                                    0,
                                                    0,
                                                    imageProxy.width.coerceAtMost(plane.rowStride),
                                                    imageProxy.height,
                                                    false,
                                                )
                                                val decoded = tryDecodeLuminance(reader, source)
                                                    ?: tryDecodeLuminance(reader, source.invert())
                                                if (!decoded.isNullOrBlank() && !hasEmitted) {
                                                    hasEmitted = true
                                                    mainExecutor.execute { onQrDecoded(decoded) }
                                                }
                                            } catch (_: Exception) {
                                            } finally {
                                                imageProxy.close()
                                            }
                                        }
                                    }

                                val selector = when {
                                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                    else -> null
                                }
                                if (selector == null) {
                                    mainExecutor.execute {
                                        onCameraError(
                                            if (strings.isArabic) "لم يتم العثور على كاميرا متاحة على هذا الجهاز"
                                            else "No available camera found on this device"
                                        )
                                    }
                                    return@addListener
                                }
                                cameraProvider.unbindAll()
                                boundProvider = cameraProvider
                                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                            } catch (err: Exception) {
                                mainExecutor.execute {
                                    onCameraError(
                                        err.localizedMessage ?: if (strings.isArabic) {
                                            "تعذر تشغيل كاميرا المسح"
                                        } else {
                                            "Unable to start camera scanner"
                                        }
                                    )
                                }
                            }
                        }, mainExecutor)
                        previewView
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                Surface(
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, LiveEmerald.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(150.dp),
                ) {}
            }
        }
    }
}
