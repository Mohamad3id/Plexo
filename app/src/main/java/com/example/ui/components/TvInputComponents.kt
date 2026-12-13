package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.PlexoStrings
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * TV Remote friendly input box:
 * Focusing with D-pad does NOT trap arrows or force open the system IME.
 * User presses OK / Enter (or taps) to activate typing (either via Open Virtual Keyboard or IME).
 */
@Composable
fun TvOkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    strings: PlexoStrings,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    isTargetActive: Boolean = false,
    useOpenVirtualKeyboard: Boolean = false,
    onActivateField: () -> Unit = {},
    focusRequester: FocusRequester = remember { FocusRequester() },
    testTag: String = "",
    modifier: Modifier = Modifier,
) {
    var isEditingDirect by remember { mutableStateOf(false) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var focusPulseNonce by remember { mutableIntStateOf(0) }
    val innerFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    if (isEditingDirect) {
        BackHandler {
            isEditingDirect = false
            keyboardController?.hide()
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(isEditingDirect, focusPulseNonce) {
        if (isEditingDirect) {
            runCatching { innerFocus.requestFocus() }
            keyboardController?.show()
        }
    }

    val isHighlighted = isTargetActive || isEditingDirect
    val fieldShape = MaterialTheme.shapes.medium

    Surface(
        onClick = {
            onActivateField()
            if (!useOpenVirtualKeyboard) {
                isEditingDirect = true
                focusPulseNonce++
                runCatching { innerFocus.requestFocus() }
                keyboardController?.show()
            }
        },
        color = ElevatedSlate,
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = when {
                isEditingDirect -> LiveEmerald
                isTargetActive -> RoyalGold
                else -> BorderSubtle
            },
        ),
        shape = fieldShape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRequester(focusRequester)
            .tvFocusHighlight(fieldShape)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = label,
                    tint = if (isHighlighted) RoyalGold else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHighlighted) RoyalGold else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (isEditingDirect) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(RoyalGold),
                        visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = keyboardType,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                isEditingDirect = false
                                keyboardController?.hide()
                                runCatching { focusRequester.requestFocus() }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(innerFocus)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown &&
                                    (ev.key == Key.Escape || ev.key == Key.Back || ev.key == Key.Enter)
                                ) {
                                    isEditingDirect = false
                                    keyboardController?.hide()
                                    runCatching { focusRequester.requestFocus() }
                                    true
                                } else false
                            },
                    )
                } else {
                    val displayText = when {
                        value.isEmpty() -> strings.pressOkToTypeHint
                        isPassword && !isPasswordVisible -> "•".repeat(value.length.coerceAtMost(24))
                        else -> value
                    }
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (value.isEmpty()) TextSecondary.copy(alpha = 0.7f) else TextPrimary,
                        fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isPassword) {
                IconButton(
                    onClick = { isPasswordVisible = !isPasswordVisible },
                    modifier = Modifier
                        .size(48.dp)
                        .tvFocusHighlight(CircleShape)
                        .then(
                            if (testTag.isNotBlank()) Modifier.testTag("${testTag}_toggle_visibility")
                            else Modifier
                        ),
                ) {
                    Icon(
                        imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isPasswordVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                        tint = if (isPasswordVisible) RoyalGold else TextSecondary,
                    )
                }
            }

            if (isTargetActive && useOpenVirtualKeyboard) {
                Surface(
                    color = RoyalGold.copy(alpha = 0.18f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OK", style = MaterialTheme.typography.labelSmall, color = RoyalGold, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (isEditingDirect) {
                Surface(
                    color = LiveEmerald.copy(alpha = 0.2f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.clickable {
                        isEditingDirect = false
                        keyboardController?.hide()
                        runCatching { focusRequester.requestFocus() }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Done",
                        tint = LiveEmerald,
                        modifier = Modifier.padding(6.dp).size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * 12-Digit Activation Code broken into 4 groups of 3 digits side-by-side: [___] [___] [___] [___].
 * Uses OK-first focus per segment so users navigate comfortably with TV remote or open keyboard.
 */
@Composable
fun SegmentedActivationCodeInput(
    digits12: String,
    onDigitsChange: (String) -> Unit,
    activeSegmentIndex: Int,
    onSelectSegment: (Int) -> Unit,
    strings: PlexoStrings,
    useOpenVirtualKeyboard: Boolean,
    modifier: Modifier = Modifier,
) {
    val cleanDigits = digits12.filter { it.isDigit() }.take(12)
    val focusRequesters = remember { List(4) { FocusRequester() } }
    val innerFocusRequesters = remember { List(4) { FocusRequester() } }
    var editingSegment by remember { mutableIntStateOf(-1) }
    val keyboardController = LocalSoftwareKeyboardController.current

    if (editingSegment in 0..3) {
        BackHandler {
            val prev = editingSegment
            editingSegment = -1
            keyboardController?.hide()
            runCatching { focusRequesters[prev].requestFocus() }
        }
    }

    LaunchedEffect(editingSegment) {
        if (editingSegment in 0..3) {
            runCatching { innerFocusRequesters[editingSegment].requestFocus() }
            keyboardController?.show()
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.code12Hint,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${cleanDigits.length} / 12",
                style = MaterialTheme.typography.labelMedium,
                color = if (cleanDigits.length == 12) LiveEmerald else RoyalGold,
                fontWeight = FontWeight.Bold,
            )
        }

        // Always render digits LTR (4 groups x 3 digits) even in RTL Arabic UI
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (segIdx in 0..3) {
                    val start = segIdx * 3
                    val segValue = if (cleanDigits.length > start) {
                        cleanDigits.substring(start, minOf(start + 3, cleanDigits.length))
                    } else ""
                    val isSelected = activeSegmentIndex == segIdx || editingSegment == segIdx

                    Surface(
                        onClick = {
                            onSelectSegment(segIdx)
                            if (!useOpenVirtualKeyboard) {
                                editingSegment = segIdx
                            }
                        },
                        color = ElevatedSlate,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = when {
                                editingSegment == segIdx -> LiveEmerald
                                isSelected -> RoyalGold
                                segValue.length == 3 -> LiveEmerald.copy(alpha = 0.6f)
                                else -> BorderSubtle
                            },
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .focusRequester(focusRequesters[segIdx])
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .testTag("code_segment_$segIdx"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                            if (editingSegment == segIdx) {
                                BasicTextField(
                                    value = segValue,
                                    onValueChange = { typed ->
                                        val typedDigits = typed.filter { it.isDigit() }
                                        if (typedDigits.length >= 12) {
                                            onDigitsChange(typedDigits.take(12))
                                            editingSegment = -1
                                            keyboardController?.hide()
                                        } else {
                                            val newSeg = typedDigits.take(3)
                                            val prefix = cleanDigits.take(start).padEnd(start, '0').take(cleanDigits.length.coerceAtMost(start))
                                            val updated = (prefix + newSeg).take(12)
                                            onDigitsChange(updated)
                                            if (newSeg.length == 3 && segIdx < 3) {
                                                onSelectSegment(segIdx + 1)
                                                editingSegment = segIdx + 1
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = RoyalGold,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        letterSpacing = 3.sp,
                                    ),
                                    cursorBrush = SolidColor(RoyalGold),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = if (segIdx < 3) ImeAction.Next else ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = {
                                            if (segIdx < 3) editingSegment = segIdx + 1
                                        },
                                        onDone = {
                                            editingSegment = -1
                                            keyboardController?.hide()
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(innerFocusRequesters[segIdx])
                                        .onPreviewKeyEvent { ev ->
                                            if (ev.type == KeyEventType.KeyDown &&
                                                (ev.key == Key.Escape || ev.key == Key.Back)
                                            ) {
                                                editingSegment = -1
                                                keyboardController?.hide()
                                                runCatching { focusRequesters[segIdx].requestFocus() }
                                                true
                                            } else false
                                        },
                                )
                            } else {
                                Text(
                                    text = segValue.ifEmpty { "•••" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (segValue.isEmpty()) TextSecondary.copy(alpha = 0.55f) else RoyalGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 3.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class VirtualKeyboardLayoutMode {
    ENGLISH_LOWER,
    ENGLISH_UPPER,
    NUMBERS_SYMBOLS,
    ARABIC,
}

/**
 * Always-open / toggleable Netflix-dark On-Screen Virtual Keyboard for TV Remotes & Touch.
 * Eliminates IME popups blocking the screen while letting users enter credentials, codes & searches directly via D-pad.
 */
@Composable
fun OpenVirtualKeyboardPanel(
    strings: PlexoStrings,
    numericOnly: Boolean = false,
    onCharInput: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmitDone: () -> Unit,
    onHideKeyboard: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var mode by remember(numericOnly, strings.isArabic) {
        mutableStateOf(
            when {
                numericOnly -> VirtualKeyboardLayoutMode.NUMBERS_SYMBOLS
                else -> VirtualKeyboardLayoutMode.ENGLISH_LOWER
            }
        )
    }

    val rows: List<List<String>> = when (mode) {
        VirtualKeyboardLayoutMode.NUMBERS_SYMBOLS -> listOf(
            listOf("1", "2", "3", "4", "5"),
            listOf("6", "7", "8", "9", "0"),
            if (numericOnly) emptyList() else listOf(".", "@", "-", "_", "/", ":"),
        ).filter { it.isNotEmpty() }

        VirtualKeyboardLayoutMode.ENGLISH_LOWER -> listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("z", "x", "c", "v", "b", "n", "m", ".", "_", "@"),
        )

        VirtualKeyboardLayoutMode.ENGLISH_UPPER -> listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
            listOf("Z", "X", "C", "V", "B", "N", "M", "-", "/", ":"),
        )

        VirtualKeyboardLayoutMode.ARABIC -> listOf(
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"),
            listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"),
            listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ"),
            listOf("ذ", "د", "ج", "ط", "أ", "إ", "1", "2", "3", "4"),
        )
    }

    Surface(
        color = MidnightSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, BorderSubtle),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("open_virtual_keyboard"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Header / Mode switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!numericOnly) {
                            KeyboardModePill(
                                label = "abc",
                                selected = mode == VirtualKeyboardLayoutMode.ENGLISH_LOWER,
                                onClick = { mode = VirtualKeyboardLayoutMode.ENGLISH_LOWER },
                            )
                            KeyboardModePill(
                                label = "ABC",
                                selected = mode == VirtualKeyboardLayoutMode.ENGLISH_UPPER,
                                onClick = { mode = VirtualKeyboardLayoutMode.ENGLISH_UPPER },
                            )
                            KeyboardModePill(
                                label = "عربي",
                                selected = mode == VirtualKeyboardLayoutMode.ARABIC,
                                onClick = { mode = VirtualKeyboardLayoutMode.ARABIC },
                            )
                        }
                        KeyboardModePill(
                            label = "123",
                            selected = mode == VirtualKeyboardLayoutMode.NUMBERS_SYMBOLS,
                            onClick = { mode = VirtualKeyboardLayoutMode.NUMBERS_SYMBOLS },
                        )
                    }

                    if (onHideKeyboard != null) {
                        Surface(
                            onClick = onHideKeyboard,
                            color = ElevatedSlate,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)),
                        ) {
                            Text(
                                text = strings.hideKeyboardLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Key rows
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowKeys.forEach { keyChar ->
                            Surface(
                                onClick = { onCharInput(keyChar) },
                                color = ElevatedSlate,
                                border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (numericOnly) 48.dp else 40.dp)
                                    .tvFocusHighlight(RoundedCornerShape(8.dp)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = keyChar,
                                        style = if (numericOnly) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Action Row: Space | Backspace | Clear | Done/OK
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!numericOnly) {
                        Surface(
                            onClick = { onCharInput(" ") },
                            color = ElevatedSlate,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(44.dp)
                                .tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SpaceBar, contentDescription = "Space", tint = TextPrimary)
                            }
                        }
                    }
                    Surface(
                        onClick = onBackspace,
                        color = ElevatedSlate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = RoyalGold)
                        }
                    }
                    Surface(
                        onClick = onClear,
                        color = ElevatedSlate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(44.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                    Button(
                        onClick = onSubmitDone,
                        colors = ButtonDefaults.buttonColors(containerColor = PlexoCrimson),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (selected) PlexoCrimson else ElevatedSlate,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else TextSecondary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
