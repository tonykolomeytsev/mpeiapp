package kekmech.ru.feature_bars_attendance_impl.di

import kekmech.ru.ext_koin.bindIntoList
import kekmech.ru.feature_bars_attendance_api.BarsAttendanceFeatureLauncher
import kekmech.ru.feature_bars_attendance_api.domain.usecase.ObserveCurrentSemesterAbsencesUseCase
import kekmech.ru.feature_bars_attendance_api.domain.usecase.ObserveCurrentSemesterAttendanceUseCase
import kekmech.ru.feature_bars_attendance_api.domain.usecase.RefreshCurrentSemesterAttendanceUseCase
import kekmech.ru.feature_bars_attendance_impl.domain.usecase.ObserveCurrentSemesterAbsencesUseCaseImpl
import kekmech.ru.feature_bars_attendance_impl.domain.usecase.ObserveCurrentSemesterAttendanceUseCaseImpl
import kekmech.ru.feature_bars_attendance_impl.domain.usecase.RefreshCurrentSemesterAttendanceUseCaseImpl
import kekmech.ru.feature_bars_attendance_impl.launcher.BarsAttendanceFeatureLauncherImpl
import kekmech.ru.feature_bars_attendance_impl.navigation.BarsAttendanceNavEntries
import kekmech.ru.feature_bars_attendance_impl.presentation.screen.attendance.BarsAttendanceViewModel
import kekmech.ru.lib_navigation.NavEntries
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val FeatureBarsAttendanceModule = module {
    factoryOf(::BarsAttendanceFeatureLauncherImpl) bind BarsAttendanceFeatureLauncher::class
    factoryOf(::BarsAttendanceNavEntries) bindIntoList NavEntries::class

    factoryOf(::ObserveCurrentSemesterAttendanceUseCaseImpl) bind ObserveCurrentSemesterAttendanceUseCase::class
    factoryOf(::ObserveCurrentSemesterAbsencesUseCaseImpl) bind ObserveCurrentSemesterAbsencesUseCase::class
    factoryOf(::RefreshCurrentSemesterAttendanceUseCaseImpl) bind RefreshCurrentSemesterAttendanceUseCase::class

    viewModelOf(::BarsAttendanceViewModel)
}
