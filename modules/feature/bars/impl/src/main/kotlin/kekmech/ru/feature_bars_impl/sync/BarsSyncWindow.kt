package kekmech.ru.feature_bars_impl.sync

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * When the BARS refresh runs: twice a day, at a random moment of the morning (08:00..13:00) and evening
 * (18:00..23:00) Moscow time, when students open the site themselves. The 5-hour gap keeps consecutive runs
 * apart, and every device picks a new moment each time so the site sees neither a pattern nor a spike.
 */
internal object BarsSyncWindow {

    private val MoscowZone: ZoneId = ZoneId.of("Europe/Moscow")
    private val WindowStarts: List<LocalTime> = listOf(LocalTime.of(8, 0), LocalTime.of(18, 0))

    /** 08:00..13:00 and 18:00..23:00 */
    private val Length: Duration = Duration.ofHours(5)

    /**
     * A random moment of the next window that hasn't started yet: today's morning before 08:00, today's evening
     * between 08:00 and 18:00, otherwise tomorrow's morning. So a run delayed past its window or past midnight
     * still moves on to the next upcoming window without skipping a day.
     */
    fun nextRun(now: ZonedDateTime, random: Random = Random.Default): Instant {
        val moscowNow = now.withZoneSameInstant(MoscowZone)
        val today = moscowNow.toLocalDate()
        val start = WindowStarts
            .map { today.atTime(it).atZone(MoscowZone) }
            .firstOrNull { moscowNow.isBefore(it) }
            ?: today.plusDays(1).atTime(WindowStarts.first()).atZone(MoscowZone)
        return start.toInstant().plusSeconds(random.nextLong(Length.seconds))
    }
}
