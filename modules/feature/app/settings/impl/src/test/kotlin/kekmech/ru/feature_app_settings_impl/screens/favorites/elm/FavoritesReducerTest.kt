package kekmech.ru.feature_app_settings_impl.screens.favorites.elm

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesCommand
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesEvent.Internal
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesEvent.Ui
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesReducer
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesState
import kekmech.ru.feature_schedule_favorite_api.domain.model.FavoriteSchedule
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType

internal class FavoritesReducerTest : BehaviorSpec({
    val reducer = FavoritesReducer()

    Given("Initial state") {
        val givenState = FavoritesState()
        When("Ui.Init") {
            val (state, effects, commands) = reducer.reduce(Ui.Init, givenState)
            Then("Same state") {
                state.shouldBe(givenState)
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("Check commands") {
                commands.shouldContainExactly(listOf(FavoritesCommand.GetAllFavorites))
            }
        }
        When("Internal.LoadAllFavoritesSuccess") {
            val (state, effects, commands) = reducer.reduce(
                Internal.GetAllFavoritesSuccess(Mocks.FAVORITES_LIST),
                givenState
            )
            Then("New state") {
                state.shouldBe(givenState.copy(favorites = Mocks.FAVORITES_LIST))
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("No commands") {
                commands.shouldBeEmpty()
            }
        }
    }
    Given("State after favorites loading") {
        val givenState = FavoritesState(favorites = Mocks.FAVORITES_LIST)
        When("Ui.Action.UpdateFavorite (with new favorite)") {
            val (state, effects, commands) = reducer.reduce(
                Ui.Action.UpdateFavorite(Mocks.NEW_FAVORITE),
                givenState
            )
            val newFavorites = Mocks.FAVORITES_LIST + listOf(Mocks.NEW_FAVORITE)
            Then("New state") {
                state.shouldBe(givenState.copy(favorites = newFavorites))
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("Check commands") {
                commands.shouldContainExactly(listOf(FavoritesCommand.UpdateOrInsertFavorite(Mocks.NEW_FAVORITE)))
            }
        }
        When("Ui.Action.UpdateFavorite (with updated favorite)") {
            val updatedFavorite = Mocks.FAVORITES_LIST.first().copy(description = "New description")
            val (state, effects, commands) = reducer.reduce(
                event = Ui.Action.UpdateFavorite(updatedFavorite),
                state = givenState
            )
            val newFavorites = Mocks.FAVORITES_LIST.mapIndexed { index, favoriteSchedule ->
                if (index == 0) updatedFavorite else favoriteSchedule
            }
            Then("New state") {
                state.shouldBe(givenState.copy(favorites = newFavorites))
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("Check commands") {
                commands.shouldContainExactly(
                    listOf(
                        FavoritesCommand.UpdateOrInsertFavorite(
                            updatedFavorite
                        )
                    )
                )
            }
        }
        When("Ui.Click.DeleteFavorite") {
            val targetFavorite = Mocks.FAVORITES_LIST.first()
            val (state, effects, commands) = reducer.reduce(
                event = Ui.Click.DeleteFavorite(targetFavorite),
                state = givenState
            )
            Then("Pending favorite is stored for confirmation without removing it yet") {
                state.shouldBe(givenState.copy(favoriteToDelete = targetFavorite))
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("No commands") {
                commands.shouldBeEmpty()
            }
        }
        When("Ui.Click.ConfirmDeleteFavorite without pending favorite") {
            val (state, effects, commands) = reducer.reduce(
                event = Ui.Click.ConfirmDeleteFavorite,
                state = givenState
            )
            Then("Same state") {
                state.shouldBe(givenState)
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("No commands") {
                commands.shouldBeEmpty()
            }
        }
    }
    Given("State with pending favorite deletion") {
        val pendingFavorite = Mocks.FAVORITES_LIST.first()
        val givenState = FavoritesState(
            favorites = Mocks.FAVORITES_LIST,
            favoriteToDelete = pendingFavorite,
        )
        When("Ui.Click.DismissDeleteFavorite") {
            val (state, effects, commands) = reducer.reduce(
                event = Ui.Click.DismissDeleteFavorite,
                state = givenState
            )
            Then("Pending favorite is cleared and list is unchanged") {
                state.shouldBe(givenState.copy(favoriteToDelete = null))
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("No commands") {
                commands.shouldBeEmpty()
            }
        }
        When("Ui.Click.ConfirmDeleteFavorite") {
            val (state, effects, commands) = reducer.reduce(
                event = Ui.Click.ConfirmDeleteFavorite,
                state = givenState
            )
            val newFavorites = Mocks.FAVORITES_LIST.filterIndexed { index, _ -> index > 0 }
            Then("Favorite is removed and pending favorite is cleared") {
                state.shouldBe(
                    FavoritesState(
                        favorites = newFavorites,
                        favoriteToDelete = null,
                    )
                )
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("Check commands") {
                commands.shouldContainExactly(listOf(FavoritesCommand.DeleteFavorite(pendingFavorite)))
            }
        }
        When("Internal.GetAllFavoritesSuccess without pending favorite") {
            val remainingFavorites = Mocks.FAVORITES_LIST.drop(1)
            val (state, effects, commands) = reducer.reduce(
                event = Internal.GetAllFavoritesSuccess(remainingFavorites),
                state = givenState
            )
            Then("Stale pending favorite is cleared") {
                state.shouldBe(
                    FavoritesState(
                        favorites = remainingFavorites,
                        favoriteToDelete = null,
                    )
                )
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("No commands") {
                commands.shouldBeEmpty()
            }
        }
        When("Internal.GetAllFavoritesSuccess still containing pending favorite") {
            val (state, effects, commands) = reducer.reduce(
                event = Internal.GetAllFavoritesSuccess(Mocks.FAVORITES_LIST),
                state = givenState
            )
            Then("Pending favorite is kept") {
                state.shouldBe(givenState)
            }
            Then("No effects") {
                effects.shouldBeEmpty()
            }
            Then("No commands") {
                commands.shouldBeEmpty()
            }
        }
    }
})

private object Mocks {

    val FAVORITES_LIST =
        listOf(
            FavoriteSchedule(
                name = "A-08-22",
                type = ScheduleType.GROUP,
                description = "Hello world",
                order = 0,
            ),
            FavoriteSchedule(
                name = "C-08-22",
                type = ScheduleType.GROUP,
                description = "Hello world!",
                order = 1,
            )
        )
    val NEW_FAVORITE =
        FavoriteSchedule(
            name = "Cэ-12-22",
            type = ScheduleType.GROUP,
            description = "Hello world!",
            order = 1,
        )
}
