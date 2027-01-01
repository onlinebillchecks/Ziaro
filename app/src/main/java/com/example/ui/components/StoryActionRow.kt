package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.RingBlue
import com.example.ui.theme.RingMagenta
import com.example.ui.theme.RingOrange
import com.example.ui.theme.RingPurple
import com.example.ui.theme.RingYellow
import com.example.ui.theme.ZiaraxSky
import com.example.ui.theme.ZiaraxTheme
import com.example.ui.theme.ZiaraxViolet

private val StoryRingBrush = Brush.linearGradient(
    listOf(RingYellow, RingOrange, RingMagenta, RingPurple, RingBlue)
)

@Composable
fun StoryActionRow(
    onLiveVideo: () -> Unit,
    onCanvas: () -> Unit,
    onVoiceCall: () -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ZiaraxTheme.palette
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StoryIconCircle(
            label = "Live Video",
            icon = Icons.Rounded.Videocam,
            tint = palette.accent,
            tag = "hero_live_video_button",
            onClick = onLiveVideo,
        )
        StoryIconCircle(
            label = "Canvas",
            icon = Icons.Rounded.Code,
            tint = ZiaraxViolet,
            tag = "hero_canvas_button",
            onClick = onCanvas,
        )
        StoryIconCircle(
            label = "Voice Call",
            icon = Icons.Rounded.GraphicEq,
            tint = ZiaraxSky,
            tag = "hero_voice_call_button",
            onClick = onVoiceCall,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onAccount)
                .padding(4.dp)
                .testTag("hero_account_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(StoryRingBrush, CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ziarax_logo),
                    contentDescription = "Account",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(2.dp, palette.bgMain, CircleShape),
                )
            }
            Text(
                text = "Account",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun StoryIconCircle(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag(tag),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(StoryRingBrush, CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bgCard, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
        )
    }
}
