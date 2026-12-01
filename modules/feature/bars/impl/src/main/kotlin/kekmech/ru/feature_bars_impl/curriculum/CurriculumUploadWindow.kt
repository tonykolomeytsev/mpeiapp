package kekmech.ru.feature_bars_impl.curriculum

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * When the curriculum upload runs: once a night, at a random moment of 00:00..02:00 Moscow time, after the day's
 * refreshes. Every device picks a new moment every night, so the backend sees no spike.
 */
internal object CurriculumUploadWindow {

    private val MoscowZone: ZoneId = ZoneId.of("Europe/Moscow")

    /** From 00:00 */
    private val Length: Duration = Duration.ofHours(2)

    /**
     * A random moment of the next night's window. A run that takes place inside the window plans the next night,
     * and so does one delayed past it.
     */
    fun nextRun(now: ZonedDateTime, random: Random = Random.Default): Instant {
        val start = now.withZoneSameInstant(MoscowZone).toLocalDate().plusDays(1).atStartOfDay(MoscowZone)
        return start.toInstant().plusSeconds(random.nextLong(Length.seconds))
    }
}
