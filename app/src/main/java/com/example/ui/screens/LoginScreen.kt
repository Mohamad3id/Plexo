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
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.AnimatedMoviesBackdrop
import com.example.ui.components.AquaButton
import com.example.ui.components.AquaPalette
import com.example.ui.components.AquaStyle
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

enum class LoginActivationMode {
    MAC_ADDRESS,
    USER_PASSWORD,
    SERVER_DETAILS,
}

@Composable
fun LoginScreen(
    strings: PlexoStrings,
    savedServers: List<ServerConnectionEntity>,
    deviceMacAddress: String = "",
    deviceActivationKey: String = "",
    controlPanelRemoteUrl: String = "",
    isPanelActivated: Boolean = false,
    allowManualUserPass: Boolean = true,
    allowMacInput: Boolean = true,
    allowServerUrlInput: Boolean = true,
    isConnecting: Boolean,
    authError: String?,
    onActivateViaControlPanel: () -> Unit = {},
    onPollControlPanelSilent: suspend () -> Boolean = { false },
    onSaveControlPanelRemoteUrl: (String) -> Unit = {},
    onConnectUserPass: (username: String, password: String) -> Unit = { _, _ -> },
    onConnectServerDetails: (serverName: String, serverUrl: String, username: String, password: String) -> Unit = { _, _, _, _ -> },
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
    var serverPendingDelete by remember { mutableStateOf<ServerConnectionEntity?>(null) }
    val enabledModes = remember(isPanelActivated, allowMacInput, allowManualUserPass, allowServerUrlInput) {
        if (!isPanelActivated) {
            emptyList()
        } else {
            buildList {
                if (allowMacInput) add(LoginActivationMode.MAC_ADDRESS)
                if (allowManualUserPass) add(LoginActivationMode.USER_PASSWORD)
                if (allowServerUrlInput) add(LoginActivationMode.SERVER_DETAILS)
            }
        }
    }
    var selectedActivationMode by remember {
        mutableStateOf(enabledModes.firstOrNull() ?: LoginActivationMode.MAC_ADDRESS)
    }
    LaunchedEffect(enabledModes) {
        if (enabledModes.isNotEmpty() && selectedActivationMode !in enabledModes) {
            selectedActivationMode = enabledModes.first()
        }
    }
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
        AnimatedMoviesBackdrop(
            scrimAlpha = 0.68f,
            posterAlpha = 0.72f,
            showAmbientSpotlight = true,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.28f),
                            ObsidianBlack.copy(alpha = 0.56f),
                            ObsidianBlack.copy(alpha = 0.78f),
                            ObsidianBlack.copy(alpha = 0.90f),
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
                AquaButton(
                    onClick = {
                        val next = if (strings.isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                        onToggleLanguage(next)
                    },
                    style = AquaStyle.AMBER,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("login_language_toggle"),
                ) {
                    val c = AquaPalette.spec(AquaStyle.AMBER).contentColor
                    Icon(Icons.Default.Language, contentDescription = "Language", tint = c, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (strings.isArabic) "English" else "العربية",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = c,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AquaButton(
                        onClick = onOpenSpeedTest,
                        style = AquaStyle.OCEAN,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("login_speed_test_button"),
                    ) {
                        Icon(Icons.Default.NetworkCheck, contentDescription = strings.internetSpeedAction, tint = Color.White, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.internetSpeedAction,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    AquaButton(
                        onClick = { showGuide = !showGuide },
                        style = AquaStyle.AMETHYST,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_setup_guide"),
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = strings.setupGuideTitle, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.setupGuideAction,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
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
                                            title = strings.syncFromControlPanelAction,
                                            desc = if (strings.isArabic) "فور تفعيل جهازك من لوحة التحكم الخارجية، سيتم فتح الدخول وتشغيل اشتراكك تلقائياً ومباشرة." else "Once your device is activated from the Control Panel, Plexo unlocks sign-in and connects automatically.",
                                        )
                                        GuideStep(
                                            number = "3",
                                            title = strings.qrLoginButton,
                                            desc = if (strings.isArabic) "أو استورد التفعيل عبر رابط/صورة QR المرسلة من اللوحة." else "Or import an activation deep link / QR image generated by your Control Panel.",
                                        )
                                    }
                                }
                            }

                            if (!isPanelActivated) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.95f)),
                                    border = BorderStroke(1.8.dp, WarningAmber.copy(alpha = 0.85f)),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_panel_permission_gate_card"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Surface(
                                                color = WarningAmber.copy(alpha = 0.18f),
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.7f)),
                                                modifier = Modifier.size(40.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Default.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (strings.isArabic) {
                                                        "تسجيل الدخول يتطلب إذن لوحة التفعيل أولاً"
                                                    } else {
                                                        "Activation Panel Approval Required First"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = WarningAmber,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                                Text(
                                                    text = if (strings.isArabic) {
                                                        "أرسل رقم الماك ومعرّف الجهاز للوحة التفعيل لمنح الإذن ثم اضغط تحقق."
                                                    } else {
                                                        "Share your MAC Address and Device ID with the activation panel, then tap Check Approval."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                )
                                            }
                                        }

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
                                                        modifier = Modifier.testTag("login_gate_mac_value"),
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
                                                        .testTag("login_gate_copy_mac_button"),
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = ElectricSky, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }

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
                                                            modifier = Modifier.testTag("login_gate_key_value"),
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
                                                            .testTag("login_gate_copy_key_button"),
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = LiveEmerald, modifier = Modifier.size(20.dp))
                                                    }
                                                    IconButton(
                                                        onClick = onRegenerateActivationKey,
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .tvFocusHighlight(CircleShape)
                                                            .testTag("login_gate_regenerate_key_button"),
                                                    ) {
                                                        Icon(Icons.Default.Refresh, contentDescription = strings.regenerateKeyAction, tint = RoyalGold, modifier = Modifier.size(20.dp))
                                                    }
                                                }
                                            }
                                        }

                                        if (controlPanelRemoteUrl.isNotBlank()) {
                                            Text(
                                                text = strings.panelAutoWaitingLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LiveEmerald,
                                                modifier = Modifier.padding(horizontal = 4.dp),
                                            )
                                        }

                                        AquaButton(
                                            onClick = {
                                                onClearError()
                                                onActivateViaControlPanel()
                                            },
                                            enabled = !isConnecting,
                                            style = AquaStyle.CORAL,
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("login_gate_check_approval_button"),
                                        ) {
                                            if (isConnecting) {
                                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Default.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (strings.isArabic) "التحقق من إذن لوحة التفعيل" else "Check Panel Approval",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        AquaButton(
                                            onClick = onOpenQrPairing,
                                            enabled = !isConnecting,
                                            style = AquaStyle.SKY,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("login_gate_qr_button"),
                                        ) {
                                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.qrLoginButton,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    color = LiveEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("panel_activated_badge"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (strings.isArabic) {
                                                "تم منح إذن الدخول من لوحة التفعيل"
                                            } else {
                                                "Login permission granted by activation panel"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = LiveEmerald,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            // 3-Way Activation Type Selector: MAC / User & Pass / Server Details
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.92f)),
                                border = BorderStroke(1.2.dp, ElectricSky.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_activation_mode_selector"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (strings.isArabic) "طرق الإدخال (من لوحة التفعيل)" else "Input Methods (Controlled by Panel)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = RoyalGold,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            Text(
                                                text = if (!isPanelActivated) {
                                                    if (strings.isArabic) {
                                                        "مقفلة حتى يتم منح الإذن من لوحة التفعيل أولاً"
                                                    } else {
                                                        "Locked until the activation panel approves this device"
                                                    }
                                                } else if (strings.isArabic) {
                                                    "يتم تفعيل الماك أو الاسم وكلمة السر أو رابط السيرفر من لوحة التفعيل"
                                                } else {
                                                    "MAC, User/Pass, and Server URL are enabled from the activation panel"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onClearError()
                                                onActivateViaControlPanel()
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ElevatedSlate.copy(alpha = 0.85f))
                                                .tvFocusHighlight(CircleShape, borderColor = RoyalGold)
                                                .testTag("refresh_panel_input_modes"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = if (strings.isArabic) "تحديث الصلاحيات من لوحة التفعيل" else "Refresh panel permissions",
                                                tint = ElectricSky,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val modeOptions = listOf(
                                            Triple(
                                                LoginActivationMode.MAC_ADDRESS,
                                                if (strings.isArabic) "الماك" else "MAC",
                                                Icons.Default.Key,
                                            ),
                                            Triple(
                                                LoginActivationMode.USER_PASSWORD,
                                                if (strings.isArabic) "الاسم وكلمة السر" else "User & Pass",
                                                Icons.Default.Person,
                                            ),
                                            Triple(
                                                LoginActivationMode.SERVER_DETAILS,
                                                if (strings.isArabic) "بيانات السيرفر" else "Server Info",
                                                Icons.Default.Dns,
                                            ),
                                        )
                                        modeOptions.forEach { (modeOption, label, icon) ->
                                            val isEnabledByPanel = modeOption in enabledModes
                                            val isSelected = selectedActivationMode == modeOption && isEnabledByPanel
                                            Surface(
                                                onClick = {
                                                    onClearError()
                                                    selectedActivationMode = modeOption
                                                },
                                                color = when {
                                                    !isEnabledByPanel -> ObsidianBlack.copy(alpha = 0.55f)
                                                    isSelected -> PlexoCrimson
                                                    else -> ElevatedSlate.copy(alpha = 0.92f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = when {
                                                        !isEnabledByPanel -> BorderSubtle.copy(alpha = 0.45f)
                                                        isSelected -> RoyalGold
                                                        else -> BorderSubtle
                                                    },
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 56.dp)
                                                    .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = RoyalGold)
                                                    .testTag("login_mode_${modeOption.name.lowercase()}"),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (isEnabledByPanel) icon else Icons.Default.Lock,
                                                        contentDescription = label,
                                                        tint = when {
                                                            !isEnabledByPanel -> TextSecondary.copy(alpha = 0.65f)
                                                            isSelected -> Color.White
                                                            else -> ElectricSky
                                                        },
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = when {
                                                            !isEnabledByPanel -> TextSecondary.copy(alpha = 0.65f)
                                                            isSelected -> Color.White
                                                            else -> TextPrimary
                                                        },
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                    if (!isEnabledByPanel) {
                                                        Text(
                                                            text = if (!isPanelActivated) {
                                                                if (strings.isArabic) "بانتظار الإذن" else "Need approval"
                                                            } else {
                                                                if (strings.isArabic) "معطل من اللوحة" else "Panel locked"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (!isPanelActivated) WarningAmber.copy(alpha = 0.9f) else ErrorRose.copy(alpha = 0.9f),
                                                            maxLines = 1,
                                                            fontSize = 10.sp,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!authError.isNullOrBlank()) {
                                Surface(
                                    color = ErrorRose.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(12.dp),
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

                            val isSelectedModeEnabled = selectedActivationMode in enabledModes
                            if (!isPanelActivated) {
                                // Input cards remain locked until panel approval is granted above
                            } else if (!isSelectedModeEnabled) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.93f)),
                                    border = BorderStroke(1.5.dp, ErrorRose.copy(alpha = 0.65f)),
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_mode_locked_card"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = ErrorRose,
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Text(
                                            text = if (strings.isArabic) {
                                                "طريقة الإدخال هذه معطلة من لوحة التفعيل"
                                            } else {
                                                "This input method is disabled by the activation panel"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = if (strings.isArabic) {
                                                "يرجى تفعيل طريقة الدخول المطلوبة (الماك / الاسم وكلمة السر / رابط السيرفر) من لوحة التفعيل ثم الضغط على تحديث."
                                            } else {
                                                "Enable the desired login method (MAC / User & Pass / Server URL) from the activation panel, then tap Refresh."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                        AquaButton(
                                            onClick = onActivateViaControlPanel,
                                            style = AquaStyle.OCEAN,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("refresh_locked_mode_button"),
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (strings.isArabic) "تحديث من لوحة التفعيل" else "Refresh from Panel",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            } else when (selectedActivationMode) {
                                LoginActivationMode.MAC_ADDRESS -> {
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
                                                    text = if (strings.isArabic) "تفعيل عبر عنوان الماك (MAC)" else "Activate via MAC Address",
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

                                            if (isPanelActivated) {
                                                Surface(
                                                    color = LiveEmerald.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.65f)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("panel_activated_badge"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                                                        Text(
                                                            text = strings.panelActivatedUnlockBadge,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = LiveEmerald,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                            } else if (controlPanelRemoteUrl.isNotBlank()) {
                                                Text(
                                                    text = strings.panelAutoWaitingLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LiveEmerald,
                                                    modifier = Modifier.padding(horizontal = 4.dp),
                                                )
                                            }

                                            AquaButton(
                                                onClick = {
                                                    onClearError()
                                                    onActivateViaControlPanel()
                                                },
                                                enabled = !isConnecting,
                                                style = AquaStyle.CORAL,
                                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("login_panel_sync_button"),
                                            ) {
                                                if (isConnecting) {
                                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = strings.syncFromControlPanelAction,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }

                                            AquaButton(
                                                onClick = onOpenQrPairing,
                                                enabled = !isConnecting,
                                                style = AquaStyle.SKY,
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("login_qr_pairing_button"),
                                            ) {
                                                Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = strings.qrLoginButton,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }

                                LoginActivationMode.USER_PASSWORD -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.94f)),
                                        border = BorderStroke(1.5.dp, LiveEmerald.copy(alpha = 0.65f)),
                                        shape = MaterialTheme.shapes.large,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_pass_login_card"),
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
                                                Icon(Icons.Default.Person, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(20.dp))
                                                Text(
                                                    text = if (strings.isArabic) "الدخول بالاسم وكلمة السر" else "Sign In with Username & Password",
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
                                                            imageVector = if (showManualPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                            contentDescription = if (showManualPassword) strings.hidePasswordDesc else strings.showPasswordDesc,
                                                            tint = TextSecondary,
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("manual_password_input"),
                                            )

                                            AquaButton(
                                                onClick = {
                                                    onClearError()
                                                    onConnectUserPass(manualUsername, manualPassword)
                                                },
                                                enabled = !isConnecting && manualUsername.isNotBlank() && manualPassword.isNotBlank(),
                                                style = AquaStyle.LAGOON,
                                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("user_pass_submit_button"),
                                            ) {
                                                if (isConnecting) {
                                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Text(
                                                        text = strings.connectButton,
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                LoginActivationMode.SERVER_DETAILS -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.94f)),
                                        border = BorderStroke(1.5.dp, ElectricSky.copy(alpha = 0.65f)),
                                        shape = MaterialTheme.shapes.large,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("server_details_login_card"),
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
                                                Icon(Icons.Default.Dns, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(20.dp))
                                                Text(
                                                    text = if (strings.isArabic) "الدخول ببيانات السيرفر" else "Sign In with Server Details",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = ElectricSky,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }

                                            OutlinedTextField(
                                                value = manualServerName,
                                                onValueChange = { manualServerName = it },
                                                label = { Text(strings.serverNameHint) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("manual_server_name_input"),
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
                                                value = manualUsername,
                                                onValueChange = {
                                                    onClearError()
                                                    manualUsername = it
                                                },
                                                label = { Text(strings.usernameHint) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("server_username_input"),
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
                                                            imageVector = if (showManualPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                            contentDescription = if (showManualPassword) strings.hidePasswordDesc else strings.showPasswordDesc,
                                                            tint = TextSecondary,
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("server_password_input"),
                                            )

                                            AquaButton(
                                                onClick = {
                                                    onClearError()
                                                    onConnectServerDetails(
                                                        manualServerName,
                                                        manualServerUrl,
                                                        manualUsername,
                                                        manualPassword,
                                                    )
                                                },
                                                enabled = !isConnecting && manualServerUrl.isNotBlank() && manualUsername.isNotBlank() && manualPassword.isNotBlank(),
                                                style = AquaStyle.OCEAN,
                                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("manual_login_submit_button"),
                                            ) {
                                                if (isConnecting) {
                                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Text(
                                                        text = strings.connectButton,
                                                        color = Color.White,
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
                                if (!isPanelActivated) {
                                    Surface(
                                        color = WarningAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = if (strings.isArabic) {
                                                    "الدخول إلى السيرفرات المحفوظة يتطلب إذن لوحة التفعيل أولاً"
                                                } else {
                                                    "Saved server sign-in requires activation panel approval first"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarningAmber,
                                            )
                                        }
                                    }
                                }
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
                                                isLockedByPanel = !isPanelActivated,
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
    isLockedByPanel: Boolean = false,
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
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate.copy(alpha = if (isLockedByPanel) 0.65f else 0.92f)),
        border = BorderStroke(1.5.dp, if (isLockedByPanel) WarningAmber.copy(alpha = 0.55f) else statusColor.copy(alpha = 0.78f)),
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
                        .background(if (isLockedByPanel) WarningAmber else statusColor),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (isLockedByPanel) Icons.Default.Lock else Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = if (isLockedByPanel) WarningAmber else statusColor,
                    modifier = Modifier.size(18.dp),
                )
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
