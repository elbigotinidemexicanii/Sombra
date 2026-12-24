package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.HudUiState
import com.example.core.LocalizedStrings
import com.example.ui.components.SombraAmberButton
import com.example.ui.components.SombraGhostButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.DawnGold
import com.example.ui.theme.DeepShadowSurface
import com.example.ui.theme.DreadCrimson
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.LampAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian

@Composable
fun PauseOverlay(
    strings: LocalizedStrings,
    onResume: () -> Unit,
    onSettings: () -> Unit,
    onMenu: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth().padding(20.dp),
            color = DeepShadowSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.pause, style = MaterialTheme.typography.displayMedium, color = DawnGold)
                SombraAmberButton(
                    text = strings.resume,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    testTag = "pause_resume_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                SombraGhostButton(
                    text = strings.settings,
                    icon = Icons.Rounded.Settings,
                    onClick = onSettings,
                    testTag = "pause_settings_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                SombraGhostButton(
                    text = strings.mainMenu,
                    icon = Icons.Rounded.Home,
                    onClick = onMenu,
                    testTag = "pause_menu_button",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun EndRunOverlay(
    strings: LocalizedStrings,
    hud: HudUiState,
    victory: Boolean,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current && victory) {
        painterResource(R.drawable.img_dawn_victory)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        if (victory) {
            AsyncImage(
                model = R.drawable.img_dawn_victory,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(VoidObsidian.copy(alpha = 0.45f), VoidObsidian.copy(alpha = 0.78f)))
                )
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        listOf(DreadCrimson.copy(alpha = 0.35f), VoidObsidian.copy(alpha = 0.94f))
                    )
                )
            )
        }

        Box(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                color = DeepShadowSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, if (victory) LampAmber.copy(alpha = 0.7f) else DreadCrimson.copy(alpha = 0.7f)),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (hud.isNewRecord) {
                        StatusPill(text = strings.newRecordBadge, icon = Icons.Rounded.WbSunny, tint = SafeEmerald)
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = if (victory) strings.victoryTitle else strings.gameOverTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = if (victory) DawnGold else DreadCrimson,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (victory) strings.victoryDesc else strings.gameOverDesc,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MistGray,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatBadge(strings.labelHours, hud.formattedClock, DawnGold)
                        StatBadge(strings.labelPrevented, "${hud.scaresPrevented}", SpectralCyan)
                        StatBadge(strings.labelScore, "${hud.score}", PaperWhite)
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SombraAmberButton(
                            text = strings.restart,
                            icon = Icons.Rounded.Replay,
                            onClick = onRetry,
                            testTag = "end_retry_button",
                        )
                        SombraGhostButton(
                            text = strings.mainMenu,
                            icon = Icons.Rounded.Home,
                            onClick = onMenu,
                            testTag = "end_menu_button",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray)
    }
}
