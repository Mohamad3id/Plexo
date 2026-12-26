package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.MediaItem
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

internal fun hasArabicChars(text: String): Boolean {
    for (ch in text) {
        if (ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF') {
            return true
        }
    }
    return false
}

internal fun normalizeForSectionSearch(raw: String): String {
    if (raw.isEmpty()) return ""
    val sb = StringBuilder(raw.length)
    var lastWasSpace = false
    for (rawChar in raw) {
        when (rawChar) {
            // Strip Arabic tashkeel / tatweel
            in '\u064B'..'\u065F', '\u0670', '\u0640' -> continue
            'أ', 'إ', 'آ', 'ٱ' -> {
                sb.append('ا')
                lastWasSpace = false
            }
            'ة' -> {
                sb.append('ه')
                lastWasSpace = false
            }
            'ى' -> {
                sb.append('ي')
                lastWasSpace = false
            }
            'ؤ' -> {
                sb.append('و')
                lastWasSpace = false
            }
            'ئ' -> {
                sb.append('ي')
                lastWasSpace = false
            }
            ' ', '\t', '\n', '\r' -> {
                if (!lastWasSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            }
            else -> {
                sb.append(rawChar.lowercaseChar())
                lastWasSpace = false
            }
        }
    }
    if (lastWasSpace && sb.isNotEmpty()) {
        sb.deleteCharAt(sb.length - 1)
    }
    return sb.toString()
}

/**
 * Fast, crash-free local search with 2-character minimum threshold and language priority:
 * - Arabic query -> Arabic titles ranked first, then other languages.
 * - Foreign/Latin query -> Non-Arabic titles ranked first, then Arabic/other languages.
 */
fun filterAndRankSectionItems(
    items: List<MediaItem>,
    rawQuery: String,
    maxResults: Int = 300,
): List<MediaItem> {
    val query = normalizeForSectionSearch(rawQuery)
    if (query.length < 2) return items

    val queryIsArabic = hasArabicChars(query)
    val tokens = query.split(' ').filter { it.isNotEmpty() }
    val ranked = ArrayList<Pair<Int, MediaItem>>(minOf(items.size, maxResults * 2))

    for (item in items) {
        val normTitle = normalizeForSectionSearch(item.title)
        val normOrig = if (item.originalTitle.isNotBlank() && item.originalTitle != item.title) {
            normalizeForSectionSearch(item.originalTitle)
        } else ""
        val normCat = normalizeForSectionSearch(item.categoryName)

        val directTitleMatch = normTitle.contains(query) || (normOrig.isNotEmpty() && normOrig.contains(query))
        val tokenMatch = !directTitleMatch && tokens.size > 1 && tokens.all { tok ->
            normTitle.contains(tok) || normOrig.contains(tok) || normCat.contains(tok)
        }
        val catMatch = !directTitleMatch && !tokenMatch && normCat.contains(query)
        if (!directTitleMatch && !tokenMatch && !catMatch) continue

        val itemIsArabic = hasArabicChars(item.title)
        val langPenalty = if (queryIsArabic == itemIsArabic) 0 else 100
        val matchScore = when {
            normTitle == query -> 0
            normTitle.startsWith(query) -> 10
            normOrig.startsWith(query) -> 15
            directTitleMatch -> 25
            tokenMatch -> 40
            else -> 60
        }
        ranked.add((langPenalty + matchScore) to item)
    }

    if (ranked.isEmpty()) return emptyList()
    ranked.sortWith(compareBy<Pair<Int, MediaItem>> { it.first }.thenBy { it.second.title.lowercase(Locale.ROOT) })
    val limit = minOf(ranked.size, maxResults)
    val result = ArrayList<MediaItem>(limit)
    for (i in 0 until limit) {
        result.add(ranked[i].second)
    }
    return result
}

@Composable
fun SectionSearchBar(
    visible: Boolean,
    query: String,
    placeholder: String,
    resultCount: Int,
    isArabic: Boolean,
    fieldTestTag: String,
    closeTestTag: String,
    clearTestTag: String,
    accentColor: Color = ElectricSky,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(visible) {
        if (visible) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = MidnightSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = accentColor,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(CircleShape, borderColor = RoyalGold)
                                    .testTag(clearTestTag),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isArabic) "مسح البحث" else "Clear search",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { keyboardController?.hide() },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = ObsidianBlack.copy(alpha = 0.72f),
                        unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.56f),
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = BorderSubtle.copy(alpha = 0.55f),
                        cursorColor = RoyalGold,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .focusRequester(focusRequester)
                        .testTag(fieldTestTag),
                )

                val trimmedLen = query.trim().length
                if (trimmedLen >= 2) {
                    Surface(
                        color = LiveEmerald.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$resultCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = LiveEmerald,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                } else if (trimmedLen == 1) {
                    Text(
                        text = if (isArabic) "اكتب حرفين" else "2+ chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    onClick = {
                        keyboardController?.hide()
                        onClose()
                    },
                    color = ObsidianBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp), borderColor = RoyalGold)
                        .testTag(closeTestTag),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isArabic) "إغلاق" else "Close",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
