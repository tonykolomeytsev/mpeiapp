package kekmech.ru.feature_bars_impl.di

import kekmech.ru.ext_koin.bindIntoList
import kekmech.ru.feature_bars_impl.curriculum.CurriculumUploadScheduler
import kekmech.ru.feature_bars_impl.curriculum.UploadCurriculumFeatureToggle
import kekmech.ru.feature_bars_impl.curriculum.UploadCurriculumUseCase
import kekmech.ru.feature_bars_impl.data.network.StudyService
import kekmech.ru.feature_bars_impl.data.repository.CurriculumUploadHistory
import kekmech.ru.feature_bars_impl.navigation.BarsNavEntries
import kekmech.ru.feature_bars_impl.presentation.screen.attendance.BarsAttendanceViewModel
import kekmech.ru.feature_bars_impl.presentation.screen.details.BarsDetailsViewModel
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsActor
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsStoreFactory
import kekmech.ru.feature_bars_impl.sync.BarsSyncInitializer
import kekmech.ru.feature_bars_impl.sync.BarsSyncScheduler
import kekmech.ru.feature_bars_impl.sync.SyncBarsUseCase
import kekmech.ru.lib_app_lifecycle.AppLifecycleObserver
import kekmech.ru.lib_feature_toggles.RemoteVariable
import kekmech.ru.lib_navigation.NavEntries
import kekmech.ru.lib_network.buildApi
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import retrofit2.Retrofit

val FeatureBarsModule = module {
    factoryOf(::BarsActor)
    singleOf(::BarsStoreFactory)
    viewModelOf(::BarsAttendanceViewModel)
    viewModelOf(::BarsDetailsViewModel)

    factoryOf(::BarsNavEntries) bindIntoList NavEntries::class

    factoryOf(::BarsSyncScheduler)
    factory { SyncBarsUseCase(get(), get(), get()) }
    factory { BarsSyncInitializer(inject(), get(), get()) } bindIntoList AppLifecycleObserver::class

    factory { get<Retrofit.Builder>().buildApi<StudyService>() }
    factoryOf(::CurriculumUploadHistory)
    factoryOf(::CurriculumUploadScheduler)
    factoryOf(::UploadCurriculumUseCase)
    factoryOf(::UploadCurriculumFeatureToggle) bindIntoList RemoteVariable::class
}
