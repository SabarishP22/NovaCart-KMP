package com.dev.novacart.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Hand-drawn 24dp icon set, so the app needs no icon dependency on either platform. */
object NovaIcons {
    val Home = strokeIcon { home() }
    val Grid = strokeIcon { grid() }
    val Heart = strokeIcon { heart() }
    val HeartFilled = fillIcon { heart() }
    val Bag = strokeIcon { bag() }
    val Person = strokeIcon { person() }
    val Search = strokeIcon { search() }
    val Back = strokeIcon { back() }
    val Close = strokeIcon { cross() }
    val Plus = strokeIcon { plus() }
    val Minus = strokeIcon { minus() }
    val Filter = strokeIcon { sliders() }
    val Check = strokeIcon { check() }
    val Pin = strokeIcon { pin() }
    val Card = strokeIcon { card() }
    val Truck = strokeIcon { truck() }
    val Settings = strokeIcon { sliders() }
    val Bell = strokeIcon { bell() }
    val Help = strokeIcon { help() }
    val Chevron = strokeIcon { chevron() }
    val Star = strokeIcon { star() }
    val Trash = strokeIcon { trash() }
    val SignOut = strokeIcon { signOut() }
    val StarFilled = fillIcon { star() }
    val Tag = strokeIcon { tag() }
    val Clock = strokeIcon { clock() }
    val Bolt = fillIcon { bolt() }
    val Refresh = strokeIcon { refresh() }
    val Return = strokeIcon { returnArrow() }
    val Gift = strokeIcon { gift() }
    val Eye = strokeIcon { eye() }
    val Ruler = strokeIcon { ruler() }
    val Shield = strokeIcon { shield() }
    val Edit = strokeIcon { edit() }
    val ListView = strokeIcon { listLines() }
}

/** Builds a 1.6px outline icon from [block]. */
private fun strokeIcon(block: PathBuilder.() -> Unit): ImageVector = ImageVector.Builder(
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) { block() }
}.build()

/** Builds a solid icon from [block]. */
private fun fillIcon(block: PathBuilder.() -> Unit): ImageVector = ImageVector.Builder(
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(fill = SolidColor(Color.Black)) { block() }
}.build()

/** Path for the home glyph. */
private fun PathBuilder.home() {
    moveTo(4f, 11f)
    lineTo(12f, 4.5f)
    lineTo(20f, 11f)
    lineTo(20f, 20f)
    lineTo(14.5f, 20f)
    lineTo(14.5f, 14f)
    lineTo(9.5f, 14f)
    lineTo(9.5f, 20f)
    lineTo(4f, 20f)
    close()
}

/** Path for the grid glyph. */
private fun PathBuilder.grid() {
    square(4f, 4f)
    square(14f, 4f)
    square(4f, 14f)
    square(14f, 14f)
}

/** Path for the square glyph. */
private fun PathBuilder.square(x: Float, y: Float) {
    moveTo(x, y)
    lineTo(x + 6f, y)
    lineTo(x + 6f, y + 6f)
    lineTo(x, y + 6f)
    close()
}

/** Path for the heart glyph. */
private fun PathBuilder.heart() {
    moveTo(12f, 19.4f)
    curveTo(12f, 19.4f, 4.8f, 14.6f, 4.8f, 9.6f)
    curveTo(4.8f, 7.2f, 6.6f, 5.5f, 8.8f, 5.5f)
    curveTo(10.2f, 5.5f, 11.4f, 6.2f, 12f, 7.3f)
    curveTo(12.6f, 6.2f, 13.8f, 5.5f, 15.2f, 5.5f)
    curveTo(17.4f, 5.5f, 19.2f, 7.2f, 19.2f, 9.6f)
    curveTo(19.2f, 14.6f, 12f, 19.4f, 12f, 19.4f)
    close()
}

