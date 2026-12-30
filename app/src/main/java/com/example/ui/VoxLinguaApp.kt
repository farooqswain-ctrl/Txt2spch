package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.ThemeMode
import com.example.ui.components.ShareExportSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.VoxLinguaTheme

@Composable
fun VoxLinguaApp(viewModel: StudioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val clips by viewModel.savedClips.collectAsStateWithLifecycle()
    val defaults by viewModel.userDefaults.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mpeg"),
    ) { uri ->
        viewModel.handleSafDestination(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.safSaveRequest.collect { clip ->
            saveAsLauncher.launch(clip.fileName)
        }
    }

    val darkTheme = when (defaults.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Back handler returns secondary tabs to Studio
    if (state.selectedTab != AppTab.STUDIO) {
        BackHandler { viewModel.selectTab(AppTab.STUDIO) }
    }

    VoxLinguaTheme(darkTheme = darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            if (useRail) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            AppTab.entries.forEach { tab ->
                                val selected = state.selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            clipCount = clips.size,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            TabContent(
                                state = state,
                                playback = playback,
                                clips = clips,
                                defaults = defaults,
                                viewModel = viewModel,
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = state.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            clipCount = clips.size,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        TabContent(
                            state = state,
                            playback = playback,
                            clips = clips,
                            defaults = defaults,
                            viewModel = viewModel,
                        )
                    }
                }
            }

            state.shareSheetClip?.let { clip ->
                ShareExportSheet(
                    clip = clip,
                    defaultFolder = defaults.defaultExportFolder,
                    includeCaption = defaults.includeCaptionOnShare,
                    isExporting = state.isExporting,
                    installedTargets = state.installedTargets,
                    onToggleIncludeCaption = viewModel::updateIncludeCaption,
                    onDownload = { folder -> viewModel.downloadClip(clip, folder) },
                    onSaveAs = { viewModel.requestSaveAs(clip) },
                    onShareTarget = { target -> viewModel.shareClip(clip, target) },
                    onCopyText = { viewModel.copyText("spoken script", clip.spokenText) },
                    onDismiss = viewModel::closeShareSheet,
                )
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    clipCount: Int,
) {
    val icon: ImageVector = when (tab) {
        AppTab.STUDIO -> if (selected) Icons.Rounded.Mic else Icons.Outlined.Mic
        AppTab.LIBRARY -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
        AppTab.PRESETS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    }

    if (tab == AppTab.LIBRARY && clipCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(if (clipCount > 99) "99+" else clipCount.toString()) }
            },
        ) {
            Icon(icon, contentDescription = tab.label)
        }
    } else {
        Icon(icon, contentDescription = tab.label)
    }
}

@Composable
private fun TabContent(
    state: StudioUiState,
    playback: com.example.data.PlaybackSnapshot,
    clips: List<com.example.data.local.AudioClipEntity>,
    defaults: com.example.data.UserDefaults,
    viewModel: StudioViewModel,
) {
    when (state.selectedTab) {
        AppTab.STUDIO -> StudioScreen(
            state = state,
            playback = playback,
            onSelectSourceLanguage = viewModel::selectSourceLanguage,
            onSelectTargetLanguage = viewModel::selectTargetLanguage,
            onSwapLanguages = viewModel::swapLanguages,
            onSourceTextChange = viewModel::updateSourceText,
            onTranslatedTextChange = viewModel::updateTranslatedText,
            onClearEditor = viewModel::clearEditor,
            onTranslate = viewModel::translate,
            onGenerateMp3 = viewModel::generateMp3,
            onOpenVoiceEngine = viewModel::setVoiceEngine,
            onSelectVoiceId = { id ->
                viewModel.setVoiceProfile(com.example.data.VoxCatalog.findVoice(id))
            },
            onSelectTone = viewModel::setVoiceTone,
            onSpeedChange = viewModel::setSpeechSpeed,
            onPitchChange = viewModel::setSpeechPitch,
            onSelectBitrate = viewModel::setBitrate,
            onTogglePlayActive = viewModel::togglePlayClip,
            onSeek = viewModel::seekPlayback,
            onSkip = viewModel::skipPlayback,
            onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
            onToggleLoop = viewModel::toggleLoop,
            onDownloadClip = { clip -> viewModel.downloadClip(clip) },
            onOpenShareSheet = viewModel::openShareSheet,
            onQuickShare = viewModel::shareClip,
            onCopyText = viewModel::copyText,
            onDismissError = viewModel::dismissError,
        )

        AppTab.LIBRARY -> LibraryScreen(
            clips = clips,
            playback = playback,
            searchQuery = state.libraryQuery,
            languageFilter = state.libraryLanguageFilter,
            onSearchQueryChange = viewModel::updateLibraryQuery,
            onLanguageFilterChange = viewModel::updateLibraryLanguageFilter,
            onTogglePlay = viewModel::togglePlayClip,
            onDownload = { clip -> viewModel.downloadClip(clip) },
            onShare = viewModel::openShareSheet,
            onOpenInStudio = viewModel::loadClipIntoStudio,
            onDelete = viewModel::deleteClip,
            onGoToStudio = { viewModel.selectTab(AppTab.STUDIO) },
        )

        AppTab.PRESETS -> PresetsScreen(
            defaults = defaults,
            onApplyPreset = viewModel::applyStarterPreset,
            onUpdateEngine = viewModel::updateDefaultEngine,
            onUpdateVoice = viewModel::updateDefaultVoice,
            onUpdateTone = viewModel::updateDefaultTone,
            onUpdateBitrate = viewModel::updateDefaultBitrate,
            onUpdateExportFolder = viewModel::updateDefaultExportFolder,
            onUpdateIncludeCaption = viewModel::updateIncludeCaption,
            onUpdateThemeMode = viewModel::updateThemeMode,
        )
    }
}
