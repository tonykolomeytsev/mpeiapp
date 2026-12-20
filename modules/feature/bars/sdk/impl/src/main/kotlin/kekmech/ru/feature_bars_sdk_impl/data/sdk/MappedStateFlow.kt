package kekmech.ru.feature_bars_sdk_impl.data.sdk

import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.StateFlow

/**
 * Lightweight zero-coroutine [StateFlow] projection that transforms [source] on demand
 * and deduplicates consecutive equal mapped emissions during collection.
 */
@OptIn(ExperimentalForInheritanceCoroutinesApi::class)
internal class MappedStateFlow<T, R>(
    private val source: StateFlow<T>,
    private val transform: (T) -> R,
) : StateFlow<R> {

    override val value: R
        get() = transform(source.value)

    override val replayCache: List<R>
        get() = listOf(value)

    override suspend fun collect(collector: FlowCollector<R>): Nothing {
        var last: Any? = Unset
        source.collect { raw ->
            val mapped = transform(raw)
            if (last === Unset || last != mapped) {
                last = mapped
                collector.emit(mapped)
            }
        }
    }

    private companion object {
        val Unset = Any()
    }
}
