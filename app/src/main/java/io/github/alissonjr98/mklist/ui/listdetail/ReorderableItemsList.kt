package io.github.alissonjr98.mklist.ui.listdetail

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.accentColor
import io.github.alissonjr98.mklist.ui.components.icon
import io.github.alissonjr98.mklist.ui.components.shortLabelRes

/**
 * Lista com reordenacao por arrastar (drag-and-drop na alca) e botoes acessiveis
 * de subir/descer para TalkBack. Persiste a ordem final em uma unica transacao ao soltar.
 */
@Composable
fun ReorderableItemsList(
    items: List<ShoppingItem>,
    darkTheme: Boolean,
    onCommitOrder: (List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    var localList by remember { mutableStateOf(items) }
    var draggedItemId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()

    // Sincroniza quando nao estiver arrastando
    LaunchedEffect(items) {
        if (draggedItemId == null) {
            localList = items
        }
    }

    fun swapAndCommit(fromIndex: Int, toIndex: Int, commitImmediately: Boolean) {
        if (fromIndex == toIndex || fromIndex !in localList.indices || toIndex !in localList.indices) return
        val mutable = localList.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        localList = mutable
        if (commitImmediately) {
            onCommitOrder(mutable.map { it.id })
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = stringResource(R.string.detail_reorder_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = localList,
                key = { _, item -> "reorder_${item.id}" }
            ) { index, item ->
                val isDragging = draggedItemId == item.id
                val categoryColor = item.category.accentColor(darkTheme)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        },
                    tonalElevation = if (isDragging) 6.dp else 1.dp,
                    shadowElevation = if (isDragging) 8.dp else 0.dp,
                    color = if (isDragging) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = stringResource(R.string.detail_drag_handle_cd, item.name),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .padding(12.dp)
                                .pointerInput(item.id) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggedItemId = item.id
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            val currentIdx = localList.indexOfFirst { it.id == item.id }
                                            if (currentIdx == -1) return@detectDragGestures
                                            val visibleInfo = listState.layoutInfo.visibleItemsInfo
                                                .firstOrNull { it.key == "reorder_${item.id}" }
                                            val rowHeight = (visibleInfo?.size ?: 140).coerceAtLeast(80)
                                            if (dragOffsetY > rowHeight * 0.65f && currentIdx < localList.lastIndex) {
                                                swapAndCommit(currentIdx, currentIdx + 1, commitImmediately = false)
                                                dragOffsetY -= rowHeight
                                            } else if (dragOffsetY < -rowHeight * 0.65f && currentIdx > 0) {
                                                swapAndCommit(currentIdx, currentIdx - 1, commitImmediately = false)
                                                dragOffsetY += rowHeight
                                            }
                                        },
                                        onDragEnd = {
                                            draggedItemId = null
                                            dragOffsetY = 0f
                                            onCommitOrder(localList.map { it.id })
                                        },
                                        onDragCancel = {
                                            draggedItemId = null
                                            dragOffsetY = 0f
                                            localList = items
                                        }
                                    )
                                }
                        )

                        Icon(
                            imageVector = item.category.icon,
                            contentDescription = null,
                            tint = categoryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatQuantity(item.quantity)} ${stringResource(item.unit.shortLabelRes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { swapAndCommit(index, index - 1, commitImmediately = true) },
                            enabled = index > 0
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = stringResource(R.string.detail_move_up_cd, item.name)
                            )
                        }
                        IconButton(
                            onClick = { swapAndCommit(index, index + 1, commitImmediately = true) },
                            enabled = index < localList.lastIndex
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = stringResource(R.string.detail_move_down_cd, item.name)
                            )
                        }
                    }
                }
            }
        }
    }
}
