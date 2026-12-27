package me.magnum.melonds.layout

import me.magnum.melonds.domain.model.Point
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.domain.model.layout.LayoutDisplay
import me.magnum.melonds.domain.model.layout.LayoutDisplayPair
import me.magnum.melonds.domain.model.layout.PositionedLayoutComponent
import me.magnum.melonds.domain.model.layout.ScreenLayout
import me.magnum.melonds.domain.model.layout.UILayout
import me.magnum.melonds.domain.model.layout.UILayoutVariant
import me.magnum.melonds.domain.model.ui.Orientation
import me.magnum.melonds.impl.layout.LayoutScaler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutScalerTest {
    private fun variant(width: Int, height: Int, orientation: Orientation = Orientation.PORTRAIT) = UILayoutVariant(
        uiSize = Point(width, height),
        uiInsets = Insets.Zero,
        orientation = orientation,
        folds = emptyList(),
        displays = LayoutDisplayPair(LayoutDisplay(0, LayoutDisplay.Type.BUILT_IN, width, height), null),
    )

    private val rects = mapOf(
        LayoutComponent.TOP_SCREEN to Rect(0, 0, 1080, 810),
        LayoutComponent.BUTTONS to Rect(466, 940, 367, 367),
        LayoutComponent.DPAD to Rect(461, 1310, 367, 367),
        LayoutComponent.BUTTON_L to Rect(0, 1012, 131, 131),
        LayoutComponent.BUTTON_R to Rect(949, 957, 131, 131),
        LayoutComponent.BOTTOM_SCREEN to Rect(0, 1710, 1080, 810),
    )
    private val layout = UILayout(ScreenLayout(rects.map { PositionedLayoutComponent(it.value, it.key) }), ScreenLayout())
    private val variants = mapOf(variant(1080, 2520) to layout)

    private fun scaleTo(width: Int, height: Int): Map<LayoutComponent, Rect> {
        return LayoutScaler.findAndScaleLayout(variants, variant(width, height))!!.mainScreenLayout.components!!.associate { it.component to it.rect }
    }

    @Test
    fun sameSizeIsUnchanged() {
        assertEquals(rects, scaleTo(1080, 2520))
    }

    @Test
    fun fitsOtherPhones() {
        for ((width, height) in listOf(1080 to 2400, 1440 to 3120, 1080 to 1920, 720 to 1600, 1440 to 3360)) {
            val scaled = scaleTo(width, height)
            val bounds = Rect(0, 0, width, height)
            scaled.forEach { (component, rect) ->
                assertTrue("$component $rect in $width x $height", bounds.contains(rect))
            }
            // Edges are kept
            assertEquals(0, scaled.getValue(LayoutComponent.TOP_SCREEN).y)
            assertEquals(height, scaled.getValue(LayoutComponent.BOTTOM_SCREEN).bottom)
            assertEquals(0, scaled.getValue(LayoutComponent.BUTTON_L).x)
            assertEquals(width, scaled.getValue(LayoutComponent.BUTTON_R).right)
            // The console's screens keep their proportions
            val screen = scaled.getValue(LayoutComponent.BOTTOM_SCREEN)
            assertEquals(4f / 3f, screen.width.toFloat() / screen.height, 0.01f)
            // Nothing that was stacked overlaps
            val stacked = listOf(LayoutComponent.TOP_SCREEN, LayoutComponent.BUTTONS, LayoutComponent.DPAD, LayoutComponent.BOTTOM_SCREEN).map { scaled.getValue(it) }
            stacked.zipWithNext { above, below -> assertTrue("$width x $height", above.bottom <= below.y + 1) }
        }
    }

    @Test
    fun veryDifferentScreensUseTheDefaultLayout() {
        assertNull(LayoutScaler.findAndScaleLayout(variants, variant(1968, 2184)))
        assertNull(LayoutScaler.findAndScaleLayout(variants, variant(2520, 1080, Orientation.LANDSCAPE)))
        assertNull(LayoutScaler.findAndScaleLayout(emptyMap(), variant(1080, 2520)))
    }
}
