package kekmech.ru.feature_bars_impl.presentation.screen.main.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_shimmer.shimmer
import kekmech.ru.ui_theme.theme.MpeixTheme

private const val SHIMMER_DISCIPLINES_COUNT = 4
private val LineShape = RoundedCornerShape(8.dp)
private val CardShape = RoundedCornerShape(12.dp)
private val SemesterChipHeight = 39.dp
private val SemesterChipWidths = listOf(144.dp, 140.dp, 144.dp)

/**
 * Full-screen skeleton matching the logged-in BARS screen layout while initial data loads:
 * UpdatedAt caption, right-aligned round semester pills, Attendance section, and Disciplines section.
 */
@Composable
internal fun BarsContentShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shimmer(),
    ) {
        UpdatedAtPlaceholder(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        )
        SemesterSelectorPlaceholder(
            modifier = Modifier.padding(bottom = 8.dp),
        )
        SectionHeaderPlaceholder(
            width = 148.dp,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        AttendanceBlockPlaceholder(
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SectionHeaderPlaceholder(
            width = 132.dp,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
        DisciplineCardsPlaceholder(
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Standalone shimmer matching [kekmech.ru.feature_bars_impl.presentation.compose.UpdatedAtCaption] height. */
@Composable
internal fun UpdatedAtShimmer(modifier: Modifier = Modifier) {
    UpdatedAtPlaceholder(modifier = modifier.shimmer())
}

/** Standalone shimmer matching [AttendanceBlock] while switching semesters. */
@Composable
internal fun AttendanceBlockShimmer(modifier: Modifier = Modifier) {
    AttendanceBlockPlaceholder(modifier = modifier.shimmer())
}

/** Standalone shimmer for discipline cards while switching semesters. */
@Composable
internal fun DisciplineCardsShimmer(modifier: Modifier = Modifier) {
    DisciplineCardsPlaceholder(modifier = modifier.shimmer())
}

@Composable
private fun UpdatedAtPlaceholder(modifier: Modifier = Modifier) {
    val lineColor = MpeixTheme.palette.outlineVariant
    Row(
        modifier = modifier.height(19.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(16.dp)
                .background(lineColor, CircleShape)
        )
        Box(
            Modifier
                .width(160.dp)
                .height(14.dp)
                .background(lineColor, LineShape)
        )
    }
}

@Composable
private fun SemesterSelectorPlaceholder(modifier: Modifier = Modifier) {
    val chipColor = MpeixTheme.palette.surfaceContainer
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        reverseLayout = true,
        userScrollEnabled = false,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(SemesterChipWidths) { width ->
            Box(
                Modifier
                    .width(width)
                    .height(SemesterChipHeight)
                    .background(chipColor, CircleShape)
            )
        }
    }
}

@Composable
private fun SectionHeaderPlaceholder(
    width: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(
            Modifier
                .width(width)
                .height(22.dp)
                .background(MpeixTheme.palette.outlineVariant, LineShape)
        )
    }
}

@Composable
private fun AttendanceBlockPlaceholder(modifier: Modifier = Modifier) {
    val lineColor = MpeixTheme.palette.outlineVariant
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(MpeixTheme.palette.surfaceContainer, CardShape)
            .padding(16.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.65f)
                .height(18.dp)
                .background(lineColor, LineShape)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(lineColor, CircleShape)
        )
    }
}

@Composable
private fun DisciplineCardsPlaceholder(modifier: Modifier = Modifier) {
    val lineColor = MpeixTheme.palette.outlineVariant
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        repeat(SHIMMER_DISCIPLINES_COUNT) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MpeixTheme.palette.surfaceContainer, CardShape)
                    .padding(vertical = 12.dp, horizontal = 16.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.7f)
                        .height(18.dp)
                        .background(lineColor, LineShape)
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .background(lineColor, LineShape)
                )
                Box(
                    Modifier
                        .width(56.dp)
                        .height(22.dp)
                        .background(lineColor, LineShape)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BarsContentShimmerPreview() {
    MpeixTheme {
        Box(Modifier.background(MpeixTheme.palette.surface)) {
            BarsContentShimmer()
        }
    }
}
