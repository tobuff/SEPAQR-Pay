package com.sepaqr.pay.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/** Liefert die Liste mit dem Eintrag an [from] an der Position [to]. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from == to || from !in indices || to !in indices) return this
    val result = toMutableList()
    result.add(to, result.removeAt(from))
    return result
}

/**
 * Zustand für "lange drücken und verschieben".
 *
 * Der gezogene Eintrag wird nicht frei über die Liste gelegt, sondern bei jedem
 * Überschreiten einer Zeilenhöhe mit dem Nachbarn getauscht; die Liste selbst behält
 * also immer eine gültige Reihenfolge und wird sofort gespeichert. Der Versatz innerhalb
 * der aktuellen Zeile bleibt als [dragOffsetY] erhalten, damit die Karte unter dem
 * Finger bleibt.
 */
class ReorderState internal constructor() {

    var draggedId by mutableStateOf<String?>(null)
        internal set

    var dragOffsetY by mutableFloatStateOf(0f)
        internal set

    private var index = -1
    private var step = 0f
    private var move: (Int, Int) -> Unit = { _, _ -> }

    /** Wird bei jeder Komposition neu gesetzt, damit der Callback nie veraltet. */
    fun bind(onMove: (Int, Int) -> Unit) {
        move = onMove
    }

    internal fun start(id: String, at: Int, itemHeight: Float, spacing: Float) {
        draggedId = id
        index = at
        step = itemHeight + spacing
        dragOffsetY = 0f
    }

    internal fun drag(dy: Float, lastIndex: Int) {
        dragOffsetY += dy
        if (step <= 0f) return
        while (dragOffsetY >= step && index < lastIndex) {
            move(index, index + 1)
            index += 1
            dragOffsetY -= step
        }
        while (dragOffsetY <= -step && index > 0) {
            move(index, index - 1)
            index -= 1
            dragOffsetY += step
        }
    }

    internal fun stop() {
        draggedId = null
        dragOffsetY = 0f
        index = -1
    }
}

@Composable
fun rememberReorderState(onMove: (Int, Int) -> Unit): ReorderState {
    val state = remember { ReorderState() }
    state.bind(onMove)
    return state
}

/**
 * Macht einen Listeneintrag per langem Drücken verschiebbar. [spacing] muss dem
 * Abstand der Liste entsprechen, damit die Tauschschwelle auf eine Zeile passt.
 */
@Composable
fun Modifier.reorderable(
    id: String,
    index: Int,
    itemCount: Int,
    state: ReorderState,
    spacing: Dp = 12.dp,
): Modifier {
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }
    var heightPx by remember { mutableIntStateOf(0) }
    val currentIndex by rememberUpdatedState(index)
    val currentItemCount by rememberUpdatedState(itemCount)
    val currentHeight by rememberUpdatedState(heightPx)
    val dragging = state.draggedId == id

    return this
        .zIndex(if (dragging) 1f else 0f)
        .graphicsLayer {
            translationY = if (dragging) state.dragOffsetY else 0f
            val scale = if (dragging) 1.03f else 1f
            scaleX = scale
            scaleY = scale
        }
        .onSizeChanged { heightPx = it.height }
        .pointerInput(id) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    state.start(id, currentIndex, currentHeight.toFloat(), spacingPx)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    state.drag(dragAmount.y, currentItemCount - 1)
                },
                onDragEnd = { state.stop() },
                onDragCancel = { state.stop() },
            )
        }
}
