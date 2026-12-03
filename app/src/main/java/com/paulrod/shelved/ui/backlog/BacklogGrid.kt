package com.paulrod.shelved.ui.backlog

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.paulrod.shelved.data.model.Game
import com.paulrod.shelved.ui.components.GameCard

internal fun LazyGridScope.backlogGames(
    games: List<Game>,
    selectedGameIds: Set<String>,
    onSelect: (Game) -> Unit,
    onLongPress: (Game) -> Unit,
) {
    items(games, key = { it.id }) { game ->
        GameCard(
            game = game,
            selected = game.id in selectedGameIds,
            onLongClick = { onLongPress(game) },
            onClick = { onSelect(game) },
        )
    }
    fullWidthItem { Spacer(Modifier.height(8.dp)) }
}

/** A grid row that spans every column, for headers and empty states. */
internal fun LazyGridScope.fullWidthItem(
    key: Any? = null,
    content: @Composable LazyGridItemScope.() -> Unit,
) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}
