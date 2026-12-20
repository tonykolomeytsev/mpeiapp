package kekmech.ru.feature_bars_error_api.domain.model

public sealed interface BarsError {

    public val diagnosticId: String?

    public data class NoConnection(
        override val diagnosticId: String? = null,
    ) : BarsError

    public data class Timeout(
        override val diagnosticId: String? = null,
    ) : BarsError

    public data class ServiceUnavailable(
        override val diagnosticId: String? = null,
        val httpCode: Int? = null,
    ) : BarsError

    public data class SessionExpired(
        override val diagnosticId: String? = null,
    ) : BarsError

    public data class SignedOut(
        override val diagnosticId: String? = null,
    ) : BarsError

    public data class FormatChanged(
        override val diagnosticId: String? = null,
    ) : BarsError

    /**
     * BARS blocks access to the student cabinet until mandatory questionnaires are completed
     * on the site at [url]. The session remains valid and cached data stays available.
     */
    public data class MandatoryQuestionnaires(
        override val diagnosticId: String? = null,
        val url: String,
        val message: String? = null,
    ) : BarsError

    public data class Unexpected(
        override val diagnosticId: String? = null,
    ) : BarsError

    /** Transient failures where retrying later may succeed (network/timeout/5xx). */
    public val isTransient: Boolean
        get() = this is NoConnection || this is Timeout || this is ServiceUnavailable
}

/**
 * A [BarsError] carried where the presentation layer expects a [Throwable].
 */
public class BarsException(
    public val error: BarsError,
) : RuntimeException(
    buildString {
        append(error::class.simpleName)
        error.diagnosticId?.let { append(" (diagnostic ").append(it).append(')') }
    }
)
