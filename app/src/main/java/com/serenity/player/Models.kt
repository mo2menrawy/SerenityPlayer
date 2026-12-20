package com.serenity.player

import androidx.compose.ui.graphics.Color

internal enum class Screen(val labelRes: Int) {
    HOME(R.string.home),
    LIBRARY(R.string.library),
    PODCASTS(R.string.podcasts),
    SETTINGS(R.string.settings)
}
internal enum class LibraryFilterTab { ALL, FAVORITES, RECENT }
internal enum class LibrarySection { SONGS, ALBUMS, ARTISTS, GENRES }
internal enum class ThemeMode { SYSTEM, DARK, LIGHT, AMOLED, DYNAMIC }
internal val accentColors = listOf(
    Color(0xFFD4B16F), Color(0xFF78B7FF), Color(0xFFEC8FD0),
    Color(0xFFFFC46B), Color(0xFF75D6A4), Color(0xFF5FD5CE), Color(0xFFFF9278)
)
internal enum class SettingsPage { HOME, APPEARANCE, PLAYER, PLAYBACK, LIBRARY, ABOUT }
internal val fontScales = listOf(0.9f, 1f, 1.15f, 1.3f)
