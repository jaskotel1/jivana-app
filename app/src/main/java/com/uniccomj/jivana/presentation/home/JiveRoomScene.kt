package com.uniccomj.jivana.presentation.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.zIndex
import com.uniccomj.jivana.R

internal const val RoomAspectRatio = 1087f / 1446f

/** Positions and sizes share the base artwork's coordinate space. Assets keep their own aspect ratio. */
internal data class RoomSlot(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val anchorX: Float,
    val anchorY: Float,
    val layer: Float,
    @param:DrawableRes val defaultAsset: Int
)

internal val DefaultRoomSlots = listOf(
    RoomSlot("lamp", .71f, 0f, .23f, .5f, 0f, 10f, R.drawable.jive_room_lamp),
    RoomSlot("rug", .50f, .94f, .72f, .5f, 1f, 20f, R.drawable.jive_room_rug),
    RoomSlot("floor_plant", .88f, .77f, .26f, .5f, 1f, 30f, R.drawable.jive_room_floor_plant),
    RoomSlot("bookshelf", .15f, .82f, .24f, .5f, 1f, 40f, R.drawable.jive_room_bookshelf),
    RoomSlot("sofa", .82f, .83f, .40f, .5f, 1f, 40f, R.drawable.jive_room_sofa),
    RoomSlot("shelf_plant", .11f, .492f, .19f, .5f, 1f, 50f, R.drawable.jive_room_shelf_plant),
    RoomSlot(
        "shelf_plant_small",
        .235f,
        .492f,
        .12f,
        .5f,
        1f,
        50f,
        R.drawable.jive_room_shelf_plant_small
    ),
    RoomSlot("pouf", .11f, .89f, .20f, .5f, 1f, 60f, R.drawable.jive_room_pouf)
)

/** Decorative layers have no accessibility focus; the existing character owns its semantics. */
@Composable
internal fun JiveRoomScene(
    modifier: Modifier = Modifier,
    slots: List<RoomSlot> = DefaultRoomSlots,
    assets: Map<String, Int> = emptyMap(),
    character: @Composable (Modifier) -> Unit = {}
) {
    BoxWithConstraints(modifier.aspectRatio(RoomAspectRatio).clipToBounds().testTag("jive_room")) {
        Image(
            painterResource(R.drawable.jive_room_base),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        slots.forEach { slot ->
            val painter = painterResource(assets[slot.id] ?: slot.defaultAsset)
            val width = maxWidth * slot.width
            val ratio = painter.intrinsicSize.width / painter.intrinsicSize.height
            val height = width / ratio
            Image(
                painter,
                contentDescription = null,
                modifier = Modifier
                    .offset(
                        maxWidth * slot.x - width * slot.anchorX,
                        maxHeight * slot.y - height * slot.anchorY
                    )
                    .width(width).aspectRatio(ratio).zIndex(slot.layer)
                    .testTag("room_${slot.id}")
            )
        }
        // The original renderer owns shadow (70), character (80) and emotional effects (90).
        val characterWidth = maxWidth * .48f
        Box(
            Modifier.offset(maxWidth * .5f - characterWidth / 2, maxHeight * .91f - characterWidth)
                .width(characterWidth).aspectRatio(1f).zIndex(80f)
        ) {
            character(Modifier.fillMaxSize())
        }
    }
}
