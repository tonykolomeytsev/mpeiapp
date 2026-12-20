package kekmech.ru.feature_bars_sdk_impl.data.mapper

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

internal fun SdkDisciplineId.toStudyDomain(): DisciplineId = DisciplineId(value)

internal fun SdkAssessment.toDomain(): Assessment =
    when (this) {
        is SdkAssessment.Exam -> Assessment.Exam(raw)
        is SdkAssessment.Credit -> Assessment.Credit(raw)
        is SdkAssessment.GradedCredit -> Assessment.GradedCredit(raw)
        is SdkAssessment.CourseWork -> Assessment.CourseWork(raw)
        is SdkAssessment.Unknown -> Assessment.Unknown(raw)
    }

internal fun SdkGrade.toDomain(): Grade =
    when (this) {
        is SdkGrade.Numeric -> Grade.Numeric(value)
        is SdkGrade.Passed -> Grade.Passed
        is SdkGrade.Failed -> Grade.Failed
        is SdkGrade.Unknown -> Grade.Unknown
    }

internal fun SdkPreviousAttempt.toDomain(): PreviousAttempt =
    PreviousAttempt(
        raw = raw,
        grade = grade.toDomain(),
        date = date?.toLocalDateOrNull(),
    )

internal fun SdkMark.toDomain(): Mark =
    Mark(
        raw = raw,
        grade = grade.toDomain(),
        date = date?.toLocalDateOrNull(),
        isLow = isLow,
        previousAttempts = previousAttempts.map(SdkPreviousAttempt::toDomain),
    )

internal fun SdkControlPoint.toDomain(): ControlPoint =
    ControlPoint(
        number = number,
        name = name,
        weightPercent = weightPercent,
        week = week,
        dueFrom = dueFrom?.toLocalDateOrNull(),
        dueTo = dueTo?.toLocalDateOrNull(),
        mark = mark?.toDomain(),
    )

internal fun SdkControlWeek.toDomain(): ControlWeek =
    ControlWeek(
        number = number,
        week = week,
        mark = mark?.toDomain(),
    )

internal fun SdkDiscipline.toDomain(): Discipline =
    Discipline(
        id = id.toStudyDomain(),
        title = title,
        name = name,
        teacher = teacher,
        supervisor = supervisor,
        assessment = assessment.toDomain(),
        credits = credits,
        deadline = deadline?.toLocalDateOrNull(),
        controlPoints = controlPoints.map(SdkControlPoint::toDomain),
        currentControlScore = currentControlScore?.toDomain(),
        controlWeeks = controlWeeks.map(SdkControlWeek::toDomain),
        attestation = attestation?.toDomain(),
        finalGrade = finalGrade?.toDomain(),
        isDebt = isDebt,
    )

internal fun SdkSemester.toDomain(): SemesterCurriculum =
    SemesterCurriculum(
        info = info.toDomain(),
        disciplines = disciplines.map(SdkDiscipline::toDomain),
    )

internal fun SdkAcademicPerformance.toDomain(): AcademicPerformance =
    AcademicPerformance(
        semesters = semesters.map { it.toDomain() },
        current = current.toDomain(),
    )
