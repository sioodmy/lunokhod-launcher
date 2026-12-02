package dev.lunokhod.launcher.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.PopupWidgetSpec
import dev.lunokhod.launcher.data.WidgetHostManager
import dev.lunokhod.launcher.ui.components.EmbeddedWidgetHostCard
import kotlinx.coroutines.launch

/** The clock is a permanent first page; Android widgets share its space on Home. */
@Composable
internal fun HomeWidgetStack(
    widgets: List<PopupWidgetSpec>,
    pagerState: PagerState,
    widgetHostManager: WidgetHostManager,
    modifier: Modifier = Modifier,
    heightDp: Int = 300,
    clock: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val currentWidgets by rememberUpdatedState(widgets)
    Column(modifier = modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val widthDp = maxWidth.value.toInt().coerceAtLeast(1)
            HorizontalPager(
                state = pagerState,
                key = { page -> if (page == 0) "clock" else "widget:${currentWidgets.getOrNull(page - 1)?.appWidgetId ?: "pending:$page"}" },
                verticalAlignment = Alignment.Top,
                userScrollEnabled = widgets.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().animateContentSize()
            ) { page ->
                Box(Modifier.fillMaxWidth().heightIn(min = heightDp.dp), contentAlignment = Alignment.CenterStart) {
                    if (page == 0) {
                        clock()
                    } else if (currentWidgets.getOrNull(page - 1) != null) {
                        EmbeddedWidgetHostCard(
                            spec = currentWidgets[page - 1],
                            widthDp = widthDp,
                            widgetHostManager = widgetHostManager,
                            heightDp = heightDp
                        )
                    }
                }
            }
        }
        if (widgets.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(widgets.size + 1) { page ->
                    val active = pagerState.currentPage == page
                    val label = if (page == 0) "Built-in clock" else widgets[page - 1].label
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = "$label, ${page + 1} of ${widgets.size + 1}"
                                selected = active
                            }
                            .clickable { scope.launch { pagerState.animateScrollToPage(page) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(if (active) 7.dp else 5.dp).clip(CircleShape)
                            .background(colors.onSurface.copy(alpha = if (active) 0.9f else 0.3f)))
                    }
                }
            }
        }
    }
}
