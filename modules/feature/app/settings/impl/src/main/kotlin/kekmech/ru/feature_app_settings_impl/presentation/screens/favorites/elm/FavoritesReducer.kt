package kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm

import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesEvent.Internal
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesEvent.Ui
import kekmech.ru.feature_favorite_schedule_api.domain.model.FavoriteSchedule
import money.vivid.elmslie.core.store.ScreenReducer
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesCommand as Command
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesEffect as Effect
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesEvent as Event
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesState as State

internal class FavoritesReducer :
    ScreenReducer<Event, Ui, Internal, State, Effect, Command>(
        uiEventClass = Ui::class,
        internalEventClass = Internal::class,
    ) {

    override fun Result.internal(event: Internal) {
        when (event) {
            is Internal.GetAllFavoritesSuccess -> state {
                copy(
                    favorites = event.favorites,
                    favoriteToDelete = favoriteToDelete?.takeIf { pending ->
                        event.favorites.any { it.name.equals(pending.name, ignoreCase = true) }
                    },
                )
            }
        }
    }

    override fun Result.ui(event: Ui) {
        when (event) {
            is Ui.Init -> commands { +Command.GetAllFavorites }
            is Ui.Action.UpdateFavorite -> {
                val newFavorites = state.favorites?.updateOrAdd(event.favoriteSchedule)
                state { copy(favorites = newFavorites) }
                commands { +Command.UpdateOrInsertFavorite(event.favoriteSchedule) }
            }

            is Ui.Click.DeleteFavorite -> {
                state { copy(favoriteToDelete = event.favoriteSchedule) }
            }

            is Ui.Click.DismissDeleteFavorite -> {
                state { copy(favoriteToDelete = null) }
            }

            is Ui.Click.ConfirmDeleteFavorite -> {
                val favoriteToDelete = state.favoriteToDelete
                if (favoriteToDelete != null) {
                    val newFavorites = state.favorites?.filterNot {
                        it.name.equals(favoriteToDelete.name, ignoreCase = true)
                    }
                    state {
                        copy(
                            favorites = newFavorites,
                            favoriteToDelete = null,
                        )
                    }
                    commands { +Command.DeleteFavorite(favoriteToDelete) }
                }
            }
        }
    }

    private fun List<FavoriteSchedule>.updateOrAdd(favoriteSchedule: FavoriteSchedule): List<FavoriteSchedule> {
        return if (any { it.name.equals(favoriteSchedule.name, ignoreCase = true) }) {
            map {
                if (it.name.equals(
                        favoriteSchedule.name,
                        ignoreCase = true
                    )
                ) favoriteSchedule else it
            }
        } else {
            this + favoriteSchedule
        }
    }
}
