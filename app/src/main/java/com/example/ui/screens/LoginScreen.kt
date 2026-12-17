package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.ServerExpiryState
import com.example.localization.PlexoStrings
import com.example.model.AppLanguage
import com.example.model.AuthMethod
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
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LoginScreen(
    strings: PlexoStrings,
    savedServers: List<ServerConnectionEntity>,
    deviceMacAddress: String = "",
    deviceActivationKey: String = "",
    controlPanelRemoteUrl: String = "",
    isPanelActivated: Boolean = false,
    allowManualUserPass: Boolean = true,
    isConnecting: Boolean,
    authError: String?,
    onActivateViaControlPanel: () -> Unit = {},
    onPollControlPanelSilent: suspend () -> Boolean = { false },
    onSaveControlPanelRemoteUrl: (String) -> Unit = {},
    onManualLoginAfterActivation: (serverName: String, serverUrl: String, username: String, password: String) -> Unit = { _, _, _, _ -> },
    onOpenQrPairing: () -> Unit = {},
    onRegenerateActivationKey: () -> Unit = {},
    onOpenSpeedTest: () -> Unit = {},
    onUseSavedServer: (Long) -> Unit,
    onDeleteSavedServer: (Long) -> Unit = {},
    onRefreshSavedServers: () -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit,
    onClearError: () -> Unit = {},
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var showGuide by remember { mutableStateOf(false) }
    var showPanelUrlDialog by remember { mutableStateOf(false) }
    var serverPendingDelete by remember { mutableStateOf<ServerConnectionEntity?>(null) }
    var manualServerName by remember { mutableStateOf("") }
    var manualServerUrl by remember { mutableStateOf("") }
    var manualUsername by remember { mutableStateOf("") }
    var manualPassword by remember { mutableStateOf("") }
    var showManualPassword by remember { mutableStateOf(false) }

    val innerLayoutDirection = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(savedServers.size) {
        if (savedServers.isNotEmpty()) {
            onRefreshSavedServers()
        }
    }

    // Automatic background polling against the external web Control Panel while awaiting direct activation
    LaunchedEffect(controlPanelRemoteUrl, deviceMacAddress, deviceActivationKey, isConnecting) {
        if (controlPanelRemoteUrl.isBlank() || deviceMacAddress.isBlank() || deviceActivationKey.isBlank()) {
            return@LaunchedEffect
        }
        while (true) {
            if (!isConnecting) {
                val activated = runCatching { onPollControlPanelSilent() }.getOrDefault(false)
                if (activated) break
            }
            delay(6_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("login_screen"),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_login_bg_1797115158016),
            contentDescription = strings.welcomeTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.56f),
                            ObsidianBlack.copy(alpha = 0.78f),
                            ObsidianBlack.copy(alpha = 0.92f),
                            ObsidianBlack.copy(alpha = 0.98f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1140.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        val next = if (strings.isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                        onToggleLanguage(next)
                    },
                    color = ElevatedSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(RoundedCornerShape(20.dp))
                        .testTag("login_language_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Language, contentDescription = "Language", tint = RoyalGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (strings.isArabic) "English" else "العربية",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onOpenSpeedTest,
                        color = ElevatedSlate.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(20.dp))
                            .testTag("login_speed_test_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.NetworkCheck, contentDescription = strings.internetSpeedAction, tint = ElectricSky, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.internetSpeedAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricSky,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    TextButton(
                        onClick = { showGuide = !showGuide },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .testTag("toggle_setup_guide"),
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = strings.setupGuideTitle, tint = RoyalGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.setupGuideAction, color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Brand Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(vertical = 8.dp)
                    .testTag("login_centered_brand"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianBlack.copy(alpha = 0.92f),
                    border = BorderStroke(
                        2.5.dp,
                        Brush.linearGradient(listOf(PlexoCrimson, RoyalGold, PlexoCrimson)),
                    ),
                    modifier = Modifier
                        .size(82.dp)
                        .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = PlexoCrimson, spotColor = RoyalGold),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.plexo_app_icon_fg),
                        contentDescription = "Plexo Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "PLEXO",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            letterSpacing = 4.sp,
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = PlexoCrimson.copy(alpha = 0.9f),
                        border = BorderStroke(1.2.dp, RoyalGold),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "4K CINEMA",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = strings.welcomeSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1160.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val useSplitLayout = maxWidth >= 600.dp

                val activationSection: @Composable (Modifier) -> Unit = { mod ->
                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                        Column(
                            modifier = mod,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimatedVisibility(visible = showGuide) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.92f)),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(strings.setupGuideTitle, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                                        GuideStep(
                                            number = "1",
                                            title = strings.macAddressLabel + " & " + strings.activationKeyLabel,
                                            desc = if (strings.isArabic) "انسخ رقم الماك (MAC) ومعرف الجهاز (ID) الظاهرين أدناه وأرسلهما لإضافتهما في صفحة لوحة التحكم." else "Copy your device MAC Address and Device ID below and add them in the external web Control Panel.",
                                        )
                                        GuideStep(
                                            number = "2",
                                            title = strings.openControlPanelAction,
                                            desc = if (strings.isArabic) "اضبط رابط لوحة التحكم على الإنترنت ليتم فحص التفعيل وتشغيل اشتراكك تلقائياً ومباشرة." else "Set your external Control Panel server URL so Plexo detects and activates your device directly.",
                                        )
                                        GuideStep(
                                            number = "3",
                                            title = strings.qrLoginButton,
                                            desc = if (strings.isArabic) "أو استورد التفعيل عبر رابط/صورة QR المرسلة من اللوحة." else "Or import an activation deep link / QR image generated by your Control Panel.",
                                        )
                                    }
                                }
                            }

                            // Exclusive External Control Panel MAC + Device ID Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.93f)),
                                border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.65f)),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_device_identity_card"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = strings.exclusivePanelNoticeTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }

                                    Text(
                                        text = strings.exclusivePanelNoticeBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )

                                    // Prominent MAC Address Tile
                                    Surface(
                                        color = ElevatedSlate.copy(alpha = 0.95f),
                                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.macAddressLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = deviceMacAddress.ifBlank { "--:--:--:--:--:--" },
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                                    color = ElectricSky,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("login_mac_address_value"),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (deviceMacAddress.isNotBlank()) {
                                                        clipboardManager.setText(AnnotatedString(deviceMacAddress))
                                                        Toast.makeText(context, strings.copiedFeedback, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .tvFocusHighlight(CircleShape)
                                                    .testTag("login_copy_mac_button"),
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = ElectricSky, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }

                                    // Prominent Device ID Tile
                                    Surface(
                                        color = ElevatedSlate.copy(alpha = 0.95f),
                                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.activationKeyLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(Icons.Default.Key, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = deviceActivationKey.ifBlank { "------" },
                                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                                        color = LiveEmerald,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        modifier = Modifier.testTag("login_activation_key_value"),
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        if (deviceActivationKey.isNotBlank()) {
                                                            val idText = "MAC: $deviceMacAddress | ID: $deviceActivationKey"
                                                            clipboardManager.setText(AnnotatedString(idText))
                                                            Toast.makeText(context, strings.copiedFeedback, Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .tvFocusHighlight(CircleShape)
                                                        .testTag("login_copy_key_button"),
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = LiveEmerald, modifier = Modifier.size(20.dp))
                                                }
                                                IconButton(
                                                    onClick = onRegenerateActivationKey,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .tvFocusHighlight(CircleShape)
                                                        .testTag("login_regenerate_key_button"),
                                                ) {
                                                    Icon(Icons.Default.Refresh, contentDescription = strings.regenerateKeyAction, tint = RoyalGold, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }

                                    // External Control Panel URL indicator
                                    Surface(
                                        color = ElevatedSlate.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onClearError()
                                                showPanelUrlDialog = true
                                            }
                                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                                            .testTag("login_panel_url_banner"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = null, tint = if (controlPanelRemoteUrl.isNotBlank()) LiveEmerald else RoyalGold, modifier = Modifier.size(18.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (controlPanelRemoteUrl.isNotBlank()) controlPanelRemoteUrl else strings.panelUrlMissingLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (controlPanelRemoteUrl.isNotBlank()) TextPrimary else TextSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (controlPanelRemoteUrl.isNotBlank()) {
                                                    Text(
                                                        text = strings.panelAutoWaitingLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = LiveEmerald,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (!authError.isNullOrBlank()) {
                                        Surface(
                                            color = ErrorRose.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_error_banner"),
                                        ) {
                                            Text(
                                                text = authError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ErrorRose,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onClearError()
                                            onActivateViaControlPanel()
                                        },
                                        enabled = !isConnecting,
                                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson, contentColor = Color.White),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .tvFocusHighlight(RoundedCornerShape(14.dp))
                                            .testTag("login_panel_sync_button"),
                                    ) {
                                        if (isConnecting) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.syncFromControlPanelAction,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onClearError()
                                                showPanelUrlDialog = true
                                            },
                                            enabled = !isConnecting,
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.8f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("login_configure_panel_url_button"),
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.configurePanelUrlAction,
                                                color = RoyalGold,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onOpenQrPairing,
                                            enabled = !isConnecting,
                                            border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.75f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("login_qr_pairing_button"),
                                        ) {
                                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.qrLoginButton,
                                                color = ElectricSky,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isPanelActivated) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(
                                        color = LiveEmerald.copy(alpha = 0.14f),
                                        border = BorderStroke(1.5.dp, LiveEmerald.copy(alpha = 0.72f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("panel_activated_badge"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = strings.panelActivatedUnlockBadge,
                                                tint = LiveEmerald,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.panelActivatedUnlockBadge,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = LiveEmerald,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = strings.panelActivatedUnlockHint,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextPrimary,
                                                )
                                            }
                                        }
                                    }

                                    if (allowManualUserPass) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.94f)),
                                            border = BorderStroke(1.5.dp, LiveEmerald.copy(alpha = 0.6f)),
                                            shape = MaterialTheme.shapes.large,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("manual_login_card"),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Person,
                                                        contentDescription = null,
                                                        tint = LiveEmerald,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                    Text(
                                                        text = strings.manualLoginCardTitle,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = LiveEmerald,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                }

                                                OutlinedTextField(
                                                    value = manualUsername,
                                                    onValueChange = {
                                                        onClearError()
                                                        manualUsername = it
                                                    },
                                                    label = { Text(strings.usernameHint) },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("manual_username_input"),
                                                )

                                                OutlinedTextField(
                                                    value = manualPassword,
                                                    onValueChange = {
                                                        onClearError()
                                                        manualPassword = it
                                                    },
                                                    label = { Text(strings.passwordHint) },
                                                    singleLine = true,
                                                    visualTransformation = if (showManualPassword) {
                                                        VisualTransformation.None
                                                    } else {
                                                        PasswordVisualTransformation()
                                                    },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                                    trailingIcon = {
                                                        IconButton(
                                                            onClick = { showManualPassword = !showManualPassword },
                                                            modifier = Modifier.size(48.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = if (showManualPassword) {
                                                                    Icons.Default.VisibilityOff
                                                                } else {
                                                                    Icons.Default.Visibility
                                                                },
                                                                contentDescription = if (showManualPassword) {
                                                                    strings.hidePasswordDesc
                                                                } else {
                                                                    strings.showPasswordDesc
                                                                },
                                                                tint = TextSecondary,
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("manual_password_input"),
                                                )

                                                OutlinedTextField(
                                                    value = manualServerUrl,
                                                    onValueChange = {
                                                        onClearError()
                                                        manualServerUrl = it
                                                    },
                                                    label = { Text(strings.serverUrlHint) },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("manual_server_url_input"),
                                                )

                                                OutlinedTextField(
                                                    value = manualServerName,
                                                    onValueChange = { manualServerName = it },
                                                    label = { Text(strings.serverNameHint) },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("manual_server_name_input"),
                                                )

                                                Button(
                                                    onClick = {
                                                        onClearError()
                                                        onManualLoginAfterActivation(
                                                            manualServerName,
                                                            manualServerUrl,
                                                            manualUsername,
                                                            manualPassword,
                                                        )
                                                    },
                                                    enabled = !isConnecting && manualUsername.isNotBlank() && manualPassword.isNotBlank(),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = LiveEmerald,
                                                        contentColor = ObsidianBlack,
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 50.dp)
                                                        .tvFocusHighlight(RoundedCornerShape(14.dp))
                                                        .testTag("manual_login_submit_button"),
                                                ) {
                                                    if (isConnecting) {
                                                        CircularProgressIndicator(
                                                            color = ObsidianBlack,
                                                            modifier = Modifier.size(22.dp),
                                                            strokeWidth = 2.dp,
                                                        )
                                                    } else {
                                                        Text(
                                                            text = strings.connectButton,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.ExtraBold,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val savedServersVerticalSection: @Composable (Modifier) -> Unit = { mod ->
                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.84f)),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.35f)),
                            shape = MaterialTheme.shapes.large,
                            modifier = mod.testTag("saved_servers_vertical_panel"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.savedServersTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                if (savedServers.isEmpty()) {
                                    Surface(
                                        color = ElevatedSlate.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(Icons.Default.Dns, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(22.dp))
                                            Text(
                                                text = if (strings.isArabic) {
                                                    "ستظهر السيرفرات المفعّلة عبر لوحة التحكم هنا للدخول الفوري بنقرة واحدة."
                                                } else {
                                                    "Servers activated via the Control Panel will appear here for instant one-tap entry."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        savedServers.forEach { srv ->
                                            SavedServerStatusCard(
                                                server = srv,
                                                strings = strings,
                                                onSelect = { onUseSavedServer(srv.id) },
                                                onDelete = { serverPendingDelete = srv },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (useSplitLayout) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            activationSection(Modifier.weight(1.15f))
                            savedServersVerticalSection(Modifier.weight(0.85f))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        activationSection(Modifier.fillMaxWidth())
                        savedServersVerticalSection(Modifier.fillMaxWidth())
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showPanelUrlDialog) {
        var urlDraft by remember(controlPanelRemoteUrl) { mutableStateOf(controlPanelRemoteUrl) }
        AlertDialog(
            onDismissRequest = { showPanelUrlDialog = false },
            containerColor = MidnightSurface,
            title = { Text(strings.panelUrlDialogTitle, color = RoyalGold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.controlPanelSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text(strings.panelUrlDialogHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panel_url_dialog_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveControlPanelRemoteUrl(urlDraft)
                        showPanelUrlDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                    modifier = Modifier.testTag("panel_url_dialog_save"),
                ) {
                    Text(strings.saveChangesLabel, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPanelUrlDialog = false }) {
                    Text(strings.cancelLabel, color = TextSecondary)
                }
            },
        )
    }

    serverPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { serverPendingDelete = null },
            containerColor = MidnightSurface,
            title = { Text(strings.deleteServerTitle, color = ErrorRose, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (strings.isArabic) {
                        "هل أنت متأكد من حذف السيرفر \"${target.name}\"؟"
                    } else {
                        "Delete saved server \"${target.name}\"?"
                    },
                    color = TextPrimary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSavedServer(target.id)
                        serverPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRose),
                ) {
                    Text(strings.deleteServerTitle, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { serverPendingDelete = null }) {
                    Text(strings.cancelLabel, color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SavedServerStatusCard(
    server: ServerConnectionEntity,
    strings: PlexoStrings,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val state = server.expiryState()
    val statusColor = when (state) {
        ServerExpiryState.ACTIVE -> LiveEmerald
        ServerExpiryState.EXPIRING_SOON -> WarningAmber
        ServerExpiryState.EXPIRED -> ErrorRose
    }
    val statusLabel = when (state) {
        ServerExpiryState.ACTIVE -> strings.serverActiveBadge
        ServerExpiryState.EXPIRING_SOON -> strings.serverExpiringBadge
        ServerExpiryState.EXPIRED -> strings.serverExpiredBadge
    }
    val expiryFormatted = remember(server.expDateMs) {
        if (server.expDateMs > 0L) {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(server.expDateMs))
        } else null
    }
    val methodLabel = when (server.authMethod) {
        AuthMethod.USERNAME_PASSWORD.name -> if (strings.isArabic) "مفعّل عبر اللوحة" else "Panel Activated"
        AuthMethod.ACTIVATION_CODE_12.name -> strings.tabCode12
        AuthMethod.M3U_PLAYLIST.name -> strings.tabM3u
        else -> if (strings.isArabic) "اشتراك مفعّل" else "Activated Server"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate.copy(alpha = 0.92f)),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.78f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_server_${server.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSelect)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            color = statusColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    val subtitleText = if (expiryFormatted != null) {
                        "$methodLabel • $expiryFormatted"
                    } else {
                        methodLabel
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusHighlight(CircleShape)
                    .testTag("delete_server_${server.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = strings.deleteServerTitle,
                    tint = ErrorRose,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun GuideStep(number: String, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            color = PlexoCrimson,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.size(22.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
