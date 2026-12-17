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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import com.uniccomj.jivana.R
import kotlin.math.roundToInt

internal const val RoomAspectRatio = 1087f / 1446f
internal const val RoomViewportFraction = .81f
internal const val RoomViewportAspectRatio = RoomAspectRatio / RoomViewportFraction
internal const val RoomCharacterWidth = .72f
internal const val RoomCharacterBottom = .782f
private const val RoomCharacterCenterX = .5f
private const val RoomCharacterLayer = 80f

internal data class RoomSupport(val slotId: String, val surfaceY: Float)

/** Positions and sizes share the base artwork's coordinate space. Assets keep their own aspect ratio. */
internal data class RoomSlot(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val anchorX: Float,
    val anchorY: Float,
    val layer: Float,
    @param:DrawableRes val defaultAsset: Int,
    val support: RoomSupport? = null
)

internal val DefaultRoomSlots = listOf(
    RoomSlot("lamp", .66f, 0f, .245f, .5f, 2f / 284f, 10f, R.drawable.jive_room_lamp),
    RoomSlot(
        "hanging_plant",
        .90f,
        0f,
        .19f,
        .5f,
        4f / 341f,
        10f,
        R.drawable.jive_room_hanging_plant
    ),
    RoomSlot("rug", .50f, .80f, .82f, .5f, 1f, 20f, R.drawable.jive_room_rug),
    RoomSlot("floor_plant", .79f, .70f, .3055f, .5f, .985f, 30f, R.drawable.jive_room_floor_plant),
    RoomSlot(
        "left_floor_plant",
        .04f,
        .785f,
        .18f,
        .5f,
        .985f,
        55f,
        R.drawable.jive_room_left_floor_plant
    ),
    RoomSlot("bookshelf", .125f, .73f, .245f, .5f, 1f, 40f, R.drawable.jive_room_bookshelf),
    RoomSlot("sofa", .93f, .75f, .47f, .5f, 1f, 40f, R.drawable.jive_room_sofa),
    RoomSlot(
        "shelf_plant", .09f, 0f, .17f, .5f, 260f / 263f, 50f,
        R.drawable.jive_room_shelf_plant, RoomSupport("bookshelf", 5f / 408f)
    ),
    RoomSlot(
        "shelf_plant_small", .20f, 0f, .105f, .5f, 199f / 203f, 50f,
        R.drawable.jive_room_shelf_plant_small, RoomSupport("bookshelf", 6f / 408f)
    ),
    RoomSlot("pouf", .233f, .78f, .18f, .5f, 1f, 60f, R.drawable.jive_room_pouf)
)

/** Decorative layers have no accessibility focus; the existing character owns its semantics. */
@Composable
internal fun JiveRoomScene(
    modifier: Modifier = Modifier,
    slots: List<RoomSlot> = DefaultRoomSlots,
    assets: Map<String, Int> = emptyMap(),
    character: @Composable (Modifier) -> Unit = {}
) {
    // One uncropped design frame for every layer, clipped by a shorter viewport.
    // Only the unused foreground floor is cropped; no image is stretched.
    Layout(
        content = { RoomFrame(slots, assets, character) },
        modifier = modifier.aspectRatio(RoomViewportAspectRatio).clipToBounds().testTag("jive_room")
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = (width / RoomAspectRatio).roundToInt()
        val frame = measurables.single().measure(Constraints.fixed(width, height))
        layout(width, (height * RoomViewportFraction).roundToInt()) { frame.place(0, 0) }
    }
}

@Composable
private fun RoomFrame(
    slots: List<RoomSlot>,
    assets: Map<String, Int>,
    character: @Composable (Modifier) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Image(painterResource(R.drawable.jive_room_base), null, Modifier.fillMaxSize())
        slots.forEach { slot -> RoomEquipment(slot, slots, assets, maxWidth, maxHeight) }
        // Renderer owns the unchanged shadow (70), character (80) and effects (90).
        // A 72% square canvas renders a roughly 35.5% visible silhouette, preserving animation margins.
        val characterWidth = maxWidth * RoomCharacterWidth
        Box(
            Modifier.offset(
                maxWidth * RoomCharacterCenterX - characterWidth / 2,
                maxHeight * RoomCharacterBottom - characterWidth
            )
                .width(characterWidth).aspectRatio(1f).zIndex(RoomCharacterLayer)
        ) { character(Modifier.fillMaxSize()) }
    }
}

@Composable
private fun RoomEquipment(
    slot: RoomSlot,
    slots: List<RoomSlot>,
    assets: Map<String, Int>,
    sceneWidth: Dp,
    sceneHeight: Dp
) {
    val painter = painterResource(assets[slot.id] ?: slot.defaultAsset)
    val width = sceneWidth * slot.width
    val ratio = painter.intrinsicSize.width / painter.intrinsicSize.height
    val height = width / ratio
    val support = slot.support
    val baseY = if (support == null) {
        sceneHeight * slot.y
    } else {
        val parent = slots.first { it.id == support.slotId }
        val parentPainter = painterResource(assets[parent.id] ?: parent.defaultAsset)
        val parentHeight =
            sceneWidth * parent.width * parentPainter.intrinsicSize.height /
                parentPainter.intrinsicSize.width
        sceneHeight * parent.y + parentHeight * (support.surfaceY - parent.anchorY)
    }
    Image(
        painter,
        null,
        Modifier.offset(sceneWidth * slot.x - width * slot.anchorX, baseY - height * slot.anchorY)
            .width(width).aspectRatio(ratio).zIndex(slot.layer).testTag("room_${slot.id}")
    )
}
