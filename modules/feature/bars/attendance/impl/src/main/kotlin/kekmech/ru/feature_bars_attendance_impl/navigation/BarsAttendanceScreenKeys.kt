package kekmech.ru.feature_bars_attendance_impl.navigation

import kekmech.ru.lib_navigation.ScreenKey
import kotlinx.parcelize.Parcelize

/**
 * Attendance of one semester: per discipline and the list of absences. [semesterId] is `SemesterId.value` of the
 * semester the brief on the main screen showed, so both screens describe the same semester.
 */
@Parcelize
internal data class BarsAttendanceScreenKey(val semesterId: String) : ScreenKey
