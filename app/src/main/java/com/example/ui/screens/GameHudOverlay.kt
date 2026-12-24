package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.ControlInputMode
import com.example.core.HudUiState
import com.example.core.LocalizedStrings
import com.example.core.LuisState
import com.example.core.MonsterState
import com.example.core.TutorialStep
import com.example.core.VoiceSpeaker
import com.example.ui.components.BinauralEarRadar
import com.example.ui.theme.DawnGold
import com.example.ui.theme.DreadCrimson
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.LampAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoonlitIndigo
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@Composable
fun GameHudOverlay(
    strings: LocalizedStrings,
    hud: HudUiState,
    showTouchControls: Boolean,
    subtitlesEnabled: Boolean,
    inputMode: ControlInputMode,
    dreadVignette: Float,
    flashWhite: Float,
    onTouchMove: (Float, Float) -> Unit,
    onTouchAlert: (Boolean) -> Unit,
    onTouchStealth: (Boolean) -> Unit,
    onPause: () -> Unit,
    onDismissTutorial: () -> Unit,
) {
    val showAutosave = System.currentTimeMillis() - hud.autosavePulseMs < 2400L

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric dread vignette when Monstruo approaches
        if (dreadVignette > 0.08f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.35f to Color.Transparent,
                            1.0f to DreadCrimson.copy(alpha = (dreadVignette * 0.45f).coerceIn(0f, 0.48f)),
                        )
                    )
            )
        }
        // Warm lamp flash pulse
        if (flashWhite > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DawnGold.copy(alpha = (flashWhite * 0.35f).coerceIn(0f, 0.35f)))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // === TOP BAR ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Clock + Phase + Autosave indicator
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidObsidian.copy(alpha = 0.72f))
                            .border(1.dp, HairlineSlate.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = hud.formattedClock,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = DawnGold,
                        )
                        val phaseText = when (hud.dayPhaseLabelKey) {
                            "phase_midnight" -> strings.phaseMidnight
                            "phase_dawn" -> strings.phaseDawn
                            "phase_day" -> strings.phaseDay
                            "phase_dusk" -> strings.phaseDusk
                            else -> strings.phaseNight
                        }
                        Text(
                            text = phaseText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MistGray,
                            maxLines = 1,
                        )
                    }
                    AnimatedVisibility(visible = showAutosave, enter = fadeIn(), exit = fadeOut()) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(VoidObsidian.copy(alpha = 0.7f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(12.dp))
                            Text(strings.autosaved, style = MaterialTheme.typography.labelSmall, color = SafeEmerald)
                        }
                    }
                }

                // Center: Binaural L/R Cue + Monster Threat Chip
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BinauralEarRadar(pan = hud.monsterEarPan, danger = hud.monsterDanger)
                    val (threatLabel, threatColor) = when (hud.monsterState) {
                        MonsterState.HIDDEN_HALL -> strings.monsterFar to MistGray
                        MonsterState.BREATHING_OUTSIDE -> strings.monsterBreathing to LampAmber
                        MonsterState.CREEPING_DOOR -> strings.monsterDoor to LampAmber
                        MonsterState.ENTERING_ROOM, MonsterState.APPROACHING_BED, MonsterState.LUNGE_ATTACK -> strings.monsterInside to DreadCrimson
                        MonsterState.RECOILING, MonsterState.SLAMMING_DOOR -> strings.monsterRetreating to SafeEmerald
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VoidObsidian.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (hud.monsterDanger > 0.45f) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = threatColor, modifier = Modifier.size(13.dp))
                        }
                        Text(threatLabel, style = MaterialTheme.typography.labelSmall, color = threatColor, maxLines = 1)
                    }
                }

                // Right: Score + Scares Stopped + Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidObsidian.copy(alpha = 0.72f))
                            .border(1.dp, HairlineSlate.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "${hud.score}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PaperWhite,
                        )
                        Text(
                            text = "${strings.labelPrevented}: ${hud.scaresPrevented}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LampAmber,
                        )
                    }
                    Surface(
                        color = VoidObsidian.copy(alpha = 0.75f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, HairlineSlate.copy(alpha = 0.8f)),
                    ) {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("hud_pause_button"),
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = strings.pause, tint = PaperWhite)
                        }
                    }
                }
            }

            // === MIDDLE: Achievement Toast & Adaptive Tutorial Hint ===
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AnimatedVisibility(visible = hud.newlyUnlockedAchievement != null, enter = fadeIn(), exit = fadeOut()) {
                    val achId = hud.newlyUnlockedAchievement
                    if (achId != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoonlitIndigo.copy(alpha = 0.92f))
                                .border(1.dp, LampAmber.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = LampAmber, modifier = Modifier.size(18.dp))
                            Column {
                                Text(strings.achievementUnlockedToast, style = MaterialTheme.typography.labelSmall, color = LampAmber)
                                Text(strings.achievementTitles[achId].orEmpty(), style = MaterialTheme.typography.labelLarge, color = PaperWhite)
                            }
                        }
                    }
                }

                if (hud.tutorialStep != TutorialStep.DONE) {
                    val hintText = when (hud.tutorialStep) {
                        TutorialStep.MOVE -> when (inputMode) {
                            ControlInputMode.GAMEPAD -> strings.tutMovePad
                            ControlInputMode.KEYBOARD_MOUSE -> strings.tutMoveKb
                            ControlInputMode.TOUCH -> strings.tutMoveTouch
                        }
                        TutorialStep.ALERT -> when (inputMode) {
                            ControlInputMode.GAMEPAD -> strings.tutAlertPad
                            ControlInputMode.KEYBOARD_MOUSE -> strings.tutAlertKb
                            ControlInputMode.TOUCH -> strings.tutAlertTouch
                        }
                        TutorialStep.STEALTH -> when (inputMode) {
                            ControlInputMode.GAMEPAD -> strings.tutStealthPad
                            ControlInputMode.KEYBOARD_MOUSE -> strings.tutStealthKb
                            ControlInputMode.TOUCH -> strings.tutStealthTouch
                        }
                        TutorialStep.LISTEN -> strings.tutListen
                        TutorialStep.DONE -> ""
                    }
                    Row(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidObsidian.copy(alpha = 0.80f))
                            .border(1.dp, SpectralCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaperWhite,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onDismissTutorial,
                            modifier = Modifier.testTag("dismiss_tutorial_button"),
                        ) {
                            Text(strings.tutDoneBtn, style = MaterialTheme.typography.labelSmall, color = LampAmber)
                        }
                    }
                }
            }

            // === BOTTOM CONTROLS & METERS ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Left: Touch Virtual Wall Pad
                if (showTouchControls) {
                    WallTouchPad(
                        label = strings.actionMove,
                        onMove = onTouchMove,
                    )
                } else {
                    Spacer(Modifier.width(120.dp))
                }

                // Center: Subtitles + Luis Wake + Sombra Energy bars
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (subtitlesEnabled && !hud.activeSubtitle.isNullOrBlank()) {
                        val spColor = when (hud.activeSubtitleSpeaker) {
                            VoiceSpeaker.SOMBRA -> SpectralCyan
                            VoiceSpeaker.LUIS -> LampAmber
                            VoiceSpeaker.MONSTRUO -> DreadCrimson
                            else -> PaperWhite
                        }
                        Text(
                            text = hud.activeSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = spColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidObsidian.copy(alpha = 0.78f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidObsidian.copy(alpha = 0.74f))
                            .border(1.dp, HairlineSlate.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Sombra energy
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(13.dp))
                                Text(strings.labelEnergy, style = MaterialTheme.typography.labelSmall, color = MistGray, maxLines = 1)
                            }
                            LinearProgressIndicator(
                                progress = { hud.shadowEnergy },
                                color = SpectralCyan,
                                trackColor = HairlineSlate.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            )
                        }
                        // Luis wake meter
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val wakeText = when (hud.luisState) {
                                LuisState.SAFE_LAMP_ON -> strings.luisLampOn
                                LuisState.STIRRING, LuisState.WAKING_LAMP -> strings.luisStirring
                                LuisState.SCARED -> strings.luisScared
                                LuisState.SLEEPING -> strings.luisSleeping
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = if (hud.lampOn) DawnGold else LampAmber,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(wakeText, style = MaterialTheme.typography.labelSmall, color = if (hud.lampOn) DawnGold else MistGray, maxLines = 1)
                            }
                            LinearProgressIndicator(
                                progress = { if (hud.lampOn) 1f else hud.luisWakeProgress },
                                color = if (hud.lampOn) DawnGold else LampAmber,
                                trackColor = HairlineSlate.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            )
                        }
                    }
                }

                // Right: Tactile Action Buttons (SIGILO + ALERTAR)
                if (showTouchControls) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        HoldActionButton(
                            label = strings.actionStealth,
                            icon = Icons.Rounded.VisibilityOff,
                            accent = SpectralCyan,
                            active = hud.isStealthed,
                            sizeDp = 72,
                            testTag = "stealth_hold_button",
                            onPressedChanged = onTouchStealth,
                        )
                        HoldActionButton(
                            label = strings.actionAlert,
                            icon = Icons.Rounded.Lightbulb,
                            accent = if (hud.nearBedLamp) LampAmber else MistGray,
                            active = hud.isAlerting,
                            sizeDp = 86,
                            testTag = "alert_hold_button",
                            onPressedChanged = onTouchAlert,
                        )
                    }
                } else {
                    Spacer(Modifier.width(120.dp))
                }
            }
        }
    }
}

