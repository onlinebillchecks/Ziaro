package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LANGUAGE_OPTIONS
import com.example.data.QaRule
import com.example.data.UserProfile
import com.example.data.VOICE_CHARACTERS
import com.example.data.VoiceCharacter
import com.example.data.ZiaraxThemeMode
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ZiaraxTheme

@Composable
fun CustomizeScreen(
    profile: UserProfile,
    qaRules: List<QaRule>,
    onSaveDetails: (aiName: String, creator: String, userName: String, language: String) -> Unit,
    onAddRule: (trigger: String, answer: String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onSelectVoice: (VoiceCharacter) -> Unit,
    onPreviewVoice: (VoiceCharacter) -> Unit,
    onSelectTheme: (ZiaraxThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ZiaraxTheme.palette
    val currentTheme = ZiaraxThemeMode.fromId(profile.theme)

    var aiName by remember(profile.aiName) { mutableStateOf(profile.aiName) }
    var creator by remember(profile.creator) { mutableStateOf(profile.creator) }
    var userName by remember(profile.userName) { mutableStateOf(profile.userName) }
    var language by remember(profile.language) { mutableStateOf(profile.language) }

    var ruleTrigger by remember { mutableStateOf("") }
    var ruleAnswer by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgMain),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Personalize Ziarax's identity, rules, voice, and theme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
            }

            // Theme Picker
            item {
                SectionCard(title = "Theme") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ZiaraxThemeMode.entries.forEach { mode ->
                            val selected = currentTheme == mode
                            val swatch = when (mode) {
                                ZiaraxThemeMode.LIGHT -> Color(0xFFFFFFFF)
                                ZiaraxThemeMode.DARK -> Color(0xFF0A0A0C)
                                ZiaraxThemeMode.GOLD -> GoldAccent
                            }
                            Surface(
                                onClick = { onSelectTheme(mode) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) palette.accentSoft else palette.bgSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.border,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .testTag("theme_option_${mode.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(swatch, CircleShape)
                                            .border(1.dp, palette.borderStrong, CircleShape),
                                    )
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) palette.accentText else palette.textPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Voice Characters
            item {
                SectionCard(title = "Voice Characters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VOICE_CHARACTERS.forEach { vc ->
                            val selected = profile.voiceCharId == vc.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) palette.accentSoft else palette.bgSurface)
                                    .border(
                                        1.dp,
                                        if (selected) palette.accent else palette.border,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "${vc.name} · ${vc.tagline}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) palette.accentText else palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Rate ${vc.rate}x · Pitch ${vc.pitch}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                    )
                                }
                                TextButton(
                                    onClick = { onSelectVoice(vc) },
                                    modifier = Modifier.testTag("voice_select_${vc.id}"),
                                ) {
                                    Text(
                                        text = if (selected) "Active" else "Use",
                                        color = if (selected) palette.accentText else palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewVoice(vc) },
                                    modifier = Modifier.testTag("voice_preview_${vc.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VolumeUp,
                                        contentDescription = "Preview ${vc.name} voice",
                                        tint = if (selected) palette.accentText else palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom AI Identity
            item {
                SectionCard(title = "Custom AI Details") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = aiName,
                            onValueChange = { aiName = it },
                            label = { Text("AI Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customize_ai_name_input"),
                        )
                        OutlinedTextField(
                            value = creator,
                            onValueChange = { creator = it },
                            label = { Text("Creator") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customize_creator_input"),
                        )
                        OutlinedTextField(
                            value = userName,
                            onValueChange = { userName = it },
                            label = { Text("Your Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customize_user_name_input"),
                        )
                        Text(
                            text = "Preferred Language",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LANGUAGE_OPTIONS.forEach { lang ->
                                val selected = language == lang
                                Surface(
                                    onClick = { language = lang },
                                    shape = CircleShape,
                                    color = if (selected) palette.accentSoft else palette.bgSurface,
                                    modifier = Modifier.border(
                                        1.dp,
                                        if (selected) palette.accent else palette.border,
                                        CircleShape,
                                    ),
                                ) {
                                    Text(
                                        text = lang,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) palette.accentText else palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { onSaveDetails(aiName, creator, userName, language) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("customize_save_details_button"),
                        ) {
                            Text("Save details", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Custom Q&A Rules
            item {
                SectionCard(title = "Custom Q&A Rules") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "When your message includes a trigger phrase, Ziarax replies instantly with your custom answer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        OutlinedTextField(
                            value = ruleTrigger,
                            onValueChange = { ruleTrigger = it },
                            label = { Text("Trigger phrase") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rule_trigger_input"),
                        )
                        OutlinedTextField(
                            value = ruleAnswer,
                            onValueChange = { ruleAnswer = it },
                            label = { Text("Instant reply") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rule_answer_input"),
                        )
                        Button(
                            onClick = {
                                onAddRule(ruleTrigger, ruleAnswer)
                                ruleTrigger = ""
                                ruleAnswer = ""
                            },
                            enabled = ruleTrigger.isNotBlank() && ruleAnswer.isNotBlank(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("rule_add_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add rule", color = Color.White)
                        }
                    }
                }
            }

            if (qaRules.isNotEmpty()) {
                items(qaRules, key = { it.id }) { rule ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.bgCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "“${rule.trigger}”",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = rule.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRule(rule.id) },
                                modifier = Modifier.testTag("rule_delete_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete rule",
                                    tint = palette.textMuted,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.bgCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border, RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
            )
            content()
        }
    }
}
