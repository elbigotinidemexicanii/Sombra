package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.Difficulty
import com.example.core.GameAction
import com.example.core.GraphicsQuality
import com.example.core.KeyBindings
import com.example.core.LocalizedStrings
import com.example.core.UserSettings
import com.example.ui.components.SombraGhostButton
import com.example.ui.theme.DawnGold
import com.example.ui.theme.DeepShadowSurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.LampAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoonlitIndigo
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian

@Composable
fun SettingsOverlay(
    strings: LocalizedStrings,
    settings: UserSettings,
    rebindingAction: GameAction?,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
    onStartRebind: (GameAction?) -> Unit,
    onResetBindings: () -> Unit,
    onClose: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.tabGraphics, strings.tabAudio, strings.tabLanguage, strings.tabControls)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
            color = DeepShadowSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.settings, style = MaterialTheme.typography.headlineMedium, color = DawnGold)
                    IconButton(onClick = onClose, modifier = Modifier.testTag("settings_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PaperWhite)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = idx == selectedTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) LampAmber else MoonlitIndigo)
                                .clickable {
                                    selectedTab = idx
                                    onStartRebind(null)
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) VoidObsidian else MistGray,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (selectedTab) {
                        0 -> GraphicsTab(strings, settings, onUpdate)
                        1 -> AudioTab(strings, settings, onUpdate)
                        2 -> LanguageTab(strings, settings, onUpdate)
                        3 -> ControlsTab(strings, settings, rebindingAction, onStartRebind, onResetBindings)
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphicsTab(
    strings: LocalizedStrings,
    settings: UserSettings,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
) {
    Text(strings.graphicsQualityLabel, style = MaterialTheme.typography.titleMedium, color = PaperWhite)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
            GraphicsQuality.LOW to strings.qualityLow,
            GraphicsQuality.MEDIUM to strings.qualityMedium,
            GraphicsQuality.HIGH to strings.qualityHigh,
            GraphicsQuality.ULTRA to strings.qualityUltra,
        ).forEach { (q, label) ->
            OptionChip(
                label = label,
                selected = settings.graphicsQuality == q,
                modifier = Modifier.weight(1f),
                onClick = { onUpdate { it.copy(graphicsQuality = q) } },
            )
        }
    }

    Text(strings.difficultyLabel, style = MaterialTheme.typography.titleMedium, color = PaperWhite)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
            Difficulty.STORY to strings.difficultyStory,
            Difficulty.NORMAL to strings.difficultyNormal,
            Difficulty.NIGHTMARE to strings.difficultyNightmare,
        ).forEach { (d, label) ->
            OptionChip(
                label = label,
                selected = settings.difficulty == d,
                modifier = Modifier.weight(1f),
                onClick = { onUpdate { it.copy(difficulty = d) } },
            )
        }
    }

    SettingSlider(
        label = strings.particleDensityLabel,
        value = settings.particleMultiplier,
        valueRange = 0.25f..1.5f,
        onValueChange = { v -> onUpdate { it.copy(particleMultiplier = v) } },
    )
    SettingSwitch(
        label = strings.autoCameraLabel,
        checked = settings.autoCamera,
        onCheckedChange = { c -> onUpdate { it.copy(autoCamera = c) } },
    )
    SettingSwitch(
        label = strings.touchControlsLabel,
        checked = settings.showTouchControls,
        onCheckedChange = { c -> onUpdate { it.copy(showTouchControls = c) } },
    )
}

@Composable
private fun AudioTab(
    strings: LocalizedStrings,
    settings: UserSettings,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
) {
    SettingSlider(strings.masterVolumeLabel, settings.masterVolume) { v -> onUpdate { it.copy(masterVolume = v) } }
    SettingSlider(strings.ambientVolumeLabel, settings.ambientVolume) { v -> onUpdate { it.copy(ambientVolume = v) } }
    SettingSlider(strings.binauralVolumeLabel, settings.binauralVolume) { v -> onUpdate { it.copy(binauralVolume = v) } }
    SettingSlider(strings.voiceVolumeLabel, settings.voiceVolume) { v -> onUpdate { it.copy(voiceVolume = v) } }
    SettingSwitch(strings.binauralBoostLabel, settings.binauralHeadphonesBoost) { c -> onUpdate { it.copy(binauralHeadphonesBoost = c) } }
}

@Composable
private fun LanguageTab(
    strings: LocalizedStrings,
    settings: UserSettings,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
) {
    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = PaperWhite)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        AppLanguage.entries.forEach { lang ->
            OptionChip(
                label = lang.displayName,
                selected = settings.language == lang,
                modifier = Modifier.weight(1f),
                onClick = { onUpdate { it.copy(language = lang) } },
            )
        }
    }
    SettingSwitch(strings.voiceEnabledLabel, settings.voiceEnabled) { c -> onUpdate { it.copy(voiceEnabled = c) } }
    SettingSwitch(strings.subtitlesEnabledLabel, settings.subtitlesEnabled) { c -> onUpdate { it.copy(subtitlesEnabled = c) } }
    SettingSwitch(strings.tutorialEnabledLabel, settings.tutorialEnabled) { c -> onUpdate { it.copy(tutorialEnabled = c) } }
}

@Composable
private fun ControlsTab(
    strings: LocalizedStrings,
    settings: UserSettings,
    rebindingAction: GameAction?,
    onStartRebind: (GameAction?) -> Unit,
    onResetBindings: () -> Unit,
) {
    if (rebindingAction != null) {
        Text(
            text = strings.pressAnyKeyPrompt,
            style = MaterialTheme.typography.titleMedium,
            color = SpectralCyan,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MoonlitIndigo)
                .border(1.dp, SpectralCyan, RoundedCornerShape(10.dp))
                .padding(12.dp),
        )
    }

    val rows = listOf(
        GameAction.MOVE_LEFT to strings.controlLeft,
        GameAction.MOVE_RIGHT to strings.controlRight,
        GameAction.MOVE_UP to strings.controlUp,
        GameAction.MOVE_DOWN to strings.controlDown,
        GameAction.ALERT to strings.controlAlert,
        GameAction.STEALTH to strings.controlStealth,
        GameAction.PAUSE to strings.controlPause,
    )
    rows.forEach { (action, label) ->
        val waiting = rebindingAction == action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (waiting) ElevatedSlate else MoonlitIndigo)
                .border(1.dp, if (waiting) SpectralCyan else HairlineSlate.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable { onStartRebind(if (waiting) null else action) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = PaperWhite)
            Text(
                text = if (waiting) "…" else KeyBindings.formatKeyName(settings.keyBindings.keyCodeFor(action)),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (waiting) SpectralCyan else LampAmber,
            )
        }
    }

    Spacer(Modifier.height(4.dp))
    SombraGhostButton(
        text = strings.resetBindings,
        icon = Icons.Rounded.Refresh,
        onClick = onResetBindings,
        testTag = "reset_bindings_button",
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SpectralCyan else MoonlitIndigo)
            .border(1.dp, if (selected) SpectralCyan else HairlineSlate, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) VoidObsidian else PaperWhite,
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = PaperWhite)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = LampAmber)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = LampAmber,
                activeTrackColor = LampAmber,
                inactiveTrackColor = HairlineSlate,
            ),
        )
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = PaperWhite)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidObsidian,
                checkedTrackColor = SpectralCyan,
            ),
        )
    }
}
