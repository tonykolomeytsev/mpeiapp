package kekmech.ru.feature_bars_impl.navigation

import kekmech.ru.lib_navigation.ScreenKey
import kotlinx.parcelize.Parcelize

/**
 * Details of one discipline of a semester. [disciplineId] is `DisciplineId.value` and [semesterId] is
 * `SemesterId.value`: stable across refreshes, so the sheet keeps showing the same discipline when the list changes.
 */
@Parcelize
internal data class BarsDetailsScreenKey(
    val disciplineId: String,
    val semesterId: String,
) : ScreenKey

/**
 * Attendance of one semester: per discipline and the list of absences. [semesterId] is `SemesterId.value` of the
 * semester the brief on the main screen showed, so both screens describe the same semester.
 */
@Parcelize
internal data class BarsAttendanceScreenKey(val semesterId: String) : ScreenKey
