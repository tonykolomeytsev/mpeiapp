package kekmech.ru.feature_bars_auth_api.domain.model

/** Student profile of a single subaccount. */
public data class BarsProfile(
    val id: BarsProfileId,
    val fullName: String,
    val lastName: String?,
    val firstName: String?,
    val middleName: String?,
    val group: String?,
    val educationLevel: String?,
) {
    /** "Иван Иванов" — first and last name without patronymic. */
    public val shortName: String
        get() = listOfNotNull(firstName, lastName)
            .joinToString(" ")
            .ifEmpty { formatFirstLastName(fullName) }
}
