package kekmech.ru.feature_bars_study_api.domain.model

/**
 * Stable identifier of a discipline within the Study (curriculum & grades) bounded context.
 * Intentionally distinct from Attendance's discipline identifier.
 */
@JvmInline
public value class DisciplineId(public val value: String)
