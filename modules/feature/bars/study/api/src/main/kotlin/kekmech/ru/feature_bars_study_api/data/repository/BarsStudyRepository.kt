package kekmech.ru.feature_bars_study_api.data.repository

import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.Semesters
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.feature_bars_study_api.domain.model.SemesterCurriculum
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow

public interface BarsStudyRepository {

    /**
     * Available semesters and the default semester id for [profileId].
     * Lightweight alternative to [observeAcademicPerformance] for semester pickers.
     */
    public fun observeSemesters(
        profileId: BarsProfileId,
    ): Flow<CachedData<Semesters, BarsError>>

    /**
     * Full academic performance: available semesters and the default semester's curriculum with grades.
     */
    public fun observeAcademicPerformance(
        profileId: BarsProfileId,
    ): Flow<CachedData<AcademicPerformance, BarsError>>

    /**
     * Cache-first subscription to one semester's curriculum with grades.
     * Pass `null` for [semesterId] to follow the default semester across rollovers,
     * or an explicit [SemesterId] to target a specific semester.
     */
    public fun observeSemester(
        profileId: BarsProfileId,
        semesterId: SemesterId? = null,
    ): Flow<CachedData<SemesterCurriculum, BarsError>>

    /**
     * Refreshes study data for [profileId].
     * - `semesterId == null`: refreshes the main academic performance page (profile, semester list, default semester).
     * - `semesterId != null`: refreshes that specific semester.
     */
    public suspend fun refresh(
        profileId: BarsProfileId,
        semesterId: SemesterId? = null,
    ): RefreshResult<BarsError>
}
