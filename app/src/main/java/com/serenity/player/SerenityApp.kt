package com.serenity.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.PlaybackParameters
import com.google.android.exoplayer2.Player
import com.serenity.player.data.MediaEntity
import com.serenity.player.data.MediaRepository
import com.serenity.player.data.PlaybackBookmark
import com.serenity.player.playback.PlaybackService
import com.serenity.player.ui.WaveformSeekBar
import com.serenity.player.util.withAppLocale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SerenityApp(
    repository: MediaRepository,
    service: PlaybackService?,
    onNeedPermissions: (() -> Unit) -> Unit,
    onLanguageChanged: (String) -> Unit
) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var tracks by remember { mutableStateOf<List<MediaEntity>>(emptyList()) }
    var currentTrack by remember { mutableStateOf<MediaEntity?>(null) }
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf<List<PlaybackBookmark>>(emptyList()) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var librarySection by remember { mutableStateOf(LibrarySection.SONGS) }
    var sleepTimerRemainingMs by remember { mutableStateOf(0L) }
    var position by remember { mutableFloatStateOf(0f) }
    var duration by remember { mutableFloatStateOf(0f) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var selectedSort by remember { mutableIntStateOf(0) }
    var showSortOptions by remember { mutableStateOf(false) }
    var libraryFilter by remember { mutableStateOf(LibraryFilterTab.ALL) }
    var isShuffling by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("serenity_settings", Context.MODE_PRIVATE) }
    var silenceSkip by remember { mutableStateOf(preferences.getBoolean("silence_skip", false)) }
    var themeMode by remember {
        mutableStateOf(
            runCatching { ThemeMode.valueOf(preferences.getString("theme_mode", "SYSTEM")!!) }
                .getOrDefault(ThemeMode.SYSTEM)
        )
    }
    var accentIndex by remember {
        mutableIntStateOf(preferences.getInt("accent_index", -1).coerceIn(-1, accentColors.lastIndex))
    }
    var waveformBar by remember { mutableStateOf(preferences.getBoolean("waveform_seekbar", true)) }
    var showRemaining by remember { mutableStateOf(preferences.getBoolean("show_remaining", true)) }
    var keepScreenOn by remember { mutableStateOf(preferences.getBoolean("keep_screen_on", false)) }
    var fontScaleIndex by remember {
        mutableIntStateOf(preferences.getInt("font_scale_index", 1).coerceIn(0, fontScales.lastIndex))
    }
    val player: ExoPlayer? = service?.player
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val latestTracks by rememberUpdatedState(tracks)
    LaunchedEffect(service, silenceSkip) {
        service?.setSilenceSkippingEnabled(silenceSkip)
    }

    suspend fun reload(search: String = query) {
        tracks = if (search.isBlank()) repository.getAll() else repository.search(search)
        val now = player?.currentMediaItem?.mediaId
        currentTrack = tracks.firstOrNull { it.id == now } ?: currentTrack
    }
    val scanLibrary = {
        onNeedPermissions {
            scope.launch {
                isScanning = true
                try {
                    tracks = repository.scanMediaLibrary()
                } catch (_: SecurityException) {
                    snackbarHostState.showSnackbar(context.getString(R.string.allow_audio_access))
                } catch (_: IllegalStateException) {
                    snackbarHostState.showSnackbar(context.getString(R.string.media_library_error))
                } finally {
                    isScanning = false
                }
            }
        }
    }
    val addCurrentBookmark = {
        val track = currentTrack
        if (track != null) {
            scope.launch {
                repository.addBookmark(track.id, track.displayTitle, player?.currentPosition ?: 0L)
                bookmarks = repository.getBookmarks(track.id)
                snackbarHostState.showSnackbar(context.getString(R.string.bookmark_saved))
            }
        }
    }

    LaunchedEffect(Unit) {
        reload("")
    }
    LaunchedEffect(query) {
        delay(180)
        reload(query)
    }
    LaunchedEffect(player) {
        while (true) {
            player?.let {
                isPlaying = it.isPlaying
                position = it.currentPosition.toFloat()
                duration = it.duration.coerceAtLeast(0).toFloat()
                val id = it.currentMediaItem?.mediaId
                if (id != null && id != currentTrack?.id) {
                    currentTrack = latestTracks.firstOrNull { track -> track.id == id } ?: currentTrack
                }
            }
            delay(400)
        }
    }
    LaunchedEffect(player) {
        var lastTrackId: String? = null
        while (true) {
            if (player != null) {
                val id = player.currentMediaItem?.mediaId
                if (id != null && id != lastTrackId) {
                    repository.markAsPlayed(id)
                    lastTrackId = id
                }
                if (id != null && player.isPlaying) {
                    repository.updatePlaybackPosition(id, player.currentPosition)
                }
            }
            delay(5_000)
        }
    }
    LaunchedEffect(currentTrack?.id) {
        bookmarks = currentTrack?.let { repository.getBookmarks(it.id) }.orEmpty()
    }
    LaunchedEffect(service) {
        while (true) {
            sleepTimerRemainingMs = service?.getSleepTimerRemainingMs() ?: 0L
            delay(1_000)
        }
    }

    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
        ThemeMode.DYNAMIC -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
    }
    val accent = accentColors.getOrElse(accentIndex) { Color(0xFFD4B16F) }
    val colors = when {
        themeMode == ThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamicScheme = if (useDarkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            if (accentIndex >= 0) {
                dynamicScheme.copy(
                    primary = accent,
                    onPrimary = if (accent.luminance() > 0.5f) Color.Black else Color.White
                )
            } else {
                dynamicScheme
            }
        }
        themeMode == ThemeMode.AMOLED -> darkColorScheme(
            primary = accent,
            secondary = Color(0xFF83D6C1),
            background = Color.Black,
            surface = Color(0xFF080B09),
            surfaceVariant = Color(0xFF151A17)
        )
        useDarkTheme -> darkColorScheme(
            primary = accent,
            secondary = Color(0xFF83D6C1),
            background = Color(0xFF111613),
            surface = Color(0xFF1C241F)
        )
        else -> lightColorScheme(
            primary = accent,
            secondary = Color(0xFF287C68),
            background = Color(0xFFF5F3EA),
            surface = Color(0xFFFFFDF7)
        )
    }
    val baseDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * fontScales[fontScaleIndex])
    ) {
    MaterialTheme(colorScheme = colors) {
        val activityWindow = (context as? Activity)?.window
        val hostView = LocalView.current
        SideEffect { hostView.keepScreenOn = keepScreenOn && showNowPlaying }
        SideEffect {
            activityWindow?.let { window ->
                window.statusBarColor = colors.background.toArgb()
                window.navigationBarColor = colors.background.toArgb()
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(
                                if (showNowPlaying) R.string.now_playing else screen.labelRes
                            )
                        )
                    },
                    actions = {
                        IconButton(onClick = { searchActive = !searchActive; if (!searchActive) query = "" }) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                        }
                    }
                )
            },
            bottomBar = {
                Column {
                    if (!showNowPlaying) currentTrack?.let { track ->
                        MiniPlayer(
                            track = track,
                            playing = isPlaying,
                            position = position,
                            duration = duration,
                            useWaveform = waveformBar,
                            onClick = { showNowPlaying = true },
                            onToggle = { service?.togglePlayback() },
                            onSeek = { value -> player?.seekTo(value.toLong()) }
                        )
                    }
                    NavigationBar {
                        Screen.entries.forEach { item ->
                            NavigationBarItem(
                                selected = screen == item && !showNowPlaying,
                                onClick = { screen = item; showNowPlaying = false },
                                icon = {
                                    Icon(
                                        when (item) {
                                            Screen.HOME -> Icons.Default.Home
                                            Screen.LIBRARY -> Icons.Default.LibraryMusic
                                            Screen.PODCASTS -> Icons.Default.Podcasts
                                            Screen.SETTINGS -> Icons.Default.Settings
                                        },
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            if (showNowPlaying) {
                NowPlaying(
                    track = currentTrack,
                    useWaveform = waveformBar,
                    showRemaining = showRemaining,
                    playing = isPlaying,
                    position = position,
                    duration = duration,
                    scaffoldPadding = padding,
                    onToggle = { service?.togglePlayback() },
                    onSeek = { value -> player?.seekTo(value.toLong()) },
                    onPrevious = { player?.seekToPrevious() },
                    onNext = { player?.seekToNext() },
                    shuffle = isShuffling,
                    onShuffle = {
                        isShuffling = !isShuffling
                        player?.shuffleModeEnabled = isShuffling
                    },
                    repeatMode = repeatMode,
                    onRepeat = {
                        repeatMode = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                            else -> Player.REPEAT_MODE_OFF
                        }
                        player?.repeatMode = repeatMode
                    },
                    speed = playbackSpeed,
                    onSpeed = {
                        playbackSpeed = when (playbackSpeed) {
                            1f -> 1.25f
                            1.25f -> 1.5f
                            1.5f -> 2f
                            2f -> 0.75f
                            else -> 1f
                        }
                        player?.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                    },
                    onSleepTimer = { durationMs -> service?.setSleepTimer(durationMs) },
                    onSleepEndOfTrack = { service?.setSleepTimerEndOfTrack() },
                    onCancelSleepTimer = { service?.cancelSleepTimer() },
                    sleepTimerRemainingMs = sleepTimerRemainingMs,
                    bookmarkCount = bookmarks.size,
                    onAddBookmark = addCurrentBookmark,
                    onShowBookmarks = { showBookmarksDialog = true },
                    onShowQueue = { showQueueDialog = true }
                )
            } else when (screen) {
                Screen.HOME -> HomeDashboard(
                    tracks = tracks,
                    currentTrack = currentTrack,
                    playing = isPlaying,
                    scaffoldPadding = padding,
                    onResume = { showNowPlaying = true },
                    onTrackClick = { track ->
                        currentTrack = track
                        val queue = tracks.filterNot(MediaEntity::isPodcast)
                        val index = queue.indexOfFirst { it.id == track.id }
                        if (index >= 0) service?.playQueue(queue, index)
                        showNowPlaying = true
                    },
                    onOpenLibrary = { screen = Screen.LIBRARY }
                )
                Screen.LIBRARY, Screen.PODCASTS -> {
                    val filteredTracks = tracks
                        .filter { if (screen == Screen.PODCASTS) it.isPodcast else !it.isPodcast }
                        .filter {
                            when (libraryFilter) {
                                LibraryFilterTab.ALL -> true
                                LibraryFilterTab.FAVORITES -> it.isFavorite
                                LibraryFilterTab.RECENT -> it.lastPlayed > 0
                            }
                        }
                        .let { list ->
                            when (selectedSort) {
                                1 -> list.sortedByDescending { it.title.lowercase() }
                                2 -> list.sortedBy { it.artist.orEmpty().lowercase() }
                                3 -> list.sortedByDescending { it.duration }
                                else -> if (libraryFilter == LibraryFilterTab.RECENT) {
                                    list.sortedByDescending { it.lastPlayed }
                                } else {
                                    list
                                }
                            }
                        }
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                        if (isScanning) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (searchActive) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.search_library)) },
                                singleLine = true
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LibrarySection.entries.forEach { section ->
                                FilterChip(
                                    selected = librarySection == section,
                                    onClick = { librarySection = section },
                                    label = {
                                        Text(stringResource(when (section) {
                                            LibrarySection.SONGS -> R.string.songs
                                            LibrarySection.ALBUMS -> R.string.albums
                                            LibrarySection.ARTISTS -> R.string.artists
                                            LibrarySection.GENRES -> R.string.genres
                                        }))
                                    }
                                )
                            }
                            FilterChip(
                                selected = libraryFilter == LibraryFilterTab.ALL,
                                onClick = { libraryFilter = LibraryFilterTab.ALL },
                                label = { Text(stringResource(R.string.all_tracks)) }
                            )
                            FilterChip(
                                selected = libraryFilter == LibraryFilterTab.FAVORITES,
                                onClick = { libraryFilter = LibraryFilterTab.FAVORITES },
                                label = { Text(stringResource(R.string.favorites)) },
                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) }
                            )
                            FilterChip(
                                selected = libraryFilter == LibraryFilterTab.RECENT,
                                onClick = { libraryFilter = LibraryFilterTab.RECENT },
                                label = { Text(stringResource(R.string.recent)) }
                            )
                            Box {
                                Button(onClick = { showSortOptions = true }) {
                                Icon(Icons.Default.MoreHoriz, contentDescription = null)
                                Text(
                                    stringResource(
                                        listOf(
                                            R.string.sort_title,
                                            R.string.sort_title_desc,
                                            R.string.sort_artist,
                                            R.string.sort_duration
                                        )[selectedSort]
                                    )
                                )
                                }
                                DropdownMenu(
                                    expanded = showSortOptions,
                                    onDismissRequest = { showSortOptions = false }
                                ) {
                                    listOf(
                                        R.string.sort_title,
                                        R.string.sort_title_desc,
                                        R.string.sort_artist,
                                        R.string.sort_duration
                                    ).forEachIndexed { index, label ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(label)) },
                                            onClick = {
                                                selectedSort = index
                                                showSortOptions = false
                                            }
                                        )
                                    }
                                }
                            }
                            AssistChip(
                                onClick = scanLibrary,
                                enabled = !isScanning,
                                label = { Text(stringResource(R.string.scan)) }
                            )
                        }
                        Text(
                            pluralStringResource(
                                R.plurals.tracks_count,
                                filteredTracks.size,
                                filteredTracks.size
                            ),
                            modifier = Modifier.padding(bottom = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (librarySection != LibrarySection.SONGS) {
                            LibraryGroupBrowser(
                                section = librarySection,
                                tracks = filteredTracks,
                                onTrackClick = { track ->
                                    val queue = filteredTracks
                                    val index = queue.indexOfFirst { it.id == track.id }
                                    if (index >= 0) {
                                        currentTrack = track
                                        service?.playQueue(queue, index)
                                        showNowPlaying = true
                                    }
                                }
                            )
                        } else if (filteredTracks.isEmpty()) {
                            EmptyLibrary(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                onScan = scanLibrary
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(filteredTracks, key = { _, track -> track.id }) { index, track ->
                                    TrackRow(
                                        track = track,
                                        onClick = {
                                            currentTrack = track
                                            service?.playQueue(filteredTracks, index)
                                            showNowPlaying = true
                                        },
                                        onFavorite = {
                                            scope.launch {
                                                repository.toggleFavorite(track.id)
                                                reload()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Screen.SETTINGS -> Box(Modifier.fillMaxSize().padding(padding)) {
                    SettingsScreen(
                        silenceSkip = silenceSkip,
                        onSilenceSkipChanged = {
                            silenceSkip = it
                            preferences.edit().putBoolean("silence_skip", it).apply()
                        },
                        onScan = scanLibrary,
                        themeMode = themeMode,
                        onThemeModeChanged = {
                            themeMode = it
                            preferences.edit().putString("theme_mode", it.name).apply()
                        },
                        accentIndex = accentIndex,
                        onAccentChanged = {
                            accentIndex = it
                            preferences.edit().putInt("accent_index", it).apply()
                        },
                        language = preferences.getString("language", "en") ?: "en",
                        onLanguageChanged = onLanguageChanged,
                        waveformBar = waveformBar,
                        onWaveformBarChanged = {
                            waveformBar = it
                            preferences.edit().putBoolean("waveform_seekbar", it).apply()
                        },
                        showRemaining = showRemaining,
                        onShowRemainingChanged = {
                            showRemaining = it
                            preferences.edit().putBoolean("show_remaining", it).apply()
                        },
                        fontScaleIndex = fontScaleIndex,
                        onFontScaleChanged = {
                            fontScaleIndex = it
                            preferences.edit().putInt("font_scale_index", it).apply()
                        },
                        keepScreenOn = keepScreenOn,
                        onKeepScreenOnChanged = {
                            keepScreenOn = it
                            preferences.edit().putBoolean("keep_screen_on", it).apply()
                        }
                    )
                }
            }
        }
        if (showBookmarksDialog) {
            BookmarkDialog(
                bookmarks = bookmarks,
                onDismiss = { showBookmarksDialog = false },
                onSeek = { bookmark ->
                    player?.seekTo(bookmark.positionMs)
                    showBookmarksDialog = false
                },
                onDelete = { bookmark ->
                    scope.launch {
                        repository.deleteBookmark(bookmark.id)
                        bookmarks = currentTrack?.let { repository.getBookmarks(it.id) }.orEmpty()
                    }
                }
            )
        }
        if (showQueueDialog) {
            QueueDialog(
                queue = service?.getQueue().orEmpty(),
                currentIndex = player?.currentMediaItemIndex ?: -1,
                onDismiss = { showQueueDialog = false },
                onPlay = { index ->
                    service?.playQueueIndex(index)
                },
                onMoveUp = { index ->
                    if (index > 0) service?.moveQueueItem(index, index - 1)
                },
                onMoveDown = { index ->
                    service?.moveQueueItem(index, index + 1)
                },
                onRemove = { index -> service?.removeQueueItem(index) },
                onClear = { service?.clearQueueKeepCurrent() }
            )
        }
    }
    }
}