/** Path for the bag glyph. */
private fun PathBuilder.bag() {
    moveTo(6.5f, 8f)
    lineTo(17.5f, 8f)
    lineTo(16.4f, 20f)
    lineTo(7.6f, 20f)
    close()
    moveTo(9f, 8f)
    curveTo(9f, 5.4f, 15f, 5.4f, 15f, 8f)
}

/** Path for the person glyph. */
private fun PathBuilder.person() {
    circle(12f, 8f, 3.1f)
    moveTo(5.5f, 19.5f)
    curveTo(6.4f, 15.8f, 8.8f, 14.2f, 12f, 14.2f)
    curveTo(15.2f, 14.2f, 17.6f, 15.8f, 18.5f, 19.5f)
}

/** Path for the circle glyph. */
private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    val k = r * 0.5523f
    moveTo(cx + r, cy)
    curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
    curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
    curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
    curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
    close()
}

/** Path for the search glyph. */
private fun PathBuilder.search() {
    circle(10f, 10f, 5.2f)
    moveTo(14.2f, 14.2f)
    lineTo(20f, 20f)
}

/** Path for the back glyph. */
private fun PathBuilder.back() {
    moveTo(15f, 5f)
    lineTo(8f, 12f)
    lineTo(15f, 19f)
    moveTo(8f, 12f)
    lineTo(20f, 12f)
}

/** Path for the cross glyph. */
private fun PathBuilder.cross() {
    moveTo(6f, 6f)
    lineTo(18f, 18f)
    moveTo(18f, 6f)
    lineTo(6f, 18f)
}

/** Path for the plus glyph. */
private fun PathBuilder.plus() {
    moveTo(12f, 5f)
    lineTo(12f, 19f)
    moveTo(5f, 12f)
    lineTo(19f, 12f)
}

/** Path for the minus glyph. */
private fun PathBuilder.minus() {
    moveTo(5f, 12f)
    lineTo(19f, 12f)
}

/** Path for the sliders glyph. */
private fun PathBuilder.sliders() {
    moveTo(4f, 7f)
    lineTo(20f, 7f)
    moveTo(4f, 12f)
    lineTo(20f, 12f)
    moveTo(4f, 17f)
    lineTo(20f, 17f)
    circle(9f, 7f, 1.6f)
    circle(15f, 12f, 1.6f)
    circle(8f, 17f, 1.6f)
}

/** Path for the check glyph. */
private fun PathBuilder.check() {
    moveTo(5f, 12.5f)
    lineTo(10f, 17.5f)
    lineTo(19f, 7f)
}

/** Path for the pin glyph. */
private fun PathBuilder.pin() {
    moveTo(12f, 21f)
    curveTo(12f, 21f, 6f, 14.5f, 6f, 10f)
    curveTo(6f, 6.7f, 8.7f, 4.5f, 12f, 4.5f)
    curveTo(15.3f, 4.5f, 18f, 6.7f, 18f, 10f)
    curveTo(18f, 14.5f, 12f, 21f, 12f, 21f)
    close()
    circle(12f, 10f, 1.8f)
}

/** Path for the card glyph. */
private fun PathBuilder.card() {
    moveTo(3.5f, 7f)
    lineTo(20.5f, 7f)
    lineTo(20.5f, 17.5f)
    lineTo(3.5f, 17.5f)
    close()
    moveTo(3.5f, 10.5f)
    lineTo(20.5f, 10.5f)
}

/** Path for the truck glyph. */
private fun PathBuilder.truck() {
    moveTo(3f, 7.5f)
    lineTo(14f, 7.5f)
    lineTo(14f, 16.5f)
    lineTo(3f, 16.5f)
    close()
    moveTo(14f, 10.5f)
    lineTo(18f, 10.5f)
    lineTo(20.5f, 13.5f)
    lineTo(20.5f, 16.5f)
    lineTo(14f, 16.5f)
    circle(7f, 18.2f, 1.5f)
    circle(17f, 18.2f, 1.5f)
}

