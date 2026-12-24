package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalizedStrings
import com.example.core.SavedRun
import com.example.core.formatGameClock
import com.example.ui.components.SombraAmberButton
import com.example.ui.components.SombraGhostButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.DawnGold
import com.example.ui.theme.LampAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian

@Composable
fun MainMenuScreen(
    strings: LocalizedStrings,
    savedRun: SavedRun?,
    gamepadConnected: Boolean,
    onPlayNew: () -> Unit,
    onContinue: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_backdrop)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric full-bleed bedroom artwork with subtle dark left scrim for instant readability
        AsyncImage(
            model = R.drawable.img_menu_backdrop,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to VoidObsidian.copy(alpha = 0.90f),
                        0.45f to VoidObsidian.copy(alpha = 0.62f),
                        0.85f to VoidObsidian.copy(alpha = 0.25f),
                        1.0f to VoidObsidian.copy(alpha = 0.50f),
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(VoidObsidian.copy(alpha = 0.45f), Color.Transparent, VoidObsidian.copy(alpha = 0.72f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Minimalist status badges + quick icon actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = strings.offlineReady,
                        icon = Icons.Rounded.WifiOff,
                        tint = SafeEmerald,
                    )
                    if (gamepadConnected) {
                        StatusPill(
                            text = strings.controllerConnected,
                            icon = Icons.Rounded.SportsEsports,
                            tint = SpectralCyan,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenAchievements,
                        modifier = Modifier.testTag("menu_achievements_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = strings.achievements,
                            tint = LampAmber,
                        )
                    }
                    IconButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier.testTag("menu_leaderboard_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Leaderboard,
                            contentDescription = strings.leaderboard,
                            tint = SpectralCyan,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("menu_settings_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settings,
                            tint = PaperWhite,
                        )
                    }
                }
            }

            // Hero Title & Primary Actions aligned on the left over the dark scrim
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(380.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = DawnGold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.subtitleTagline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MistGray,
                    )
                    Spacer(Modifier.height(24.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SombraAmberButton(
                            text = strings.playNew,
                            icon = Icons.Rounded.PlayArrow,
                            onClick = onPlayNew,
                            testTag = "play_new_button",
                        )
                        if (savedRun != null) {
                            SombraGhostButton(
                                text = "${strings.continueSaved} · ${formatGameClock(savedRun.elapsedHours)}",
                                icon = Icons.Rounded.Restore,
                                onClick = onContinue,
                                accent = SpectralCyan,
                                testTag = "continue_saved_button",
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SombraGhostButton(
                            text = strings.watchStory,
                            icon = Icons.Rounded.AutoStories,
                            onClick = onOpenStory,
                            testTag = "watch_story_button",
                        )
                        SombraGhostButton(
                            text = strings.settings,
                            icon = Icons.Rounded.Settings,
                            onClick = onOpenSettings,
                            testTag = "menu_settings_button",
                        )
                    }
                }
            }

            // Bottom subtle binaural audio tip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = strings.headphonesTip,
                    icon = Icons.Rounded.Headphones,
                    tint = LampAmber,
                )
            }
        }
    }
}
