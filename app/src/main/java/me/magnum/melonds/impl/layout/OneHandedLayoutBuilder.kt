package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.consoleAspectRatio
import me.magnum.melonds.domain.model.input.FloatingStickConfiguration
import me.magnum.melonds.domain.model.layout.Insets
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.domain.model.layout.PositionedLayoutComponent
import me.magnum.melonds.domain.model.layout.ScreenLayout
import kotlin.math.min

/**
 * Creates the portrait layouts to play with one thumb. The buttons are in a column next to the edge on that side and the rest of the space is left for the floating stick, where
 * a tap also presses A.
 */
class OneHandedLayoutBuilder(private val dpToPixels: (Float) -> Int) {

    private companion object {
        /** R, X, Y, B and fast forward */
        const val COLUMN_BUTTONS = 5
        const val MIN_CONTROLS_HEIGHT_DP = 236f
        const val MAX_BUTTON_SIZE_DP = 52f
        const val MAX_DPAD_SIZE_DP = 140f
        const val SMALL_BUTTON_SIZE_DP = 34f
        const val SPACING_DP = 8f
        const val SIDE_MARGIN_DP = 6f
        /** Keeps the components away from the system's gesture area */
        const val BOTTOM_MARGIN_DP = 20f
    }

    /**
     * @param controlsBetweenScreens Whether the controls go between the two screens or below them
     * @param isLeftHanded Whether the controls are placed for the left thumb instead of the right one
     */
    fun build(
        width: Int,
        height: Int,
        insets: Insets,
        controlsBetweenScreens: Boolean,
        isLeftHanded: Boolean,
        floatingStick: FloatingStickConfiguration,
    ): ScreenLayout {
        val spacing = dpToPixels(SPACING_DP)
        val top = insets.top
        val bottom = height - insets.bottom - dpToPixels(BOTTOM_MARGIN_DP)
        val safeWidth = width - insets.left - insets.right
        val availableHeight = bottom - top

        // Screens are as big as possible, as long as there's enough space for the controls. If there's very little space, it's split evenly
        val controlsMinHeight = min(dpToPixels(MIN_CONTROLS_HEIGHT_DP), availableHeight / 2)
        val screenHeight = min((safeWidth / consoleAspectRatio).toInt(), (availableHeight - controlsMinHeight - spacing) / 2)
        val screenWidth = min((screenHeight * consoleAspectRatio).toInt(), safeWidth)
        val screenLeft = insets.left + (safeWidth - screenWidth) / 2

        val bottomScreenTop = if (controlsBetweenScreens) bottom - screenHeight else top + screenHeight + spacing / 2
        val controlsTop = top + screenHeight + if (controlsBetweenScreens) spacing else screenHeight + spacing
        val controlsBottom = if (controlsBetweenScreens) bottomScreenTop - spacing else bottom

        return ScreenLayout(
            buildList {
                add(PositionedLayoutComponent(Rect(screenLeft, top, screenWidth, screenHeight), LayoutComponent.TOP_SCREEN))
                add(PositionedLayoutComponent(Rect(screenLeft, bottomScreenTop, screenWidth, screenHeight), LayoutComponent.BOTTOM_SCREEN))

                val controlsLeft = insets.left + dpToPixels(SIDE_MARGIN_DP)
                val controlsRight = width - insets.right - dpToPixels(SIDE_MARGIN_DP)
                val controls = buildControls(controlsLeft, controlsTop, controlsRight, controlsBottom, floatingStick)
                addAll(if (isLeftHanded) controls.map { mirror(it, controlsLeft, controlsRight) } else controls)
            }
        )
    }

    private fun mirror(component: PositionedLayoutComponent, left: Int, right: Int): PositionedLayoutComponent {
        return component.copy(
            rect = component.rect.copy(x = left + right - component.rect.right),
            // These pairs keep the same order as in the console
            component = when (component.component) {
                LayoutComponent.BUTTON_L -> LayoutComponent.BUTTON_R
                LayoutComponent.BUTTON_R -> LayoutComponent.BUTTON_L
                LayoutComponent.BUTTON_START -> LayoutComponent.BUTTON_SELECT
                LayoutComponent.BUTTON_SELECT -> LayoutComponent.BUTTON_START
                else -> component.component
            },
        )
    }

    private fun buildControls(left: Int, top: Int, right: Int, bottom: Int, floatingStick: FloatingStickConfiguration): List<PositionedLayoutComponent> {
        val spacing = dpToPixels(SPACING_DP)
        val buttonSize = min(dpToPixels(MAX_BUTTON_SIZE_DP), (bottom - top - spacing * (COLUMN_BUTTONS - 1)) / COLUMN_BUTTONS)
        val smallButtonSize = min(dpToPixels(SMALL_BUTTON_SIZE_DP), buttonSize)
        val columnLeft = right - buttonSize
        // The column is next to the bottom, where the thumb is
        val columnTop = bottom - buttonSize * COLUMN_BUTTONS - spacing * (COLUMN_BUTTONS - 1)

        fun columnButton(component: LayoutComponent, row: Int) =
            PositionedLayoutComponent(Rect(columnLeft, columnTop + row * (buttonSize + spacing), buttonSize, buttonSize), component)

        val startLeft = columnLeft - spacing * 2 - smallButtonSize
        val smallButtonsTop = bottom - (buttonSize + smallButtonSize) / 2

        return buildList {
            add(PositionedLayoutComponent(Rect(left, columnTop, buttonSize, buttonSize), LayoutComponent.BUTTON_L))
            add(columnButton(LayoutComponent.BUTTON_R, 0))
            add(columnButton(LayoutComponent.BUTTON_X, 1))
            add(columnButton(LayoutComponent.BUTTON_Y, 2))
            add(columnButton(LayoutComponent.BUTTON_B, 3))
            add(columnButton(LayoutComponent.BUTTON_FAST_FORWARD_TOGGLE, 4))
            add(PositionedLayoutComponent(Rect(startLeft, smallButtonsTop, smallButtonSize, smallButtonSize), LayoutComponent.BUTTON_START))
            add(PositionedLayoutComponent(Rect(startLeft - spacing - smallButtonSize, smallButtonsTop, smallButtonSize, smallButtonSize), LayoutComponent.BUTTON_SELECT))

            // Without the floating controls, there would be no way to move or to press A
            if (!floatingStick.isTapToAEnabled) {
                add(PositionedLayoutComponent(Rect(columnLeft - spacing - buttonSize, columnTop + 3 * (buttonSize + spacing), buttonSize, buttonSize), LayoutComponent.BUTTON_A))
            }
            if (!floatingStick.isStickEnabled) {
                val dpadBottom = smallButtonsTop - spacing
                val dpadRight = columnLeft - spacing * 2 - buttonSize
                val dpadSize = minOf(dpToPixels(MAX_DPAD_SIZE_DP), dpadBottom - columnTop - buttonSize / 2, dpadRight - left - buttonSize)
                add(PositionedLayoutComponent(Rect(dpadRight - dpadSize, dpadBottom - dpadSize, dpadSize, dpadSize), LayoutComponent.DPAD))
            }
        }
    }
}
