package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.CanvasState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ZiaraxTheme

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CanvasPanel(
    state: CanvasState,
    onCodeChange: (String) -> Unit,
    onTogglePreview: (Boolean) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.isOpen, onBack = onClose)

    val palette = ZiaraxTheme.palette
    val lineCount = remember(state.code) {
        if (state.code.isEmpty()) 0 else state.code.lines().size
    }

    val previewHtml = remember(state.code, state.language) {
        val raw = state.code.ifBlank {
            """
            <!DOCTYPE html>
            <html>
            <body style="font-family:sans-serif;display:flex;align-items:center;justify-content:center;min-height:90vh;margin:0;background:#f8fafc;color:#334155;">
              <div style="text-align:center;padding:24px;">
                <h2 style="margin-bottom:8px;">Ziarax Canvas</h2>
                <p>Ask Ziarax to build an HTML/CSS/JS app, or paste code in the Code tab.</p>
              </div>
            </body>
            </html>
            """.trimIndent()
        }
        if (state.language.equals("html", ignoreCase = true) ||
            raw.contains("<html", ignoreCase = true) ||
            raw.contains("<!doctype", ignoreCase = true)
        ) {
            raw
        } else {
            val escaped = raw
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            """
            <!DOCTYPE html>
            <html>
            <body style="margin:0;padding:16px;background:#0f172a;color:#e2e8f0;font-family:monospace;font-size:13px;white-space:pre-wrap;">$escaped</body>
            </html>
            """.trimIndent()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgCard)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = palette.bgCard,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$lineCount lines · ${state.language.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }

                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("canvas_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy Canvas code",
                        tint = palette.textPrimary,
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("canvas_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share Canvas code",
                        tint = palette.textPrimary,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("canvas_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Canvas",
                        tint = palette.textPrimary,
                    )
                }
            }

            // Segmented Code / Preview switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.bgSurface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CanvasTabChip(
                    selected = !state.showPreview,
                    label = "Code",
                    icon = Icons.Outlined.Code,
                    tag = "canvas_code_tab",
                    modifier = Modifier.weight(1f),
                    onClick = { onTogglePreview(false) },
                )
                CanvasTabChip(
                    selected = state.showPreview,
                    label = "Preview",
                    icon = Icons.Outlined.Visibility,
                    tag = "canvas_preview_tab",
                    modifier = Modifier.weight(1f),
                    onClick = { onTogglePreview(true) },
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = palette.border)

            if (state.showPreview) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    // Keep preview sandboxed inside Canvas
                                    return true
                                }
                            }
                            loadDataWithBaseURL(null, previewHtml, "text/html", "utf-8", null)
                        }
                    },
                    update = { webView ->
                        val previous = webView.tag as? String
                        if (previous != previewHtml) {
                            webView.tag = previewHtml
                            webView.loadDataWithBaseURL(null, previewHtml, "text/html", "utf-8", null)
                        }
                    },
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.codeBg)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    if (state.code.isEmpty()) {
                        Text(
                            text = "// Code generated by Ziarax will stream here.\n// You can also type or paste HTML/JS/Kotlin directly.",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = Color(0xFF64748B),
                        )
                    }
                    BasicTextField(
                        value = state.code,
                        onValueChange = onCodeChange,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = palette.codeText,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("canvas_code_editor"),
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasTabChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.bgCard else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(44.dp)
            .testTag(tag),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.accent else palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.textPrimary else palette.textSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}
