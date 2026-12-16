package kekmech.ru.feature_bars_impl.presentation.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.icon.Update
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kekmech.ru.res_strings.R.plurals as Plurals
import kekmech.ru.res_strings.R.string as Strings

private val RefreshInterval = 30.seconds
private val JustNowLimit = 1.minutes
private val MinutesLimit = 1.hours
private val HoursLimit = 6.hours

private const val TODAY_DAYS_AGO = 0L
private const val YESTERDAY_DAYS_AGO = 1L
private const val DAY_BEFORE_YESTERDAY_DAYS_AGO = 2L

private const val TIME_PATTERN = "HH:mm"
private const val SAME_YEAR_DATE_PATTERN = "d MMMM, HH:mm"
private const val OTHER_YEAR_DATE_PATTERN = "d MMMM yyyy, HH:mm"

@Immutable
internal sealed interface UpdatedAtLabel {
    data object JustNow : UpdatedAtLabel
    data class MinutesAgo(val minutes: Int) : UpdatedAtLabel
    data class HoursAgo(val hours: Int) : UpdatedAtLabel
    data class Today(val time: String) : UpdatedAtLabel
    data class Yesterday(val time: String) : UpdatedAtLabel
    data class DayBeforeYesterday(val time: String) : UpdatedAtLabel
    data class Date(val formatted: String) : UpdatedAtLabel
}

/**
 * When the data on screen was downloaded from the site: relative for recent updates
 * ("Обновлено только что", "Обновлено 5 минут назад", "Обновлено сегодня в 14:35"),
 * falling back to "Обновлено 26 ноября, 14:35" for older dates.
 * Shown even when everything is fine, so that without internet the student can tell how old the data is.
 */
@Composable
internal fun UpdatedAtCaption(
    updatedAt: Instant,
    modifier: Modifier = Modifier,
) {
    var now by remember(updatedAt) { mutableStateOf(Clock.System.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(updatedAt, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = Clock.System.now()
                delay(RefreshInterval)
            }
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val zoneId = ZoneId.systemDefault()
    val label = remember(updatedAt, now, locale, zoneId) {
        resolveUpdatedAtLabel(updatedAt, now, locale, zoneId)
    }
    UpdatedAtCaption(label = label, modifier = modifier)
}

@Composable
private fun UpdatedAtCaption(
    label: UpdatedAtLabel,
    modifier: Modifier = Modifier,
) {
    // Looks like the time prediction on the dashboard
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Update,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MpeixTheme.palette.onSurface,
        )
        Text(
            text = updatedAtText(label),
            modifier = Modifier.padding(start = 8.dp),
            style = MpeixTheme.typography.titleSmall,
            color = MpeixTheme.palette.onSurface,
        )
    }
}

@Composable
private fun updatedAtText(label: UpdatedAtLabel): String =
    when (label) {
        UpdatedAtLabel.JustNow -> stringResource(Strings.bars_updated_at_just_now)
        is UpdatedAtLabel.MinutesAgo -> if (label.minutes == 1) {
            stringResource(Strings.bars_updated_at_minute_ago)
        } else {
            pluralStringResource(Plurals.bars_updated_at_minutes_ago, label.minutes, label.minutes)
        }

        is UpdatedAtLabel.HoursAgo -> if (label.hours == 1) {
            stringResource(Strings.bars_updated_at_hour_ago)
        } else {
            pluralStringResource(Plurals.bars_updated_at_hours_ago, label.hours, label.hours)
        }

        is UpdatedAtLabel.Today -> stringResource(Strings.bars_updated_at_today, label.time)
        is UpdatedAtLabel.Yesterday -> stringResource(Strings.bars_updated_at_yesterday, label.time)
        is UpdatedAtLabel.DayBeforeYesterday ->
            stringResource(Strings.bars_updated_at_day_before_yesterday, label.time)

        is UpdatedAtLabel.Date -> stringResource(Strings.bars_updated_at, label.formatted)
    }

