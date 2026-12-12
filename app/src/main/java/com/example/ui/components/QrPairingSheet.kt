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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import androidx.core.content.ContextCompat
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
    var isCameraScannerActive by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var copiedShareFeedback by remember { mutableStateOf(false) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }
    var cameraHardwareError by remember { mutableStateOf<String?>(null) }
    var imageScanError by remember { mutableStateOf<String?>(null) }
    var showOpenKeyboard by remember { mutableStateOf(false) }

    // Ensure the proper QR session is active for both signed-in and signed-out states
    LaunchedEffect(activeTab, isSignedIn) {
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
        pastedPayload = decodedText
        isCameraScannerActive = false
        imageScanError = null
        if (isSignedIn && QrSyncManager.isTvReceiveEndpoint(decodedText)) {
            onPushToTv(decodedText)
        } else if (!isSignedIn) {
            onImportPayload(decodedText)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            cameraHardwareError = null
            isCameraScannerActive = true
        } else {
            cameraPermissionDenied = true
            isCameraScannerActive = false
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
            if (isCameraScannerActive) {
                isCameraScannerActive = false
            } else {
                onDismiss()
            }
        }

        Surface(
            color = ObsidianBlack,
            modifier = Modifier
                .fillMaxSize()
                .testTag("qr_split_screen"),
        ) {
            if (isCameraScannerActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("qr_camera_fullscreen"),
                ) {
                    QrCameraPreviewBox(
                        isArabic = strings.isArabic,
                        onCodeDetected = handleDecodedQrText,
                        onCameraUnavailable = { errMsg ->
                            cameraHardwareError = errMsg
                            isCameraScannerActive = false
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Top Translucent Scanning Pill
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (strings.isArabic) "وجّه الكاميرا نحو رمز QR للمزامنة والدخول التلقائي" else "Point the camera at a QR code to pair automatically",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Viewfinder reticle box in center
                    Surface(
                        color = Color.Transparent,
                        border = BorderStroke(2.5.dp, RoyalGold.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(220.dp),
                    ) {}

                    // Bottom Vertically Stacked Controls under each other
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { isCameraScannerActive = false },
                                colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("qr_stop_camera_fullscreen_button"),
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (strings.isArabic) "إيقاف الكاميرا" else "Stop Camera", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    imageScanError = null
                                    isCameraScannerActive = false
                                    qrImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricSky),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp)),
                            ) {
                                Icon(Icons.Default.ImageSearch, contentDescription = null, tint = ElectricSky)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (strings.isArabic) "اختيار صورة QR" else "Pick QR Image", color = ElectricSky, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = {
                                    isCameraScannerActive = false
                                    showOpenKeyboard = true
                                },
                                border = BorderStroke(1.dp, RoyalGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp)),
                            ) {
                                Icon(Icons.Default.Keyboard, contentDescription = null, tint = RoyalGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.openKeyboardLabel, color = RoyalGold, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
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
                                    .size(44.dp)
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
                                        isCameraScannerActive = false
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
                                            isCameraScannerActive = false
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
                                }

                                QrSheetTab.PAIR_SCAN -> {
                                    if (!isSignedIn) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Text(
                                                text = if (strings.isArabic) {
                                                    "• امسح الرمز الجانبي بكاميرا هاتفك لفتح صفحة الدخول وإرسال حسابك مباشرة، أو امسح/ألصق رمز جهاز آخر مسجل."
                                                } else {
                                                    "• Scan the side QR with your phone camera to send login credentials, or scan/paste a signed-in device's QR below."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Button(
                                            onClick = {
                                                imageScanError = null
                                                cameraHardwareError = null
                                                if (isCameraScannerActive) {
                                                    isCameraScannerActive = false
                                                } else {
                                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                                        PackageManager.PERMISSION_GRANTED
                                                    if (granted) {
                                                        cameraPermissionDenied = false
                                                        isCameraScannerActive = true
                                                    } else {
                                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("qr_open_camera_button"),
                                        ) {
                                            Icon(Icons.Default.CameraAlt, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                if (isCameraScannerActive) {
                                                    if (strings.isArabic) "إيقاف الكاميرا" else "Stop Camera"
                                                } else {
                                                    if (strings.isArabic) "مسح بالكاميرا" else "Scan Camera"
                                                },
                                                maxLines = 1,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                imageScanError = null
                                                qrImagePicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            border = BorderStroke(1.dp, ElectricSky),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("qr_pick_image_button"),
                                        ) {
                                            Icon(Icons.Default.ImageSearch, contentDescription = null, tint = ElectricSky)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (strings.isArabic) "صورة QR" else "QR Image",
                                                color = ElectricSky,
                                                maxLines = 1,
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { showOpenKeyboard = !showOpenKeyboard },
                                            border = BorderStroke(1.dp, RoyalGold),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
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

                                    if (cameraPermissionDenied) {
                                        Text(
                                            text = if (strings.isArabic) "تم رفض إذن الكاميرا. يمكنك اختيار صورة QR أو لصق الرابط بالأسفل." else "Camera permission denied. Pick a QR image or paste the link below.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorRose,
                                        )
                                    }
                                    cameraHardwareError?.takeIf { it.isNotBlank() }?.let { errText ->
                                        Text(
                                            text = errText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorRose,
                                        )
                                    }
                                    imageScanError?.takeIf { it.isNotBlank() }?.let { errText ->
                                        Text(
                                            text = errText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorRose,
                                        )
                                    }

                                    if (isCameraScannerActive) {
                                        QrCameraPreviewBox(
                                            isArabic = strings.isArabic,
                                            onCodeDetected = handleDecodedQrText,
                                            onCameraUnavailable = { errMsg ->
                                                cameraHardwareError = errMsg
                                                isCameraScannerActive = false
                                            },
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

@Composable
private fun QrCameraPreviewBox(
    isArabic: Boolean,
    onCodeDetected: (String) -> Unit,
    onCameraUnavailable: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.CHARACTER_SET to "UTF-8",
                )
            )
        }
    }
    var alreadyHandled by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .background(ObsidianBlack),
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val selector = when {
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                            else -> {
                                onCameraUnavailable(
                                    if (isArabic) "لا توجد كاميرا متاحة على هذا الجهاز. استخدم صورة QR أو لصق الرابط."
                                    else "No camera hardware found on this device. Use QR Image or paste link."
                                )
                                return@addListener
                            }
                        }
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            try {
                                if (!alreadyHandled) {
                                    val plane = imageProxy.planes[0]
                                    val w = imageProxy.width
                                    val h = imageProxy.height
                                    val rowStride = plane.rowStride
                                    val buffer = plane.buffer
                                    val packed = ByteArray(w * h)
                                    if (rowStride == w) {
                                        buffer.get(packed, 0, minOf(buffer.remaining(), packed.size))
                                    } else {
                                        val rowBuffer = ByteArray(rowStride)
                                        for (row in 0 until h) {
                                            val toRead = minOf(buffer.remaining(), rowStride)
                                            if (toRead <= 0) break
                                            buffer.get(rowBuffer, 0, toRead)
                                            System.arraycopy(rowBuffer, 0, packed, row * w, minOf(w, toRead))
                                        }
                                    }

                                    val source = PlanarYUVLuminanceSource(packed, w, h, 0, 0, w, h, false)
                                    val decoded = tryDecodeLuminance(reader, source)
                                        ?: tryDecodeLuminance(reader, source.invert())
                                        ?: run {
                                            val rotated = rotateYuv90(packed, w, h)
                                            val rotSource = PlanarYUVLuminanceSource(rotated, h, w, 0, 0, h, w, false)
                                            tryDecodeLuminance(reader, rotSource) ?: tryDecodeLuminance(reader, rotSource.invert())
                                        }

                                    if (!decoded.isNullOrBlank()) {
                                        alreadyHandled = true
                                        ContextCompat.getMainExecutor(context).execute {
                                            onCodeDetected(decoded)
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                            } finally {
                                reader.reset()
                                imageProxy.close()
                            }
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            analysis,
                        )
                    } catch (_: Exception) {
                        onCameraUnavailable(
                            if (isArabic) "تعذر تشغيل الكاميرا على هذا الجهاز. استخدم اختيار صورة QR أو الصق الرابط."
                            else "Failed to open camera on this device. Use QR Image or paste link."
                        )
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize(),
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

private fun rotateYuv90(data: ByteArray, width: Int, height: Int): ByteArray {
    val rotated = ByteArray(width * height)
    var i = 0
    for (x in 0 until width) {
        for (y in height - 1 downTo 0) {
            rotated[i++] = data[y * width + x]
        }
    }
    return rotated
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
