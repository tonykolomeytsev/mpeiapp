package kekmech.ru.lib_cached_data

import java.time.Instant

/**
 * Cache-first state of a remotely backed value [T] with typed failure [E].
 *
 * The sealed hierarchy makes illegal states unrepresentable at compile time:
 * - A download timestamp ([Loaded.updatedAt]), completeness ([Loaded.completeness]), and
 *   background refresh state ([Loaded.refresh]) only exist when a cached [Loaded.value] is present.
 * - Both [T] and [E] are non-null (`: Any`), so [Loaded] always carries a real value and
 *   [Failed] always carries a real error.
 */
public sealed interface CachedData<out T : Any, out E : Any> {

    /** No cached value exists yet; initial load is pending or in progress. */
    public data object Loading : CachedData<Nothing, Nothing>

    /**
     * No cached value exists and the initial load failed.
     *
     * [at] distinguishes repeated identical failures in conflated streams (e.g. `StateFlow`)
     * and allows one-off UI notifications to be deduplicated.
     */
    public data class Failed<out E : Any>(
        val error: E,
        val at: Instant,
    ) : CachedData<Nothing, E>

    /**
     * A cached [value] is present and renderable.
     *
     * [refresh] tracks subsequent refresh attempts independently without ever discarding [value].
     * [updatedAt] is nullable only for sources whose snapshot timestamp is genuinely unknown
     * (e.g. pre-populated or stub data), avoiding fabricated timestamps.
     */
    public data class Loaded<out T : Any, out E : Any>(
        val value: T,
        val updatedAt: Instant? = null,
        val completeness: DataCompleteness = DataCompleteness.Complete,
        val refresh: RefreshState<E> = RefreshState.Idle,
    ) : CachedData<T, E> {

        public val isRefreshing: Boolean
            get() = refresh is RefreshState.InProgress

        public val isPartial: Boolean
            get() = completeness == DataCompleteness.Partial
    }
}

/** Whether a cached [CachedData.Loaded] snapshot parsed completely or lost some optional parts. */
public enum class DataCompleteness {
    Complete,
    Partial,
}

/** Background refresh state of an already-loaded [CachedData.Loaded] snapshot. */
public sealed interface RefreshState<out E : Any> {

    public data object Idle : RefreshState<Nothing>

    public data object InProgress : RefreshState<Nothing>

    /**
     * Sticky until the next refresh starts.
     * [at] distinguishes consecutive identical errors in conflated streams.
     */
    public data class Failed<out E : Any>(
        val error: E,
        val at: Instant,
    ) : RefreshState<E>
}
