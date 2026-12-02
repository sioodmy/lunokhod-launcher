package dev.lunokhod.launcher.ui.settings

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.data.IconPackInfo
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.LauncherConfig
import dev.lunokhod.launcher.data.NotificationBridge
import dev.lunokhod.launcher.data.SystemStatus
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.home.LauncherViewModel
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import dev.lunokhod.launcher.ui.theme.RoundedPolygonShape

enum class StudioDestination {
    HUB,
    CLOCK,
    TYPOGRAPHY,
    ICONS,
    FEEL
}

@Composable
fun LunokhodStudioScreen(
    initialDestination: StudioDestination,
    config: LauncherConfig,
    status: SystemStatus,
    allApps: List<AppEntry>,
    hiddenApps: List<AppEntry>,
    iconPacks: List<IconPackInfo>,
    viewModel: LauncherViewModel,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    fontManager: FontManager,
    onClose: () -> Unit
) {
    var destination by remember(initialDestination) { mutableStateOf(initialDestination) }
    val haptics = LocalHapticEngine.current

    BackHandler {
        haptics.softDismiss()
        if (destination == StudioDestination.HUB) {
            onClose()
        } else {
            destination = StudioDestination.HUB
        }
    }

    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.surface
    ) {
        AnimatedContent(
            targetState = destination,
            transitionSpec = {
                if (targetState == StudioDestination.HUB) {
                    (slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = 380f)) { -it / 4 } + fadeIn())
                        .togetherWith(slideOutHorizontally { it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally(spring(dampingRatio = 0.78f, stiffness = 380f)) { it / 4 } + fadeIn())
                        .togetherWith(slideOutHorizontally { -it / 4 } + fadeOut())
                }
            },
            label = "studioNav"
        ) { screen ->
            when (screen) {
                StudioDestination.HUB -> StudioHubContent(
                    config = config,
                    iconPacks = iconPacks,
                    fontManager = fontManager,
                    appRepository = appRepository,
                    onNavigate = {
                        haptics.appLaunch()
                        destination = it
                    },
                    onClose = {
                        haptics.softDismiss()
                        onClose()
                    }
                )
                StudioDestination.CLOCK -> ClockStudioScreen(
                    config = config,
                    status = status,
                    fontManager = fontManager,
                    viewModel = viewModel,
                    onBack = {
                        haptics.softDismiss()
                        destination = StudioDestination.HUB
                    }
                )
                StudioDestination.TYPOGRAPHY -> TypographyStudioScreen(
                    config = config,
                    fontManager = fontManager,
                    viewModel = viewModel,
                    onBack = {
                        haptics.softDismiss()
                        destination = StudioDestination.HUB
                    }
                )
                StudioDestination.ICONS -> IconsStudioScreen(
                    config = config,
                    sampleApps = allApps.take(4),
                    iconPacks = iconPacks,
                    appRepository = appRepository,
                    iconPackManager = iconPackManager,
                    viewModel = viewModel,
                    onBack = {
                        haptics.softDismiss()
                        destination = StudioDestination.HUB
                    }
                )
                StudioDestination.FEEL -> LayoutFeelScreen(
                    config = config,
                    hiddenApps = hiddenApps,
                    viewModel = viewModel,
                    onBack = {
                        haptics.softDismiss()
                        destination = StudioDestination.HUB
                    }
                )
            }
        }
    }
}

