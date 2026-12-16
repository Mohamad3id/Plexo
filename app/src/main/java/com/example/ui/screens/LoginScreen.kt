package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import com.example.ui.components.TvOkTextField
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LoginFieldTarget {
    USERNAME,
    PASSWORD,
    SERVER_NAME,
    SERVER_URL,
    M3U_URL,
    CODE_12,
}

@Composable
fun LoginScreen(
    strings: PlexoStrings,
    appLanguage: AppLanguage,
    savedServers: List<ServerConnectionEntity>,
    deviceMacAddress: String = "",
    deviceActivationKey: String = "",
    isConnecting: Boolean,
    authError: String?,
    onConnect: (
        method: AuthMethod,
        serverName: String,
        serverUrl: String,
        username: String,
        password: String,
        activationCode: String,
        m3uUrl: String,
        localM3uUri: Uri?,
    ) -> Unit,
    onConnectDemo: () -> Unit,
    onOpenQrPairing: () -> Unit,
    onActivateViaControlPanel: () -> Unit = {},
    onOpenControlPanel: () -> Unit = {},
    onRegenerateActivationKey: () -> Unit = {},
    onOpenSpeedTest: () -> Unit = {},
    onUseSavedServer: (Long) -> Unit,
    onEditSavedServer: (serverId: Long, newName: String, newUsername: String, newPassword: String) -> Unit = { _, _, _, _ -> },
    onDeleteSavedServer: (Long) -> Unit = {},
    onRefreshSavedServers: () -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit,
    onClearError: () -> Unit,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var selectedMethod by remember { mutableStateOf(AuthMethod.USERNAME_PASSWORD) }
    var showGuide by remember { mutableStateOf(false) }

    var serverName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var pickedM3uUri by remember { mutableStateOf<Uri?>(null) }

    var serverPendingEdit by remember { mutableStateOf<ServerConnectionEntity?>(null) }
    var serverPendingDelete by remember { mutableStateOf<ServerConnectionEntity?>(null) }

    val innerLayoutDirection = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(savedServers.size) {
        if (savedServers.isNotEmpty()) {
            onRefreshSavedServers()
        }
    }

    val m3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedM3uUri = uri
            m3uUrl = ""
            onClearError()
        }
    }

    val submitCurrentForm: () -> Unit = {
        onConnect(
            selectedMethod,
            if (selectedMethod == AuthMethod.USERNAME_PASSWORD) "" else serverName,
            if (selectedMethod == AuthMethod.USERNAME_PASSWORD) "" else serverUrl,
            username,
            password,
            "",
            m3uUrl,
            pickedM3uUri,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("login_screen"),
    ) {
        // Full-Screen Atmospheric Luxury Cinema Backdrop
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
                            ObsidianBlack.copy(alpha = 0.52f),
                            ObsidianBlack.copy(alpha = 0.72f),
                            ObsidianBlack.copy(alpha = 0.90f),
                            ObsidianBlack.copy(alpha = 0.96f),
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
            // Top Utility Strip: Language + Speed Test + Guide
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

            // Prominent Centered Logo & Clear Brand Name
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

            // Main Workspace: Wide split places Login Boxes on Physical Left and Saved Servers Vertically on Physical Right
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1160.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val useSplitLayout = maxWidth >= 600.dp

                val loginInputsSection: @Composable (Modifier) -> Unit = { mod ->
                    CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
                        Column(modifier = mod) {
                            AnimatedVisibility(visible = showGuide) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.92f)),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(strings.setupGuideTitle, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                                        GuideStep(
                                            number = "1",
                                            title = strings.tabUserPass,
                                            desc = if (strings.isArabic) "اضغط OK على اسم المستخدم أو كلمة المرور للكتابة دون إجبار، وسيتم الاتصال تلقائياً." else "Press OK on username or password to edit comfortably without forced popups.",
                                        )
                                        GuideStep(
                                            number = "2",
                                            title = strings.tabM3u,
                                            desc = if (strings.isArabic) "ألصق رابط M3U / M3U8 مباشرة أو اختر ملفاً من جهازك." else "Paste an M3U/M3U8 playlist URL or pick a local .m3u file.",
                                        )
                                        GuideStep(
                                            number = "3",
                                            title = strings.tabServerSettings,
                                            desc = if (strings.isArabic) "إعدادات Xtream API الكاملة مع حالة الصلاحية والتعديل والحذف." else "Full Xtream server configuration with expiry badges, edit & delete.",
                                        )
                                    }
                                }
                            }

                            // Auth Method Tabs (Username/Password, M3U, Xtream Server Settings — 12-Digit Code removed)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_auth_tabs"),
                            ) {
                                val tabs = listOf(
                                    AuthMethod.USERNAME_PASSWORD to strings.tabUserPass,
                                    AuthMethod.M3U_PLAYLIST to strings.tabM3u,
                                    AuthMethod.XTREAM_SERVER to strings.tabServerSettings,
                                )
                                items(tabs) { (method, label) ->
                                    FilterChip(
                                        selected = selectedMethod == method,
                                        onClick = {
                                            selectedMethod = method
                                            onClearError()
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PlexoCrimson,
                                            selectedLabelColor = Color.White,
                                            containerColor = ElevatedSlate.copy(alpha = 0.9f),
                                            labelColor = TextSecondary,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .testTag("auth_tab_${method.name}"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Translucent Midnight Glass Sign-In Form Box
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.88f)),
                                border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.85f)),
                                shape = MaterialTheme.shapes.large,
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    when (selectedMethod) {
                                        AuthMethod.USERNAME_PASSWORD,
                                        AuthMethod.ACTIVATION_CODE_12 -> {
                                            TvOkTextField(
                                                value = username,
                                                onValueChange = {
                                                    username = it
                                                    onClearError()
                                                },
                                                label = strings.usernameHint,
                                                strings = strings,
                                                leadingIcon = Icons.Default.Person,
                                                useOpenVirtualKeyboard = false,
                                                testTag = "username_input",
                                            )
                                            TvOkTextField(
                                                value = password,
                                                onValueChange = {
                                                    password = it
                                                    onClearError()
                                                },
                                                label = strings.passwordHint,
                                                strings = strings,
                                                leadingIcon = Icons.Default.Lock,
                                                isPassword = true,
                                                useOpenVirtualKeyboard = false,
                                                testTag = "password_input",
                                            )
                                        }

                                        AuthMethod.M3U_PLAYLIST -> {
                                            TvOkTextField(
                                                value = serverName,
                                                onValueChange = { serverName = it },
                                                label = strings.serverNameHint,
                                                strings = strings,
                                                useOpenVirtualKeyboard = false,
                                            )
                                            TvOkTextField(
                                                value = m3uUrl,
                                                onValueChange = { typed ->
                                                    val sanitized = typed.replace("\r", "").replace("\n", "")
                                                    m3uUrl = sanitized
                                                    if (sanitized.isNotBlank()) {
                                                        pickedM3uUri = null
                                                    }
                                                    onClearError()
                                                },
                                                label = strings.m3uUrlHint,
                                                strings = strings,
                                                leadingIcon = Icons.Default.PlaylistPlay,
                                                keyboardType = KeyboardType.Uri,
                                                useOpenVirtualKeyboard = false,
                                                testTag = "m3u_url_input",
                                            )
                                            OutlinedButton(
                                                onClick = { m3uPicker.launch(arrayOf("*/*")) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .tvFocusHighlight(MaterialTheme.shapes.medium)
                                                    .testTag("m3u_file_picker_button"),
                                            ) {
                                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    pickedM3uUri?.lastPathSegment?.let { "M3U: $it" } ?: strings.pickM3uFile
                                                )
                                            }
                                        }

                                        AuthMethod.XTREAM_SERVER -> {
                                            TvOkTextField(
                                                value = serverName,
                                                onValueChange = { serverName = it },
                                                label = strings.serverNameHint,
                                                strings = strings,
                                                useOpenVirtualKeyboard = false,
                                            )
                                            TvOkTextField(
                                                value = serverUrl,
                                                onValueChange = {
                                                    serverUrl = it
                                                    onClearError()
                                                },
                                                label = strings.serverUrlHint,
                                                strings = strings,
                                                leadingIcon = Icons.Default.Dns,
                                                keyboardType = KeyboardType.Uri,
                                                useOpenVirtualKeyboard = false,
                                            )
                                            TvOkTextField(
                                                value = username,
                                                onValueChange = {
                                                    username = it
                                                    onClearError()
                                                },
                                                label = strings.usernameHint,
                                                strings = strings,
                                                leadingIcon = Icons.Default.Person,
                                                useOpenVirtualKeyboard = false,
                                            )
                                            TvOkTextField(
                                                value = password,
                                                onValueChange = {
                                                    password = it
                                                    onClearError()
                                                },
                                                label = strings.passwordHint,
                                                strings = strings,
                                                leadingIcon = Icons.Default.Lock,
                                                isPassword = true,
                                                useOpenVirtualKeyboard = false,
                                            )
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
                                        onClick = submitCurrentForm,
                                        enabled = !isConnecting,
                                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .tvFocusHighlight(RoundedCornerShape(25.dp))
                                            .testTag("connect_server_button"),
                                    ) {
                                        if (isConnecting) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Text(strings.connectButton, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // App MAC Address & Activation Key Card + Control Panel Sync
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.92f)),
                                border = BorderStroke(1.2.dp, ElectricSky.copy(alpha = 0.65f)),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_device_identity_card"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = strings.deviceIdentityTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        // MAC Address Box
                                        Surface(
                                            color = ElevatedSlate.copy(alpha = 0.9f),
                                            border = BorderStroke(1.dp, BorderSubtle),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = strings.macAddressLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                    )
                                                    Text(
                                                        text = deviceMacAddress.ifBlank { "--:--:--:--:--:--" },
                                                        style = MaterialTheme.typography.labelLarge,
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
                                                    Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = ElectricSky, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }

                                        // Activation Key Box
                                        Surface(
                                            color = ElevatedSlate.copy(alpha = 0.9f),
                                            border = BorderStroke(1.dp, BorderSubtle),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = strings.activationKeyLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Icon(Icons.Default.Key, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                                                        Text(
                                                            text = deviceActivationKey.ifBlank { "------" },
                                                            style = MaterialTheme.typography.labelLarge,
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
                                                                val idText = "MAC: $deviceMacAddress | Key: $deviceActivationKey"
                                                                clipboardManager.setText(AnnotatedString(idText))
                                                                Toast.makeText(context, strings.copiedFeedback, Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .tvFocusHighlight(CircleShape)
                                                            .testTag("login_copy_key_button"),
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(
                                                        onClick = onRegenerateActivationKey,
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .tvFocusHighlight(CircleShape)
                                                            .testTag("login_regenerate_key_button"),
                                                    ) {
                                                        Icon(Icons.Default.Refresh, contentDescription = strings.regenerateKeyAction, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = onActivateViaControlPanel,
                                            enabled = !isConnecting,
                                            colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald, contentColor = ObsidianBlack),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("login_panel_sync_button"),
                                        ) {
                                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.syncFromControlPanelAction,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onOpenControlPanel,
                                            enabled = !isConnecting,
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.8f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .testTag("login_open_control_panel_button"),
                                        ) {
                                            Icon(Icons.Default.Tune, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.openControlPanelAction,
                                                color = RoyalGold,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onOpenQrPairing,
                                    enabled = !isConnecting,
                                    border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .tvFocusHighlight(RoundedCornerShape(25.dp))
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

                                OutlinedButton(
                                    onClick = onConnectDemo,
                                    enabled = !isConnecting,
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .tvFocusHighlight(RoundedCornerShape(25.dp))
                                        .testTag("demo_showcase_button"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.demoButton,
                                        color = RoyalGold,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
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
                                                    "ستظهر السيرفرات التي تتصل بها هنا مرتبة تحت بعضها لسرعة الدخول في أي وقت."
                                                } else {
                                                    "Connected servers will stack vertically here for instant one-tap sign in."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                } else {
                                    // Vertical stack one below another
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        savedServers.forEach { srv ->
                                            SavedServerStatusCard(
                                                server = srv,
                                                strings = strings,
                                                onSelect = { onUseSavedServer(srv.id) },
                                                onEdit = { serverPendingEdit = srv },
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
                    // Force physical LTR so Left = Login Boxes, Right = Vertical Saved Servers regardless of app language
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            loginInputsSection(Modifier.weight(1.15f))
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
                        loginInputsSection(Modifier.fillMaxWidth())
                        savedServersVerticalSection(Modifier.fillMaxWidth())
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Edit Saved Server Dialog (hides server URL so hidden backend URLs remain protected)
    serverPendingEdit?.let { target ->
        EditSavedServerDialog(
            server = target,
            strings = strings,
            onDismiss = { serverPendingEdit = null },
            onSave = { newName, newUsername, newPassword ->
                onEditSavedServer(target.id, newName, newUsername, newPassword)
                serverPendingEdit = null
            },
        )
    }

    // Delete Saved Server Confirmation Dialog
    serverPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { serverPendingDelete = null },
            containerColor = MidnightSurface,
            title = { Text(strings.deleteServerTitle, color = ErrorRose, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (strings.isArabic) {
                        "هل أنت متأكد من حذف السيرفر \"${target.name}\"؟ سيتم إزالة بياناته من قائمة السيرفرات المحفوظة."
                    } else {
                        "Delete saved server \"${target.name}\" and its local profiles?"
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
    onEdit: () -> Unit,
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
        AuthMethod.USERNAME_PASSWORD.name -> if (strings.isArabic) "حساب خاص" else "Private Account"
        AuthMethod.ACTIVATION_CODE_12.name -> strings.tabCode12
        AuthMethod.M3U_PLAYLIST.name -> strings.tabM3u
        else -> strings.tabServerSettings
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
            // Focusable primary connect target
            Row(
                modifier = Modifier
                    .weight(1f)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSelect)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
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
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusHighlight(CircleShape)
                    .testTag("edit_server_${server.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = strings.editServerTitle,
                    tint = RoyalGold,
                    modifier = Modifier.size(18.dp),
                )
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
private fun EditSavedServerDialog(
    server: ServerConnectionEntity,
    strings: PlexoStrings,
    onDismiss: () -> Unit,
    onSave: (newName: String, newUsername: String, newPassword: String) -> Unit,
) {
    var name by remember(server.id) { mutableStateOf(server.name) }
    var username by remember(server.id) { mutableStateOf(server.username) }
    var password by remember(server.id) { mutableStateOf(server.password) }
    var showPassword by remember(server.id) { mutableStateOf(false) }
    val showUserPassFields = server.authMethod == AuthMethod.USERNAME_PASSWORD.name ||
        server.authMethod == AuthMethod.XTREAM_SERVER.name

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = {
            Text(strings.editServerTitle, color = RoyalGold, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.serverNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showUserPassFields) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(strings.usernameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(strings.passwordHint) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(CircleShape)
                                    .testTag("edit_server_toggle_password"),
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) strings.hidePasswordDesc else strings.showPasswordDesc,
                                    tint = if (showPassword) RoyalGold else TextSecondary,
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, username, password) },
                colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
            ) {
                Text(strings.saveChangesLabel, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel, color = TextSecondary)
            }
        },
    )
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
