package com.ljyh.mei.ui.screen.comment.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.ljyh.mei.R
import com.ljyh.mei.data.model.api.CommentSortType
import com.ljyh.mei.ui.navigation.meiloxHeaderAction
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioMenuAnchorState
import io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioSheetButton

/** The page owns the popup while its button participates in the shared navigation bar. */
@Composable
fun CommentSortAction(
    sortType: CommentSortType,
    onSortTypeChange: (CommentSortType) -> Unit,
): GlasmioHeaderAction {
    var expanded by remember { mutableStateOf(false) }
    val anchor = rememberGlasmioMenuAnchorState()
    val label = commentSortLabel(sortType)
    CommentSortMenu(sortType, onSortTypeChange, expanded, { expanded = it }, menuAnchor = anchor)
    return meiloxHeaderAction(
        key = "sort",
        contentDescription = label,
        onClick = { expanded = true },
        visualKey = sortType,
        menuAnchor = anchor,
    ) { Text(label, color = LocalGlassColors.current.accent) }
}

@Composable
internal fun CommentSheetSortButton(sortType: CommentSortType, onSortTypeChange: (CommentSortType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    CommentSortMenu(sortType, onSortTypeChange, expanded, { expanded = it }) { onClick ->
        GlasmioSheetButton(onClick = onClick) { Text(commentSortLabel(sortType)) }
    }
}

@Composable
private fun CommentSortMenu(
    sortType: CommentSortType,
    onSortTypeChange: (CommentSortType) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    menuAnchor: GlasmioMenuAnchorState? = null,
    anchor: @Composable (() -> Unit) -> Unit = {},
) {
    GlasmioMenu(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        itemCount = CommentSortType.entries.size,
        menuAnchorState = menuAnchor,
        externalAnchorBounds = menuAnchor?.liveBounds,
        anchor = anchor,
    ) { childBackdrop, close ->
        CommentSortType.entries.forEach { type ->
            GlasmioMenuItem(
                title = commentSortLabel(type),
                onClick = {
                    onSortTypeChange(type)
                    close()
                },
                checked = sortType == type,
                backdrop = childBackdrop,
            )
        }
    }
}

@Composable
private fun commentSortLabel(type: CommentSortType): String = stringResource(
    when (type) {
        CommentSortType.RECOMMEND -> R.string.comment_sort_recommended
        CommentSortType.HOT -> R.string.comment_sort_hot
        CommentSortType.TIME -> R.string.comment_sort_latest
    },
)
