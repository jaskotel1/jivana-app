package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Viewport fractions measured against the Stage 1 artwork, above the animated hair.
private data class BubbleArea(val left: Float, val top: Float, val right: Float, val bottom: Float)

private val belowLamp = BubbleArea(.225f, .284f, .80f, .385f)
private val leftOfLamp = BubbleArea(.095f, .154f, .54f, .385f)
private val BubbleHorizontalPadding = 12.dp
private val BubbleVerticalPadding = 5.dp
private val BubbleTail = 5.dp

@Composable
internal fun HomeRoomMessage(
    message: String?,
    hidden: Boolean,
    returning: Boolean,
    tagPrefix: String = "home",
    room: @Composable () -> Unit
) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyMedium.copy(
        fontWeight = FontWeight.SemiBold,
        lineHeight = 17.sp,
        textAlign = TextAlign.Center
    )
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val scene = subcompose("room", room).single().measure(constraints)
        val width = scene.width
        val height = scene.height
        if (message == null) {
            return@SubcomposeLayout layout(width, height) { scene.place(0, 0) }
        }
        val padding = 2 * BubbleHorizontalPadding.roundToPx()
        val tail = if (hidden) 0 else BubbleTail.roundToPx()
        val areas = if (returning) listOf(leftOfLamp, belowLamp) else listOf(belowLamp, leftOfLamp)
        val area = areas.firstOrNull {
            val available = ((it.right - it.left) * width).roundToInt() - padding
            available > 0 && measurer.measure(
                AnnotatedString(message),
                style,
                constraints = Constraints(maxWidth = available)
            ).size.height + 2 * BubbleVerticalPadding.roundToPx() + tail <=
                (it.bottom * height).roundToInt() -
                maxOf((it.top * height).roundToInt(), 62.dp.roundToPx())
        }
        val left = (area?.left?.times(width))?.roundToInt() ?: 16.dp.roundToPx()
        val right = (area?.right?.times(width))?.roundToInt() ?: width - left
        val above = area != null
        val bubble = subcompose("message") {
            HomeMessageBubble(
                message,
                style,
                if (above && !hidden) BubbleTail else 0.dp,
                if (area == leftOfLamp) .88f else .5f,
                above,
                tagPrefix
            )
        }.single().measure(Constraints(maxWidth = (right - left).coerceAtLeast(1)))
        val gap = if (above) 0 else 8.dp.roundToPx()
        val extra = if (above) 0 else gap + bubble.height
        layout(width, height + extra) {
            scene.place(0, 0)
            val x = left + (right - left - bubble.width) / 2
            val y = if (area == null) {
                height + gap
            } else {
                maxOf((area.top * height).roundToInt(), 62.dp.roundToPx())
            }
            bubble.place(x, y)
        }
    }
}

@Composable
private fun HomeMessageBubble(
    message: String,
    style: TextStyle,
    tail: Dp,
    tailPosition: Float,
    inRoom: Boolean,
    tagPrefix: String
) {
    val color = MaterialTheme.colorScheme.surfaceContainerLowest
    Box(
        Modifier.testTag(
            if (inRoom) "${tagPrefix}_message_in_room" else "${tagPrefix}_message_below_room"
        )
            .drawBehind {
                if (tail > 0.dp) {
                    val y = size.height - tail.toPx()
                    val x = size.width * tailPosition
                    val path = Path().apply {
                        moveTo(x - 7.dp.toPx(), y - 1.dp.toPx())
                        lineTo(x + 7.dp.toPx(), y - 1.dp.toPx())
                        lineTo(x, size.height)
                        close()
                    }
                    drawPath(path, color)
                }
            }.padding(bottom = tail)
    ) {
        Surface(color = color, shape = MaterialTheme.shapes.large) {
            Text(
                message,
                Modifier.testTag("${tagPrefix}_jive_message")
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(
                        horizontal = BubbleHorizontalPadding,
                        vertical = BubbleVerticalPadding
                    ),
                style = style
            )
        }
    }
}
