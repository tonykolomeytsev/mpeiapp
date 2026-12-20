package kekmech.ru.feature_bars_attendance_api.domain.model

/**
 * Stable identifier of a discipline within the Attendance bounded context.
 * Intentionally distinct from Study's discipline identifier so contexts never
 * assume raw ID equality without explicit matching.
 */
@JvmInline
public value class DisciplineId(public val value: String)
