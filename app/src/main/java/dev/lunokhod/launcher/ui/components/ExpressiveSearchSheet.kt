package dev.lunokhod.launcher.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppNotificationSummary
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.RoundedPolygonShape
import java.text.DecimalFormat
import kotlin.math.abs

/**
 * Instant Expressive Search overlay featuring:
 * - Auto-focused M3E search capsule
 * - Smart fuzzy + initials matching (e.g., "yt" -> YouTube, "gm" -> Gmail)
 * - Built-in instant math calculator (e.g., "(24*7)+12" -> "= 180", tap to copy)
 * - Press keyboard Search/Enter to immediately launch the top match
 */
@Composable
fun ExpressiveSearchSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    allApps: List<AppEntry>,
    favoriteKeys: Set<String>,
    iconConfig: IconConfig,
    customIconOverrides: Map<String, String>,
    appLabelScale: Float,
    notifications: Map<String, AppNotificationSummary>,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenActions: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    val results = remember(query, allApps) {
        rankSearchResults(query, allApps)
    }
    val mathAnswer = remember(query) {
        evaluateSimpleMath(query)
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.surface.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Expressive Search Bar Capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(cs.surfaceContainerHighest)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedPolygonShape(MaterialShapes.SoftBurst))
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search apps or calculate…",
                            color = cs.onSurfaceVariant,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = cs.onSurface,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val top = results.firstOrNull()
                                if (top != null) {
                                    haptics.appLaunch()
                                    onLaunchApp(top)
                                } else if (query.isNotBlank()) {
                                    openWebSearch(context, query)
                                    onDismiss()
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                IconButton(
                    onClick = {
                        haptics.softDismiss()
                        if (query.isNotEmpty()) onQueryChange("") else onDismiss()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close search",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Instant Math Result Card
            AnimatedVisibility(
                visible = mathAnswer != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                mathAnswer?.let { answer ->
                    Surface(
                        color = cs.tertiaryContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clickable {
                                haptics.confirm()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Result", answer))
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = cs.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "= $answer",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onTertiaryContainer
                                )
                                Text(
                                    text = "Tap to copy result",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onTertiaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy",
                                tint = cs.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(
                    items = results,
                    key = { it.componentKey }
                ) { app ->
                    AppRowItem(
                        app = app,
                        iconConfig = iconConfig,
                        perAppOverride = customIconOverrides[app.componentKey],
                        appLabelScale = appLabelScale,
                        notification = notifications[app.packageName],
                        isFavorite = app.componentKey in favoriteKeys,
                        showFavoriteMarker = true,
                        appRepository = appRepository,
                        iconPackManager = iconPackManager,
                        onLaunch = { _ -> onLaunchApp(app) },
                        onOpenActions = { onOpenActions(app) }
                    )
                }

                if (query.isNotBlank()) {
                    item(key = "web_search_pill") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = cs.secondaryContainer.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.appLaunch()
                                    openWebSearch(context, query)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = cs.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Search web for \"$query\"",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun rankSearchResults(rawQuery: String, apps: List<AppEntry>): List<AppEntry> {
    val q = AppRepository.normalizeForSearch(rawQuery)
    if (q.isBlank()) return apps.take(18)

    return apps.mapNotNull { app ->
        val name = app.searchKey
        val words = name.split(' ', '-', '_', '.').filter { it.isNotBlank() }
        val initials = words.mapNotNull { it.firstOrNull() }.joinToString("")

        val score = when {
            name == q -> 1000
            name.startsWith(q) -> 900 - (name.length - q.length).coerceAtMost(80)
            words.any { it.startsWith(q) } -> 780
            initials.startsWith(q) && q.length >= 2 -> 720
            name.contains(q) -> 600 - name.indexOf(q).coerceAtMost(100)
            isSubsequence(q, name) -> 420
            app.packageName.lowercase().contains(q) -> 300
            else -> -1
        }
        if (score >= 0) app to score else null
    }
        .sortedWith(compareByDescending<Pair<AppEntry, Int>> { it.second }.thenBy { it.first.displayLabel })
        .map { it.first }
}

private fun isSubsequence(needle: String, haystack: String): Boolean {
    if (needle.length < 2) return false
    var i = 0
    for (ch in haystack) {
        if (ch == needle[i]) {
            i++
            if (i == needle.length) return true
        }
    }
    return false
}

/**
 * Pure Kotlin safe arithmetic evaluator for instant launcher math (supports +, -, *, /, %, parentheses).
 */
internal fun evaluateSimpleMath(raw: String): String? {
    val cleaned = raw.trim().replace('×', '*').replace('÷', '/').replace(',', '.')
    if (cleaned.length < 3) return null
    if (!cleaned.any { it in "+-*/" }) return null
    if (!cleaned.all { it.isDigit() || it in "+-*/(). % " }) return null

    return runCatching {
        val parser = object {
            val s = cleaned.replace(" ", "")
            var pos = 0

            fun parseExpression(): Double {
                var x = parseTerm()
                while (pos < s.length) {
                    when (s[pos]) {
                        '+' -> { pos++; x += parseTerm() }
                        '-' -> { pos++; x -= parseTerm() }
                        else -> break
                    }
                }
                return x
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (pos < s.length) {
                    when (s[pos]) {
                        '*' -> { pos++; x *= parseFactor() }
                        '/' -> {
                            pos++
                            val d = parseFactor()
                            if (abs(d) < 1e-12) error("Division by zero")
                            x /= d
                        }
                        '%' -> { pos++; x = (x / 100.0) * parseFactor() }
                        else -> break
                    }
                }
                return x
            }

            fun parseFactor(): Double {
                if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
                if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
                if (pos < s.length && s[pos] == '(') {
                    pos++
                    val x = parseExpression()
                    require(pos < s.length && s[pos] == ')')
                    pos++
                    return x
                }
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                require(pos > start)
                var v = s.substring(start, pos).toDouble()
                if (pos < s.length && s[pos] == '%' && (pos + 1 >= s.length || s[pos + 1] in "+-)*/")) {
                    pos++
                    v /= 100.0
                }
                return v
            }
        }
        val value = parser.parseExpression()
        if (parser.pos != parser.s.length || value.isNaN() || value.isInfinite()) return null
        val df = DecimalFormat("#,##0.######")
        df.format(value)
    }.getOrNull()
}

private fun openWebSearch(context: Context, query: String) {
    val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
