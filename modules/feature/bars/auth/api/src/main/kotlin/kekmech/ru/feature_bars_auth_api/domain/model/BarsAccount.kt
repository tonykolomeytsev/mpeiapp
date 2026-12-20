package kekmech.ru.feature_bars_auth_api.domain.model

import java.time.Instant

public data class BarsAccount(
    val id: BarsAccountId,
    val username: String,
    /** Real name from BARS. Null for unfinished accounts: show [username] instead. */
    val displayName: String?,
    val status: BarsAccountStatus,
    val subaccounts: List<BarsSubaccount>,
    val lastSignedInAt: Instant?,
) {
    /** First and last name of the account, or its [username] for unfinished accounts. */
    public val shortName: String
        get() = displayName?.takeIf { it.isNotBlank() }?.let(::formatFirstLastName) ?: username
}

public enum class BarsAccountStatus {
    /** Login was started but never completed. Only [BarsAccount.username] is known. */
    Unfinished,

    /** Last known site session is valid. */
    SignedIn,

    /** The site rejected the session. Cached data remains available. */
    SessionExpired,

    /** The user signed out. Cached data remains available. */
    SignedOut,
}

public data class BarsSubaccount(
    val id: BarsSubaccountId,
    val title: String,
    val group: String?,
    val educationLevel: String?,
)

public sealed interface BarsAuthStatus {
    public data class LoggedIn(val profileId: BarsProfileId) : BarsAuthStatus
    public data object LoginRequired : BarsAuthStatus
}
