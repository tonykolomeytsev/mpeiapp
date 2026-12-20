package kekmech.ru.feature_bars_sdk_impl

import io.github.tonykolomeytsev.mpeix.sdk.AcademicPerformance as SdkAcademicPerformance
import io.github.tonykolomeytsev.mpeix.sdk.Assessment as SdkAssessment
import io.github.tonykolomeytsev.mpeix.sdk.ControlPoint as SdkControlPoint
import io.github.tonykolomeytsev.mpeix.sdk.ControlWeek as SdkControlWeek
import io.github.tonykolomeytsev.mpeix.sdk.Discipline as SdkDiscipline
import io.github.tonykolomeytsev.mpeix.sdk.DisciplineId as SdkDisciplineId
import io.github.tonykolomeytsev.mpeix.sdk.Grade as SdkGrade
import io.github.tonykolomeytsev.mpeix.sdk.Mark as SdkMark
import io.github.tonykolomeytsev.mpeix.sdk.PreviousAttempt as SdkPreviousAttempt
import io.github.tonykolomeytsev.mpeix.sdk.Semester as SdkSemester
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId as SdkSemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SemesterInfo as SdkSemesterInfo
import io.github.tonykolomeytsev.mpeix.sdk.SemesterSeason as SdkSemesterSeason
import io.github.tonykolomeytsev.mpeix.sdk.Semesters as SdkSemesters
import io.github.tonykolomeytsev.mpeix.sdk.SiteDate
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toSdk
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterInfo
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.feature_bars_semester_api.domain.model.Semesters
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.feature_bars_study_api.domain.model.Assessment
import kekmech.ru.feature_bars_study_api.domain.model.ControlPoint
import kekmech.ru.feature_bars_study_api.domain.model.ControlWeek
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_study_api.domain.model.Grade
import kekmech.ru.feature_bars_study_api.domain.model.Mark
import kekmech.ru.feature_bars_study_api.domain.model.PreviousAttempt
import kekmech.ru.feature_bars_study_api.domain.model.SemesterCurriculum
import java.time.LocalDate

