package kekmech.ru.feature_bars_auth_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginError
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.text
import kekmech.ru.feature_bars_error_api.domain.model.BarsError

internal class LoginErrorTextTest : StringSpec({

    "MandatoryQuestionnaires uses site message without diagnostic code" {
        val error = BarsLoginError.Remote(
            BarsError.MandatoryQuestionnaires(DiagnosticId, QuestionnairesUrl, SiteMessage)
        )

        error.text() shouldBe SiteMessage
        error.text() shouldNotContain DiagnosticId
    }

    "Blank or null messages fall back to default texts for MandatoryQuestionnaires and Rejected" {
        val blankQuestionnaires = BarsLoginError.Remote(
            BarsError.MandatoryQuestionnaires(DiagnosticId, QuestionnairesUrl, "   ")
        )
        val nullQuestionnaires = BarsLoginError.Remote(
            BarsError.MandatoryQuestionnaires(DiagnosticId, QuestionnairesUrl, null)
        )

        blankQuestionnaires.text() shouldBe
            "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты на сайте"
        nullQuestionnaires.text() shouldBe
            "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты на сайте"
        BarsLoginError.Rejected("   ").text() shouldBe "Сайт БАРС отклонил вход"
        BarsLoginError.Rejected("Подтвердите email").text() shouldBe "Подтвердите email"
    }

    "Remote network errors include diagnostic id when present" {
        BarsLoginError.Remote(BarsError.NoConnection(DiagnosticId)).text() shouldContain DiagnosticId
        BarsLoginError.TooManyCodeAttempts.text() shouldBe
            "Слишком много неверных кодов. Попробуйте войти ещё раз"
    }
}) {

    private companion object {
        const val DiagnosticId = "TEST-0001"
        const val QuestionnairesUrl = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer"
        const val SiteMessage = "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты."
    }
}
