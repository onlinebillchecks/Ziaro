package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ZiaraxTheme

private sealed interface MarkdownSegment {
    data class TextBlock(val content: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private val BLOCK_REGEX = Regex("```([a-zA-Z0-9_+-]*)\\s*\\n([\\s\\S]*?)(```|$)")
private val INLINE_TOKEN_REGEX = Regex("(\\*\\*[^*\\n]+\\*\\*|`[^`\\n]+`)")

private fun parseMarkdownSegments(raw: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    var cursor = 0
    for (match in BLOCK_REGEX.findAll(raw)) {
        if (match.range.first > cursor) {
            val textPart = raw.substring(cursor, match.range.first).trim('\n')
            if (textPart.isNotBlank()) result.add(MarkdownSegment.TextBlock(textPart))
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd()
        result.add(MarkdownSegment.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim('\n')
        if (tail.isNotBlank()) result.add(MarkdownSegment.TextBlock(tail))
    }
    return result
}

@Composable
fun MarkdownMessageText(
    markdown: String,
    onCopyCode: (String) -> Unit,
    onOpenCanvas: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ZiaraxTheme.palette
    val segments = remember(markdown) { parseMarkdownSegments(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.TextBlock -> {
                    val annotated = remember(segment.content, palette.bgSurface, palette.textPrimary) {
                        buildAnnotatedString {
                            var lastIdx = 0
                            for (m in INLINE_TOKEN_REGEX.findAll(segment.content)) {
                                if (m.range.first > lastIdx) {
                                    append(segment.content.substring(lastIdx, m.range.first))
                                }
                                val token = m.value
                                if (token.startsWith("**") && token.endsWith("**")) {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append(token.removeSurrounding("**"))
                                    }
                                } else if (token.startsWith("`") && token.endsWith("`")) {
                                    withStyle(
                                        SpanStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            background = palette.bgSurface,
                                            fontSize = 13.sp,
                                        )
                                    ) {
                                        append(" ${token.removeSurrounding("`")} ")
                                    }
                                }
                                lastIdx = m.range.last + 1
                            }
                            if (lastIdx < segment.content.length) {
                                append(segment.content.substring(lastIdx))
                            }
                        }
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                    )
                }

                is MarkdownSegment.CodeBlock -> {
                    CodeBlockCard(
                        language = segment.language,
                        code = segment.code,
                        onCopy = { onCopyCode(segment.code) },
                        onOpenCanvas = { onOpenCanvas(segment.code, segment.language) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopy: () -> Unit,
    onOpenCanvas: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    val lines = remember(code) { code.lines().size }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        color = palette.codeBg,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.codeHeader)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$language · $lines lines",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFCBD5E1),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenCanvas,
                        modifier = Modifier.testTag("code_open_canvas_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = "Open in Canvas",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = " Canvas",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                    TextButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("code_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy code",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = " Copy",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
            Text(
                text = code,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = palette.codeText,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp),
            )
        }
    }
}
