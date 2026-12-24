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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AchievementProgress
import com.example.core.LeaderboardRecord
import com.example.core.LocalizedStrings
import com.example.core.formatGameClock
import com.example.ui.theme.DawnGold
import com.example.ui.theme.DeepShadowSurface
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.LampAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoonlitIndigo
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian

@Composable
fun AchievementsLeaderboardOverlay(
    strings: LocalizedStrings,
    initialTab: Int,
    achievements: List<AchievementProgress>,
    leaderboard: List<LeaderboardRecord>,
    playerAlias: String,
    onAliasChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val unlockedCount = achievements.count { it.unlocked }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (tab == 0) LampAmber else MoonlitIndigo)
                                .clickable { tab = 0 }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${strings.achievements} ($unlockedCount/${achievements.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (tab == 0) VoidObsidian else MistGray,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (tab == 1) SpectralCyan else MoonlitIndigo)
                                .clickable { tab = 1 }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.leaderboard,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (tab == 1) VoidObsidian else MistGray,
                            )
                        }
                    }

                    IconButton(onClick = onClose, modifier = Modifier.testTag("achievements_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PaperWhite)
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (tab == 0) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(achievements, key = { it.id.key }) { ach ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MoonlitIndigo.copy(alpha = if (ach.unlocked) 0.95f else 0.55f))
                                    .border(
                                        1.dp,
                                        if (ach.unlocked) LampAmber.copy(alpha = 0.6f) else HairlineSlate.copy(alpha = 0.4f),
                                        RoundedCornerShape(12.dp),
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (ach.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (ach.unlocked) SafeEmerald else MistGray,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.achievementTitles[ach.id].orEmpty(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (ach.unlocked) DawnGold else PaperWhite,
                                    )
                                    Text(
                                        text = strings.achievementDescs[ach.id].orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistGray,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = playerAlias,
                        onValueChange = { if (it.length <= 18) onAliasChange(it) },
                        label = { Text(strings.aliasLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpectralCyan,
                            unfocusedBorderColor = HairlineSlate,
                            focusedTextColor = PaperWhite,
                            unfocusedTextColor = PaperWhite,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("alias_input"),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (leaderboard.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = LampAmber.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(strings.emptyLeaderboardTitle, style = MaterialTheme.typography.titleMedium, color = PaperWhite)
                                Text(strings.emptyLeaderboardDesc, style = MaterialTheme.typography.bodyMedium, color = MistGray, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(leaderboard, key = { _, e -> e.id }) { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MoonlitIndigo)
                                        .border(1.dp, if (idx == 0) LampAmber.copy(alpha = 0.6f) else HairlineSlate.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (idx == 0) LampAmber else SpectralCyan,
                                        )
                                        if (entry.survivedFull) {
                                            Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = DawnGold, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text(entry.alias, style = MaterialTheme.typography.titleMedium, color = PaperWhite)
                                            Text(
                                                text = "${formatGameClock(entry.hoursSurvived)} · ${strings.labelPrevented}: ${entry.scaresPrevented}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MistGray,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${entry.score}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = DawnGold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
