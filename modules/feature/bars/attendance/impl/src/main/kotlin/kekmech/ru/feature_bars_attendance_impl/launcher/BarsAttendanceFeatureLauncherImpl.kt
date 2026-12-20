package kekmech.ru.feature_bars_attendance_impl.launcher

import kekmech.ru.feature_bars_attendance_api.BarsAttendanceFeatureLauncher
import kekmech.ru.feature_bars_attendance_impl.navigation.BarsAttendanceScreenKey
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_navigation.AddScreenForward
import kekmech.ru.lib_navigation.Router

internal class BarsAttendanceFeatureLauncherImpl(
    private val router: Router,
) : BarsAttendanceFeatureLauncher {

    override fun launchAttendance(semesterId: SemesterId) {
        router.executeCommand(AddScreenForward(BarsAttendanceScreenKey(semesterId.value)))
    }
}