/**
 * Classifies how [updatedAt] should be displayed relative to [now] in [zoneId]:
 * - [0, 1 min) -> [UpdatedAtLabel.JustNow]
 * - [1 min, 1 h) -> [UpdatedAtLabel.MinutesAgo] (1..59, floored)
 * - [1 h, 6 h) -> [UpdatedAtLabel.HoursAgo] (1..5, floored; takes precedence over midnight)
 * - >= 6 h on today / yesterday / day before yesterday -> [UpdatedAtLabel.Today] / [Yesterday] / [DayBeforeYesterday]
 * - older (or in the future due to clock skew) -> [UpdatedAtLabel.Date] ("26 ноября, 14:35", with year if different)
 */
internal fun resolveUpdatedAtLabel(
    updatedAt: Instant,
    now: Instant,
    locale: Locale,
    zoneId: ZoneId = ZoneId.systemDefault(),
): UpdatedAtLabel {
    val elapsed = now - updatedAt
    val updatedDateTime = updatedAt.toZonedDateTime(zoneId)
    val nowDateTime = now.toZonedDateTime(zoneId)
    val daysAgo = ChronoUnit.DAYS.between(updatedDateTime.toLocalDate(), nowDateTime.toLocalDate())
    return when {
        elapsed < Duration.ZERO -> UpdatedAtLabel.Date(formatDate(updatedDateTime, nowDateTime.year, locale))
        elapsed < JustNowLimit -> UpdatedAtLabel.JustNow
        elapsed < MinutesLimit -> UpdatedAtLabel.MinutesAgo(elapsed.inWholeMinutes.toInt())
        elapsed < HoursLimit -> UpdatedAtLabel.HoursAgo(elapsed.inWholeHours.toInt())
        daysAgo == TODAY_DAYS_AGO -> UpdatedAtLabel.Today(updatedDateTime.formatTime(locale))
        daysAgo == YESTERDAY_DAYS_AGO -> UpdatedAtLabel.Yesterday(updatedDateTime.formatTime(locale))
        daysAgo == DAY_BEFORE_YESTERDAY_DAYS_AGO ->
            UpdatedAtLabel.DayBeforeYesterday(updatedDateTime.formatTime(locale))

        else -> UpdatedAtLabel.Date(formatDate(updatedDateTime, nowDateTime.year, locale))
    }
}

/** "26 ноября, 14:35" like the saved schedule banner, with the year only when it is not the current one. */
private fun formatDate(
    dateTime: ZonedDateTime,
    currentYear: Int,
    locale: Locale,
): String {
    val pattern = if (dateTime.year == currentYear) SAME_YEAR_DATE_PATTERN else OTHER_YEAR_DATE_PATTERN
    return dateTime.format(DateTimeFormatter.ofPattern(pattern, locale))
}

private fun ZonedDateTime.formatTime(locale: Locale): String =
    format(DateTimeFormatter.ofPattern(TIME_PATTERN, locale))

private fun Instant.toZonedDateTime(zoneId: ZoneId): ZonedDateTime =
    java.time.Instant.ofEpochMilli(toEpochMilliseconds()).atZone(zoneId)

/** The older of the times: the data on screen is at least this fresh. Null when nothing is loaded yet. */
internal fun olderOf(vararg updatedAt: Instant?): Instant? = updatedAt.filterNotNull().minOrNull()

private val PreviewLabels = listOf(
    UpdatedAtLabel.JustNow,
    UpdatedAtLabel.MinutesAgo(1),
    UpdatedAtLabel.MinutesAgo(2),
    UpdatedAtLabel.MinutesAgo(5),
    UpdatedAtLabel.MinutesAgo(21),
    UpdatedAtLabel.HoursAgo(1),
    UpdatedAtLabel.HoursAgo(2),
    UpdatedAtLabel.HoursAgo(5),
    UpdatedAtLabel.Today("08:30"),
    UpdatedAtLabel.Yesterday("21:15"),
    UpdatedAtLabel.DayBeforeYesterday("14:35"),
    UpdatedAtLabel.Date("26 ноября, 14:35"),
)

@PreviewLightDark
@Composable
private fun UpdatedAtCaptionPreview() {
    MpeixTheme {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreviewLabels.forEach { label ->
                UpdatedAtCaption(label = label)
            }
        }
    }
}
