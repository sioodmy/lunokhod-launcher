package dev.lunokhod.launcher.ui.home

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.ExpressiveIconShape
import dev.lunokhod.launcher.data.IconStyleMode
import dev.lunokhod.launcher.data.NotificationBridge
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.data.expandNotificationShade
import dev.lunokhod.launcher.ui.clocks.ExpressiveClockHost
import dev.lunokhod.launcher.ui.components.ActivePopupTarget
import dev.lunokhod.launcher.ui.components.AlphabetWaveRail
import dev.lunokhod.launcher.ui.components.AppContextSheet
import dev.lunokhod.launcher.ui.components.AppRowItem
import dev.lunokhod.launcher.ui.components.ExpressiveSearchSheet
import dev.lunokhod.launcher.ui.components.NiagaraPopupOverlay
import dev.lunokhod.launcher.ui.components.PopupEditorSheet
import dev.lunokhod.launcher.ui.components.PopupFolderRowItem
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.settings.LunokhodStudioScreen
import dev.lunokhod.launcher.ui.settings.StudioDestination
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import kotlinx.coroutines.launch

private enum class HomeMode {
    FAVORITES,
    ALL_APPS
}

private sealed interface DrawerRow {
    data class SectionHeader(val letter: Char) : DrawerRow
    data class Entry(val item: DrawerEntry) : DrawerRow
}

