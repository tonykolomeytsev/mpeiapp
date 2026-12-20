package kekmech.ru.feature_bars_auth_api.domain.model

/** Stable, opaque identifier of a BARS account. Survives re-logins of the same username. */
@JvmInline
public value class BarsAccountId(public val value: String)

/** Stable, opaque identifier of a student subaccount (one per education step). */
@JvmInline
public value class BarsSubaccountId(public val value: String)

/**
 * Active student profile identity: identifies an account and one of its subaccounts.
 * Independent from the site session lifecycle so cached data stays reachable after expiration.
 */
public data class BarsProfileId(
    val accountId: BarsAccountId,
    val subaccountId: BarsSubaccountId,
)