@Composable
private fun WallTouchPad(
    label: String,
    onMove: (Float, Float) -> Unit,
) {
    var knobX by remember { mutableStateOf(0f) }
    var knobY by remember { mutableStateOf(0f) }
    val maxPx = 44f

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(VoidObsidian.copy(alpha = 0.54f))
                .border(1.5.dp, SpectralCyan.copy(alpha = 0.45f), CircleShape)
                .testTag("touch_wall_pad")
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { },
                        onDragEnd = {
                            knobX = 0f; knobY = 0f
                            onMove(0f, 0f)
                        },
                        onDragCancel = {
                            knobX = 0f; knobY = 0f
                            onMove(0f, 0f)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            knobX = (knobX + dragAmount.x).coerceIn(-maxPx, maxPx)
                            knobY = (knobY + dragAmount.y).coerceIn(-maxPx, maxPx)
                            onMove(knobX / maxPx, -knobY / maxPx)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Subtle directional ring guide
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                    .clip(CircleShape)
                    .background(SpectralCyan.copy(alpha = 0.34f))
                    .border(1.5.dp, SpectralCyan.copy(alpha = 0.85f), CircleShape),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MistGray,
        )
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    active: Boolean,
    sizeDp: Int,
    testTag: String,
    onPressedChanged: (Boolean) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(if (active) accent.copy(alpha = 0.88f) else VoidObsidian.copy(alpha = 0.62f))
                .border(2.dp, accent.copy(alpha = if (active) 1f else 0.72f), CircleShape)
                .testTag(testTag)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onPressedChanged(true)
                            try {
                                awaitRelease()
                            } finally {
                                onPressedChanged(false)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) VoidObsidian else accent,
                modifier = Modifier.size((sizeDp * 0.42f).dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) accent else PaperWhite.copy(alpha = 0.9f),
        )
    }
}
