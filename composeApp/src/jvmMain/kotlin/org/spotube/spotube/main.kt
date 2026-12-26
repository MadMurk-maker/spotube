package org.spotube.spotube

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.rememberWindowState
import com.composeunstyled.Text
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.spotube_logo
import dev.nucleusframework.application.DecoratedWindow
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.graalvm.GraalVmInitializer
import dev.nucleusframework.window.tao.TaoScreenGeometry
import io.github.vinceglb.filekit.FileKit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.spotube.spotube.core.appimage.AppImageEnvironment
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.clipboard.DesktopClipboard
import org.spotube.spotube.core.clipboard.DesktopClipboardManager
import org.spotube.spotube.core.di.initKoin
import org.spotube.spotube.core.diagnostics.DesktopDiagnostics
import org.spotube.spotube.core.diagnostics.Diagnostics
import org.spotube.spotube.core.diagnostics.RustLogBridge
import org.spotube.spotube.core.i18n.AppLocaleProvider
import org.spotube.spotube.core.newpipe.NewPipeDownloader
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.core.systemtray.SystemTray
import org.spotube.spotube.core.systemtray.SystemTrayService
import org.spotube.spotube.core.ui.component.LocalApplicationScope
import org.spotube.spotube.core.ui.component.LocalWindowScope
import org.spotube.spotube.core.ui.component.LocalWindowState
import org.spotube.spotube.core.ui.theming.SpotubeGradientBackdrop
import org.spotube.spotube.core.ui.theming.SpotubeModPrefs
import org.spotube.spotube.core.ui.theming.liquidGlassSurface
import org.spotube.spotube.core.window.PersistedWindowState
import org.spotube.spotube.core.window.WindowStateRepository
import org.spotube.spotube.core.window.coerceForScreen
import org.spotube.spotube.modules.settings.SettingsProvider
import org.spotube.spotube.modules.settings.SupportedLanguages
import org.spotube.spotube.modules.shell.rememberPlayerUiState

object KoinPathsProvider : KoinComponent {
    val paths: Paths get() = get()
}

private object KoinServicesProvider : KoinComponent {
    val systemTrayService: SystemTrayService get() = get()
    val settingsProvider: SettingsProvider get() = get()
    val windowStateRepository: WindowStateRepository get() = get()
}

private const val WINDOW_SCREEN_FRACTION = 0.85f
private const val WINDOW_ASPECT_RATIO = 16f / 10f
private val MAX_WINDOW_WIDTH = 1440.dp
private val MAX_WINDOW_HEIGHT = 960.dp
private val MIN_WINDOW_SIZE = DpSize(340.dp, 96.dp)
private val TASKBAR_WIDGET_SIZE = DpSize(440.dp, 118.dp)
private const val WINDOW_STATE_SAVE_DEBOUNCE_MS = 500L
private const val SKIKO_GPU_CACHE_PROPERTY = "skiko.gpu.resourceCacheLimit"

private const val DESKTOP_GPU_CACHE_BASE_MB = 32L
private const val DESKTOP_GPU_CACHE_MAX_MB = 256L
private const val REFERENCE_WORK_AREA_PIXELS = 1920L * 1080

private fun fitAspectRatio(maxWidth: Dp, maxHeight: Dp): DpSize {
    val width = minOf(maxWidth, maxHeight * WINDOW_ASPECT_RATIO)
    return DpSize(width, width / WINDOW_ASPECT_RATIO)
}

private fun initialWindowSize(): DpSize {
    val workArea = availableScreenSize()
        ?: return fitAspectRatio(MAX_WINDOW_WIDTH, MAX_WINDOW_HEIGHT)

    return fitAspectRatio(
        maxWidth = (workArea.width * WINDOW_SCREEN_FRACTION).coerceAtMost(MAX_WINDOW_WIDTH),
        maxHeight = (workArea.height * WINDOW_SCREEN_FRACTION).coerceAtMost(MAX_WINDOW_HEIGHT))
}

private fun primaryMonitorWorkAreaPx(): LongArray? =
    runCatching { TaoScreenGeometry.primaryMonitorWorkAreaPx() }.getOrNull()
        ?.takeIf { it.size >= 4 && it[2] > 0 && it[3] > 0 }

private fun availableScreenSize(): DpSize? {
    val workArea = primaryMonitorWorkAreaPx() ?: return null

    val scale = runCatching { TaoScreenGeometry.primaryMonitorScaleFactor() }
        .getOrDefault(1f)
        .takeIf { it > 0f } ?: 1f

    return DpSize((workArea[2] / scale).dp, (workArea[3] / scale).dp)
}

