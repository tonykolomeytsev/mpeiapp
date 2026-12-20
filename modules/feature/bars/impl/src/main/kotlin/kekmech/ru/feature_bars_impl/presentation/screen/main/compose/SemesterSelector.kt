package kekmech.ru.feature_bars_impl.presentation.screen.main.compose

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterLabel
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterOption
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

/**
 * Horizontal selector of available BARS semesters as fully round pills.
 *
 * Laid out right-to-left (`reverseLayout = true`) so the newest/default semester (index 0) sits on
 * the right edge and previous semesters extend to its left, matching a left-to-right timeline.
 */
@Composable
internal fun SemesterSelector(
    semesters: List<SemesterOption>,
    selectedId: SemesterId?,
    onSelect: (SemesterId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedId, semesters) {
        val index = semesters.indexOfFirst { it.id == selectedId }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        reverseLayout = true,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(semesters, key = { it.id.value }) { semester ->
            SemesterChip(
                label = semester.label.asText(),
                isSelected = semester.id == selectedId,
                onClick = { onSelect(semester.id) },
            )
        }
    }
}

@Composable
private fun SemesterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) palette.primary else palette.surfaceContainer,
        label = "SemesterChipBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) palette.onPrimary else palette.onSurface,
        label = "SemesterChipContent",
    )
    Text(
        text = label,
        style = MpeixTheme.typography.titleSmall,
        color = contentColor,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(CircleShape)
            .background(backgroundColor, CircleShape)
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun SemesterLabel.asText(): String =
    when (this) {
        is SemesterLabel.SeasonYear -> when (season) {
            SemesterSeason.Autumn -> stringResource(Strings.bars_semester_autumn, startYear, endYear)
            SemesterSeason.Spring -> stringResource(Strings.bars_semester_spring, startYear, endYear)
        }

        is SemesterLabel.Raw -> text
    }

private val PreviewSemesterOptions = listOf(
    SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
    SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
    SemesterOption(SemesterId("25"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2024, 2025)),
)

@PreviewLightDark
@Composable
private fun SemesterSelectorPreview() {
    MpeixTheme {
        Box(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(vertical = 8.dp),
        ) {
            SemesterSelector(
                semesters = PreviewSemesterOptions,
                selectedId = SemesterId("27"),
                onSelect = {},
            )
        }
    }
}

@Preview(widthDp = 320, fontScale = 1.5f, locale = "ru")
@Composable
private fun SemesterSelectorLargeFontPreview() {
    MpeixTheme {
        Box(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(vertical = 8.dp),
        ) {
            SemesterSelector(
                semesters = PreviewSemesterOptions,
                selectedId = SemesterId("26"),
                onSelect = {},
            )
        }
    }
}
