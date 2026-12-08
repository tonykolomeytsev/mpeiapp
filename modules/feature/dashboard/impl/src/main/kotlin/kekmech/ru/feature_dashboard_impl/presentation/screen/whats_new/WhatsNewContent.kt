package kekmech.ru.feature_dashboard_impl.presentation.screen.whats_new

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import kekmech.ru.feature_dashboard_impl.presentation.screen.whats_new.WhatsNewBlock.Bullet
import kekmech.ru.feature_dashboard_impl.presentation.screen.whats_new.WhatsNewBlock.Paragraph

/**
 * Building blocks of the [WhatsNewScreen] text.
 * Use [androidx.compose.ui.text.buildAnnotatedString] for bold, italic and other inline styles.
 */
@Immutable
internal sealed interface WhatsNewBlock {

    data class Header(val text: String) : WhatsNewBlock

    data class Paragraph(val text: AnnotatedString) : WhatsNewBlock {
        constructor(text: String) : this(AnnotatedString(text))
    }

    data class Bullet(val text: AnnotatedString) : WhatsNewBlock {
        constructor(text: String) : this(AnnotatedString(text))
    }

    /** Image centered horizontally, with the 32.dp padding around it */
    data class Illustration(val imageVector: ImageVector) : WhatsNewBlock
}

internal val WhatsNewContent: List<WhatsNewBlock> = listOf(
    Paragraph(
        "Всем привет. В последнем обновлении немного экспериментирую с существующим функционалом:"
    ),
    Bullet(
        "Добавил возможность переключать семестры в БАРСе. " +
            "Пока что только текущий семестр и два предыдущих. Ограничение временно."
    ),
    Bullet(
        "Постепенно добавляю поддержку Android 17: главная, расписание, карта и профиль/БАРС " +
            "теперь нормально отображаются в ландшафтном режиме."
    ),
    Bullet(
        "Небольшие визуальные изменения: текущий день в расписании выделяется, " +
            "снег стал менее контрастным."
    ),

    Paragraph("Технические изменения под капотом:"),
    Bullet(
        "Обновил много внутренних зависимостей приложения из соображений безопасности."
    ),
    Bullet(
        "Обновил UI-фреймворк Compose: холодный старт приложения теперь происходит быстрее."
    ),

    Paragraph(
        "За последние две недели были перебои в работе серверов mpeix — " +
            "в основном это было из-за атак на хостера Timeweb и сбоев у операторов связи."
    ),
    Paragraph(
        "Большое спасибо всем, кто пишет мне и сообщает об ошибках или предлагает доработки. " +
            "Я всё записываю и не забываю. Единственное, что мешает мне реализовать все ваши идеи " +
            "моментально, — это тот факт, что я работаю над mpeix в свободное от основной работы " +
            "время, а не целыми днями."
    ),
)