private fun taskbarDockPosition(widgetSize: DpSize): WindowPosition {
    val workArea = primaryMonitorWorkAreaPx() ?: return WindowPosition.PlatformDefault
    val scale = runCatching { TaoScreenGeometry.primaryMonitorScaleFactor() }
        .getOrDefault(1f)
        .takeIf { it > 0f } ?: 1f
    val xDp = ((workArea[0] + workArea[2]) / scale).dp - widgetSize.width - 12.dp
    val yDp = ((workArea[1] + workArea[3]) / scale).dp - widgetSize.height - 6.dp
    return WindowPosition(x = xDp.coerceAtLeast(0.dp), y = yDp.coerceAtLeast(0.dp))
}
private fun applyDesktopGpuCacheDefault() {
    if (System.getProperty(SKIKO_GPU_CACHE_PROPERTY) != null) return
    val areaPixels = primaryMonitorWorkAreaPx()?.let { it[2] * it[3] }
        ?: REFERENCE_WORK_AREA_PIXELS
    val limitMb = ((areaPixels * DESKTOP_GPU_CACHE_BASE_MB + REFERENCE_WORK_AREA_PIXELS - 1) /
        REFERENCE_WORK_AREA_PIXELS)
        .coerceIn(DESKTOP_GPU_CACHE_BASE_MB, DESKTOP_GPU_CACHE_MAX_MB)
    System.setProperty(SKIKO_GPU_CACHE_PROPERTY, "${limitMb}M")
}

private fun restoreWindowState(saved: PersistedWindowState?): PersistedWindowState {
    if (saved == null || saved.widthDp <= 0f || saved.heightDp <= 0f) {
        return PersistedWindowState.of(initialWindowSize(), WindowPlacement.Floating)
    }
    val screen = availableScreenSize()
    val size = saved.size.coerceForScreen(
        min = MIN_WINDOW_SIZE,
        maxWidth = screen?.width,
        maxHeight = screen?.height)
    return PersistedWindowState.of(size, saved.placement)
}

private fun runOnWorkerThread(name: String, block: () -> Unit) {
    var failure: Throwable? = null
    val thread = Thread({ runCatching(block).onFailure { failure = it } }, name)
    thread.start()
    thread.join()
    failure?.let { throw it }
}

private fun runOffWindowsMainThread(name: String, block: () -> Unit) {
    if (getPlatform().type == PlatformType.Windows) runOnWorkerThread(name, block) else block()
}

