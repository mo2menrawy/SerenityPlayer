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

@Composable
internal fun MiniPlayer(
    track: MediaEntity,
    playing: Boolean,
    position: Float,
    duration: Float,
    useWaveform: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onSeek: (Float) -> Unit
) {
    var seeking by remember { mutableStateOf(false) }
    var seekPreview by remember { mutableFloatStateOf(position) }
    LaunchedEffect(position, seeking) {
        if (!seeking) seekPreview = position
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track.artworkUri != null) {
                    AsyncImage(
                        model = track.artworkUri,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        track.displayTitle,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        track.displayArtist.ifBlank { stringResource(R.string.unknown_artist) },
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggle) {
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.play_pause)
                    )
                }
            }
            if (duration > 0) {
                if (useWaveform) {
                    WaveformSeekBar(
                        seed = track.id,
                        value = (if (seeking) seekPreview else position).coerceIn(0f, duration),
                        onValueChange = {
                            seeking = true
                            seekPreview = it
                        },
                        onValueChangeFinished = {
                            onSeek(seekPreview)
                            seeking = false
                        },
                        valueRange = 0f..duration,
                        barCount = 48,
                        modifier = Modifier.fillMaxWidth().height(30.dp)
                    )
                } else {
                    Slider(
                        value = (if (seeking) seekPreview else position).coerceIn(0f, duration),
                        onValueChange = {
                            seeking = true
                            seekPreview = it
                        },
                        onValueChangeFinished = {
                            onSeek(seekPreview)
                            seeking = false
                        },
                        valueRange = 0f..duration,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
internal fun NowPlaying(
    track: MediaEntity?,
    useWaveform: Boolean,
    showRemaining: Boolean,
    playing: Boolean,
    position: Float,
    duration: Float,
    scaffoldPadding: androidx.compose.foundation.layout.PaddingValues,
    onToggle: () -> Unit,
    onSeek: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    shuffle: Boolean,
    onShuffle: () -> Unit,
    repeatMode: Int,
    onRepeat: () -> Unit,
    speed: Float,
    onSpeed: () -> Unit,
    onSleepTimer: (Long) -> Unit,
    onSleepEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    sleepTimerRemainingMs: Long,
    bookmarkCount: Int,
    onAddBookmark: () -> Unit,
    onShowBookmarks: () -> Unit,
    onShowQueue: () -> Unit
) {
    var seeking by remember { mutableStateOf(false) }
    var seekPreview by remember { mutableFloatStateOf(position) }
    LaunchedEffect(position, seeking) {
        if (!seeking) seekPreview = position
    }
    Column(
        Modifier.fillMaxSize()
            .padding(scaffoldPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.88f).height(280.dp),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (track?.artworkUri != null) {
                AsyncImage(
                    model = track.artworkUri,
                    contentDescription = stringResource(R.string.album_artwork),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        modifier = Modifier.size(96.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                track?.displayTitle ?: stringResource(R.string.nothing_playing),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                track?.displayArtist?.ifBlank { stringResource(R.string.unknown_artist) }.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            track?.displayAlbum?.takeIf { it.isNotBlank() }?.let { album ->
                Text(album, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (duration > 0) {
            if (useWaveform) {
                WaveformSeekBar(
                    seed = track?.id.orEmpty(),
                    value = (if (seeking) seekPreview else position).coerceIn(0f, duration),
                    onValueChange = {
                        seeking = true
                        seekPreview = it
                    },
                    onValueChangeFinished = {
                        onSeek(seekPreview)
                        seeking = false
                    },
                    valueRange = 0f..duration,
                    barCount = 64,
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                )
            } else {
                Slider(
                    value = (if (seeking) seekPreview else position).coerceIn(0f, duration),
                    onValueChange = {
                        seeking = true
                        seekPreview = it
                    },
                    onValueChangeFinished = {
                        onSeek(seekPreview)
                        seeking = false
                    },
                    valueRange = 0f..duration,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime((if (seeking) seekPreview else position).toLong()))
                Text(
                    if (showRemaining) "-${formatTime((duration - (if (seeking) seekPreview else position)).toLong())}"
                    else formatTime(duration.toLong())
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = { onSeek((position - 10_000f).coerceAtLeast(0f)) }) {
                Icon(Icons.Default.Replay10, contentDescription = stringResource(R.string.rewind_10))
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.previous))
            }
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(68.dp).background(
                    MaterialTheme.colorScheme.primaryContainer,
                    RoundedCornerShape(34.dp)
                )
            ) {
                Icon(
                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.play_pause),
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.next))
            }
            IconButton(onClick = {
                onSeek((position + 10_000f).coerceAtMost(if (duration > 0) duration else Float.MAX_VALUE))
            }) {
                Icon(Icons.Default.Forward10, contentDescription = stringResource(R.string.forward_10))
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onShuffle,
                label = { Text(stringResource(if (shuffle) R.string.shuffle_on else R.string.shuffle)) }
            )
            AssistChip(
                onClick = onRepeat,
                label = {
                    Text(stringResource(when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.string.repeat_one
                        Player.REPEAT_MODE_ALL -> R.string.repeat_all
                        else -> R.string.repeat_off
                    }))
                }
            )
            AssistChip(onClick = onSpeed, label = { Text("${speed}x") })
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onAddBookmark,
                enabled = track != null,
                label = { Text(stringResource(R.string.add_bookmark)) },
                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) }
            )
            AssistChip(
                onClick = onShowBookmarks,
                enabled = bookmarkCount > 0,
                label = { Text(stringResource(R.string.bookmarks_count, bookmarkCount)) }
            )
            AssistChip(
                onClick = onShowQueue,
                label = { Text(stringResource(R.string.queue)) },
                leadingIcon = { Icon(Icons.Default.QueueMusic, contentDescription = null) }
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.sleep_timer), style = MaterialTheme.typography.titleSmall)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = { onSleepTimer(5 * 60_000L) }, label = { Text(stringResource(R.string.sleep_5)) })
                    AssistChip(onClick = { onSleepTimer(15 * 60_000L) }, label = { Text(stringResource(R.string.sleep_15)) })
                    AssistChip(onClick = { onSleepTimer(30 * 60_000L) }, label = { Text(stringResource(R.string.sleep_30)) })
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = onSleepEndOfTrack, label = { Text(stringResource(R.string.end_of_track)) })
                    AssistChip(onClick = onCancelSleepTimer, label = { Text(stringResource(R.string.cancel_timer)) })
                }
            }
        }
        if (sleepTimerRemainingMs > 0) {
            Text(
                stringResource(R.string.sleep_timer_remaining, formatTime(sleepTimerRemainingMs)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
