package kekmech.ru.feature_bars_sdk_impl.data.mapper

import io.github.tonykolomeytsev.mpeix.sdk.Absence as SdkAbsence
import io.github.tonykolomeytsev.mpeix.sdk.AbsenceId as SdkAbsenceId
import io.github.tonykolomeytsev.mpeix.sdk.Attendance as SdkAttendance
import io.github.tonykolomeytsev.mpeix.sdk.AttendanceSummary as SdkAttendanceSummary
import io.github.tonykolomeytsev.mpeix.sdk.DisciplineAttendance as SdkDisciplineAttendance
import io.github.tonykolomeytsev.mpeix.sdk.DisciplineId as SdkDisciplineId
import io.github.tonykolomeytsev.mpeix.sdk.LessonKind as SdkLessonKind
import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.model.AbsenceId
import kekmech.ru.feature_bars_attendance_api.domain.model.Attendance
import kekmech.ru.feature_bars_attendance_api.domain.model.AttendanceSummary
import kekmech.ru.feature_bars_attendance_api.domain.model.DisciplineAttendance
import kekmech.ru.feature_bars_attendance_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_attendance_api.domain.model.LessonKind

internal fun SdkDisciplineId.toAttendanceDisciplineId(): DisciplineId = DisciplineId(value)

internal fun SdkAbsenceId.toDomain(): AbsenceId = AbsenceId(value)

internal fun SdkAttendance.toDomain(): Attendance =
    Attendance(
        lessons = lessons,
        excused = excused,
        unexcused = unexcused,
    )

internal fun SdkDisciplineAttendance.toDomain(): DisciplineAttendance =
    DisciplineAttendance(
        id = id.toAttendanceDisciplineId(),
        title = title,
        name = name,
        assessmentTitle = assessment.raw,
        attendance = attendance.toDomain(),
    )

internal fun SdkAttendanceSummary.toDomain(): AttendanceSummary =
    AttendanceSummary(
        disciplines = disciplines.map(SdkDisciplineAttendance::toDomain),
        total = total.toDomain(),
    )

internal fun SdkLessonKind.toDomain(): LessonKind =
    when (this) {
        is SdkLessonKind.Lecture -> LessonKind.Lecture(raw)
        is SdkLessonKind.Practice -> LessonKind.Practice(raw)
        is SdkLessonKind.Lab -> LessonKind.Lab(raw)
        is SdkLessonKind.Consultation -> LessonKind.Consultation(raw)
        is SdkLessonKind.Unknown -> LessonKind.Unknown(raw)
    }

internal fun SdkAbsence.toDomain(): Absence =
    Absence(
        id = id.toDomain(),
        title = title,
        date = date.toLocalDateOrNull(),
        rawDate = date.formatRawDate(),
        classesNumber = classesNumber,
        start = start?.toLocalTimeOrNull(),
        end = end?.toLocalTimeOrNull(),
        kind = kind.toDomain(),
        teacher = teacher,
        disciplineId = disciplineId.toAttendanceDisciplineId(),
        disciplineName = disciplineName,
        isExcused = isExcused,
    )
