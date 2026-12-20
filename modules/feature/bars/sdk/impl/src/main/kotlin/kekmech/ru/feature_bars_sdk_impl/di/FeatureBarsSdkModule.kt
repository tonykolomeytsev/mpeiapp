package kekmech.ru.feature_bars_sdk_impl.di

import io.github.tonykolomeytsev.mpeix.sdk.LogLevel
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdkConfig
import io.github.tonykolomeytsev.mpeix.sdk.SdkLogger
import io.github.tonykolomeytsev.mpeix.sdk.provider.MpeixSdkProvider
import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_sdk_impl.data.repository.SdkBarsAttendanceRepository
import kekmech.ru.feature_bars_sdk_impl.data.repository.SdkBarsAuthRepository
import kekmech.ru.feature_bars_sdk_impl.data.repository.SdkBarsProfileRepository
import kekmech.ru.feature_bars_sdk_impl.data.repository.SdkBarsStudyRepository
import kekmech.ru.feature_bars_sdk_impl.data.sdk.SdkCrashlyticsEventSink
import kekmech.ru.feature_bars_sdk_impl.data.storage.BarsProfileIdStorage
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.lib_app_info.AppVersionName
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import timber.log.Timber

val FeatureBarsSdkModule = module {
    single<MpeixSdk> {
        MpeixSdkProvider.create(
            MpeixSdkConfig {
                storageDirectory = androidApplication().filesDir.resolve("mpeix-sdk").path
                appVersion = get<AppVersionName>().versionName
                logger = SdkLogger { level, tag, message, error ->
                    Timber.tag(tag).log(level.priority, error, message)
                }
                eventSink = SdkCrashlyticsEventSink()
            }
        )
    }

    singleOf(::BarsProfileIdStorage)
    single<BarsAuthRepository> { SdkBarsAuthRepository(inject(), get()) }
    factory<BarsProfileRepository> { SdkBarsProfileRepository(inject()) }
    factory<BarsStudyRepository> { SdkBarsStudyRepository(inject()) }
    factory<BarsAttendanceRepository> { SdkBarsAttendanceRepository(inject()) }
}

private val LogLevel.priority: Int
    get() = when (this) {
        LogLevel.Verbose -> android.util.Log.VERBOSE
        LogLevel.Debug -> android.util.Log.DEBUG
        LogLevel.Info -> android.util.Log.INFO
        LogLevel.Warning -> android.util.Log.WARN
        LogLevel.Error -> android.util.Log.ERROR
    }
