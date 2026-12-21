package com.serenity.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.android.exoplayer2.Player
import com.serenity.player.data.MediaEntity
import com.serenity.player.ui.WaveformSeekBar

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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (track.artworkUri != null) {
                    AsyncImage(
                        model = track.artworkUri,
                        contentDescription = stringResource(R.string.album_artwork),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Album, contentDescription = null)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.displayArtist.ifBlank { stringResource(R.string.unknown_artist) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onToggle),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.play_pause),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            if (duration > 0f) {
                Spacer(Modifier.height(6.dp))
                val rawPos = if (seeking) seekPreview else position
                val progress = (rawPos / duration).coerceIn(0f, 1f)
                if (useWaveform) {
                    WaveformSeekBar(
                        seed = track.id,
                        value = rawPos.coerceIn(0f, duration),
                        onValueChange = {
                            seeking = true
                            seekPreview = it
                        },
                        onValueChangeFinished = {
                            onSeek(seekPreview)
                            seeking = false
                        },
                        valueRange = 0f..duration,
                        barCount = 40,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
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
    scaffoldPadding: PaddingValues,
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

    val safeDuration = if (duration > 0f) duration else 0f
    val rawActive = if (seeking) seekPreview else position
    val activePos = rawActive.coerceIn(0f, safeDuration)
    val progressPct = if (safeDuration > 0f) {
        ((activePos / safeDuration) * 100f).toInt().coerceIn(0, 100)
    } else {
        0
    }
    val remainingMs = (safeDuration - activePos).toLong().coerceAtLeast(0L)

    Column(
        Modifier
            .fillMaxSize()
            .padding(scaffoldPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(290.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (track?.artworkUri != null) {
                AsyncImage(
                    model = track.artworkUri,
                    contentDescription = stringResource(R.string.album_artwork),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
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

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = track?.displayTitle ?: stringResource(R.string.nothing_playing),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track?.displayArtist?.ifBlank { stringResource(R.string.unknown_artist) }.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            track?.displayAlbum?.takeIf { it.isNotBlank() }?.let { album ->
                Text(
                    text = album,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (safeDuration > 0f) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (useWaveform) {
                    WaveformSeekBar(
                        seed = track?.id.orEmpty(),
                        value = activePos,
                        onValueChange = {
                            seeking = true
                            seekPreview = it
                        },
                        onValueChangeFinished = {
                            onSeek(seekPreview)
                            seeking = false
                        },
                        valueRange = 0f..safeDuration,
                        barCount = 64,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                    )
                } else {
                    Slider(
                        value = activePos,
                        onValueChange = {
                            seeking = true
                            seekPreview = it
                        },
                        onValueChangeFinished = {
                            onSeek(seekPreview)
                            seeking = false
                        },
                        valueRange = 0f..safeDuration,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTime(activePos.toLong()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$progressPct%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (showRemaining) "-${formatTime(remainingMs)}" else formatTime(safeDuration.toLong()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Surface(
                modifier = Modifier
                    .size(64.dp)
                    .clickable { onSeek((position - 10_000f).coerceAtLeast(0f)) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Replay10,
                        contentDescription = stringResource(R.string.rewind_10),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(96.dp)
                    .clickable(onClick = onToggle),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.play_pause),
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(64.dp)
                    .clickable {
                        onSeek((position + 10_000f).coerceAtMost(if (safeDuration > 0f) safeDuration else Float.MAX_VALUE))
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Forward10,
                        contentDescription = stringResource(R.string.forward_10),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onAddBookmark, enabled = track != null) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = stringResource(R.string.add_bookmark),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onShowBookmarks, enabled = bookmarkCount > 0) {
                    Text(
                        text = bookmarkCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onSpeed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${speed}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                IconButton(onClick = onShowQueue) {
                    Icon(
                        Icons.Default.QueueMusic,
                        contentDescription = stringResource(R.string.queue),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onPrevious,
                leadingIcon = { Icon(Icons.Default.SkipPrevious, contentDescription = null) },
                label = { Text(stringResource(R.string.previous)) }
            )
            AssistChip(
                onClick = onNext,
                leadingIcon = { Icon(Icons.Default.SkipNext, contentDescription = null) },
                label = { Text(stringResource(R.string.next)) }
            )
            AssistChip(
                onClick = onShuffle,
                label = { Text(stringResource(if (shuffle) R.string.shuffle_on else R.string.shuffle)) }
            )
            AssistChip(
                onClick = onRepeat,
                label = {
                    Text(
                        stringResource(
                            when (repeatMode) {
                                Player.REPEAT_MODE_ONE -> R.string.repeat_one
                                Player.REPEAT_MODE_ALL -> R.string.repeat_all
                                else -> R.string.repeat_off
                            }
                        )
                    )
                }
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
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = { onSleepTimer(5 * 60_000L) }, label = { Text(stringResource(R.string.sleep_5)) })
                    AssistChip(onClick = { onSleepTimer(15 * 60_000L) }, label = { Text(stringResource(R.string.sleep_15)) })
                    AssistChip(onClick = { onSleepTimer(30 * 60_000L) }, label = { Text(stringResource(R.string.sleep_30)) })
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = onSleepEndOfTrack, label = { Text(stringResource(R.string.end_of_track)) })
                    AssistChip(onClick = onCancelSleepTimer, label = { Text(stringResource(R.string.cancel_timer)) })
                }
            }
        }

        if (sleepTimerRemainingMs > 0L) {
            Text(
                text = stringResource(R.string.sleep_timer_remaining, formatTime(sleepTimerRemainingMs)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
