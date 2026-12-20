package kekmech.ru.feature_bars_study_impl.di

import kekmech.ru.ext_koin.bindIntoList
import kekmech.ru.feature_bars_study_api.BarsStudyFeatureLauncher
import kekmech.ru.feature_bars_study_api.domain.usecase.ObserveCurrentCurriculumUseCase
import kekmech.ru.feature_bars_study_api.domain.usecase.ObserveDisciplineUseCase
import kekmech.ru.feature_bars_study_api.domain.usecase.RefreshCurrentCurriculumUseCase
import kekmech.ru.feature_bars_study_impl.domain.usecase.ObserveCurrentCurriculumUseCaseImpl
import kekmech.ru.feature_bars_study_impl.domain.usecase.ObserveDisciplineUseCaseImpl
import kekmech.ru.feature_bars_study_impl.domain.usecase.RefreshCurrentCurriculumUseCaseImpl
import kekmech.ru.feature_bars_study_impl.launcher.BarsStudyFeatureLauncherImpl
import kekmech.ru.feature_bars_study_impl.navigation.BarsStudyNavEntries
import kekmech.ru.feature_bars_study_impl.presentation.screen.details.BarsDetailsViewModel
import kekmech.ru.lib_navigation.NavEntries
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val FeatureBarsStudyModule = module {
    factoryOf(::BarsStudyFeatureLauncherImpl) bind BarsStudyFeatureLauncher::class
    factoryOf(::BarsStudyNavEntries) bindIntoList NavEntries::class

    factoryOf(::ObserveCurrentCurriculumUseCaseImpl) bind ObserveCurrentCurriculumUseCase::class
    factoryOf(::ObserveDisciplineUseCaseImpl) bind ObserveDisciplineUseCase::class
    factoryOf(::RefreshCurrentCurriculumUseCaseImpl) bind RefreshCurrentCurriculumUseCase::class

    viewModelOf(::BarsDetailsViewModel)
}
