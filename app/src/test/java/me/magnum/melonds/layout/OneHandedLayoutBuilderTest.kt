package me.magnum.melonds.layout

import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.input.FloatingStickConfiguration
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.impl.layout.OneHandedLayoutBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OneHandedLayoutBuilderTest {
    private class Screen(val width: Int, val height: Int, val density: Float, val insets: Insets)

    private val screens = listOf(
        Screen(1080, 2520, 2.625f, Insets(0, 103, 0, 0)),
        Screen(1080, 2400, 2.625f, Insets(0, 80, 0, 0)),
        Screen(1440, 3120, 3.5f, Insets(0, 145, 0, 0)),
        Screen(1080, 1920, 3f, Insets.Zero),
        Screen(720, 1280, 2f, Insets.Zero),
        Screen(1968, 2184, 2.4375f, Insets(0, 90, 0, 0)),
        Screen(1600, 2560, 2f, Insets.Zero),
        // Split screen
        Screen(1080, 1100, 2.625f, Insets.Zero),
    )
    private val floatingControls = FloatingStickConfiguration(isStickEnabled = true, isTapToAEnabled = true, allowDiagonals = false)

    private fun build(screen: Screen, controlsBetweenScreens: Boolean, floatingStick: FloatingStickConfiguration, isLeftHanded: Boolean = false): Map<LayoutComponent, Rect> {
        val builder = OneHandedLayoutBuilder { (it * screen.density).toInt() }
        return builder.build(screen.width, screen.height, screen.insets, controlsBetweenScreens, isLeftHanded, floatingStick).components!!.associate { it.component to it.rect }
    }

    private fun Rect.overlaps(other: Rect) = x < other.right && other.x < right && y < other.bottom && other.y < bottom

    @Test
    fun componentsFitAndDoNotOverlap() {
        val options = listOf(true, false)
        for (screen in screens) for (between in options) for (stick in options) for (tap in options) for (left in options) {
            val components = build(screen, between, FloatingStickConfiguration(stick, tap, false), left).toList()
            val description = "${screen.width}x${screen.height} between=$between stick=$stick tap=$tap left=$left"
            val safeArea = Rect(0, screen.insets.top, screen.width, screen.height - screen.insets.top)
            components.forEachIndexed { index, (component, rect) ->
                assertTrue("$description: $component is too small $rect", rect.width > 0 && rect.height > 0)
                assertTrue("$description: $component is outside $rect", safeArea.contains(rect))
                components.drop(index + 1).forEach { (otherComponent, otherRect) ->
                    assertTrue("$description: $component $rect overlaps $otherComponent $otherRect", !rect.overlaps(otherRect))
                }
            }
        }
    }

    @Test
    fun controlsAreWhereTheyShouldBe() {
        for (screen in screens) {
            val standard = build(screen, controlsBetweenScreens = false, floatingControls)
            assertTrue(standard.getValue(LayoutComponent.BUTTON_B).y > standard.getValue(LayoutComponent.BOTTOM_SCREEN).bottom)

            val comfort = build(screen, controlsBetweenScreens = true, floatingControls)
            assertTrue(comfort.getValue(LayoutComponent.BUTTON_R).y > comfort.getValue(LayoutComponent.TOP_SCREEN).bottom)
            assertTrue(comfort.getValue(LayoutComponent.BUTTON_FAST_FORWARD_TOGGLE).bottom < comfort.getValue(LayoutComponent.BOTTOM_SCREEN).y)

            for (layout in listOf(standard, comfort)) {
                val topScreen = layout.getValue(LayoutComponent.TOP_SCREEN)
                val bottomScreen = layout.getValue(LayoutComponent.BOTTOM_SCREEN)
                assertEquals(topScreen.width to topScreen.height, bottomScreen.width to bottomScreen.height)
                assertEquals(4f / 3f, topScreen.width.toFloat() / topScreen.height, 0.02f)
            }
        }
    }

    @Test
    fun leftHandedLayoutIsMirroredButKeepsTheOrderOfPairs() {
        for (screen in screens) for (between in listOf(true, false)) {
            val right = build(screen, between, floatingControls)
            val left = build(screen, between, floatingControls, isLeftHanded = true)

            assertEquals(right.keys, left.keys)
            assertEquals(right.getValue(LayoutComponent.TOP_SCREEN), left.getValue(LayoutComponent.TOP_SCREEN))
            assertEquals(right.getValue(LayoutComponent.BOTTOM_SCREEN), left.getValue(LayoutComponent.BOTTOM_SCREEN))
            val button = right.getValue(LayoutComponent.BUTTON_B)
            assertEquals(button.copy(x = screen.width - button.right), left.getValue(LayoutComponent.BUTTON_B))
            assertTrue(left.getValue(LayoutComponent.BUTTON_L).x < left.getValue(LayoutComponent.BUTTON_R).x)
            assertTrue(left.getValue(LayoutComponent.BUTTON_SELECT).x < left.getValue(LayoutComponent.BUTTON_START).x)
        }
    }

    @Test
    fun fixedButtonsReplaceDisabledFloatingControls() {
        val screen = screens.first()
        val floating = build(screen, false, floatingControls).keys
        assertTrue(LayoutComponent.DPAD !in floating && LayoutComponent.BUTTON_A !in floating)
        assertTrue(LayoutComponent.DPAD in build(screen, false, floatingControls.copy(isStickEnabled = false)))
        assertTrue(LayoutComponent.BUTTON_A in build(screen, false, floatingControls.copy(isTapToAEnabled = false)))
    }
}
