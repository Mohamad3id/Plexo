@file:OptIn(ExperimentalLayoutApi::class)

package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.sync.ControlPanelDeviceBinding
import com.example.data.sync.QrMatrixData
import com.example.localization.PlexoStrings
import com.example.model.AuthMethod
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
import com.example.viewmodel.ControlPanelUiState

@Composable
fun ControlPanelSheet(
    strings: PlexoStrings,
    state: ControlPanelUiState,
    deviceMacAddress: String,
    deviceActivationKey: String,
    remoteApiUrl: String,
    bindings: List<ControlPanelDeviceBinding>,
    onSaveRemoteApiUrl: (String) -> Unit,
    onSaveBinding: (binding: ControlPanelDeviceBinding, pushToRemote: Boolean) -> Unit,
    onDeleteBinding: (macAddress: String) -> Unit,
    onActivateBinding: (ControlPanelDeviceBinding) -> Unit,
    onFetchRemoteActivationNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var remoteUrlInput by remember(remoteApiUrl) { mutableStateOf(remoteApiUrl) }
    var macInput by remember(deviceMacAddress) { mutableStateOf(deviceMacAddress) }
    var keyInput by remember(deviceActivationKey) { mutableStateOf(deviceActivationKey) }
    var selectedAuthMethod by remember { mutableStateOf(AuthMethod.USERNAME_PASSWORD) }
    var serverNameInput by remember { mutableStateOf("") }
    var serverUrlInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var activationCodeInput by remember { mutableStateOf("") }
    var m3uUrlInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }

    BackHandler { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianBlack,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp)
                .testTag("control_panel_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.controlPanelTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalGold,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = strings.controlPanelSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(CircleShape)
                            .testTag("control_panel_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancelLabel, tint = TextPrimary)
                    }
                }

                // Unified This-Device MAC + Activation Key Identity Strip
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("panel_this_device_identity_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.deviceIdentityTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${strings.macAddressLabel}: $deviceMacAddress  •  ${strings.activationKeyLabel}: $deviceActivationKey",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricSky,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        IconButton(
                            onClick = {
                                val combined = "MAC: $deviceMacAddress | Key: $deviceActivationKey"
                                clipboardManager.setText(AnnotatedString(combined))
                                Toast.makeText(context, strings.copiedFeedback, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusHighlight(CircleShape)
                                .testTag("panel_copy_identity_button"),
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copyAction, tint = RoyalGold, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Live Web Portal on LAN + QR Code
                if (!state.webPanelUrl.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            state.webPanelQr?.let { matrix ->
                                QrMatrixCanvas(
                                    matrix = matrix,
                                    modifier = Modifier.size(92.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = strings.panelWebPortalLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricSky,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = state.webPanelUrl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(state.webPanelUrl))
                                        Toast.makeText(context, strings.copiedFeedback, Toast.LENGTH_SHORT).show()
                                    },
                                    border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("panel_copy_web_url_button"),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.copyAction, color = ElectricSky)
                                }
                            }
                        }
                    }
                }

                // Online Remote Panel REST URL Config
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TvOkTextField(
                            value = remoteUrlInput,
                            onValueChange = { remoteUrlInput = it },
                            label = strings.panelRemoteApiUrlHint,
                            strings = strings,
                            leadingIcon = Icons.Default.Link,
                            keyboardType = KeyboardType.Uri,
                            useOpenVirtualKeyboard = false,
                            testTag = "panel_remote_url_input",
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onSaveRemoteApiUrl(remoteUrlInput) },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("panel_save_remote_url_button"),
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.saveChangesLabel, color = RoyalGold)
                            }
                            Button(
                                onClick = onFetchRemoteActivationNow,
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald, contentColor = ObsidianBlack),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("panel_fetch_now_button"),
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.panelFetchRemoteNowButton, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Add / Edit Device Subscription by MAC + Activation Key
                Card(
                    colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                    border = BorderStroke(1.dp, PlexoCrimson.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.panelAddDeviceButton,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(
                                onClick = {
                                    macInput = deviceMacAddress
                                    keyInput = deviceActivationKey
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                                    .testTag("panel_fill_this_device_button"),
                            ) {
                                Text(strings.panelUseThisDeviceButton, color = ElectricSky)
                            }
                        }

                        TvOkTextField(
                            value = macInput,
                            onValueChange = { macInput = it.uppercase() },
                            label = strings.macAddressLabel,
                            strings = strings,
                            leadingIcon = Icons.Default.Dns,
                            useOpenVirtualKeyboard = false,
                            testTag = "panel_mac_input",
                        )
                        TvOkTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it },
                            label = strings.activationKeyLabel,
                            strings = strings,
                            leadingIcon = Icons.Default.Key,
                            useOpenVirtualKeyboard = false,
                            testTag = "panel_key_input",
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                AuthMethod.USERNAME_PASSWORD to strings.tabUserPass,
                                AuthMethod.XTREAM_SERVER to strings.tabServerSettings,
                                AuthMethod.ACTIVATION_CODE_12 to strings.tabCode12,
                                AuthMethod.M3U_PLAYLIST to strings.tabM3u,
                            ).forEach { (method, label) ->
                                FilterChip(
                                    selected = selectedAuthMethod == method,
                                    onClick = { selectedAuthMethod = method },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlexoCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ElevatedSlate,
                                        labelColor = TextSecondary,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("panel_method_${method.name}"),
                                )
                            }
                        }

                        TvOkTextField(
                            value = serverNameInput,
                            onValueChange = { serverNameInput = it },
                            label = strings.serverNameHint,
                            strings = strings,
                            useOpenVirtualKeyboard = false,
                            testTag = "panel_server_name_input",
                        )

                        when (selectedAuthMethod) {
                            AuthMethod.M3U_PLAYLIST -> {
                                TvOkTextField(
                                    value = m3uUrlInput,
                                    onValueChange = { m3uUrlInput = it },
                                    label = strings.m3uUrlHint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.PlaylistPlay,
                                    keyboardType = KeyboardType.Uri,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_m3u_input",
                                )
                            }
                            AuthMethod.ACTIVATION_CODE_12 -> {
                                TvOkTextField(
                                    value = activationCodeInput,
                                    onValueChange = { activationCodeInput = it.filter { ch -> ch.isDigit() }.take(12) },
                                    label = strings.code12Hint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.Pin,
                                    keyboardType = KeyboardType.Number,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_code12_input",
                                )
                            }
                            AuthMethod.XTREAM_SERVER -> {
                                TvOkTextField(
                                    value = serverUrlInput,
                                    onValueChange = { serverUrlInput = it },
                                    label = strings.serverUrlHint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.Dns,
                                    keyboardType = KeyboardType.Uri,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_server_url_input",
                                )
                                TvOkTextField(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    label = strings.usernameHint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.Person,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_username_input",
                                )
                                TvOkTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = strings.passwordHint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.Lock,
                                    isPassword = true,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_password_input",
                                )
                            }
                            else -> {
                                TvOkTextField(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    label = strings.usernameHint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.Person,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_username_input",
                                )
                                TvOkTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = strings.passwordHint,
                                    strings = strings,
                                    leadingIcon = Icons.Default.Lock,
                                    isPassword = true,
                                    useOpenVirtualKeyboard = false,
                                    testTag = "panel_password_input",
                                )
                            }
                        }

                        TvOkTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            label = strings.panelDeviceNotesHint,
                            strings = strings,
                            useOpenVirtualKeyboard = false,
                            testTag = "panel_notes_input",
                        )

                        if (!state.errorMessage.isNullOrBlank()) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRose,
                                modifier = Modifier.testTag("panel_error_message"),
                            )
                        }
                        if (!state.statusMessage.isNullOrBlank()) {
                            Text(
                                text = state.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = LiveEmerald,
                                modifier = Modifier.testTag("panel_status_message"),
                            )
                        }

                        val buildBinding: () -> ControlPanelDeviceBinding = {
                            ControlPanelDeviceBinding(
                                macAddress = macInput,
                                activationKey = keyInput,
                                authMethod = selectedAuthMethod.name,
                                serverName = serverNameInput,
                                serverUrl = serverUrlInput,
                                username = usernameInput,
                                password = passwordInput,
                                activationCode = activationCodeInput,
                                m3uUrl = m3uUrlInput,
                                notes = notesInput,
                                updatedAtMs = System.currentTimeMillis(),
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onSaveBinding(buildBinding(), false) },
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                                    .testTag("panel_save_local_button"),
                            ) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.panelAddDeviceButton, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (remoteUrlInput.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onSaveBinding(buildBinding(), true) },
                                    enabled = !state.isBusy,
                                    border = BorderStroke(1.dp, ElectricSky),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                                        .testTag("panel_push_online_button"),
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.panelPushOnlineButton, color = ElectricSky)
                                }
                            }
                        }
                    }
                }

                // Registered Devices List
                if (bindings.isNotEmpty()) {
                    Text(
                        text = "${strings.panelSavedDevicesLabel} (${bindings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bindings.forEach { item ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                                border = BorderStroke(1.dp, BorderSubtle),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.macAddress} • ${item.activationKey}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        val sub = listOfNotNull(
                                            item.serverName.takeIf { it.isNotBlank() },
                                            item.authMethod,
                                            item.notes.takeIf { it.isNotBlank() },
                                        ).joinToString(" • ")
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            macInput = item.macAddress
                                            keyInput = item.activationKey
                                            selectedAuthMethod = AuthMethod.entries.firstOrNull {
                                                it.name.equals(item.authMethod, ignoreCase = true)
                                            } ?: AuthMethod.USERNAME_PASSWORD
                                            serverNameInput = item.serverName
                                            serverUrlInput = item.serverUrl
                                            usernameInput = item.username
                                            passwordInput = item.password
                                            activationCodeInput = item.activationCode
                                            m3uUrlInput = item.m3uUrl
                                            notesInput = item.notes
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .tvFocusHighlight(CircleShape)
                                            .testTag("panel_edit_${item.macAddress}"),
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.editServerTitle, tint = ElectricSky)
                                    }
                                    IconButton(
                                        onClick = { onActivateBinding(item) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .tvFocusHighlight(CircleShape)
                                            .testTag("panel_activate_${item.macAddress}"),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = strings.connectButton, tint = LiveEmerald)
                                    }
                                    IconButton(
                                        onClick = { onDeleteBinding(item.macAddress) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .tvFocusHighlight(CircleShape)
                                            .testTag("panel_delete_${item.macAddress}"),
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.deleteServerTitle, tint = ErrorRose)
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

@Composable
private fun QrMatrixCanvas(
    matrix: QrMatrixData,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(10.dp))
            .padding(6.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(80.dp)) {
            val n = matrix.size
            if (n <= 0) return@Canvas
            val cell = minOf(size.width, size.height) / n.toFloat()
            val xOff = (size.width - cell * n) / 2f
            val yOff = (size.height - cell * n) / 2f
            for (y in 0 until n) {
                for (x in 0 until n) {
                    if (matrix.modules[y * n + x]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(xOff + x * cell, yOff + y * cell),
                            size = Size(cell + 0.5f, cell + 0.5f),
                        )
                    }
                }
            }
        }
    }
}