@Composable
private fun StudioHubContent(
    config: LauncherConfig,
    iconPacks: List<IconPackInfo>,
    fontManager: FontManager,
    appRepository: AppRepository,
    onNavigate: (StudioDestination) -> Unit,
    onClose: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = LocalHapticEngine.current

    val isDefaultHome = remember { appRepository.isDefaultLauncher() }
    val notifEnabled = remember { NotificationBridge.isNotificationAccessEnabled(context) }
    val activeFontName = remember(config.font.uiFontId, config.font.customFonts) {
        fontManager.allFonts(config.font.customFonts)
            .firstOrNull { it.id == config.font.uiFontId }
            ?.displayName ?: "Bricolage Grotesque"
    }
    val activePackName = remember(config.icons.iconPackPackage, iconPacks) {
        iconPacks.firstOrNull { it.packageName == config.icons.iconPackPackage }?.label
            ?: config.icons.styleMode.displayName
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Lunokhod Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Material 3 Expressive customization",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Default Launcher quick prompt
        if (!isDefaultHome) {
            item {
                Surface(
                    color = cs.primaryContainer,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.confirm()
                            appRepository.openHomeLauncherSettings()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedPolygonShape(MaterialShapes.Sunny))
                                .background(cs.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Home, null, tint = cs.onPrimary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set as Default Home",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer
                            )
                            Text(
                                text = "Unlocks full home gesture & app shortcuts",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.82f)
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            null,
                            tint = cs.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Main 4 Studio Pillars in M3E Segmented Group
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                StudioHubTile(
                    index = 0,
                    total = 4,
                    polygon = MaterialShapes.Cookie7Sided,
                    icon = Icons.Rounded.Schedule,
                    badgeBg = cs.primaryContainer,
                    badgeFg = cs.onPrimaryContainer,
                    title = "Expressive Clocks",
                    subtitle = "${config.clock.style.displayName} · ${config.clock.colorTint.displayName}",
                    onClick = { onNavigate(StudioDestination.CLOCK) }
                )
                StudioHubTile(
                    index = 1,
                    total = 4,
                    polygon = MaterialShapes.Clover4Leaf,
                    icon = Icons.Rounded.FontDownload,
                    badgeBg = cs.tertiaryContainer,
                    badgeFg = cs.onTertiaryContainer,
                    title = "Typography & Fonts",
                    subtitle = "$activeFontName · Custom .ttf/.otf",
                    onClick = { onNavigate(StudioDestination.TYPOGRAPHY) }
                )
                StudioHubTile(
                    index = 2,
                    total = 4,
                    polygon = MaterialShapes.SoftBurst,
                    icon = Icons.Rounded.Palette,
                    badgeBg = cs.secondaryContainer,
                    badgeFg = cs.onSecondaryContainer,
                    title = "Icon Packs & Shapes",
                    subtitle = "$activePackName · ${config.icons.shape.displayName}",
                    onClick = { onNavigate(StudioDestination.ICONS) }
                )
                StudioHubTile(
                    index = 3,
                    total = 4,
                    polygon = MaterialShapes.PuffyDiamond,
                    icon = Icons.Rounded.Tune,
                    badgeBg = cs.surfaceContainerHighest,
                    badgeFg = cs.primary,
                    title = "Theme, Haptics & Feel",
                    subtitle = "${config.theme.palette.displayName} · Haptics: ${config.feel.hapticIntensity.displayName}",
                    onClick = { onNavigate(StudioDestination.FEEL) }
                )
            }
        }

        // Notification Access + Wallpaper & Style Segmented Group
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(0, 2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.appLaunch()
                            NotificationBridge.openNotificationAccessSettings(context)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedPolygonShape(MaterialShapes.Oval))
                                .background(if (notifEnabled) cs.tertiaryContainer else cs.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (notifEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (notifEnabled) cs.onTertiaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (notifEnabled) "Live Previews & Media Active" else "Enable Live Previews & Media",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (notifEnabled) {
                                    "Inline app notification snippets and Now Playing pill are connected"
                                } else {
                                    "Grant Notification Access for Niagara inline messages and Now Playing pill"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                    }
                }

                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(1, 2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.appLaunch()
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SET_WALLPAPER),
                                        "Choose wallpaper"
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedPolygonShape(MaterialShapes.Flower))
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Change Wallpaper",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Material You clocks & tones adapt automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tips: Long-press the home clock for Clock Studio · Swipe right on any app for shortcuts & icon overrides · Drag the side alphabet rail for wave haptics.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StudioHubTile(
    index: Int,
    total: Int,
    polygon: RoundedPolygon,
    icon: ImageVector,
    badgeBg: Color,
    badgeFg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerHigh,
        shape = ExpressiveShapes.segmentedItemShape(index, total),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedPolygonShape(polygon))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun StudioTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun SectionHeading(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp)
    )
}
