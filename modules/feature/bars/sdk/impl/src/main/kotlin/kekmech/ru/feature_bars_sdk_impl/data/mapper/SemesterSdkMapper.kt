package kekmech.ru.feature_bars_sdk_impl.data.mapper

import io.github.tonykolomeytsev.mpeix.sdk.SemesterId as SdkSemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SemesterInfo as SdkSemesterInfo
import io.github.tonykolomeytsev.mpeix.sdk.SemesterSeason as SdkSemesterSeason
import io.github.tonykolomeytsev.mpeix.sdk.Semesters as SdkSemesters
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterInfo
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.feature_bars_semester_api.domain.model.Semesters

internal fun SdkSemesterId.toDomain(): SemesterId = SemesterId(value)

internal fun SemesterId.toSdk(): SdkSemesterId = SdkSemesterId(value)

internal fun SdkSemesterSeason.toDomain(): SemesterSeason =
    when (this) {
        SdkSemesterSeason.Autumn -> SemesterSeason.Autumn
        SdkSemesterSeason.Spring -> SemesterSeason.Spring
    }

internal fun SdkSemesterInfo.toDomain(): SemesterInfo =
    SemesterInfo(
        id = id.toDomain(),
        title = title,
        academicYear = academicYear,
        season = season?.toDomain(),
    )

internal fun SdkSemesters.toDomain(): Semesters =
    Semesters(
        items = items.map(SdkSemesterInfo::toDomain),
        defaultId = defaultId.toDomain(),
    )