/** Path for the bell glyph. */
private fun PathBuilder.bell() {
    moveTo(6.5f, 16f)
    lineTo(17.5f, 16f)
    lineTo(16.2f, 14.4f)
    lineTo(16.2f, 10.2f)
    curveTo(16.2f, 7.4f, 14.4f, 5.4f, 12f, 5.4f)
    curveTo(9.6f, 5.4f, 7.8f, 7.4f, 7.8f, 10.2f)
    lineTo(7.8f, 14.4f)
    close()
    moveTo(10f, 16.4f)
    curveTo(10.4f, 18f, 13.6f, 18f, 14f, 16.4f)
}

/** Path for the help glyph. */
private fun PathBuilder.help() {
    circle(12f, 12f, 8f)
    moveTo(9.4f, 9.4f)
    curveTo(9.6f, 8f, 10.6f, 7.2f, 12f, 7.2f)
    curveTo(13.6f, 7.2f, 14.7f, 8.2f, 14.7f, 9.5f)
    curveTo(14.7f, 11f, 12f, 11.2f, 12f, 13.2f)
    moveTo(12f, 16.6f)
    lineTo(12.01f, 16.6f)
}

/** Path for the chevron glyph. */
private fun PathBuilder.chevron() {
    moveTo(9f, 5f)
    lineTo(16f, 12f)
    lineTo(9f, 19f)
}

/** Path for the star glyph. */
private fun PathBuilder.star() {
    moveTo(12f, 3.5f)
    lineTo(14.4f, 8.8f)
    lineTo(20.2f, 9.3f)
    lineTo(15.8f, 13.2f)
    lineTo(17.1f, 19f)
    lineTo(12f, 16.1f)
    lineTo(6.9f, 19f)
    lineTo(8.2f, 13.2f)
    lineTo(3.8f, 9.3f)
    lineTo(9.6f, 8.8f)
    close()
}

/** Path for the trash glyph. */
private fun PathBuilder.trash() {
    moveTo(5f, 7.5f)
    lineTo(19f, 7.5f)
    moveTo(9f, 7.5f)
    lineTo(9.4f, 5.5f)
    lineTo(14.6f, 5.5f)
    lineTo(15f, 7.5f)
    moveTo(7f, 7.5f)
    lineTo(8f, 19f)
    lineTo(16f, 19f)
    lineTo(17f, 7.5f)
}

/** Path for the signOut glyph. */
private fun PathBuilder.signOut() {
    moveTo(10f, 7f)
    lineTo(10f, 5.5f)
    lineTo(19f, 5.5f)
    lineTo(19f, 18.5f)
    lineTo(10f, 18.5f)
    lineTo(10f, 17f)
    moveTo(4.5f, 12f)
    lineTo(14f, 12f)
    moveTo(11.5f, 9f)
    lineTo(14.5f, 12f)
    lineTo(11.5f, 15f)
}

/** Path for the tag glyph. */
private fun PathBuilder.tag() {
    moveTo(4f, 12.5f)
    lineTo(4f, 4.5f)
    lineTo(12f, 4.5f)
    lineTo(20f, 12.5f)
    lineTo(12f, 20.5f)
    close()
    moveTo(8.5f, 8.5f)
    lineTo(8.51f, 8.5f)
}

/** Path for the clock glyph. */
private fun PathBuilder.clock() {
    circle(12f, 12f, 8.5f)
    moveTo(12f, 7.5f)
    lineTo(12f, 12f)
    lineTo(15f, 14f)
}

/** Path for the bolt glyph. */
private fun PathBuilder.bolt() {
    moveTo(13.5f, 2.5f)
    lineTo(5f, 13.5f)
    lineTo(11f, 13.5f)
    lineTo(10f, 21.5f)
    lineTo(19f, 10f)
    lineTo(13f, 10f)
    close()
}

