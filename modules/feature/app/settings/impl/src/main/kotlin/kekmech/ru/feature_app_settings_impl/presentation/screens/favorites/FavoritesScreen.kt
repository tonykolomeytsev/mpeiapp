package kekmech.ru.feature_app_settings_impl.presentation.screens.favorites

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_app_settings_impl.R
import kekmech.ru.feature_app_settings_impl.presentation.screens.favorites.elm.FavoritesState
import kekmech.ru.feature_schedule_favorite_api.domain.model.FavoriteSchedule
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.ui_kit_buttons.button.Button
import kekmech.ru.ui_kit_buttons.button.ButtonPalette
import kekmech.ru.ui_kit_dialogs.AlertDialog
import kekmech.ru.ui_kit_dialogs.rememberAlertDialogState
import kekmech.ru.ui_kit_topappbar.topappbar.TopAppBar
import kekmech.ru.ui_preview.MpeixPreview
import kekmech.ru.ui_theme.layout.adaptiveContentWidth
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

private val FavoriteCardShape = RoundedCornerShape(8.dp)

internal sealed interface FavoritesAction {
    data object BackClick : FavoritesAction
    data object AddClick : FavoritesAction
    data class FavoriteClick(val favorite: FavoriteSchedule) : FavoritesAction
    data class DeleteFavoriteClick(val favorite: FavoriteSchedule) : FavoritesAction
    data object ConfirmDeleteFavorite : FavoritesAction
    data object DismissDeleteFavorite : FavoritesAction
}

@Composable
internal fun FavoritesScreen(
    state: FavoritesState,
    onAction: (FavoritesAction) -> Unit,
) {
    DeleteFavoriteDialog(
        favorite = state.favoriteToDelete,
        onConfirm = { onAction(FavoritesAction.ConfirmDeleteFavorite) },
        onDismiss = { onAction(FavoritesAction.DismissDeleteFavorite) },
    )
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    BackIconButton { onAction(FavoritesAction.BackClick) }
                },
                title = stringResource(Strings.favorites_screen_title),
                isScrolled = listState.canScrollBackward,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .adaptiveContentWidth(),
            state = listState,
            contentPadding = innerPadding,
        ) {
            item {
                HelpBanner()
            }
            // Favorites are null while loading
            val favorites = state.favorites
            if (favorites != null) {
                items(favorites, key = { it.name }) { favorite ->
                    FavoriteScheduleCard(
                        favorite = favorite,
                        onClick = { onAction(FavoritesAction.FavoriteClick(favorite)) },
                        onDeleteClick = { onAction(FavoritesAction.DeleteFavoriteClick(favorite)) },
                        modifier = Modifier
                            .animateItem()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    )
                }
                item {
                    Button(
                        text = stringResource(Strings.favorites_empty_state_add),
                        onClick = { onAction(FavoritesAction.AddClick) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        palette = ButtonPalette.Secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteFavoriteDialog(
    favorite: FavoriteSchedule?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dialogState = rememberAlertDialogState(dialogVisible = favorite != null)
    // Keeps the schedule name in the text while the dialog fades out
    var lastFavorite by remember { mutableStateOf(favorite) }
    LaunchedEffect(favorite) {
        if (favorite != null) {
            lastFavorite = favorite
            dialogState.showDialog()
        } else {
            dialogState.hideDialog()
        }
    }
    val name = lastFavorite?.name.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        state = dialogState,
        title = stringResource(Strings.favorites_delete_title),
        text = stringResource(Strings.favorites_delete_text, name),
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Strings.favorites_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Strings.favorites_delete_cancel))
            }
        },
    )
}

@Composable
private fun HelpBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            .background(
                color = MpeixTheme.palette.surfaceContainer,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_lamp_idea),
            contentDescription = null,
            modifier = Modifier.size(36.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Strings.favorites_help_title),
                style = MpeixTheme.typography.titleMedium,
                color = MpeixTheme.palette.onSurface,
            )
            Text(
                text = stringResource(Strings.favorites_help_text),
                style = MpeixTheme.typography.bodyMedium,
                color = MpeixTheme.palette.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FavoriteScheduleCard(
    favorite: FavoriteSchedule,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FavoriteCardShape)
            // Same as colorGray10 of the old XML theme in both light and dark themes
            .background(MpeixTheme.palette.secondary)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
        ) {
            Text(
                text = favorite.name,
                style = MpeixTheme.typography.bodyLarge,
                color = MpeixTheme.palette.onSurface,
            )
            if (favorite.description.isNotEmpty()) {
                Text(
                    text = favorite.description,
                    style = MpeixTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = MpeixTheme.palette.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        IconButton(onClick = onDeleteClick) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(
                    Strings.favorites_delete_content_description,
                    favorite.name,
                ),
                tint = MpeixTheme.palette.onSurfaceVariant,
            )
        }
    }
}

private val PreviewFavorites = listOf(
    FavoriteSchedule(
        name = "С-12м-20",
        type = ScheduleType.GROUP,
        description = "Моя группа",
        order = 0,
    ),
    FavoriteSchedule(
        name = "Иванов Иван Иванович",
        type = ScheduleType.PERSON,
        description = "",
        order = 1,
    ),
)

@Composable
@PreviewLightDark
private fun FavoritesScreenPreview() {
    MpeixPreview {
        FavoritesScreen(
            state = FavoritesState(favorites = PreviewFavorites),
            onAction = { /* no-op */ },
        )
    }
}

@Composable
@PreviewLightDark
private fun FavoritesScreenDeleteDialogPreview() {
    MpeixPreview {
        FavoritesScreen(
            state = FavoritesState(
                favorites = PreviewFavorites,
                favoriteToDelete = PreviewFavorites.first(),
            ),
            onAction = { /* no-op */ },
        )
    }
}

@Composable
@Preview(device = Devices.TABLET)
private fun FavoritesScreenTabletPreview() {
    FavoritesScreenPreview()
}

