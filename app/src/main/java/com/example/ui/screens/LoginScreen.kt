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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ServerConnectionEntity
import com.example.localization.PlexoStrings
import com.example.model.AppLanguage
import com.example.model.AuthMethod
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
    onToggleLanguage: (AppLanguage) -> Unit,
    onClearError: () -> Unit,
) {
    var selectedMethod by remember { mutableStateOf(AuthMethod.USERNAME_PASSWORD) }
    var showGuide by remember { mutableStateOf(false) }

    var serverName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var activationCode by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var pickedM3uUri by remember { mutableStateOf<Uri?>(null) }

    val m3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedM3uUri = uri
            onClearError()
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
            // Welcome Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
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
                                    ObsidianBlack.copy(alpha = 0.80f),
                                    ObsidianBlack,
                                )
                            )
                        )
                )

                // Top controls (Language + Guide)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = ElevatedSlate.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.clickable {
                            val next = if (strings.isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                            onToggleLanguage(next)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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

                    TextButton(
                        onClick = { showGuide = !showGuide },
                        modifier = Modifier.testTag("toggle_setup_guide"),
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = strings.setupGuideTitle, tint = RoyalGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.setupGuideAction, color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(PlexoCrimson, RoyalGold))),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.plexo_app_icon_fg),
                                contentDescription = "Plexo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.welcomeTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.welcomeSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp),
            ) {
                // Interactive Setup Guide Card
                AnimatedVisibility(visible = showGuide) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.setupGuideTitle, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                            GuideStep(
                                number = "1",
                                title = strings.tabUserPass,
                                desc = if (strings.isArabic) "أدخل اسم المستخدم وكلمة المرور فقط وسيتم ربط حسابك تلقائياً دون الحاجة لكتابة رابط سيرفر." else "Enter only your username and password to sign in automatically without typing any server URL.",
                            )
                            GuideStep(
                                number = "2",
                                title = strings.tabCode12,
                                desc = if (strings.isArabic) "أدخل كود التفعيل المكون من 12 رقماً (أو جرب الكود التجريبي 123456789012)." else "Enter your 12-digit activation code (or try demo code 123456789012).",
                            )
                            GuideStep(
                                number = "3",
                                title = strings.tabM3u,
                                desc = if (strings.isArabic) "ألصق رابط M3U / M3U8 مباشرة أو اختر ملفاً محفوظاً على جهازك." else "Paste an M3U/M3U8 playlist URL or pick a local .m3u file from storage.",
                            )
                            GuideStep(
                                number = "4",
                                title = strings.tabServerSettings,
                                desc = if (strings.isArabic) "إعدادات Xtream API الكاملة مع حفظ البيانات وإضافة عدة مستخدمين لنفس الحساب." else "Full Xtream server configuration with saved profiles and multi-user support.",
                            )
                        }
                    }
                }

                // Saved Servers Strip
                if (savedServers.isNotEmpty()) {
                    Text(
                        text = strings.savedServersTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalGold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 14.dp),
                    ) {
                        items(savedServers, key = { it.id }) { srv ->
                            Card(
                                modifier = Modifier
                                    .clickable { onUseSavedServer(srv.id) }
                                    .testTag("saved_server_${srv.id}"),
                                colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                border = BorderStroke(1.dp, BorderSubtle),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(srv.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        val methodLabel = when (srv.authMethod) {
                                            AuthMethod.USERNAME_PASSWORD.name -> if (strings.isArabic) "حساب خاص" else "Private Account"
                                            AuthMethod.ACTIVATION_CODE_12.name -> strings.tabCode12
                                            AuthMethod.M3U_PLAYLIST.name -> strings.tabM3u
                                            else -> strings.tabServerSettings
                                        }
                                        Text(methodLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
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
                            modifier = Modifier.testTag("auth_tab_${method.name}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Form Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (selectedMethod) {
                            AuthMethod.USERNAME_PASSWORD -> {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text(strings.usernameHint) },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("username_input"),
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(strings.passwordHint) },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("password_input"),
                                )
                            }

                            AuthMethod.ACTIVATION_CODE_12 -> {
                                OutlinedTextField(
                                    value = activationCode,
                                    onValueChange = { input ->
                                        val digits = input.filter { it.isDigit() }.take(12)
                                        activationCode = digits
                                    },
                                    label = { Text(strings.code12Hint) },
                                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    supportingText = {
                                        Text("${activationCode.length} / 12", color = RoyalGold)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("code_12_input"),
                                )
                                OutlinedTextField(
                                    value = serverUrl,
                                    onValueChange = { serverUrl = it },
                                    label = { Text(strings.serverUrlHint) },
                                    leadingIcon = { Icon(Icons.Default.Dns, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            AuthMethod.M3U_PLAYLIST -> {
                                OutlinedTextField(
                                    value = serverName,
                                    onValueChange = { serverName = it },
                                    label = { Text(strings.serverNameHint) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = m3uUrl,
                                    onValueChange = { m3uUrl = it },
                                    label = { Text(strings.m3uUrlHint) },
                                    leadingIcon = { Icon(Icons.Default.PlaylistPlay, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedButton(
                                    onClick = { m3uPicker.launch(arrayOf("*/*")) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        pickedM3uUri?.lastPathSegment?.let { "M3U: $it" } ?: strings.pickM3uFile
                                    )
                                }
                            }

                            AuthMethod.XTREAM_SERVER -> {
                                OutlinedTextField(
                                    value = serverName,
                                    onValueChange = { serverName = it },
                                    label = { Text(strings.serverNameHint) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = serverUrl,
                                    onValueChange = { serverUrl = it },
                                    label = { Text(strings.serverUrlHint) },
                                    leadingIcon = { Icon(Icons.Default.Dns, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text(strings.usernameHint) },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(strings.passwordHint) },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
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
                            onClick = {
                                onConnect(
                                    selectedMethod,
                                    if (selectedMethod == AuthMethod.USERNAME_PASSWORD) "" else serverName,
                                    if (selectedMethod == AuthMethod.USERNAME_PASSWORD) "" else serverUrl,
                                    username,
                                    password,
                                    activationCode,
                                    m3uUrl,
                                    pickedM3uUri,
                                )
                            },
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
                                Text(strings.connectButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onOpenQrPairing,
                    enabled = !isConnecting,
                    border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .tvFocusHighlight(RoundedCornerShape(25.dp))
                        .testTag("login_qr_pairing_button"),
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = ElectricSky)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.qrLoginButton, color = ElectricSky, style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onConnectDemo,
                    enabled = !isConnecting,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .tvFocusHighlight(RoundedCornerShape(25.dp))
                        .testTag("demo_showcase_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.demoButton, color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(36.dp))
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
