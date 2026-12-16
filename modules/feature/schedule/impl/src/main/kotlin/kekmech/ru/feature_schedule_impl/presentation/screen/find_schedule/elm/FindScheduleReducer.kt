package kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm

import kekmech.ru.feature_schedule_api.ScheduleFeatureApi.ContinueTo.BACK
import kekmech.ru.feature_schedule_api.ScheduleFeatureApi.ContinueTo.BACK_WITH_RESULT
import kekmech.ru.feature_schedule_api.ScheduleFeatureApi.ContinueTo.DASHBOARD
import kekmech.ru.feature_schedule_api.domain.model.SelectedSchedule
import kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm.FindScheduleEvent.Internal
import kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm.FindScheduleEvent.Ui
import money.vivid.elmslie.core.store.ScreenReducer
import kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm.FindScheduleCommand as Command
import kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm.FindScheduleEffect as Effect
import kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm.FindScheduleEvent as Event
import kekmech.ru.feature_schedule_impl.presentation.screen.find_schedule.elm.FindScheduleState as State

private const val MAX_ROOM_NAME_LEN = 64

val GROUP_NUMBER_PATTERN = "[а-яА-ЯёЁ]+-[а-яА-ЯёЁ0-9]+-[0-9]+".toRegex()
// Ё and ё are outside of the А-я range, and teachers names may have them (e.g. Алёшин)
val PERSON_NAME_PATTERN = "[а-яА-ЯёЁ]+\\s+([а-яА-ЯёЁ]+\\s?)+".toRegex()

/**
 * Same as the backend's `VALID_ROOM_NAME_PATTERN`: standard codes (`Б-405`, `Ж-120а`, `М 1/2`)
 * as well as descriptive MPEI room names (`Спортивные объекты/спортзал`, `А-413 зал 1`,
 * `Большой актовый зал`, `Кафедра ФиС, каб.5`, `М-200(лаб)`).
 */
val ROOM_NAME_PATTERN = "[а-яёА-ЯЁ0-9][а-яёА-ЯЁ0-9 \\-/.,()№]*[а-яёА-ЯЁ0-9).]".toRegex()

private val CYRILLIC_PATTERN = "[а-яёА-ЯЁ]".toRegex()
private val FORBIDDEN_ROOM_SEQUENCES = listOf("..", "//", "/.", "./")

internal class FindScheduleReducer :
    ScreenReducer<Event, Ui, Internal, State, Effect, Command>(
        uiEventClass = Ui::class,
        internalEventClass = Internal::class,
    ) {

    override fun Result.internal(event: Internal) {
        when (event) {
            is Internal.FindScheduleFailure -> {
                state { copy(isLoading = false) }
                effects { +Effect.ShowLoadingError }
            }

            is Internal.FindScheduleSuccess -> {
                val selectedSchedule = SelectedSchedule(
                    name = event.name,
                    type = event.type,
                )
                state { copy(isLoading = false) }
                when (state.continueTo) {
                    BACK -> effects { +Effect.CloseScreen }
                    BACK_WITH_RESULT -> effects { +Effect.CloseScreenWithResult(selectedSchedule) }
                    DASHBOARD -> commands { +Command.OpenDashboard }
                }
                commands {
                    +Command.SelectSchedule(selectedSchedule)
                        .takeIf { state.selectScheduleAfterSuccess }
                }
            }

            is Internal.SearchForAutocompleteSuccess -> state {
                copy(searchResults = event.results)
            }
        }
    }

    override fun Result.ui(event: Ui) {
        when (event) {
            is Ui.Init -> Unit
            is Ui.Click.Continue -> {
                val scheduleName = event.scheduleName.trim()
                if (scheduleName.isValidScheduleName()) {
                    state { copy(isLoading = true) }
                    commands { +Command.FindSchedule(name = scheduleName) }
                } else {
                    effects { +Effect.ShowInvalidInputError }
                }
            }

            is Ui.Action.GroupNumberChanged -> {
                state {
                    copy(
                        searchResults = state.searchResults.takeIf { event.scheduleName.length > 2 }
                            .orEmpty(),
                    )
                }
                commands {
                    +event.scheduleName.takeIf { it.length >= 2 }
                        ?.let(Command::SearchForAutocomplete)
                }
            }
        }
    }

    private fun String.isValidScheduleName(): Boolean =
        isNotEmpty() && (
            matches(GROUP_NUMBER_PATTERN) ||
                matches(PERSON_NAME_PATTERN) ||
                isValidRoomName()
            )

    private fun String.isValidRoomName(): Boolean {
        if (length > MAX_ROOM_NAME_LEN || FORBIDDEN_ROOM_SEQUENCES.any { it in this }) {
            return false
        }
        return CYRILLIC_PATTERN.containsMatchIn(this) && matches(ROOM_NAME_PATTERN)
    }
}
