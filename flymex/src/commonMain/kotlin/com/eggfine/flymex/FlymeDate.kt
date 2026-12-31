package com.eggfine.flymex

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest

/** A day of the calendar. The [month] and the [day] count from 1. */
@Immutable
data class FlymeDate(val year: Int, val month: Int, val day: Int) : Comparable<FlymeDate> {
    init { require(month in 1..12 && day in 1..daysIn(year, month)) { "There is no $year-$month-$day" } }

    override fun compareTo(other: FlymeDate) = compareValuesBy(this, other, FlymeDate::year, FlymeDate::month, FlymeDate::day)
}

/**
 * DatePicker2 of Flyme in a panel: wheels for year, month and day, in this order in every language. The days follow the month
 * and the year, and only what lies from [min] to [max] can be chosen. [shown] writes the date into the title as the wheels
 * come to rest, instead of [title]. [onTick] follows each step of a wheel, for an app that wants a sound there.
 */
@Composable
fun FlymeDateSheet(
    show: Boolean, title: String, date: FlymeDate, onDismiss: () -> Unit, min: FlymeDate = FlymeDate(1900, 1, 1),
    max: FlymeDate = FlymeDate(2099, 12, 31), shown: ((FlymeDate) -> String)? = null, onTick: () -> Unit = {}, onConfirm: (FlymeDate) -> Unit
) {
    val limits = remember(min, max) { DateLimits(min, max) }
    var live by remember { mutableStateOf<FlymeDate?>(null) }
    FlymeSheet(show, shown?.invoke(live ?: limits.fit(date.year, date.month, date.day)) ?: title, onDismiss, gap = 24.dp, toasts = true) {
        var at by rememberSaveable(stateSaver = DateSaver) { mutableStateOf(limits.fit(date.year, date.month, date.day)) }
        SideEffect { live = at }
        DisposableEffect(Unit) { onDispose { live = null } }
        val months = limits.months(at.year)
        val days = limits.days(at.year, at.month)
        val year = rememberWheel(min.year..max.year, at.year, round = max.year - min.year >= 4)
        val month = rememberWheel(months, at.month, round = months.last - months.first == 11)
        val day = rememberWheel(days, at.day, round = days.last - days.first == daysIn(at.year, at.month) - 1)
        Resting(year) { at = limits.fit(it, at.month, at.day) }
        Resting(month) { at = limits.fit(at.year, it, at.day) }
        Resting(day) { at = limits.fit(at.year, at.month, it) }
        val texts = LocalFlymeTexts.current
        BoxWithConstraints(Modifier.weight(1f, fill = false).align(Alignment.CenterHorizontally).clipToBounds()) {
            // 300 dp in all, a little less on a very narrow screen
            val fit = (maxWidth / 300.dp).coerceAtMost(1f)
            Row {
                Wheel(year, texts.year, onTick, 120.dp * fit, 36.dp)
                Wheel(month, texts.month, onTick, 90.dp * fit)
                Wheel(day, texts.day, onTick, 90.dp * fit)
            }
        }
        // One of them may still be turning
        FlymeAnswers(20.dp, onDismiss) { onConfirm(limits.fit(year.value, month.value, day.value)) }
    }
}

/** The other wheels follow once this one stands still. What only passes by does not take a day from them. */
@Composable
private fun Resting(wheel: WheelState, then: (Int) -> Unit) {
    val follow by rememberUpdatedState(then)
    LaunchedEffect(wheel) {
        snapshotFlow { if (wheel.list.isScrollInProgress) null else wheel.value }.collectLatest {
            if (it == null) return@collectLatest
            // Between the finger and the last turn it stands for a moment
            withFrameNanos {}
            follow(it)
        }
    }
}

private val DateSaver = listSaver<FlymeDate, Int>({ listOf(it.year, it.month, it.day) }) { FlymeDate(it[0], it[1], it[2]) }

internal fun daysIn(year: Int, month: Int) = when (month) {
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** What can be chosen from [min] to [max]. */
internal class DateLimits(private val min: FlymeDate, private val max: FlymeDate) {
    init { require(min <= max) { "$min is after $max" } }

    fun months(year: Int) = (if (year == min.year) min.month else 1)..(if (year == max.year) max.month else 12)

    fun days(year: Int, month: Int) = (if (year == min.year && month == min.month) min.day else 1)..
        (if (year == max.year && month == max.month) max.day else daysIn(year, month))

    /** The nearest one: first the year has to fit, then the month and then the day. */
    fun fit(year: Int, month: Int, day: Int): FlymeDate {
        val y = year.coerceIn(min.year, max.year)
        val m = month.coerceIn(months(y))
        return FlymeDate(y, m, day.coerceIn(days(y, m)))
    }
}
