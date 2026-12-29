package kekmech.ru.feature_bars_impl.navigation

import kekmech.ru.lib_navigation.Command
import kekmech.ru.lib_navigation.ScreenKey
import kotlinx.parcelize.Parcelize

/** Known accounts and "Add account". Skipped when there are no accounts yet. */
@Parcelize
internal data object BarsAccountsScreenKey : ScreenKey

/** One login attempt. [accountId] is null for "Add account". */
@Parcelize
internal data class BarsLoginScreenKey(val accountId: String? = null) : ScreenKey

/** Closes the account list and the login screen, whichever of them are open. */
internal class CloseBarsLogin : Command {

    override fun apply(backStack: MutableList<ScreenKey>) {
        backStack.removeAll { it is BarsAccountsScreenKey || it is BarsLoginScreenKey }
    }
}

/**
 * Details of one discipline of a semester. [disciplineId] is `DisciplineId.value` and [semesterId] is
 * `SemesterId.value`: stable across refreshes, so the screen keeps showing the same discipline when the list changes.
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
