package com.paulrod.shelved.ui.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.paulrod.shelved.BuildConfig
import com.paulrod.shelved.ui.components.SubpageScreen
import com.paulrod.shelved.ui.onboarding.ShelvedMark
import com.paulrod.shelved.ui.settings.SettingsDivider
import com.paulrod.shelved.ui.settings.SettingsGroup
import com.paulrod.shelved.ui.settings.SettingsRow
import com.paulrod.shelved.ui.theme.TextMuted
import com.paulrod.shelved.ui.theme.TextPrimary

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    SubpageScreen(title = "About", onBack = onBack) {
        item(key = "about-hero") {
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShelvedMark(size = 88.dp)
                Text(
                    "Shelved",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text("Version ${BuildConfig.VERSION_NAME}", color = TextMuted, fontSize = 14.sp)
                Text("Made by Paul Rodriguez", color = TextMuted, fontSize = 14.sp)
            }
        }
        item(key = "about-support") {
            SettingsGroup("Support") {
                SettingsRow("Send feedback", onClick = {
                    val mailto = feedbackMailto(
                        appVersion = BuildConfig.VERSION_NAME,
                        androidVersion = Build.VERSION.RELEASE,
                        device = "${Build.MANUFACTURER} ${Build.MODEL}",
                    )
                    context.openLink(Intent(Intent.ACTION_SENDTO, mailto.toUri()), "No email app found. Write to $FeedbackEmail")
                })
                SettingsDivider()
                SettingsRow("Privacy policy", onClick = {
                    context.openLink(Intent(Intent.ACTION_VIEW, PrivacyPolicyUrl.toUri()), "No browser found")
                })
            }
        }
        item(key = "about-credits") {
            SettingsGroup("Credits") {
                SettingsRow("Game data", value = "IGDB", onClick = {
                    context.openLink(Intent(Intent.ACTION_VIEW, IgdbUrl.toUri()), "No browser found")
                })
            }
        }
        item(key = "about-footer") {
            Text(
                "Game information and cover art are provided by IGDB.com. " +
                    "Shelved is not affiliated with IGDB or Twitch.",
                color = TextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
        }
    }
}

// A phone with no mail app or browser shouldn't crash the app; tell the user instead.
private fun Context.openLink(intent: Intent, fallbackMessage: String) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}
