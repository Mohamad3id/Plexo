package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.sync.QrMatrixData
import com.example.localization.PlexoStrings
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
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

enum class QrSheetTab {
    PAIR_SHOW, PAIR_SCAN, SHARE_APP
}

@OptIn(ExperimentalMaterial3Api::class)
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

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            isCameraScannerActive = true
        } else {
            cameraPermissionDenied = true
            isCameraScannerActive = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (activeTab == QrSheetTab.SHARE_APP) Icons.Default.Share else Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (activeTab == QrSheetTab.SHARE_APP) strings.qrShareAppTitle else strings.qrPairingTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (activeTab == QrSheetTab.SHARE_APP) strings.qrShareAppSubtitle else strings.qrPairingSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // Tabs Row: Share/Download App QR | Show Sync QR | Scan/Link Phone
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = activeTab == QrSheetTab.SHARE_APP,
                        onClick = {
                            activeTab = QrSheetTab.SHARE_APP
                            isCameraScannerActive = false
                            onRefreshShareQr()
                        },
                        label = { Text(strings.qrShareAppTab) },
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
                            label = { Text(strings.qrShowTab) },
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
                        label = { Text(strings.qrScanTab) },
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

            when (activeTab) {
                QrSheetTab.SHARE_APP -> {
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            QrMatrixPreview(matrix = activeShareMatrix, testTag = "qr_share_app_canvas")

                            Text(
                                text = activeShareUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricSky,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeShareUrl))
                                        copiedShareFeedback = true
                                    },
                                    border = BorderStroke(1.dp, ElectricSky),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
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
                                        maxLines = 1,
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
                                        .weight(1f)
                                        .height(48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("qr_share_intent_button"),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.shareLinkAction, color = Color.White, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                QrSheetTab.PAIR_SHOW -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            QrMatrixPreview(matrix = state.qrMatrix, testTag = "qr_code_canvas")

                            if (state.pairingCode.isNotBlank()) {
                                Surface(
                                    color = PlexoCrimson.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, PlexoCrimson.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = if (strings.isArabic) {
                                            "رمز الاقتران: ${state.pairingCode} • ${state.profileCount} ملفات مستخدم"
                                        } else {
                                            "Pairing Code: ${state.pairingCode} • ${state.profileCount} Profiles Linked"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            if (!state.lanEndpoint.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Wifi, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (strings.isArabic) "خادم الربط المحلي نشط على Wi-Fi" else "Local Wi-Fi Sync Active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LiveEmerald,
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
                                    .height(48.dp)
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
                    }
                }

                QrSheetTab.PAIR_SCAN -> {
                    Button(
                        onClick = {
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
                                if (strings.isArabic) "إيقاف الكاميرا" else "Stop Camera Scanner"
                            } else {
                                if (strings.isArabic) "فتح الكاميرا لمسح رمز QR" else "Open Camera to Scan QR"
                            }
                        )
                    }

                    if (cameraPermissionDenied) {
                        Text(
                            text = if (strings.isArabic) "تم رفض إذن الكاميرا. يمكنك لصق رابط أو رمز الربط بالأسفل." else "Camera permission denied. Paste the sync link or code below instead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRose,
                        )
                    }

                    if (isCameraScannerActive) {
                        QrCameraPreviewBox(
                            onCodeDetected = { decodedText ->
                                pastedPayload = decodedText
                                isCameraScannerActive = false
                                if (!isSignedIn) {
                                    onImportPayload(decodedText)
                                }
                            }
                        )
                    }

                    OutlinedTextField(
                        value = pastedPayload,
                        onValueChange = { pastedPayload = it },
                        label = {
                            Text(
                                if (strings.isArabic) "الصق رابط plexo://sync أو رابط Wi-Fi" else "Paste plexo://sync link or Wi-Fi URL"
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_payload_input"),
                    )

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

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun QrMatrixPreview(
    matrix: QrMatrixData?,
    testTag: String,
) {
    if (matrix != null) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.padding(4.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .padding(14.dp)
                    .size(200.dp)
                    .testTag(testTag),
            ) {
                val cellW = size.width / matrix.size.toFloat()
                val cellH = size.height / matrix.size.toFloat()
                for (y in 0 until matrix.size) {
                    for (x in 0 until matrix.size) {
                        if (matrix.modules[y * matrix.size + x]) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.5f, cellH + 0.5f),
                            )
                        }
                    }
                }
            }
        }
    } else {
        CircularProgressIndicator(color = RoyalGold)
    }
}

@Composable
private fun QrCameraPreviewBox(
    onCodeDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember { MultiFormatReader() }
    var alreadyHandled by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBlack),
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            try {
                                if (!alreadyHandled) {
                                    val buffer = imageProxy.planes[0].buffer
                                    val data = ByteArray(buffer.remaining())
                                    buffer.get(data)
                                    val source = PlanarYUVLuminanceSource(
                                        data,
                                        imageProxy.width,
                                        imageProxy.height,
                                        0,
                                        0,
                                        imageProxy.width,
                                        imageProxy.height,
                                        false,
                                    )
                                    val bitmap = BinaryBitmap(HybridBinarizer(source))
                                    val result = reader.decodeWithState(bitmap)
                                    val txt = result.text
                                    if (!txt.isNullOrBlank()) {
                                        alreadyHandled = true
                                        ContextCompat.getMainExecutor(context).execute {
                                            onCodeDetected(txt)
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
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis,
                        )
                    } catch (_: Exception) {
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