internal class StudySdkMapperTest : StringSpec({

    "Semesters and SemesterId roundtrip and map cleanly to domain" {
        SemesterId("27").toSdk().toDomain() shouldBe SemesterId("27")

        val sdkSemesters = SdkSemesters(
            items = listOf(
                SdkSemesterInfo(SdkSemesterId("27"), "2025/2026, Весенний семестр", "2025/2026", SdkSemesterSeason.Spring),
                SdkSemesterInfo(SdkSemesterId("26"), "2025/2026, Осенний семестр", "2025/2026", SdkSemesterSeason.Autumn),
                SdkSemesterInfo(SdkSemesterId("25"), "Без метаданных", null, null),
            ),
            defaultId = SdkSemesterId("27"),
        )

        sdkSemesters.toDomain() shouldBe Semesters(
            items = listOf(
                SemesterInfo(SemesterId("27"), "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                SemesterInfo(SemesterId("26"), "2025/2026, Осенний семестр", "2025/2026", SemesterSeason.Autumn),
                SemesterInfo(SemesterId("25"), "Без метаданных", null, null),
            ),
            defaultId = SemesterId("27"),
        )
    }

    "AcademicPerformance maps disciplines, control points, marks, and previous attempts to domain" {
        val semesterInfo = SdkSemesterInfo(
            id = SdkSemesterId("27"),
            title = "2025/2026, Весенний семестр",
            academicYear = "2025/2026",
            season = SdkSemesterSeason.Spring,
        )
        val sdkDiscipline = SdkDiscipline(
            id = SdkDisciplineId("d-1"),
            title = "Иностранный язык, Чеботарева О.А., зачёт с оценкой, 2ЗЕ",
            name = "Иностранный язык",
            teacher = "Чеботарева О.А.",
            supervisor = "Сидоров С.С.",
            assessment = SdkAssessment.GradedCredit("зачёт с оценкой"),
            credits = 2,
            deadline = SiteDate(2026, 6, 7),
            controlPoints = listOf(
                SdkControlPoint(
                    number = 1,
                    name = "КМ-1. Тест",
                    weightPercent = 25.0,
                    week = 4,
                    dueFrom = SiteDate(2026, 3, 6),
                    dueTo = SiteDate(2026, 3, 12),
                    mark = SdkMark(
                        raw = "4 (10.03.26)",
                        grade = SdkGrade.Numeric(4.0),
                        date = SiteDate(2026, 3, 10),
                        isLow = false,
                        previousAttempts = listOf(
                            SdkPreviousAttempt(
                                raw = "Пересдана: 2 (06.03.26)",
                                grade = SdkGrade.Numeric(2.0),
                                date = SiteDate(2026, 3, 6),
                            )
                        ),
                    ),
                ),
            ),
            currentControlScore = SdkMark("4,00", SdkGrade.Numeric(4.0), null, false, emptyList()),
            controlWeeks = listOf(
                SdkControlWeek(1, 6, SdkMark("зачтено", SdkGrade.Passed, null, false, emptyList())),
            ),
            attestation = SdkMark("незачтено", SdkGrade.Failed, SiteDate(2026, 2, 30), true, emptyList()),
            finalGrade = SdkMark("н/я", SdkGrade.Unknown, null, false, emptyList()),
            isDebt = true,
        )
        val sdkPerformance = SdkAcademicPerformance(
            semesters = listOf(semesterInfo),
            current = SdkSemester(semesterInfo, listOf(sdkDiscipline)),
        )

        val mapped = sdkPerformance.toDomain()

        val expectedInfo = SemesterInfo(
            id = SemesterId("27"),
            title = "2025/2026, Весенний семестр",
            academicYear = "2025/2026",
            season = SemesterSeason.Spring,
        )
        mapped shouldBe AcademicPerformance(
            semesters = listOf(expectedInfo),
            current = SemesterCurriculum(
                info = expectedInfo,
                disciplines = listOf(
                    Discipline(
                        id = DisciplineId("d-1"),
                        title = "Иностранный язык, Чеботарева О.А., зачёт с оценкой, 2ЗЕ",
                        name = "Иностранный язык",
                        teacher = "Чеботарева О.А.",
                        supervisor = "Сидоров С.С.",
                        assessment = Assessment.GradedCredit("зачёт с оценкой"),
                        credits = 2,
                        deadline = LocalDate.of(2026, 6, 7),
                        controlPoints = listOf(
                            ControlPoint(
                                number = 1,
                                name = "КМ-1. Тест",
                                weightPercent = 25.0,
                                week = 4,
                                dueFrom = LocalDate.of(2026, 3, 6),
                                dueTo = LocalDate.of(2026, 3, 12),
                                mark = Mark(
                                    raw = "4 (10.03.26)",
                                    grade = Grade.Numeric(4.0),
                                    date = LocalDate.of(2026, 3, 10),
                                    isLow = false,
                                    previousAttempts = listOf(
                                        PreviousAttempt(
                                            raw = "Пересдана: 2 (06.03.26)",
                                            grade = Grade.Numeric(2.0),
                                            date = LocalDate.of(2026, 3, 6),
                                        )
                                    ),
                                ),
                            ),
                        ),
                        currentControlScore = Mark("4,00", Grade.Numeric(4.0), null, false, emptyList()),
                        controlWeeks = listOf(
                            ControlWeek(1, 6, Mark("зачтено", Grade.Passed, null, false, emptyList())),
                        ),
                        // Invalid calendar date (Feb 30) safely maps to null
                        attestation = Mark("незачтено", Grade.Failed, null, true, emptyList()),
                        finalGrade = Mark("н/я", Grade.Unknown, null, false, emptyList()),
                        isDebt = true,
                    ),
                ),
            ),
        )
        val firstDiscipline = mapped.current.disciplines.single()
        firstDiscipline.currentControlScore?.numericValue shouldBe 4.0f
        firstDiscipline.controlWeeks.single().mark?.numericValue.shouldBeNull()
    }

    "All Assessment variants map to their domain counterparts" {
        SdkAssessment.Exam("экзамен").toDomain() shouldBe Assessment.Exam("экзамен")
        SdkAssessment.Credit("зачёт").toDomain() shouldBe Assessment.Credit("зачёт")
        SdkAssessment.GradedCredit("зачёт с оценкой").toDomain() shouldBe Assessment.GradedCredit("зачёт с оценкой")
        SdkAssessment.CourseWork("курсовая работа").toDomain() shouldBe Assessment.CourseWork("курсовая работа")
        SdkAssessment.Unknown("прочее").toDomain() shouldBe Assessment.Unknown("прочее")
    }
})
