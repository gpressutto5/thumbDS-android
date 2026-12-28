package me.magnum.melonds.ui.emulator.input

import me.magnum.melonds.domain.model.Input
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Turns a single pointer into either a floating stick or a tap. The stick is centred wherever the finger lands, and its centre trails behind the finger when it moves
 * further than [radius], so that reversing direction never requires travelling all the way back.
 *
 * This class has no Android dependencies. All distances are in pixels.
 */
class FloatingStickGesture(
    private val deadZone: Float,
    private val radius: Float,
    private val tapTimeoutMs: Long,
    private val allowDiagonals: Boolean,
) {
    companion object {
        /** How far past a sector's edge the finger must go before the direction changes. Stops the direction from flickering when moving close to a diagonal */
        private const val HYSTERESIS_DEGREES = 10f
        /** Once engaged, the stick only disengages when the finger gets this close to the centre (relative to the dead zone) */
        private const val RELEASE_RATIO = 0.7f
        /** How far the stick must be from the centre to be considered fully pushed, relative to the radius, and how close it must get to no longer be */
        private const val FULL_PUSH_RATIO = 0.95f
        private const val FULL_PUSH_RELEASE_RATIO = 0.75f
    }

    var isTracking = false
        private set
    var isDragging = false
        private set
    var isFullyPushed = false
        private set
    var centerX = 0f
        private set
    var centerY = 0f
        private set
    var pointerX = 0f
        private set
    var pointerY = 0f
        private set
    var directions: Set<Input> = emptySet()
        private set

    private var downTime = 0L
    private var sector = -1

    fun onDown(x: Float, y: Float, time: Long) {
        isTracking = true
        isDragging = false
        centerX = x
        centerY = y
        pointerX = x
        pointerY = y
        downTime = time
        sector = -1
        isFullyPushed = false
        directions = emptySet()
    }

    fun onMove(x: Float, y: Float) {
        if (!isTracking) return

        pointerX = x
        pointerY = y
        val dx = x - centerX
        val dy = y - centerY
        val distance = hypot(dx, dy)

        val threshold = if (sector == -1) deadZone else deadZone * RELEASE_RATIO
        if (distance < threshold) {
            sector = -1
            isFullyPushed = false
            directions = emptySet()
            return
        }

        isDragging = true
        sector = findSector(dx, dy)
        directions = sectorDirections(sector)
        isFullyPushed = distance >= radius * if (isFullyPushed) FULL_PUSH_RELEASE_RATIO else FULL_PUSH_RATIO

        if (distance > radius) {
            centerX = x - dx / distance * radius
            centerY = y - dy / distance * radius
        }
    }

    /**
     * @return Whether the whole gesture was a tap
     */
    fun onUp(time: Long): Boolean {
        val isTap = isTracking && !isDragging && time - downTime <= tapTimeoutMs
        reset()
        return isTap
    }

    fun onCancel() {
        reset()
    }

    private fun reset() {
        isTracking = false
        isDragging = false
        isFullyPushed = false
        sector = -1
        directions = emptySet()
    }

    private fun findSector(dx: Float, dy: Float): Int {
        val sectorCount = if (allowDiagonals) 8 else 4
        val sectorSize = 360f / sectorCount
        // 0 is right and angles grow clockwise because the Y axis points down
        val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f

        if (sector != -1) {
            val difference = abs(((angle - sector * sectorSize + 540f) % 360f) - 180f)
            if (difference <= sectorSize / 2f + HYSTERESIS_DEGREES) {
                return sector
            }
        }

        return ((angle + sectorSize / 2f) / sectorSize).toInt() % sectorCount
    }

    private fun sectorDirections(sector: Int): Set<Input> {
        return when (if (allowDiagonals) sector else sector * 2) {
            0 -> setOf(Input.RIGHT)
            1 -> setOf(Input.RIGHT, Input.DOWN)
            2 -> setOf(Input.DOWN)
            3 -> setOf(Input.DOWN, Input.LEFT)
            4 -> setOf(Input.LEFT)
            5 -> setOf(Input.LEFT, Input.UP)
            6 -> setOf(Input.UP)
            else -> setOf(Input.UP, Input.RIGHT)
        }
    }
}
