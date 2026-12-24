package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.LocalizedStrings
import com.example.core.VoiceSpeaker
import com.example.game.StoryScript
import com.example.ui.components.SombraGhostButton
import com.example.ui.theme.DreadCrimson
import com.example.ui.theme.LampAmber
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian

@Composable
fun StoryCinematicOverlay(
    strings: LocalizedStrings,
    frameIndex: Int,
    subtitlesEnabled: Boolean,
    onSkip: () -> Unit,
) {
    val safeIndex = frameIndex.coerceIn(0, (strings.storyLines.size - 1).coerceAtLeast(0))
    val pair = strings.storyLines.getOrNull(safeIndex)
    val speaker = pair?.first ?: VoiceSpeaker.NARRATOR
    val lineText = pair?.second.orEmpty()
    val speakerLabel = strings.speakerNames[speaker].orEmpty()
    val speakerColor = when (speaker) {
        VoiceSpeaker.SOMBRA -> SpectralCyan
        VoiceSpeaker.LUIS -> LampAmber
        VoiceSpeaker.MONSTRUO -> DreadCrimson
        VoiceSpeaker.NARRATOR -> Color(0xFFD5D9E8)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Cinematic top letterbox bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(VoidObsidian.copy(alpha = 0.96f), VoidObsidian.copy(alpha = 0.55f), Color.Transparent))),
        )
        // Cinematic bottom letterbox bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.85f), VoidObsidian.copy(alpha = 0.96f)))),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StoryScript.frames.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (idx == safeIndex) 26.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (idx <= safeIndex) LampAmber else PaperWhite.copy(alpha = 0.25f))
                        )
                    }
                }
                SombraGhostButton(
                    text = strings.skip,
                    icon = Icons.Rounded.SkipNext,
                    onClick = onSkip,
                    accent = LampAmber,
                    testTag = "skip_story_button",
                )
            }

            if (subtitlesEnabled && lineText.isNotBlank()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(targetState = safeIndex to lineText, label = "story_subtitle") { (_, text) ->
                        Column(
                            modifier = Modifier
                                .widthIn(max = 660.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(VoidObsidian.copy(alpha = 0.78f))
                                .border(1.dp, speakerColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = speakerLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = speakerColor,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = text,
                                style = MaterialTheme.typography.titleMedium,
                                color = PaperWhite,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