@OptIn(ExperimentalComposeUiApi::class, FlowPreview::class)
fun main(args: Array<String>) {
    GraalVmInitializer.initialize()
    runOffWindowsMainThread("spotube-diagnostics") { Diagnostics.install() }
    DesktopDiagnostics.installHandlers()
    applyDesktopGpuCacheDefault()
    AppImageEnvironment.apply()
    RustLogBridge.start()
    FileKit.init(appId = "org.spotube.spotube")
    val initApp = {
        initKoin()
        NewPipeDownloader.init(KoinPathsProvider.paths)
    }
    runOffWindowsMainThread("spotube-init", initApp)
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    nucleusApplication(args) {
        DesktopDiagnostics.onUiStarted()
        val windowStateRepository = remember { KoinServicesProvider.windowStateRepository }
        val restored = remember { restoreWindowState(runBlocking { windowStateRepository.load() }) }
        val windowState = rememberWindowState(placement = restored.placement, size = restored.size)

        var normalSize by remember { mutableStateOf(restored.size) }
        var isTaskbarDocked by remember { mutableStateOf(false) }

        val currentWindowState = { PersistedWindowState.of(normalSize, windowState.placement) }
        val persistWindowStateBlocking = { runBlocking { windowStateRepository.save(currentWindowState()) } }

        val dockToTaskbar: () -> Unit = {
            if (!isTaskbarDocked) {
                if (windowState.size.isSpecified && windowState.size.width >= 520.dp) {
                    normalSize = windowState.size
                }
                windowState.placement = WindowPlacement.Floating
                windowState.size = TASKBAR_WIDGET_SIZE
                windowState.position = taskbarDockPosition(TASKBAR_WIDGET_SIZE)
                isTaskbarDocked = true
            } else {
                windowState.size = if (normalSize.width >= 600.dp) normalSize else initialWindowSize()
                windowState.position = WindowPosition.PlatformDefault
                isTaskbarDocked = false
            }
        }
        LaunchedEffect(windowState) {
            snapshotFlow { windowState.placement to windowState.size }
                .onEach { (placement, size) ->
                    if (!isTaskbarDocked && placement == WindowPlacement.Floating && size.isSpecified &&
                        size.width >= 520.dp && size.height >= 360.dp) {
                        normalSize = size
                    }
                }
                .debounce(WINDOW_STATE_SAVE_DEBOUNCE_MS)
                .collect {
                    if (!isTaskbarDocked) {
                        windowStateRepository.save(currentWindowState())
                    }
                }
        }

        val settingsProvider = KoinServicesProvider.settingsProvider
        val settings by settingsProvider.settingsState.collectAsState(initial = null)
        val minimizeToTray = settings?.minimizeToTray ?: false
        val trayService = KoinServicesProvider.systemTrayService

        var isWindowVisible by remember { mutableStateOf(true) }

        val onToggleWindowVisibility = {
            if (SpotubeModPrefs.miniPlayerOnMinimize && isWindowVisible && !isTaskbarDocked) {
                dockToTaskbar()
            } else {
                isWindowVisible = !isWindowVisible
            }
        }
        val onExit = {
            persistWindowStateBlocking()
            trayService.close()
            appScope.cancel()
            exitApplication()
        }

        trayService.setCallbacks(onToggleWindowVisibility)

        if (minimizeToTray) {
            AppLocaleProvider(settings?.language ?: SupportedLanguages.SYSTEM) {
                SystemTray(
                    isWindowVisible = isWindowVisible,
                    onToggleWindowVisibility = onToggleWindowVisibility,
                    onExit = onExit
                )
            }
        }

        DecoratedWindow(
            state = windowState,
            onCloseRequest = {
                if (SpotubeModPrefs.miniPlayerOnMinimize && !isTaskbarDocked && !isQuitting) {
                    dockToTaskbar()
                } else if (minimizeToTray && !isQuitting) {
                    isWindowVisible = false
                } else {
                    persistWindowStateBlocking()
                    trayService.close()
                    appScope.cancel()
                    exitApplication()
                }
            },
            title = "Spotube • MadMurk",
            icon = painterResource(Res.drawable.spotube_logo),
            visible = isWindowVisible
        ) {
            val desktopClipboard = remember { DesktopClipboard() }
            val desktopClipboardManager = remember { DesktopClipboardManager() }
            val isCompactMode = isTaskbarDocked ||
                (windowState.size.isSpecified && (windowState.size.width < 520.dp || windowState.size.height < 260.dp))

            @Suppress("DEPRECATION")
            CompositionLocalProvider(
                LocalApplicationScope provides this@nucleusApplication,
                LocalWindowScope provides this@DecoratedWindow,
                LocalWindowState provides windowState,
                LocalClipboard provides desktopClipboard,
                LocalClipboardManager provides desktopClipboardManager
            ) {
                if (isCompactMode) {
                    TaskbarMiniPlayerWidget(
                        isDocked = isTaskbarDocked,
                        onToggleDock = dockToTaskbar
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        App()
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 148.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF7B2CBF).copy(alpha = 0.78f))
                                .clickable { dockToTaskbar() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "На панель задач",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskbarMiniPlayerWidget(
    isDocked: Boolean,
    onToggleDock: () -> Unit,
    audioPlayer: AudioPlayerInterface = koinInject(),
    audioPlayerQueue: AudioPlayerQueue = koinInject()
) {
    val playerUiState = rememberPlayerUiState(audioPlayer, audioPlayerQueue, observePosition = false)
    val scope = rememberCoroutineScope()

    SpotubeGradientBackdrop {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .liquidGlassSurface(cornerRadius = 16.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = playerUiState.title.ifBlank { "Spotube • MadMurk" },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = playerUiState.artists.ifBlank { "Мини-плеер на панели задач" },
                    color = Color(0xFFD8B4FE),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniControlPill("⏮") { scope.launch { audioPlayer.skipToPrevious() } }
                MiniControlPill(if (playerUiState.isPlaying) "⏸" else "▶") {
                    scope.launch {
                        if (playerUiState.isPlaying || playerUiState.isBuffering) audioPlayer.pause()
                        else audioPlayer.play()
                    }
                }
                MiniControlPill("⏭") { scope.launch { audioPlayer.skipToNext() } }
                MiniControlPill(if (isDocked) "⤢" else "📌") { onToggleDock() }
            }
        }
    }
}

@Composable
private fun MiniControlPill(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF9D4EDD).copy(alpha = 0.65f))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