/** Path for the refresh glyph. */
private fun PathBuilder.refresh() {
    moveTo(19f, 12f)
    curveTo(19f, 15.9f, 15.9f, 19f, 12f, 19f)
    curveTo(8.1f, 19f, 5f, 15.9f, 5f, 12f)
    curveTo(5f, 8.1f, 8.1f, 5f, 12f, 5f)
    lineTo(16.5f, 5f)
    moveTo(14f, 2.5f)
    lineTo(16.5f, 5f)
    lineTo(14f, 7.5f)
}

/** Path for the return glyph. */
private fun PathBuilder.returnArrow() {
    moveTo(9f, 6f)
    lineTo(5f, 10f)
    lineTo(9f, 14f)
    moveTo(5f, 10f)
    lineTo(15f, 10f)
    curveTo(17.5f, 10f, 19.5f, 12f, 19.5f, 14.5f)
    curveTo(19.5f, 17f, 17.5f, 19f, 15f, 19f)
    lineTo(11f, 19f)
}

/** Path for the gift glyph. */
private fun PathBuilder.gift() {
    moveTo(4f, 9f)
    lineTo(20f, 9f)
    lineTo(20f, 12.5f)
    lineTo(4f, 12.5f)
    close()
    moveTo(5.5f, 12.5f)
    lineTo(5.5f, 20f)
    lineTo(18.5f, 20f)
    lineTo(18.5f, 12.5f)
    moveTo(12f, 9f)
    lineTo(12f, 20f)
    moveTo(12f, 9f)
    curveTo(10f, 5f, 6.5f, 5.5f, 8f, 8f)
    moveTo(12f, 9f)
    curveTo(14f, 5f, 17.5f, 5.5f, 16f, 8f)
}

/** Path for the eye glyph. */
private fun PathBuilder.eye() {
    moveTo(2.5f, 12f)
    curveTo(5f, 7f, 8.5f, 5f, 12f, 5f)
    curveTo(15.5f, 5f, 19f, 7f, 21.5f, 12f)
    curveTo(19f, 17f, 15.5f, 19f, 12f, 19f)
    curveTo(8.5f, 19f, 5f, 17f, 2.5f, 12f)
    close()
    circle(12f, 12f, 3f)
}

/** Path for the ruler glyph. */
private fun PathBuilder.ruler() {
    moveTo(3f, 9f)
    lineTo(21f, 9f)
    lineTo(21f, 15f)
    lineTo(3f, 15f)
    close()
    moveTo(7f, 9f)
    lineTo(7f, 12f)
    moveTo(11f, 9f)
    lineTo(11f, 12.5f)
    moveTo(15f, 9f)
    lineTo(15f, 12f)
}

/** Path for the shield glyph. */
private fun PathBuilder.shield() {
    moveTo(12f, 3f)
    lineTo(19.5f, 6f)
    lineTo(19.5f, 11.5f)
    curveTo(19.5f, 16f, 16f, 19.5f, 12f, 21f)
    curveTo(8f, 19.5f, 4.5f, 16f, 4.5f, 11.5f)
    lineTo(4.5f, 6f)
    close()
    moveTo(9f, 12f)
    lineTo(11.2f, 14.2f)
    lineTo(15.2f, 10f)
}

/** Path for the edit glyph. */
private fun PathBuilder.edit() {
    moveTo(4f, 20f)
    lineTo(8f, 19f)
    lineTo(19f, 8f)
    lineTo(16f, 5f)
    lineTo(5f, 16f)
    close()
    moveTo(14f, 7f)
    lineTo(17f, 10f)
}

/** Path for the list-view glyph. */
private fun PathBuilder.listLines() {
    moveTo(9f, 6.5f)
    lineTo(20f, 6.5f)
    moveTo(9f, 12f)
    lineTo(20f, 12f)
    moveTo(9f, 17.5f)
    lineTo(20f, 17.5f)
    moveTo(4.5f, 6.5f)
    lineTo(4.51f, 6.5f)
    moveTo(4.5f, 12f)
    lineTo(4.51f, 12f)
    moveTo(4.5f, 17.5f)
    lineTo(4.51f, 17.5f)
}
