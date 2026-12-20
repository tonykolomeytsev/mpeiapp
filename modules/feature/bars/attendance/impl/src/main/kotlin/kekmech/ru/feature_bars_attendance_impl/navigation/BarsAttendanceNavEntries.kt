package kekmech.ru.feature_bars_attendance_impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import kekmech.ru.feature_bars_attendance_impl.presentation.screen.attendance.BarsAttendanceEntry
import kekmech.ru.lib_navigation.NavEntries
import kekmech.ru.lib_navigation.ScreenKey

internal class BarsAttendanceNavEntries : NavEntries {

    override fun EntryProviderScope<ScreenKey>.register() {
        entry<BarsAttendanceScreenKey> { BarsAttendanceEntry(it) }
    }
}
