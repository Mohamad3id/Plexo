package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QrCode2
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ServerConnectionEntity
import com.example.data.local.ServerExpiryState
import com.example.localization.PlexoStrings
import com.example.model.AppLanguage
import com.example.model.AuthMethod
import com.example.ui.components.OpenVirtualKeyboardPanel
import com.example.ui.components.SegmentedActivationCodeInput
import com.example.ui.components.TvOkTextField
import com.example.ui.components.rememberIsTvDevice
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
    onUseSavedServer: (Long) -> Unit,
    onEditSavedServer: (serverId: Long, newName: String, newUsername: String, newPassword: String) -> Unit = { _, _, _, _ -> },
    onDeleteSavedServer: (Long) -> Unit = {},
    onRefreshSavedServers: () -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit,
    onClearError: () -> Unit,
) {
    val isTvDevice = rememberIsTvDevice()
    var selectedMethod by remember { mutableStateOf(AuthMethod.USERNAME_PASSWORD) }
    var showGuide by remember { mutableStateOf(false) }
    var showOpenKeyboard by remember(isTvDevice) { mutableStateOf(isTvDevice) }
    var activeField by remember { mutableStateOf(LoginFieldTarget.USERNAME) }
    var activeCodeSegment by remember { mutableIntStateOf(0) }

    var serverName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var activationCode by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var pickedM3uUri by remember { mutableStateOf<Uri?>(null) }

    var serverPendingEdit by remember { mutableStateOf<ServerConnectionEntity?>(null) }
    var serverPendingDelete by remember { mutableStateOf<ServerConnectionEntity?>(null) }

    LaunchedEffect(savedServers.size) {
        if (savedServers.isNotEmpty()) {
            onRefreshSavedServers()
        }
    }

    LaunchedEffect(selectedMethod) {
        activeField = when (selectedMethod) {
            AuthMethod.USERNAME_PASSWORD -> LoginFieldTarget.USERNAME
            AuthMethod.ACTIVATION_CODE_12 -> LoginFieldTarget.CODE_12
            AuthMethod.M3U_PLAYLIST -> LoginFieldTarget.M3U_URL
            AuthMethod.XTREAM_SERVER -> LoginFieldTarget.SERVER_NAME
        }
        if (selectedMethod == AuthMethod.ACTIVATION_CODE_12) {
            activeCodeSegment = (activationCode.length / 3).coerceIn(0, 3)
        }
    }

    val m3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedM3uUri = uri
            onClearError()
        }
    }

    val submitCurrentForm: () -> Unit = {
        onConnect(
            selectedMethod,
            if (selectedMethod == AuthMethod.USERNAME_PASSWORD || selectedMethod == AuthMethod.ACTIVATION_CODE_12) "" else serverName,
            if (selectedMethod == AuthMethod.USERNAME_PASSWORD || selectedMethod == AuthMethod.ACTIVATION_CODE_12) "" else serverUrl,
            username,
            password,
            activationCode,
            m3uUrl,
            pickedM3uUri,
        )
    }

    val handleKeyboardChar: (String) -> Unit = { ch ->
        onClearError()
        when (activeField) {
            LoginFieldTarget.USERNAME -> username += ch
            LoginFieldTarget.PASSWORD -> password += ch
            LoginFieldTarget.SERVER_NAME -> serverName += ch
            LoginFieldTarget.SERVER_URL -> serverUrl += ch
            LoginFieldTarget.M3U_URL -> m3uUrl += ch
            LoginFieldTarget.CODE_12 -> {
                val digit = ch.filter { it.isDigit() }
                if (digit.isNotEmpty()) {
                    val (updatedCode, nextSegment) = appendDigitToSegmentedCode(
                        currentCode = activationCode,
                        segmentIndex = activeCodeSegment,
                        digit = digit,
                    )
                    activationCode = updatedCode
                    activeCodeSegment = nextSegment
                }
            }
        }
    }

    val handleKeyboardBackspace: () -> Unit = {
        onClearError()
        when (activeField) {
            LoginFieldTarget.USERNAME -> if (username.isNotEmpty()) username = username.dropLast(1)
            LoginFieldTarget.PASSWORD -> if (password.isNotEmpty()) password = password.dropLast(1)
            LoginFieldTarget.SERVER_NAME -> if (serverName.isNotEmpty()) serverName = serverName.dropLast(1)
            LoginFieldTarget.SERVER_URL -> if (serverUrl.isNotEmpty()) serverUrl = serverUrl.dropLast(1)
            LoginFieldTarget.M3U_URL -> if (m3uUrl.isNotEmpty()) m3uUrl = m3uUrl.dropLast(1)
            LoginFieldTarget.CODE_12 -> {
                val (updatedCode, nextSegment) = backspaceSegmentedCode(
                    currentCode = activationCode,
                    segmentIndex = activeCodeSegment,
                )
                activationCode = updatedCode
                activeCodeSegment = nextSegment
            }
        }
    }

    val handleKeyboardClear: () -> Unit = {
        onClearError()
        when (activeField) {
            LoginFieldTarget.USERNAME -> username = ""
            LoginFieldTarget.PASSWORD -> password = ""
            LoginFieldTarget.SERVER_NAME -> serverName = ""
            LoginFieldTarget.SERVER_URL -> serverUrl = ""
            LoginFieldTarget.M3U_URL -> m3uUrl = ""
            LoginFieldTarget.CODE_12 -> {
                activationCode = ""
                activeCodeSegment = 0
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Netflix-inspired Dramatic Cinema Top Hero
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_hero),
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
                                    ObsidianBlack.copy(alpha = 0.25f),
                                    PlexoCrimson.copy(alpha = 0.12f),
                                    ObsidianBlack.copy(alpha = 0.90f),
                                    ObsidianBlack,
                                )
                            )
                        )
                )

                // Top Utility Strip: Language + Guide + Open Keyboard Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = {
                                val next = if (strings.isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                                onToggleLanguage(next)
                            },
                            color = ElevatedSlate.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(20.dp))
                                .testTag("login_language_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

                        Surface(
                            onClick = { showOpenKeyboard = !showOpenKeyboard },
                            color = if (showOpenKeyboard) PlexoCrimson else ElevatedSlate.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, if (showOpenKeyboard) RoyalGold else BorderSubtle),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(20.dp))
                                .testTag("toggle_open_keyboard"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (showOpenKeyboard) Icons.Default.KeyboardHide else Icons.Default.Keyboard,
                                    contentDescription = strings.openKeyboardLabel,
                                    tint = if (showOpenKeyboard) Color.White else RoyalGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showOpenKeyboard) strings.hideKeyboardLabel else strings.openKeyboardLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showOpenKeyboard) Color.White else TextPrimary,
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = { showGuide = !showGuide },
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .testTag("toggle_setup_guide"),
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = strings.setupGuideTitle, tint = RoyalGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.setupGuideAction, color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Brand Title + Netflix-style Badge
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(PlexoCrimson, RoyalGold))),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.plexo_app_icon_fg),
                                contentDescription = "Plexo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "PLEXO",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PlexoCrimson,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = RoyalGold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "4K CINEMA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = strings.welcomeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Main Adaptive Netflix-style Sign-In Workspace
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val useWideLayout = maxWidth >= 760.dp

                val formSection: @Composable (Modifier) -> Unit = { mod ->
                    Column(modifier = mod) {
                        AnimatedVisibility(visible = showGuide) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp),
                                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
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
                                        title = strings.tabCode12,
                                        desc = if (strings.isArabic) "أدخل كود التفعيل المكون من 12 رقماً مقسّماً إلى 4 خانات من 3 أرقام لسهولة الإدخال." else "Enter your 12-digit code across the 4 groups of 3 digits.",
                                    )
                                    GuideStep(
                                        number = "3",
                                        title = strings.tabM3u,
                                        desc = if (strings.isArabic) "ألصق رابط M3U / M3U8 مباشرة أو اختر ملفاً من جهازك." else "Paste an M3U/M3U8 playlist URL or pick a local .m3u file.",
                                    )
                                    GuideStep(
                                        number = "4",
                                        title = strings.tabServerSettings,
                                        desc = if (strings.isArabic) "إعدادات Xtream API الكاملة مع حالة الصلاحية والتعديل والحذف." else "Full Xtream server configuration with expiry badges, edit & delete.",
                                    )
                                }
                            }
                        }

                        // Saved Servers Strip with Status Colors (Green/Orange/Red) + Edit & Delete
                        if (savedServers.isNotEmpty()) {
                            Text(
                                text = strings.savedServersTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 14.dp),
                            ) {
                                items(savedServers, key = { it.id }) { srv ->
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

                        // 4 Auth Method Tabs
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val tabs = listOf(
                                AuthMethod.USERNAME_PASSWORD to strings.tabUserPass,
                                AuthMethod.ACTIVATION_CODE_12 to strings.tabCode12,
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
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("auth_tab_${method.name}"),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Netflix-style Glass/Midnight Sign-In Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightSurface.copy(alpha = 0.96f)),
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                when (selectedMethod) {
                                    AuthMethod.USERNAME_PASSWORD -> {
                                        TvOkTextField(
                                            value = username,
                                            onValueChange = {
                                                username = it
                                                onClearError()
                                            },
                                            label = strings.usernameHint,
                                            strings = strings,
                                            leadingIcon = Icons.Default.Person,
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.USERNAME,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.USERNAME },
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
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.PASSWORD,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.PASSWORD },
                                            testTag = "password_input",
                                        )
                                    }

                                    AuthMethod.ACTIVATION_CODE_12 -> {
                                        // Segmented 4 x 3 digits; Server URL is completely hidden & silently linked to http://amlive.cc:80
                                        SegmentedActivationCodeInput(
                                            digits12 = activationCode,
                                            onDigitsChange = {
                                                activationCode = it
                                                onClearError()
                                            },
                                            activeSegmentIndex = if (activeField == LoginFieldTarget.CODE_12) activeCodeSegment else -1,
                                            onSelectSegment = { segIdx ->
                                                activeField = LoginFieldTarget.CODE_12
                                                activeCodeSegment = segIdx
                                            },
                                            strings = strings,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                        )
                                    }

                                    AuthMethod.M3U_PLAYLIST -> {
                                        TvOkTextField(
                                            value = serverName,
                                            onValueChange = { serverName = it },
                                            label = strings.serverNameHint,
                                            strings = strings,
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.SERVER_NAME,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.SERVER_NAME },
                                        )
                                        TvOkTextField(
                                            value = m3uUrl,
                                            onValueChange = {
                                                m3uUrl = it
                                                onClearError()
                                            },
                                            label = strings.m3uUrlHint,
                                            strings = strings,
                                            leadingIcon = Icons.Default.PlaylistPlay,
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.M3U_URL,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.M3U_URL },
                                        )
                                        OutlinedButton(
                                            onClick = { m3uPicker.launch(arrayOf("*/*")) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .tvFocusHighlight(RoundedCornerShape(12.dp)),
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
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.SERVER_NAME,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.SERVER_NAME },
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
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.SERVER_URL,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.SERVER_URL },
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
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.USERNAME,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.USERNAME },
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
                                            isTargetActive = showOpenKeyboard && activeField == LoginFieldTarget.PASSWORD,
                                            useOpenVirtualKeyboard = showOpenKeyboard,
                                            onActivateField = { activeField = LoginFieldTarget.PASSWORD },
                                        )
                                    }
                                }

                                if (!authError.isNullOrBlank()) {
                                    Text(
                                        text = authError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRose,
                                    )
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

                if (useWideLayout) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1120.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        formSection(Modifier.weight(1.05f))

                        if (showOpenKeyboard) {
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ActiveFieldIndicatorChip(
                                    strings = strings,
                                    activeField = activeField,
                                    activeSegment = activeCodeSegment,
                                )
                                OpenVirtualKeyboardPanel(
                                    strings = strings,
                                    numericOnly = selectedMethod == AuthMethod.ACTIVATION_CODE_12,
                                    onCharInput = handleKeyboardChar,
                                    onBackspace = handleKeyboardBackspace,
                                    onClear = handleKeyboardClear,
                                    onSubmitDone = submitCurrentForm,
                                    onHideKeyboard = { showOpenKeyboard = false },
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        formSection(Modifier.fillMaxWidth())

                        AnimatedVisibility(visible = showOpenKeyboard) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActiveFieldIndicatorChip(
                                    strings = strings,
                                    activeField = activeField,
                                    activeSegment = activeCodeSegment,
                                )
                                OpenVirtualKeyboardPanel(
                                    strings = strings,
                                    numericOnly = selectedMethod == AuthMethod.ACTIVATION_CODE_12,
                                    onCharInput = handleKeyboardChar,
                                    onBackspace = handleKeyboardBackspace,
                                    onClear = handleKeyboardClear,
                                    onSubmitDone = submitCurrentForm,
                                    onHideKeyboard = { showOpenKeyboard = false },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }

    // Edit Saved Server Dialog (hides server URL so hidden backend URLs remain protected)
    if (serverPendingEdit != null) {
        val target = serverPendingEdit!!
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
    if (serverPendingDelete != null) {
        val target = serverPendingDelete!!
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
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.78f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("saved_server_${server.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Focusable primary connect target
            Row(
                modifier = Modifier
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
                        visualTransformation = PasswordVisualTransformation(),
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
private fun ActiveFieldIndicatorChip(
    strings: PlexoStrings,
    activeField: LoginFieldTarget,
    activeSegment: Int,
) {
    val label = when (activeField) {
        LoginFieldTarget.USERNAME -> strings.usernameHint
        LoginFieldTarget.PASSWORD -> strings.passwordHint
        LoginFieldTarget.SERVER_NAME -> strings.serverNameHint
        LoginFieldTarget.SERVER_URL -> strings.serverUrlHint
        LoginFieldTarget.M3U_URL -> strings.m3uUrlHint
        LoginFieldTarget.CODE_12 -> "${strings.tabCode12} (${activeSegment + 1}/4)"
    }
    Surface(
        color = ElevatedSlate,
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Keyboard, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (strings.isArabic) "الكتابة الآن في: $label" else "Typing into: $label",
                style = MaterialTheme.typography.labelMedium,
                color = RoyalGold,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun appendDigitToSegmentedCode(
    currentCode: String,
    segmentIndex: Int,
    digit: String,
): Pair<String, Int> {
    val clean = currentCode.filter { it.isDigit() }.take(12)
    val start = segmentIndex.coerceIn(0, 3) * 3
    if (clean.length <= start + 2) {
        val next = (clean + digit).take(12)
        val nextSeg = (next.length / 3).coerceIn(0, 3)
        return next to nextSeg
    }
    val chars = clean.toMutableList()
    val endIdx = minOf(start + 2, chars.lastIndex)
    chars[endIdx] = digit.first()
    val updated = chars.joinToString("").take(12)
    return updated to minOf(segmentIndex + 1, 3)
}

private fun backspaceSegmentedCode(
    currentCode: String,
    segmentIndex: Int,
): Pair<String, Int> {
    val clean = currentCode.filter { it.isDigit() }.take(12)
    if (clean.isEmpty()) return "" to 0
    val start = segmentIndex.coerceIn(0, 3) * 3
    val removeIdx = when {
        clean.length > start + 2 -> start + 2
        clean.length > start -> clean.lastIndex
        else -> clean.lastIndex
    }
    val updated = clean.removeRange(removeIdx, removeIdx + 1)
    val nextSeg = if (updated.length <= start && segmentIndex > 0) segmentIndex - 1 else (updated.length / 3).coerceIn(0, 3)
    return updated to nextSeg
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
