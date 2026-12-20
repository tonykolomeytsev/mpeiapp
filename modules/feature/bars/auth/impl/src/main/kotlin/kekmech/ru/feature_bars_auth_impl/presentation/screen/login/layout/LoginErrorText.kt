package kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout

import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginError
import kekmech.ru.feature_bars_error_api.domain.model.BarsError

internal fun BarsLoginError.text(): String =
    when (this) {
        is BarsLoginError.InvalidCredentials -> "Неверный логин или пароль"
        is BarsLoginError.InvalidCode -> "Неверный код"
        is BarsLoginError.CodeExpired -> "Код устарел. Отправьте новый код"
        is BarsLoginError.AttemptExpired -> "Время на вход истекло. Введите пароль ещё раз"
        is BarsLoginError.TooManyCodeAttempts -> "Слишком много неверных кодов. Попробуйте войти ещё раз"
        is BarsLoginError.Rejected -> message?.takeIf { it.isNotBlank() } ?: "Сайт БАРС отклонил вход"
        is BarsLoginError.Remote -> error.text()
    }

private fun BarsError.text(): String {
    if (this is BarsError.MandatoryQuestionnaires) {
        return message?.takeIf { it.isNotBlank() }
            ?: "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты на сайте"
    }
    val message = when (this) {
        is BarsError.NoConnection -> "Нет подключения к интернету"
        is BarsError.Timeout -> "Сайт БАРС не отвечает"
        is BarsError.ServiceUnavailable -> "Сайт БАРС недоступен"
        is BarsError.FormatChanged -> "Сайт БАРС изменился. Мы уже знаем об этом и скоро всё починим"
        is BarsError.SessionExpired,
        is BarsError.SignedOut,
        is BarsError.Unexpected -> "Произошла ошибка"
    }
    return diagnosticId?.let { "$message. Код ошибки: $it" } ?: message
}
