package com.eggfine.flymex

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity

/** The colours of Flyme 12.7 Settings: its primary blue and the matching surfaces. */
@Immutable
class FlymeColors internal constructor(
    val isDark: Boolean,
    val pageBackground: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val divider: Color
) {
    /** The accent as the ground of something that is on. */
    val activeContainer: Color = accent.copy(.1f)

    companion object {
        val Light = FlymeColors(
            isDark = false, pageBackground = Color(0xFFF5F5F5), cardSurface = Color.White, elevatedSurface = Color(0xFFF1F5F9),
            primaryText = Color.Black, secondaryText = Color(0x993C3C43), accent = Color(0xFF206CFF), divider = Color(0x0D000000)
        )
        val Dark = FlymeColors(
            isDark = true, pageBackground = Color(0xFF0B0B0C), cardSurface = Color(0xFF1C1C1E), elevatedSurface = Color(0xFF292C33),
            primaryText = Color(0xFFEEEEEE), secondaryText = Color(0x73EBEBF5), accent = Color(0xFF1564ED), divider = Color(0x0DFFFFFF)
        )
    }
}

/** Tones of Flyme 12.7 Settings beside its [FlymeColors]. */
@Immutable
class FlymeTones internal constructor(
    val track: Color, val mark: Color, val strong: Color, val onBrand: Color, val pressed: Color,
    val button: Color, val ring: Color, val picker: Color, val pickerDim: Color, val dim: Color,
    val soft: Color, val hint: Color, val offText: Color, val error: Color, val menu: Color,
    val spot: Color
) {
    companion object {
        val Light = FlymeTones(
            track = Color(0x1A8F8F9A), mark = Color(0x404D4D4D), strong = Color(0x664D4D4D), onBrand = Color.White,
            pressed = Color(0x1A767680), button = Color(0x05000000), ring = Color(0xFFD9D9D9), picker = Color.White,
            pickerDim = Color(0x1A000000), dim = Color(0x1A000000),
            soft = Color(0xFFE1ECFE), hint = Color(0x33000000), offText = Color(0x4D000000), error = Color.Red, menu = Color(0xE6000000),
            spot = Color(0x1F767680)
        )
        val Dark = FlymeTones(
            track = Color(0x1F747480), mark = Color(0x4088888C), strong = Color(0x6679797E), onBrand = Color(0xFFEFF6FF),
            pressed = Color(0x24767680), button = Color(0x0A747480), ring = Color(0xFF262626), picker = Color(0xFF17171A),
            pickerDim = Color(0x80000000), dim = Color(0x80000000),
            soft = Color(0xFF172747), hint = Color(0x33EEEEEE), offText = Color(0x4DEEEEEE), error = Color(0xFFE7000C), menu = Color(0xFFEEEEEE),
            spot = Color(0x29767680)
        )
    }
}

/** What the components say by themselves, in the language of the app. */
@Immutable
class FlymeTexts(
    val back: String = "Back",
    /** The menu behind the three dots. */
    val more: String = "More options",
    val ok: String = "OK",
    val cancel: String = "Cancel",
    val reset: String = "Reset",
    val clear: String = "Clear",
    val search: String = "Search",
    val loading: String = "Loading…",
    val nothingFound: String = "Nothing found",
    /** The title of a picker once [Int] things are chosen. */
    val selected: (Int) -> String = { "$it selected" },
    val moveUp: String = "Move up",
    val moveDown: String = "Move down",
    /** Short, as they stand beside the wheels. */
    val hour: String = "h",
    val minute: String = "min",
    val customColor: String = "Custom",
    val hue: String = "Hue",
    val saturation: String = "Saturation",
    val brightness: String = "Brightness",
    val colorCode: String = "Color code",
    /** Below a code that is none, with one that is. */
    val invalidColorCode: (String) -> String = { "Enter 6 or 8 digits, for example $it" },
    val close: String = "Close",
    /** What a dot without a number stands for. */
    val unread: String = "New",
    /** Which page of how many is shown, counted from 1. */
    val pageOf: (page: Int, count: Int) -> String = { page, count -> "Page $page of $count" },
    /** From Monday on, as they stand in narrow marks. */
    val weekdays: List<String> = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"),
    /** From Monday on, as they are read out. */
    val weekdayNames: List<String> = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
    val rating: String = "Rating",
    /** How many stars there are, and out of how many. */
    val stars: (String, Int) -> String = { some, all -> "$some of $all stars" },
    val delete: String = "Delete",
    /** Beside the count of what is chosen: takes everything, or nothing once everything is chosen. */
    val selectAll: String = "All",
    val selectNone: String = "None",
    /** At the end of a text that goes on. */
    val unfold: String = "More",
    /** Short, as they stand beside the wheels. */
    val year: String = "y",
    val month: String = "m",
    val day: String = "d",
    /** Year, month and day, as they are read out. */
    val dateNames: List<String> = listOf("Year", "Month", "Day")
)

val LocalFlymeColors = staticCompositionLocalOf { FlymeColors.Light }
val LocalFlymeTones = staticCompositionLocalOf { FlymeTones.Light }
internal val LocalFlymeTexts = staticCompositionLocalOf { FlymeTexts() }

/** Lets the app mark a row by its title, for example the one that a search has led to. */
internal val LocalFlymeRowModifier = staticCompositionLocalOf<@Composable (title: String) -> Modifier> { { Modifier } }

/** Everything below it looks like Flyme, whatever the colours of the wallpaper are. */
@Composable
fun FlymeTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    texts: FlymeTexts = LocalFlymeTexts.current,
    rowModifier: @Composable (title: String) -> Modifier = LocalFlymeRowModifier.current,
    content: @Composable () -> Unit
) {
    val colors = if (isDark) FlymeColors.Dark else FlymeColors.Light
    val tones = if (isDark) FlymeTones.Dark else FlymeTones.Light
    CompositionLocalProvider(
        LocalFlymeColors provides colors, LocalFlymeTones provides tones, LocalFlymeTexts provides texts,
        LocalFlymeRowModifier provides rowModifier,
        LocalIndication provides remember(tones) { FlymePress(tones.pressed) },
        LocalTextSelectionColors provides remember(colors) { TextSelectionColors(colors.accent, colors.accent.copy(.4f)) },
        LocalOverscrollFactory provides LocalDensity.current.let { remember(it) { FlymeOverscrollFactory(it) } }
    ) { FlymePlatformLook(content) }
}
