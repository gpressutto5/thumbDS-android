package me.magnum.melonds.impl.layout

import me.magnum.melonds.domain.model.Point
import me.magnum.melonds.domain.model.Rect
import me.magnum.melonds.domain.model.layout.ScreenLayout
import me.magnum.melonds.domain.model.layout.UILayout
import me.magnum.melonds.domain.model.layout.UILayoutVariant
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Adapts layouts to screens other than the one that they were made for.
 */
object LayoutScaler {

    /**
     * How different the screens' proportions can be. Enough to cover all phones (16:9 to 21:9), but not to go from a phone to a tablet, which needs a different layout.
     */
    private const val MAX_ASPECT_RATIO_DIFFERENCE = 1.35f

    /**
     * Picks the variant made for the screen that is most similar to the given one and scales it. Returns null if none is similar enough.
     */
    fun findAndScaleLayout(variants: Map<UILayoutVariant, UILayout>, target: UILayoutVariant): UILayout? {
        if (target.displays.secondaryScreenDisplay != null || target.uiSize.x <= 0 || target.uiSize.y <= 0) return null

        val (source, layout) = variants.entries
            .filter { (variant, layout) ->
                variant.orientation == target.orientation &&
                    variant.displays.secondaryScreenDisplay == null &&
                    variant.uiSize.x > 0 && variant.uiSize.y > 0 &&
                    layout.mainScreenLayout.components != null
            }
            .minByOrNull { getAspectRatioDifference(it.key.uiSize, target.uiSize) } ?: return null

        if (getAspectRatioDifference(source.uiSize, target.uiSize) > MAX_ASPECT_RATIO_DIFFERENCE) return null
        return layout.copy(mainScreenLayout = scale(layout.mainScreenLayout, source.uiSize, target.uiSize))
    }

    private fun getAspectRatioDifference(first: Point, second: Point): Float {
        val firstRatio = first.x.toFloat() / first.y
        val secondRatio = second.x.toFloat() / second.y
        return max(firstRatio, secondRatio) / min(firstRatio, secondRatio)
    }

    private fun scale(layout: ScreenLayout, source: Point, target: Point): ScreenLayout {
        val scale = min(target.x.toFloat() / source.x, target.y.toFloat() / source.y)
        val components = layout.components?.map {
            val width = (it.rect.width * scale).roundToInt()
            val height = (it.rect.height * scale).roundToInt()
            it.copy(
                rect = Rect(
                    x = scalePosition(it.rect.x, it.rect.width, source.x, width, target.x),
                    y = scalePosition(it.rect.y, it.rect.height, source.y, height, target.y),
                    width = width,
                    height = height,
                )
            )
        }
        return layout.copy(components = components)
    }

    /**
     * Keeps the proportion between the free space before and after the component. This way, components that touch an edge still do, and the ones in the centre stay there.
     */
    private fun scalePosition(position: Int, size: Int, sourceLength: Int, newSize: Int, targetLength: Int): Int {
        val sourceFreeSpace = sourceLength - size
        val targetFreeSpace = targetLength - newSize
        return if (sourceFreeSpace <= 0) {
            targetFreeSpace / 2
        } else {
            (position.toFloat() / sourceFreeSpace * targetFreeSpace).roundToInt()
        }
    }
}
