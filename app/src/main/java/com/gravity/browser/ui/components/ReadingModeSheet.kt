package com.gravity.browser.ui.components

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.ui.theme.InterFontFamily
import org.json.JSONArray
import org.json.JSONObject

private enum class ReaderTheme(
    val label: String,
    val bg: Color,
    val ink: Color,
    val subtleInk: Color,
    val divider: Color,
    val chipBg: Color
) {
    LIGHT(
        label = "Light",
        bg = Color(0xFFFFFFFF),
        ink = Color(0xFF171C1F),
        subtleInk = Color(0xFF525A5E),
        divider = Color(0xFFE3E7EA),
        chipBg = Color(0xFFEDF1F4)
    ),
    SEPIA(
        label = "Sepia",
        bg = Color(0xFFF6EFE2),
        ink = Color(0xFF3B3022),
        subtleInk = Color(0xFF6E5E49),
        divider = Color(0xFFE0D5C2),
        chipBg = Color(0xFFE9DEC9)
    ),
    DARK(
        label = "Dark",
        bg = Color(0xFF1A1C1E),
        ink = Color(0xFFE6E9EC),
        subtleInk = Color(0xFFA6AEB3),
        divider = Color(0xFF2F3438),
        chipBg = Color(0xFF292D30)
    )
}

private data class ReaderArticle(
    val title: String,
    val domain: String,
    val blocks: List<String>
)

/**
 * Clean distraction-free Reading mode overlay triggered from the search/web page 3-dot menu.
 * Extracts real headings, paragraphs, and list items from the active WebView using evaluateJavascript.
 */
@Composable
fun ReadingModeOverlay(
    visible: Boolean,
    webView: WebView?,
    fallbackTitle: String,
    fallbackUrl: String,
    onDismiss: () -> Unit,
    onShare: (title: String, url: String) -> Unit
) {
    var theme by remember { mutableStateOf(ReaderTheme.LIGHT) }
    var fontScale by remember { mutableFloatStateOf(1f) }
    var isLoading by remember(visible) { mutableStateOf(visible) }
    var article by remember(visible) { mutableStateOf<ReaderArticle?>(null) }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    LaunchedEffect(visible, webView, fallbackUrl) {
        if (!visible) return@LaunchedEffect
        isLoading = true
        val wv = webView
        val domain = fallbackUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .substringBefore("?")

        if (wv == null) {
            article = ReaderArticle(
                title = fallbackTitle.ifBlank { domain },
                domain = domain,
                blocks = listOf("Open a web page to extract readable text.")
            )
            isLoading = false
            return@LaunchedEffect
        }

        extractReadableArticle(wv, fallbackTitle, domain) { extracted ->
            article = extracted
            isLoading = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(210)) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(170)) + fadeOut(tween(140))
    ) {
        Surface(
            color = theme.bg,
            modifier = Modifier
                .fillMaxSize()
                .testTag("reading_mode_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top reader toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .semantics { contentDescription = "Close reading mode" }
                            .testTag("reading_mode_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = theme.ink
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reading mode",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = theme.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val host = article?.domain.orEmpty()
                        if (host.isNotBlank()) {
                            Text(
                                text = host,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = theme.subtleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onShare(article?.title ?: fallbackTitle, fallbackUrl)
                        },
                        modifier = Modifier.semantics { contentDescription = "Share article" }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = theme.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Reader appearance bar: A- / A+ and Light / Sepia / Dark chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderTheme.entries.forEach { option ->
                            val selected = option == theme
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) Color(0xFF016877) else theme.chipBg)
                                    .clickable { theme = option }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.label,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) Color.White else theme.ink
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.chipBg)
                                .clickable { fontScale = (fontScale - 0.12f).coerceAtLeast(0.82f) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A-",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = theme.ink
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.chipBg)
                                .clickable { fontScale = (fontScale + 0.12f).coerceAtMost(1.48f) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A+",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = theme.ink
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.8.dp, color = theme.divider)

                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF016877),
                            strokeWidth = 2.8.dp
                        )
                    }
                } else {
                    val data = article
                    val wordCount = remember(data) {
                        data?.blocks?.sumOf { it.split(Regex("\\s+")).size } ?: 0
                    }
                    val readMinutes = (wordCount / 200).coerceAtLeast(1)

                    SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 22.dp, vertical = 20.dp)
                        ) {
                            Text(
                                text = data?.title.orEmpty().ifBlank { "Untitled page" },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (24f * fontScale).sp,
                                lineHeight = (31f * fontScale).sp,
                                color = theme.ink
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${data?.domain.orEmpty()} • $readMinutes min read",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = theme.subtleInk
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(thickness = 0.7.dp, color = theme.divider)
                            Spacer(modifier = Modifier.height(18.dp))

                            data?.blocks?.forEach { block ->
                                Text(
                                    text = block,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = (16.5f * fontScale).sp,
                                    lineHeight = (26.5f * fontScale).sp,
                                    color = theme.ink,
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(28.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun extractReadableArticle(
    webView: WebView,
    fallbackTitle: String,
    fallbackDomain: String,
    onResult: (ReaderArticle) -> Unit
) {
    val js = """
        (function() {
          try {
            var root = document.querySelector('article') || document.querySelector('main') || document.body;
            var title = (document.querySelector('h1') && document.querySelector('h1').innerText) || document.title || '';
            var blocks = [];
            var nodes = root ? root.querySelectorAll('h2, h3, p, li') : [];
            var seen = {};
            for (var i = 0; i < nodes.length && blocks.length < 80; i++) {
              var n = nodes[i];
              var tag = n.tagName;
              var t = (n.innerText || '').replace(/\s+/g, ' ').trim();
              var minLen = (tag === 'H2' || tag === 'H3') ? 4 : 28;
              if (t.length >= minLen && !seen[t]) {
                seen[t] = true;
                blocks.push(t);
              }
            }
            if (blocks.length === 0 && document.body) {
              var fallback = (document.body.innerText || '').split(/\n+/).map(function(s){ return s.trim(); }).filter(function(s){ return s.length >= 20; }).slice(0, 40);
              blocks = fallback;
            }
            return JSON.stringify({ title: title.trim(), blocks: blocks });
          } catch (e) {
            return JSON.stringify({ title: '', blocks: [] });
          }
        })();
    """.trimIndent()

    runCatching {
        webView.evaluateJavascript(js) { raw ->
            val parsed = runCatching {
                val unquoted = if (raw != null && raw.startsWith("\"") && raw.endsWith("\"")) {
                    JSONArray("[$raw]").getString(0)
                } else {
                    raw ?: "{}"
                }
                val obj = JSONObject(unquoted)
                val title = obj.optString("title").ifBlank { fallbackTitle }
                val arr = obj.optJSONArray("blocks") ?: JSONArray()
                val blocks = buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }.ifEmpty { listOf("No readable article text was detected on this page.") }
                ReaderArticle(title = title, domain = fallbackDomain, blocks = blocks)
            }.getOrElse {
                ReaderArticle(
                    title = fallbackTitle.ifBlank { fallbackDomain },
                    domain = fallbackDomain,
                    blocks = listOf("Unable to extract readable text from this page.")
                )
            }
            onResult(parsed)
        }
    }.onFailure {
        onResult(
            ReaderArticle(
                title = fallbackTitle.ifBlank { fallbackDomain },
                domain = fallbackDomain,
                blocks = listOf("Unable to extract readable text from this page.")
            )
        )
    }
}
