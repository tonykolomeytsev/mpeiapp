package kekmech.ru.feature_bars_sdk_impl

import io.github.tonykolomeytsev.mpeix.sdk.Absence as SdkAbsence
import io.github.tonykolomeytsev.mpeix.sdk.AbsenceId as SdkAbsenceId
import io.github.tonykolomeytsev.mpeix.sdk.Assessment as SdkAssessment
import io.github.tonykolomeytsev.mpeix.sdk.Attendance as SdkAttendance
import io.github.tonykolomeytsev.mpeix.sdk.AttendanceSummary as SdkAttendanceSummary
import io.github.tonykolomeytsev.mpeix.sdk.DisciplineAttendance as SdkDisciplineAttendance
import io.github.tonykolomeytsev.mpeix.sdk.DisciplineId as SdkDisciplineId
import io.github.tonykolomeytsev.mpeix.sdk.LessonKind as SdkLessonKind
import io.github.tonykolomeytsev.mpeix.sdk.SiteDate
import io.github.tonykolomeytsev.mpeix.sdk.SiteTime
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.model.AbsenceId
import kekmech.ru.feature_bars_attendance_api.domain.model.Attendance
import kekmech.ru.feature_bars_attendance_api.domain.model.AttendanceSummary
import kekmech.ru.feature_bars_attendance_api.domain.model.DisciplineAttendance
import kekmech.ru.feature_bars_attendance_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_attendance_api.domain.model.LessonKind
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import java.time.LocalDate
import java.time.LocalTime

internal class AttendanceSdkMapperTest : StringSpec({

    "AttendanceSummary maps disciplines with attendance-owned DisciplineId, assessmentTitle, and total counts" {
        val sdkSummary = SdkAttendanceSummary(
            disciplines = listOf(
                SdkDisciplineAttendance(
                    id = SdkDisciplineId("d-1"),
                    title = "Электроника (зачёт с оценкой)",
                    name = "Электроника",
                    assessment = SdkAssessment.GradedCredit("зачёт с оценкой"),
                    attendance = SdkAttendance(lessons = 32, excused = 2, unexcused = 4),
                ),
            ),
            total = SdkAttendance(lessons = 192, excused = 10, unexcused = 6),
        )

        val mapped = sdkSummary.toDomain()

        mapped shouldBe AttendanceSummary(
            disciplines = listOf(
                DisciplineAttendance(
                    id = DisciplineId("d-1"),
                    title = "Электроника (зачёт с оценкой)",
                    name = "Электроника",
                    assessmentTitle = "зачёт с оценкой",
                    attendance = Attendance(lessons = 32, excused = 2, unexcused = 4),
                ),
            ),
            total = Attendance(lessons = 192, excused = 10, unexcused = 6),
        )
        mapped.total.totalMissed shouldBe 16
        mapped.total.attended shouldBe 176
    }

    "Absence maps valid dates and times to java.time and preserves rawDate for invalid calendar dates" {
        val valid = SdkAbsence(
            id = SdkAbsenceId("abs-1"),
            title = "02.11.26, 1 пара, лекция, ТАУ",
            date = SiteDate(2026, 4, 10),
            classesNumber = 1,
            start = SiteTime(9, 20),
            end = SiteTime(10, 55),
            kind = SdkLessonKind.Lecture("лекция"),
            teacher = "Васильев А.А.",
            disciplineId = SdkDisciplineId("d-tau"),
            disciplineName = "ТАУ",
            isExcused = false,
        ).toDomain()

        valid shouldBe Absence(
            id = AbsenceId("abs-1"),
            title = "02.11.26, 1 пара, лекция, ТАУ",
            date = LocalDate.of(2026, 4, 10),
            rawDate = "10.04.2026",
            classesNumber = 1,
            start = LocalTime.of(9, 20),
            end = LocalTime.of(10, 55),
            kind = LessonKind.Lecture("лекция"),
            teacher = "Васильев А.А.",
            disciplineId = DisciplineId("d-tau"),
            disciplineName = "ТАУ",
            isExcused = false,
        )

        val invalidDateAndTime = SdkAbsence(
            id = SdkAbsenceId("abs-2"),
            title = "Bad date",
            date = SiteDate(2026, 2, 30),
            classesNumber = null,
            start = SiteTime(25, 0),
            end = null,
            kind = SdkLessonKind.Unknown("семинар"),
            teacher = null,
            disciplineId = SdkDisciplineId("d-2"),
            disciplineName = "Физика",
            isExcused = true,
        ).toDomain()

        invalidDateAndTime.date.shouldBeNull()
        invalidDateAndTime.rawDate shouldBe "30.02.2026"
        invalidDateAndTime.start.shouldBeNull()
        invalidDateAndTime.end.shouldBeNull()
        invalidDateAndTime.isExcused shouldBe true
    }

    "All LessonKind variants map to their domain counterparts" {
        SdkLessonKind.Lecture("лекция").toDomain() shouldBe LessonKind.Lecture("лекция")
        SdkLessonKind.Practice("практическое занятие").toDomain() shouldBe
            LessonKind.Practice("практическое занятие")
        SdkLessonKind.Lab("лабораторная работа").toDomain() shouldBe LessonKind.Lab("лабораторная работа")
        SdkLessonKind.Consultation("консультация").toDomain() shouldBe LessonKind.Consultation("консультация")
        SdkLessonKind.Unknown("другое").toDomain() shouldBe LessonKind.Unknown("другое")
    }
})
