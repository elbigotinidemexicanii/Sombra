package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DawnGold
import com.example.ui.theme.DreadCrimson
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.LampAmber
import com.example.ui.theme.MoonlitIndigo
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.VoidObsidian

@Composable
fun SombraAmberButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag(testTag)
            .clickable(onClick = onClick),
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DawnGold.copy(alpha = 0.6f)),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFFCA62), LampAmber, Color(0xFFE09124))
                    )
                )
                .padding(horizontal = 22.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = VoidObsidian,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = VoidObsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SombraGhostButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    accent: Color = PaperWhite,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag(testTag)
            .clickable(onClick = onClick),
        color = MoonlitIndigo.copy(alpha = 0.78f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineSlate.copy(alpha = 0.85f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(VoidObsidian.copy(alpha = 0.68f))
            .border(1.dp, tint.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = PaperWhite.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BinauralEarRadar(
    pan: Float,
    danger: Float,
    modifier: Modifier = Modifier,
) {
    // Visualizes L/R stereo monster proximity cue for accessibility & immersion
    val norm = ((pan + 1f) * 0.5f).coerceIn(0f, 1f)
    val leftActive = (1f - norm * 0.85f) * danger
    val rightActive = (0.15f + norm * 0.85f) * danger

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VoidObsidian.copy(alpha = 0.65f))
            .border(1.dp, if (danger > 0.45f) DreadCrimson.copy(alpha = 0.65f) else HairlineSlate.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        EarBar(label = "L", level = leftActive)
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(6.dp)
                .clip(CircleShape)
                .background(HairlineSlate.copy(alpha = 0.5f)),
        ) {
            val dotColor = when {
                danger > 0.65f -> DreadCrimson
                danger > 0.2f -> LampAmber
                else -> SpectralCyan.copy(alpha = 0.4f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.18f + danger * 0.16f)
                    .height(6.dp)
                    .align(
                        when {
                            pan < -0.18f -> Alignment.CenterStart
                            pan > 0.18f -> Alignment.CenterEnd
                            else -> Alignment.Center
                        }
                    )
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        EarBar(label = "R", level = rightActive)
    }
}

@Composable
private fun EarBar(label: String, level: Float) {
    val color = when {
        level > 0.62f -> DreadCrimson
        level > 0.25f -> LampAmber
        else -> SpectralCyan.copy(alpha = 0.45f)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = color,
    )
}
