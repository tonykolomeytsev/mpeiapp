package kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm

import androidx.compose.runtime.Immutable
import kekmech.ru.feature_favorite_schedule_api.domain.model.FavoriteSchedule

@Immutable
internal data class FavoritesState(
    val favorites: List<FavoriteSchedule>? = null,
    /** Favorite waiting for deletion confirmation. */
    val favoriteToDelete: FavoriteSchedule? = null,
)

internal sealed interface FavoritesEvent {

    sealed interface Ui : FavoritesEvent {
        data object Init : Ui

        object Click {
            data class DeleteFavorite(val favoriteSchedule: FavoriteSchedule) : Ui
            data object ConfirmDeleteFavorite : Ui
            data object DismissDeleteFavorite : Ui
        }

        object Action {
            data class UpdateFavorite(val favoriteSchedule: FavoriteSchedule) : Ui
        }
    }

    sealed interface Internal : FavoritesEvent {
        data class GetAllFavoritesSuccess(val favorites: List<FavoriteSchedule>) : Internal
    }
}

internal sealed interface FavoritesEffect

internal sealed interface FavoritesCommand {
    data object GetAllFavorites : FavoritesCommand
    data class UpdateOrInsertFavorite(val favoriteSchedule: FavoriteSchedule) : FavoritesCommand
    data class DeleteFavorite(val favoriteSchedule: FavoriteSchedule) : FavoritesCommand
}

