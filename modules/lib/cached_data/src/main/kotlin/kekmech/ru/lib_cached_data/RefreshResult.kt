package kekmech.ru.lib_cached_data

/**
 * Outcome of an explicit one-shot refresh operation on a cache-first data source.
 *
 * Kept separate from [CachedData] so callers triggering a refresh (e.g. background sync workers
 * or pull-to-refresh commands) receive a direct typed outcome without re-reading the cache stream.
 */
public sealed interface RefreshResult<out E : Any> {

    /** Fresh data was fetched and stored in cache. */
    public data object Updated : RefreshResult<Nothing>

    /**
     * Fetch finished, but the previously cached snapshot was kept intact
     * (e.g. server returned Not Modified or cache protection rejected a suspicious payload).
     */
    public data object Kept : RefreshResult<Nothing>

    /** Refresh failed with [error]. Any previously cached value remains untouched. */
    public data class Failed<out E : Any>(
        val error: E,
    ) : RefreshResult<E>
}