@Composable
fun LauncherHomeScreen(
    viewModel: LauncherViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resetSignal by viewModel.homeResetSignal.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(HomeMode.FAVORITES) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var studioDestination by remember { mutableStateOf<StudioDestination?>(null) }
    var contextApp by remember { mutableStateOf<AppEntry?>(null) }
    var activePopup by remember { mutableStateOf<ActivePopupTarget?>(null) }
    var editingPopup by remember { mutableStateOf<ActivePopupTarget?>(null) }
    var activeRailSection by remember { mutableStateOf<Char>('★') }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var widgetEditorOpen by rememberSaveable { mutableStateOf(false) }
    val widgetPagerState = rememberPagerState(pageCount = { state.config.homeWidgets.size + 1 })

    val drawerListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    var editingHome by remember { mutableStateOf(false) }
    var homeTop by remember(state.config.feel.widgetTopMarginDp) { mutableStateOf(state.config.feel.widgetTopMarginDp.toFloat()) }
    var homeGap by remember(state.config.feel.widgetAppsGapDp) { mutableStateOf(state.config.feel.widgetAppsGapDp.toFloat()) }
    var homeHeight by remember(state.config.feel.widgetHeightDp) { mutableStateOf(state.config.feel.widgetHeightDp.toFloat()) }
    var orderedFavorites by remember(state.favoriteItems) { mutableStateOf(state.favoriteItems) }
    fun saveLayout() {
        viewModel.updateFeel { it.copy(widgetTopMarginDp = homeTop.roundToInt(), widgetAppsGapDp = homeGap.roundToInt(), widgetHeightDp = homeHeight.roundToInt()) }
    }
    fun saveOrder() {
        val keys = orderedFavorites.map {
            when (it) {
                is HomeFavoriteItem.App -> it.entry.componentKey
                is HomeFavoriteItem.Folder -> it.folder.favoriteKey
            }
        }
        viewModel.updateFeel { it.copy(favorites = keys) }
    }

    val flattenedDrawer = remember(state.drawerBySection) {
        buildList {
            state.drawerBySection.forEach { (letter, entries) ->
                add(DrawerRow.SectionHeader(letter))
                entries.forEach { add(DrawerRow.Entry(it)) }
            }
        }
    }

    val sectionIndexMap = remember(flattenedDrawer) {
        buildMap {
            flattenedDrawer.forEachIndexed { idx, row ->
                if (row is DrawerRow.SectionHeader) {
                    put(row.letter, idx)
                }
            }
        }
    }

    val favoriteKeySet = remember(state.config.feel.favorites) {
        state.config.feel.favorites.toSet()
    }

    // Pre-warm pre-baked icon bitmaps with the exact live theme colors so scrolling All Apps hits 100% RAM cache!
    val prewarmMonoTint = cs.onPrimaryContainer.toArgb()
    val prewarmBgArgb = when (state.config.icons.styleMode) {
        IconStyleMode.MONOCHROME_M3 -> cs.primaryContainer.copy(alpha = 0.92f).toArgb()
        IconStyleMode.TONAL_CONTAINER -> cs.surfaceContainerHigh.copy(alpha = 0.88f).toArgb()
        IconStyleMode.ORIGINAL -> cs.surfaceContainerHigh.copy(alpha = 0.25f).toArgb()
    }
    LaunchedEffect(
        state.allVisibleApps.size,
        state.config.icons.iconPackPackage,
        state.config.icons.styleMode,
        state.config.icons.shape,
        prewarmBgArgb,
        prewarmMonoTint
    ) {
        if (state.allVisibleApps.isNotEmpty()) {
            viewModel.prewarmIcons(
                containerBgArgb = prewarmBgArgb,
                monochromeTintArgb = prewarmMonoTint
            )
        }
    }

    // Pressing the Android Home button always settles cleanly back to Home
    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) {
            searchOpen = false
            searchQuery = ""
            studioDestination = null
            contextApp = null
            activePopup = null
            editingPopup = null
            overflowMenuExpanded = false
            widgetEditorOpen = false
            editingHome = false
            widgetPagerState.scrollToPage(0)
            mode = HomeMode.FAVORITES
            activeRailSection = '★'
            favoritesListState.animateScrollToItem(0)
        }
    }

    // Keep the Alphabet Rail highlighted letter synced when scrolling All Apps manually
    LaunchedEffect(mode, flattenedDrawer) {
        if (mode == HomeMode.ALL_APPS) {
            snapshotFlow { drawerListState.firstVisibleItemIndex }.collect { idx ->
                val row = flattenedDrawer.getOrNull(idx)
                val letter = when (row) {
                    is DrawerRow.SectionHeader -> row.letter
                    is DrawerRow.Entry -> row.item.sectionChar
                    null -> null
                }
                if (letter != null) {
                    activeRailSection = letter
                }
            }
        }
    }

    // Back gesture returns cleanly layer-by-layer and stays calmly on Home at root
    BackHandler(enabled = true) {
        when {
            editingHome -> { saveLayout(); saveOrder(); editingHome = false }
            activePopup != null -> {
                haptics.softDismiss()
                activePopup = null
            }
            overflowMenuExpanded -> {
                haptics.softDismiss()
                overflowMenuExpanded = false
            }
            searchOpen -> {
                haptics.softDismiss()
                searchOpen = false
                searchQuery = ""
            }
            mode == HomeMode.ALL_APPS -> {
                haptics.softDismiss()
                mode = HomeMode.FAVORITES
                activeRailSection = '★'
            }
        }
    }

    val leftHanded = state.config.feel.leftHandedRail
    val scrimAlpha = state.config.theme.wallpaperScrimAlpha
    val scrimBrush = remember(scrimAlpha) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Black.copy(alpha = (scrimAlpha * 1.15f).coerceIn(0f, 0.85f)),
                0.42f to Color.Black.copy(alpha = (scrimAlpha * 0.72f).coerceIn(0f, 0.75f)),
                1.0f to Color.Black.copy(alpha = (scrimAlpha * 1.25f).coerceIn(0f, 0.88f))
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimBrush)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        haptics.swipeThreshold(view)
                        editingHome = true
                    }
                )
            }
            .pointerInput(state.config.feel.swipeDownOpensNotifications, mode, editingHome) {
                var accumDy = 0f
                var handled = false
                detectVerticalDragGestures(
                    onDragStart = {
                        accumDy = 0f
                        handled = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (mode == HomeMode.FAVORITES && !editingHome && !handled) {
                            accumDy += dragAmount
                            if (accumDy < -96f) {
                                handled = true
                                haptics.railEnter(view)
                                searchQuery = ""
                                searchOpen = true
                            } else if (accumDy > 110f) {
                                handled = true
                                haptics.railEnter(view)
                                if (state.config.feel.swipeDownOpensNotifications) {
                                    if (!expandNotificationShade(context)) {
                                        searchQuery = ""
                                        searchOpen = true
                                    }
                                } else {
                                    searchQuery = ""
                                    searchOpen = true
                                }
                            }
                        }
                    }
                )
            }
    ) {
        val contentPaddingStart = if (leftHanded) 54.dp else 22.dp
        val contentPaddingEnd = if (leftHanded) 22.dp else 54.dp

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = spring(dampingRatio = 0.76f, stiffness = 400f)
                )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.98f))
            },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = contentPaddingStart, end = contentPaddingEnd),
            label = "homeDrawerMorph"
        ) { currentMode ->
            when (currentMode) {
                HomeMode.FAVORITES -> {
                    LazyColumn(
                        state = favoritesListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = homeTop.dp,
                            bottom = if (state.config.feel.showBottomActionPill) 84.dp else 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item(key = "home_widget_stack", contentType = "widget_stack") {
                            Box {
                            HomeWidgetStack(
                                widgets = state.config.homeWidgets,
                                pagerState = widgetPagerState,
                                widgetHostManager = viewModel.widgetHostManager,
                                modifier = Modifier.fillMaxWidth(),
                                heightDp = homeHeight.roundToInt()
                            ) {
                                LiveClockHeader(
                                    viewModel = viewModel,
                                    clockConfig = state.config.clock,
                                    clockFontId = state.config.font.clockFontId,
                                    customFonts = state.config.font.customFonts,
                                    onOpenClockStudio = { studioDestination = StudioDestination.CLOCK }
                                )
                            }
                            if (editingHome) {
                                Box(Modifier.align(Alignment.TopCenter)) {
                                    HomeDragHandle("Move stack · ${homeTop.roundToInt()} dp", { homeTop = (homeTop + it).coerceIn(0f, 480f) }, ::saveLayout)
                                }
                                Column(Modifier.align(Alignment.BottomCenter)) {
                                    HomeDragHandle("Stack height · ${homeHeight.roundToInt()} dp", { homeHeight = (homeHeight + it).coerceIn(180f, 480f) }, ::saveLayout)
                                    HomeDragHandle("Gap before apps · ${homeGap.roundToInt()} dp", { homeGap = (homeGap + it).coerceIn(0f, 240f) }, ::saveLayout)
                                }
                            }
                            }
                            Spacer(Modifier.height(homeGap.dp))
                        }

                        if (state.favoriteItems.isEmpty()) {
                            item(key = "empty_favorites_hint", contentType = "hint") {
                                Surface(
                                    color = cs.surfaceContainerHigh.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.appLaunch(view)
                                            mode = HomeMode.ALL_APPS
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(ExpressiveShapes.cookie7Shape)
                                                .background(cs.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Star, null, tint = cs.onPrimaryContainer)
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column {
                                            Text(
                                                text = "Pin apps or pop-up folders",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = "Glide the alphabet rail or open ⋮ to create a Niagara Pop-up Folder.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = orderedFavorites,
                                key = { it.stableKey },
                                contentType = {
                                    when (it) {
                                        is HomeFavoriteItem.App -> "app"
                                        is HomeFavoriteItem.Folder -> "folder"
                                    }
                                }
                            ) { favItem ->
                                ReorderableHomeRow(
                                    editing = editingHome,
                                    onMove = { delta ->
                                        val index = orderedFavorites.indexOfFirst { it.stableKey == favItem.stableKey }
                                        val target = index + delta
                                        if (index >= 0 && target in orderedFavorites.indices) {
                                            orderedFavorites = orderedFavorites.toMutableList().apply { add(target, removeAt(index)) }
                                            haptics.alphabetTick(view)
                                            true
                                        } else false
                                    },
                                    onFinish = ::saveOrder
                                ) {
                                when (favItem) {
                                    is HomeFavoriteItem.App -> {
                                        val app = favItem.entry
                                        val hasPopup = state.config.popups.appPopups[app.componentKey]?.isCustomized == true
                                        AppRowItem(
                                            app = app,
                                            iconConfig = state.config.icons,
                                            perAppOverride = state.config.feel.customIconOverrides[app.componentKey],
                                            appLabelScale = state.config.font.appLabelScale,
                                            appLabelShadow = state.config.font.appLabelShadow,
                                            notification = state.notifications[app.packageName],
                                            isFavorite = true,
                                            showFavoriteMarker = false,
                                            hasCustomPopup = hasPopup,
                                            appRepository = viewModel.appRepository,
                                            iconPackManager = viewModel.iconPackManager,
                                            onLaunch = { bounds -> viewModel.launchApp(app, view, bounds) },
                                            onOpenActions = { contextApp = app },
                                            onSwipeRightPopup = { activePopup = ActivePopupTarget.App(app.componentKey) }
                                        )
                                    }
                                    is HomeFavoriteItem.Folder -> {
                                        PopupFolderRowItem(
                                            folder = favItem.folder,
                                            folderApps = favItem.resolvedApps,
                                            iconConfig = state.config.icons,
                                            customIconOverrides = state.config.feel.customIconOverrides,
                                            appLabelScale = state.config.font.appLabelScale,
                                            appLabelShadow = state.config.font.appLabelShadow,
                                            notificationsByPackage = state.notifications,
                                            appRepository = viewModel.appRepository,
                                            iconPackManager = viewModel.iconPackManager,
                                            onOpenPopup = { activePopup = ActivePopupTarget.Folder(favItem.folder.id) },
                                            onLongPressFolder = { editingPopup = ActivePopupTarget.Folder(favItem.folder.id) }
                                        )
                                    }
                                }
                                }
                            }
                        }
                    }
                }

                HomeMode.ALL_APPS -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 10.dp, end = if (leftHanded) 38.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = cs.primaryContainer.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.clickable {
                                    haptics.alphabetTick(view)
                                    mode = HomeMode.FAVORITES
                                    activeRailSection = '★'
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = "Favorites",
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Home",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }

                            Surface(
                                color = cs.surfaceContainerHigh.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptics.appLaunch(view)
                                        searchQuery = ""
                                        searchOpen = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Search ${state.allVisibleApps.size} apps…",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            state = drawerListState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(
                                items = flattenedDrawer,
                                key = { row ->
                                    when (row) {
                                        is DrawerRow.SectionHeader -> "hdr_${row.letter}"
                                        is DrawerRow.Entry -> row.item.stableKey
                                    }
                                },
                                contentType = { row ->
                                    when (row) {
                                        is DrawerRow.SectionHeader -> "header"
                                        is DrawerRow.Entry -> when (row.item) {
                                            is DrawerEntry.App -> "app"
                                            is DrawerEntry.Folder -> "folder"
                                        }
                                    }
                                }
                            ) { row ->
                                when (row) {
                                    is DrawerRow.SectionHeader -> {
                                        val badgeColor = cs.primaryContainer.copy(alpha = 0.90f)
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 12.dp, bottom = 4.dp, start = 6.dp)
                                                .size(34.dp)
                                                .drawWithCache {
                                                    val path = ExpressiveShapes
                                                        .buildAndroidMaskPath(ExpressiveIconShape.CLOVER_4, size.width.toInt().coerceAtLeast(1))
                                                        .asComposePath()
                                                    onDrawBehind {
                                                        drawPath(path = path, color = badgeColor)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = row.letter.toString(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = cs.onPrimaryContainer
                                            )
                                        }
                                    }
                                    is DrawerRow.Entry -> when (val entry = row.item) {
                                        is DrawerEntry.App -> {
                                            val app = entry.entry
                                            val hasPopup = state.config.popups.appPopups[app.componentKey]?.isCustomized == true
                                            AppRowItem(
                                                app = app,
                                                iconConfig = state.config.icons,
                                                perAppOverride = state.config.feel.customIconOverrides[app.componentKey],
                                                appLabelScale = state.config.font.appLabelScale,
                                                appLabelShadow = state.config.font.appLabelShadow,
                                                notification = state.notifications[app.packageName],
                                                isFavorite = app.componentKey in favoriteKeySet,
                                                showFavoriteMarker = true,
                                                hasCustomPopup = hasPopup,
                                                appRepository = viewModel.appRepository,
                                                iconPackManager = viewModel.iconPackManager,
                                                onLaunch = { bounds -> viewModel.launchApp(app, view, bounds) },
                                                onOpenActions = { contextApp = app },
                                                onSwipeRightPopup = { activePopup = ActivePopupTarget.App(app.componentKey) }
                                            )
                                        }
                                        is DrawerEntry.Folder -> {
                                            PopupFolderRowItem(
                                                folder = entry.folder,
                                                folderApps = entry.resolvedApps,
                                                iconConfig = state.config.icons,
                                                customIconOverrides = state.config.feel.customIconOverrides,
                                                appLabelScale = state.config.font.appLabelScale,
                                                appLabelShadow = state.config.font.appLabelShadow,
                                                notificationsByPackage = state.notifications,
                                                appRepository = viewModel.appRepository,
                                                iconPackManager = viewModel.iconPackManager,
                                                onOpenPopup = { activePopup = ActivePopupTarget.Folder(entry.folder.id) },
                                                onLongPressFolder = { editingPopup = ActivePopupTarget.Folder(entry.folder.id) }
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

        // Discreet Top-Right 3-Dot Expressive Overflow Menu
        if (!searchOpen && studioDestination == null && activePopup == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 10.dp, end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (overflowMenuExpanded) cs.surfaceContainerHighest.copy(alpha = 0.92f)
                            else cs.surfaceContainerHigh.copy(alpha = 0.42f)
                        )
                        .clickable {
                            haptics.alphabetTick(view)
                            overflowMenuExpanded = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Launcher menu",
                        tint = cs.onSurface.copy(alpha = 0.84f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = overflowMenuExpanded,
                    onDismissRequest = { overflowMenuExpanded = false },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cs.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Home") },
                        leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                        onClick = {
                            overflowMenuExpanded = false
                            mode = HomeMode.FAVORITES
                            editingHome = true
                            scope.launch { favoritesListState.scrollToItem(0) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("New Pop-up Folder", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, tint = cs.primary) },
                        onClick = {
                            overflowMenuExpanded = false
                            haptics.clockMorph()
                            val created = viewModel.createPopupFolder(name = "New Folder")
                            editingPopup = ActivePopupTarget.Folder(created.id)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Search", fontWeight = FontWeight.Medium) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = cs.secondary) },
                        onClick = {
                            overflowMenuExpanded = false
                            haptics.appLaunch(view)
                            searchQuery = ""
                            searchOpen = true
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (mode == HomeMode.ALL_APPS) "Home Favorites" else "All Apps",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (mode == HomeMode.ALL_APPS) Icons.Rounded.Star else Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = cs.secondary
                            )
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            haptics.alphabetTick(view)
                            if (mode == HomeMode.FAVORITES) {
                                mode = HomeMode.ALL_APPS
                                activeRailSection = state.sectionOrder.getOrNull(1) ?: 'A'
                            } else {
                                mode = HomeMode.FAVORITES
                                activeRailSection = '★'
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = cs.outlineVariant.copy(alpha = 0.45f)
                    )
                    DropdownMenuItem(
                        text = { Text("Home Widget Stack", fontWeight = FontWeight.Medium) },
                        leadingIcon = { Icon(Icons.Rounded.Widgets, null, tint = cs.primary) },
                        onClick = {
                            overflowMenuExpanded = false
                            widgetEditorOpen = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Expressive Clocks", fontWeight = FontWeight.Medium) },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = cs.primary) },
                        onClick = {
                            overflowMenuExpanded = false
                            haptics.clockMorph()
                            studioDestination = StudioDestination.CLOCK
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Lunokhod Studio", fontWeight = FontWeight.Medium) },
                        leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = cs.tertiary) },
                        onClick = {
                            overflowMenuExpanded = false
                            haptics.clockMorph()
                            studioDestination = StudioDestination.HUB
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Wallpaper", fontWeight = FontWeight.Medium) },
                        leadingIcon = { Icon(Icons.Rounded.Wallpaper, null, tint = cs.onSurfaceVariant) },
                        onClick = {
                            overflowMenuExpanded = false
                            haptics.appLaunch(view)
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SET_WALLPAPER),
                                        "Choose wallpaper"
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                }
            }
        }

        if (editingHome) {
            androidx.compose.material3.Button(
                onClick = { saveLayout(); saveOrder(); editingHome = false },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
            ) { Text("Done editing") }
        }

        // Signature Niagara Gaussian-Wave Alphabet Rail
        AlphabetWaveRail(
            sections = state.sectionOrder,
            activeSection = activeRailSection,
            isLeftHanded = leftHanded,
            onSectionSelected = { section ->
                activeRailSection = section
                if (section == '★') {
                    mode = HomeMode.FAVORITES
                } else {
                    if (mode != HomeMode.ALL_APPS) mode = HomeMode.ALL_APPS
                    val targetIdx = sectionIndexMap[section]
                    if (targetIdx != null) {
                        scope.launch {
                            drawerListState.scrollToItem(targetIdx)
                        }
                    }
                }
            },
            modifier = Modifier
                .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 74.dp, bottom = 52.dp, start = 4.dp, end = 4.dp)
                .fillMaxHeight()
        )

        // Optional minimal Search pill ONLY when explicitly enabled in Settings
        AnimatedVisibility(
            visible = state.config.feel.showBottomActionPill &&
                mode == HomeMode.FAVORITES &&
                !searchOpen &&
                studioDestination == null &&
                activePopup == null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(
                    start = if (leftHanded) 58.dp else 24.dp,
                    bottom = 16.dp
                )
        ) {
            Surface(
                color = cs.surfaceContainerHigh.copy(alpha = 0.72f),
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.clickable {
                    haptics.appLaunch(view)
                    searchQuery = ""
                    searchOpen = true
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface
                    )
                }
            }
        }

        // NIAGARA PRO POP-UP OVERLAY (Folders + App Pop-ups with Widgets, Full Notifications, Apps & Shortcuts!)
        AnimatedVisibility(
            visible = activePopup != null,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.93f)
        ) {
            activePopup?.let { target ->
                val notificationsDetail by viewModel.notificationsDetailFlow.collectAsStateWithLifecycle()
                val folder = (target as? ActivePopupTarget.Folder)?.let { t ->
                    state.config.popups.folders.firstOrNull { it.id == t.folderId }
                }
                val primaryApp = (target as? ActivePopupTarget.App)?.let { t ->
                    state.appsByKey[t.componentKey]
                }
                val appPopupData = (target as? ActivePopupTarget.App)?.let { t ->
                    state.config.popups.appPopups[t.componentKey]
                }

                NiagaraPopupOverlay(
                    target = target,
                    folder = folder,
                    primaryApp = primaryApp,
                    appPopupData = appPopupData,
                    appsByKey = state.appsByKey,
                    favoriteKeys = favoriteKeySet,
                    iconConfig = state.config.icons,
                    customIconOverrides = state.config.feel.customIconOverrides,
                    appLabelScale = state.config.font.appLabelScale,
                    notificationsByPackage = state.notifications,
                    notificationsDetailByPackage = notificationsDetail,
                    appRepository = viewModel.appRepository,
                    iconPackManager = viewModel.iconPackManager,
                    widgetHostManager = viewModel.widgetHostManager,
                    onLaunchApp = { app, bounds -> viewModel.launchApp(app, view, bounds) },
                    onOpenAppContext = { app -> contextApp = app },
                    onOpenEditor = {
                        editingPopup = target
                    },
                    onLaunchShortcut = { sc -> viewModel.launchShortcut(sc) },
                    onLaunchShortcutRef = { ref -> viewModel.launchShortcutRef(ref) },
                    onDismiss = { activePopup = null }
                )
            }
        }

        // Instant Expressive Search Overlay
        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(tween(160)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
            ) { it / 10 },
            exit = fadeOut(tween(120)) + slideOutVertically { it / 12 }
        ) {
            ExpressiveSearchSheet(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                allApps = state.allVisibleApps,
                favoriteKeys = favoriteKeySet,
                iconConfig = state.config.icons,
                customIconOverrides = state.config.feel.customIconOverrides,
                appLabelScale = state.config.font.appLabelScale,
                notifications = state.notifications,
                appRepository = viewModel.appRepository,
                iconPackManager = viewModel.iconPackManager,
                onLaunchApp = { app ->
                    viewModel.launchApp(app)
                    searchOpen = false
                    searchQuery = ""
                },
                onOpenActions = { app -> contextApp = app },
                onDismiss = {
                    searchOpen = false
                    searchQuery = ""
                }
            )
        }

        // Full Material 3 Expressive Lunokhod Studio Overlay
        AnimatedVisibility(
            visible = studioDestination != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
            ) { it / 8 },
            exit = fadeOut(tween(140)) + slideOutVertically { it / 10 }
        ) {
            studioDestination?.let { dest ->
                val studioStatus by viewModel.statusFlow.collectAsStateWithLifecycle()
                LunokhodStudioScreen(
                    initialDestination = dest,
                    config = state.config,
                    status = studioStatus,
                    allApps = state.allVisibleApps,
                    hiddenApps = state.hiddenApps,
                    iconPacks = state.iconPacks,
                    viewModel = viewModel,
                    appRepository = viewModel.appRepository,
                    iconPackManager = viewModel.iconPackManager,
                    fontManager = viewModel.fontManager,
                    onClose = { studioDestination = null }
                )
            }
        }

        // App Context & Shortcuts Bottom Sheet (long-press any app)
        contextApp?.let { selected ->
            val favIdx = state.config.feel.favorites.indexOf(selected.componentKey)
            val isFav = favIdx >= 0
            val hasPopup = state.config.popups.appPopups[selected.componentKey]?.isCustomized == true
            AppContextSheet(
                app = selected,
                isFavorite = isFav,
                canMoveUp = isFav && favIdx > 0,
                canMoveDown = isFav && favIdx < state.config.feel.favorites.lastIndex,
                iconConfig = state.config.icons,
                perAppOverride = state.config.feel.customIconOverrides[selected.componentKey],
                availablePacks = state.iconPacks,
                popupFolders = state.config.popups.folders,
                hasCustomPopup = hasPopup,
                appRepository = viewModel.appRepository,
                iconPackManager = viewModel.iconPackManager,
                onToggleFavorite = { viewModel.toggleFavorite(selected.componentKey) },
                onMoveFavoriteUp = { viewModel.moveFavorite(selected.componentKey, -1) },
                onMoveFavoriteDown = { viewModel.moveFavorite(selected.componentKey, +1) },
                onEditAppPopup = {
                    editingPopup = ActivePopupTarget.App(selected.componentKey)
                },
                onAddToFolder = { folderId ->
                    viewModel.addAppToFolder(folderId, selected.componentKey)
                },
                onCreateFolderWithApp = {
                    val created = viewModel.createPopupFolder(
                        name = selected.displayLabel,
                        initialAppKeys = listOf(selected.componentKey)
                    )
                    editingPopup = ActivePopupTarget.Folder(created.id)
                },
                onRename = { newName -> viewModel.renameApp(selected.componentKey, newName) },
                onPickCustomIcon = { spec -> viewModel.setCustomAppIcon(selected.componentKey, spec) },
                onHideApp = { viewModel.hideApp(selected.componentKey) },
                onOpenInfo = { viewModel.appRepository.openAppInfo(selected) },
                onUninstall = { viewModel.appRepository.requestUninstall(selected) },
                onLaunchShortcut = { shortcut -> viewModel.launchShortcut(shortcut) },
                onDismiss = { contextApp = null }
            )
        }

        if (widgetEditorOpen) {
            PopupEditorSheet(
                folder = null,
                isFolderPinnedToFavorites = false,
                primaryApp = null,
                appPopupData = null,
                allApps = state.allVisibleApps,
                iconConfig = state.config.icons,
                customIconOverrides = state.config.feel.customIconOverrides,
                appRepository = viewModel.appRepository,
                iconPackManager = viewModel.iconPackManager,
                widgetHostManager = viewModel.widgetHostManager,
                onUpdateFolder = {},
                onToggleFolderFavorite = {},
                onMoveFolderFavorite = { _, _ -> },
                onDeleteFolder = {},
                onUpdateAppPopup = {},
                onDismiss = { widgetEditorOpen = false },
                homeWidgets = state.config.homeWidgets,
                onUpdateHomeWidgets = viewModel::updateHomeWidgets,
                onEditHomeLayout = {
                    widgetEditorOpen = false
                    editingHome = true
                    scope.launch { favoritesListState.scrollToItem(0) }
                }
            )
        }

        // NIAGARA PRO POP-UP EDITOR SHEET (Edit Folder or Edit App Pop-up)
        editingPopup?.let { target ->
            val folder = (target as? ActivePopupTarget.Folder)?.let { t ->
                state.config.popups.folders.firstOrNull { it.id == t.folderId }
            }
            val primaryApp = (target as? ActivePopupTarget.App)?.let { t ->
                state.appsByKey[t.componentKey]
            }
            val appPopupData = (target as? ActivePopupTarget.App)?.let { t ->
                state.config.popups.appPopups[t.componentKey]
            }
            val folderPinned = folder != null && folder.favoriteKey in favoriteKeySet

            PopupEditorSheet(
                folder = folder,
                isFolderPinnedToFavorites = folderPinned,
                primaryApp = primaryApp,
                appPopupData = appPopupData,
                allApps = state.allVisibleApps,
                iconConfig = state.config.icons,
                customIconOverrides = state.config.feel.customIconOverrides,
                appRepository = viewModel.appRepository,
                iconPackManager = viewModel.iconPackManager,
                widgetHostManager = viewModel.widgetHostManager,
                onUpdateFolder = { updated -> viewModel.updatePopupFolder(updated) },
                onToggleFolderFavorite = { id -> viewModel.toggleFolderFavorite(id) },
                onMoveFolderFavorite = { id, delta ->
                    viewModel.moveFavorite("${PopupFolder.FOLDER_KEY_PREFIX}$id", delta)
                },
                onDeleteFolder = { id ->
                    viewModel.deletePopupFolder(id)
                    if ((activePopup as? ActivePopupTarget.Folder)?.folderId == id) {
                        activePopup = null
                    }
                },
                onUpdateAppPopup = { updated -> viewModel.updateAppPopup(updated) },
                onDismiss = { editingPopup = null }
            )
        }
    }
}

/**
 * Isolated composable observing clock ticks & media session so ticks NEVER trigger
 * recomposition of the favorites LazyColumn or AlphabetWaveRail.
 */
@Composable
private fun LiveClockHeader(
    viewModel: LauncherViewModel,
    clockConfig: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    onOpenClockStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status by viewModel.statusFlow.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlayingFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ExpressiveClockHost(
        status = status,
        clockConfig = clockConfig,
        clockFontId = clockFontId,
        customFonts = customFonts,
        fontManager = viewModel.fontManager,
        nowPlaying = nowPlaying,
        onClockClick = { viewModel.appRepository.launchClockApp() },
        onClockLongPress = onOpenClockStudio,
        onDateClick = { viewModel.appRepository.launchCalendarApp() },
        onMediaPlayPause = { NotificationBridge.togglePlayPause() },
        onMediaNext = { NotificationBridge.skipNext() },
        onMediaPrev = { NotificationBridge.skipPrevious() },
        onMediaOpenApp = { NotificationBridge.openMediaApp(context) },
        modifier = modifier
    )
}
