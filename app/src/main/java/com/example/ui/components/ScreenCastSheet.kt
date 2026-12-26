package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.MediaRouter
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.PlexoStrings
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlexoCrimson
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenCastSheet(
    strings: PlexoStrings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val discoveredRoutes = remember(context) {
        buildList {
            runCatching {
                val mr = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter
                if (mr != null) {
                    val count = mr.routeCount
                    for (i in 0 until count) {
                        val route = mr.getRouteAt(i)
                        val name = route.name?.toString()?.trim().orEmpty()
                        if (name.isNotBlank() && !name.equals("Phone", ignoreCase = true) && !name.equals("Device", ignoreCase = true)) {
                            add(name)
                        }
                    }
                }
            }
            runCatching {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.displays?.drop(1)?.forEach { d ->
                    val name = d.name?.trim().orEmpty()
                    if (name.isNotBlank()) add(name)
                }
            }
        }.distinct()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CastConnected, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(28.dp))
                    Text(
                        text = strings.screenCastTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("screen_cast_close_button"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = strings.cancelLabel, tint = TextSecondary)
                }
            }

            Text(
                text = strings.screenCastSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            // Supported TV instructions (Samsung Smart View & LG Screen Share / Miracast)
            Card(
                colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isArabic) "خطوات بث الشاشة إلى التلفاز:" else "Wireless TV Casting Guide:",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (strings.isArabic) {
                            "• Google TV / Android TV: تأكد أن الهاتف والتلفاز على نفس شبكة الواي فاي واختر اسم التلفاز من شاشة البث.\n• Samsung TV: اختر التلفاز من Smart View أو البث اللاسلكي.\n• LG TV: افتح LG Screen Share / Miracast واختر اسم الشاشة."
                        } else {
                            "• Google TV / Android TV: Connect phone & TV to the same Wi-Fi and select your TV from Cast.\n• Samsung TV: Pick your TV in Smart View / Wireless Display.\n• LG TV: Open LG Screen Share / Miracast receiver on TV and connect below."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }
            }

            Text(
                text = strings.availableDisplaysLabel,
                style = MaterialTheme.typography.labelLarge,
                color = LiveEmerald,
                fontWeight = FontWeight.Bold,
            )

            if (discoveredRoutes.isEmpty()) {
                Surface(
                    color = ElevatedSlate.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (strings.isArabic) {
                            "اضغط الزر أدناه لفتح ماسح الشاشات اللاسلكية (Miracast / Cast / Smart View) والاتصال بشاشة Samsung أو LG."
                        } else {
                            "Tap below to open the system Wireless Display / Cast scanner to pair with Samsung or LG TVs."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                discoveredRoutes.forEach { routeName ->
                    Surface(
                        onClick = { launchWirelessCastSettings(context, strings.isArabic) },
                        color = ElevatedSlate,
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = LiveEmerald)
                            Text(routeName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Button(
                onClick = { launchWirelessCastSettings(context, strings.isArabic) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricSky, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .tvFocusHighlight(RoundedCornerShape(14.dp), borderColor = Color.White)
                    .testTag("launch_wireless_cast_settings"),
            ) {
                Icon(Icons.Default.Cast, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.openWirelessCastAction,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun launchWirelessCastSettings(context: Context, isArabic: Boolean) {
    val candidateActions = listOf(
        Settings.ACTION_CAST_SETTINGS,
        "android.settings.WIFI_DISPLAY_SETTINGS",
        Settings.ACTION_DISPLAY_SETTINGS,
    )
    for (action in candidateActions) {
        val opened = runCatching {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (opened) return
    }
    Toast.makeText(
        context,
        if (isArabic) "افتح إعدادات البث / Smart View من شريط الهاتف العلوي" else "Open Cast / Smart View from your quick settings panel",
        Toast.LENGTH_LONG,
    ).show()
}
