package kekmech.ru.lib_cached_data

import java.time.Instant

public val <T : Any, E : Any> CachedData<T, E>.valueOrNull: T?
    get() = (this as? CachedData.Loaded)?.value

public val <T : Any, E : Any> CachedData<T, E>.updatedAtOrNull: Instant?
    get() = (this as? CachedData.Loaded)?.updatedAt

public inline fun <T : Any, R : Any, E : Any> CachedData<T, E>.map(
    transform: (T) -> R,
): CachedData<R, E> =
    when (this) {
        is CachedData.Loading -> this
        is CachedData.Failed -> this
        is CachedData.Loaded -> CachedData.Loaded(
            value = transform(value),
            updatedAt = updatedAt,
            completeness = completeness,
            refresh = refresh,
        )
    }

public inline fun <T : Any, E : Any, F : Any> CachedData<T, E>.mapError(
    transform: (E) -> F,
): CachedData<T, F> =
    when (this) {
        is CachedData.Loading -> this
        is CachedData.Failed -> CachedData.Failed(
            error = transform(error),
            at = at,
        )
        is CachedData.Loaded -> CachedData.Loaded(
            value = value,
            updatedAt = updatedAt,
            completeness = completeness,
            refresh = refresh.mapError(transform),
        )
    }

public val <E : Any> RefreshState<E>.errorOrNull: E?
    get() = (this as? RefreshState.Failed)?.error

public inline fun <E : Any, F : Any> RefreshState<E>.mapError(
    transform: (E) -> F,
): RefreshState<F> =
    when (this) {
        is RefreshState.Idle -> this
        is RefreshState.InProgress -> this
        is RefreshState.Failed -> RefreshState.Failed(
            error = transform(error),
            at = at,
        )
    }

public val <E : Any> RefreshResult<E>.isSuccess: Boolean
    get() = this is RefreshResult.Updated || this is RefreshResult.Kept

public val <E : Any> RefreshResult<E>.errorOrNull: E?
    get() = (this as? RefreshResult.Failed)?.error

public inline fun <E : Any, F : Any> RefreshResult<E>.mapError(
    transform: (E) -> F,
): RefreshResult<F> =
    when (this) {
        is RefreshResult.Updated -> this
        is RefreshResult.Kept -> this
        is RefreshResult.Failed -> RefreshResult.Failed(transform(error))
    }
