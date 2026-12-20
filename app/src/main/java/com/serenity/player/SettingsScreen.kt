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
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector


private data class SettingEntry(val page: SettingsPage, val titleRes: Int, val summaryRes: Int)

private val settingEntries = listOf(
    SettingEntry(SettingsPage.APPEARANCE, R.string.appearance, R.string.settings_appearance_summary),
    SettingEntry(SettingsPage.APPEARANCE, R.string.accent_color, R.string.settings_appearance_summary),
    SettingEntry(SettingsPage.APPEARANCE, R.string.language, R.string.settings_appearance_summary),
    SettingEntry(SettingsPage.APPEARANCE, R.string.text_size, R.string.text_size_summary),
    SettingEntry(SettingsPage.PLAYER, R.string.waveform_seekbar, R.string.waveform_seekbar_summary),
    SettingEntry(SettingsPage.PLAYER, R.string.show_remaining_time, R.string.show_remaining_time_summary),
    SettingEntry(SettingsPage.PLAYER, R.string.keep_screen_on, R.string.keep_screen_on_summary),
    SettingEntry(SettingsPage.PLAYBACK, R.string.skip_silence, R.string.skip_silence_summary),
    SettingEntry(SettingsPage.LIBRARY, R.string.rescan_library, R.string.settings_library_summary),
    SettingEntry(SettingsPage.ABOUT, R.string.settings_about, R.string.settings_about_summary)
)

@Composable
internal fun SettingsScreen(
    silenceSkip: Boolean,
    onSilenceSkipChanged: (Boolean) -> Unit,
    onScan: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    accentIndex: Int,
    onAccentChanged: (Int) -> Unit,
    language: String,
    onLanguageChanged: (String) -> Unit,
    waveformBar: Boolean,
    onWaveformBarChanged: (Boolean) -> Unit,
    showRemaining: Boolean,
    onShowRemainingChanged: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    fontScaleIndex: Int,
    onFontScaleChanged: (Int) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.HOME) }
    var query by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = page != SettingsPage.HOME) { page = SettingsPage.HOME }
    val context = LocalContext.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (page == SettingsPage.HOME) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text(stringResource(R.string.search_settings)) },
                singleLine = true
            )
            if (query.isBlank()) {
                SettingsCard(Icons.Default.Palette, stringResource(R.string.appearance), stringResource(R.string.settings_appearance_summary)) { page = SettingsPage.APPEARANCE }
                SettingsCard(Icons.Default.GraphicEq, stringResource(R.string.settings_player), stringResource(R.string.settings_player_summary)) { page = SettingsPage.PLAYER }
                SettingsCard(Icons.Default.Tune, stringResource(R.string.playback), stringResource(R.string.settings_playback_summary)) { page = SettingsPage.PLAYBACK }
                SettingsCard(Icons.Default.LibraryMusic, stringResource(R.string.settings_library), stringResource(R.string.settings_library_summary)) { page = SettingsPage.LIBRARY }
                SettingsCard(Icons.Default.Info, stringResource(R.string.settings_about), stringResource(R.string.settings_about_summary)) { page = SettingsPage.ABOUT }
            } else {
                val matches = settingEntries.filter { entry ->
                    context.getString(entry.titleRes).contains(query, ignoreCase = true) ||
                        context.getString(entry.summaryRes).contains(query, ignoreCase = true)
                }
                if (matches.isEmpty()) {
                    Text(stringResource(R.string.settings_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                matches.forEach { entry ->
                    SettingsCard(null, stringResource(entry.titleRes), stringResource(entry.summaryRes)) {
                        query = ""
                        page = entry.page
                    }
                }
            }
        } else {
            val pageTitle = when (page) {
                SettingsPage.APPEARANCE -> R.string.appearance
                SettingsPage.PLAYER -> R.string.settings_player
                SettingsPage.PLAYBACK -> R.string.playback
                SettingsPage.LIBRARY -> R.string.settings_library
                SettingsPage.ABOUT -> R.string.settings_about
                SettingsPage.HOME -> R.string.settings
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { page = SettingsPage.HOME }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                }
                Text(stringResource(pageTitle), style = MaterialTheme.typography.titleLarge)
            }
            when (page) {
                SettingsPage.HOME -> Unit
                SettingsPage.APPEARANCE -> {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                label = {
                                    Text(stringResource(when (mode) {
                                        ThemeMode.SYSTEM -> R.string.theme_system
                                        ThemeMode.DARK -> R.string.theme_dark
                                        ThemeMode.LIGHT -> R.string.theme_light
                                        ThemeMode.AMOLED -> R.string.theme_amoled
                                        ThemeMode.DYNAMIC -> R.string.theme_dynamic
                                    }))
                                }
                            )
                        }
                    }
                    Text(stringResource(R.string.accent_color), style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = accentIndex == -1,
                                onClick = { onAccentChanged(-1) },
                                label = { Text(stringResource(R.string.accent_default)) }
                            )
                        }
                        itemsIndexed(accentColors) { index, color ->
                            FilterChip(
                                selected = accentIndex == index,
                                onClick = { onAccentChanged(index) },
                                label = { Text("●") },
                                leadingIcon = {
                                    Icon(Icons.Default.Favorite, contentDescription = null, tint = color)
                                }
                            )
                        }
                    }
                    Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == "en",
                            onClick = { onLanguageChanged("en") },
                            label = { Text(stringResource(R.string.language_english)) }
                        )
                        FilterChip(
                            selected = language == "ar",
                            onClick = { onLanguageChanged("ar") },
                            label = { Text(stringResource(R.string.language_arabic)) }
                        )
                    }
                    Text(stringResource(R.string.text_size), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.text_size_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            R.string.text_size_small,
                            R.string.text_size_default,
                            R.string.text_size_large,
                            R.string.text_size_xlarge
                        ).forEachIndexed { index, labelRes ->
                            FilterChip(
                                selected = fontScaleIndex == index,
                                onClick = { onFontScaleChanged(index) },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }
                }
                SettingsPage.PLAYER -> {
                    SettingSwitchRow(
                        stringResource(R.string.waveform_seekbar),
                        stringResource(R.string.waveform_seekbar_summary),
                        waveformBar,
                        onWaveformBarChanged
                    )
                    SettingSwitchRow(
                        stringResource(R.string.show_remaining_time),
                        stringResource(R.string.show_remaining_time_summary),
                        showRemaining,
                        onShowRemainingChanged
                    )
                    SettingSwitchRow(
                        stringResource(R.string.keep_screen_on),
                        stringResource(R.string.keep_screen_on_summary),
                        keepScreenOn,
                        onKeepScreenOnChanged
                    )
                }
                SettingsPage.PLAYBACK -> {
                    SettingSwitchRow(
                        stringResource(R.string.skip_silence),
                        stringResource(R.string.skip_silence_summary),
                        silenceSkip,
                        onSilenceSkipChanged
                    )
                }
                SettingsPage.LIBRARY -> {
                    Text(
                        stringResource(R.string.settings_library_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onScan) { Text(stringResource(R.string.rescan_library)) }
                }
                SettingsPage.ABOUT -> {
                    Text(stringResource(R.string.about_version), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(icon: ImageVector?, title: String, summary: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
