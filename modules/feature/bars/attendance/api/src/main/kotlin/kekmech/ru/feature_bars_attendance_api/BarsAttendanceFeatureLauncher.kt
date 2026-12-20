package kekmech.ru.feature_bars_attendance_api

import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId

public interface BarsAttendanceFeatureLauncher {

    public fun launchAttendance(semesterId: SemesterId)
}
