package kekmech.ru.feature_bars_auth_impl.di

import kekmech.ru.ext_koin.bindIntoList
import kekmech.ru.feature_bars_auth_api.BarsAuthFeatureLauncher
import kekmech.ru.feature_bars_auth_api.domain.usecase.ObserveCurrentProfileUseCase
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase
import kekmech.ru.feature_bars_auth_impl.domain.usecase.ObserveCurrentProfileUseCaseImpl
import kekmech.ru.feature_bars_auth_impl.domain.usecase.ResolveProfileToOpenUseCaseImpl
import kekmech.ru.feature_bars_auth_impl.launcher.BarsAuthFeatureLauncherImpl
import kekmech.ru.feature_bars_auth_impl.navigation.BarsAuthNavEntries
import kekmech.ru.feature_bars_auth_impl.presentation.screen.accounts.BarsAccountsViewModel
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.BarsLoginViewModel
import kekmech.ru.lib_navigation.NavEntries
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val FeatureBarsAuthModule = module {
    factoryOf(::BarsAuthFeatureLauncherImpl) bind BarsAuthFeatureLauncher::class
    factoryOf(::BarsAuthNavEntries) bindIntoList NavEntries::class

    factoryOf(::ObserveCurrentProfileUseCaseImpl) bind ObserveCurrentProfileUseCase::class
    factoryOf(::ResolveProfileToOpenUseCaseImpl) bind ResolveProfileToOpenUseCase::class

    viewModelOf(::BarsAccountsViewModel)
    viewModelOf(::BarsLoginViewModel)
}
