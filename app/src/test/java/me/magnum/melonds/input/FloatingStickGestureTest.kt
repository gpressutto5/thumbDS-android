package me.magnum.melonds.input

import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.FloatingStickGesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class FloatingStickGestureTest {
    private fun gesture(allowDiagonals: Boolean = false) = FloatingStickGesture(deadZone = 10f, radius = 50f, tapTimeoutMs = 300, allowDiagonals = allowDiagonals)

    private fun FloatingStickGesture.moveToAngle(degrees: Double, distance: Float = 40f) {
        val radians = Math.toRadians(degrees)
        onMove(100f + distance * cos(radians).toFloat(), 100f + distance * sin(radians).toFloat())
    }

    @Test
    fun quickTouchIsATap() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        gesture.onMove(104f, 103f)
        assertTrue(gesture.directions.isEmpty())
        assertTrue(gesture.onUp(120))
    }

    @Test
    fun longTouchIsNotATap() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        assertFalse(gesture.onUp(500))
    }

    @Test
    fun dragIsNeverATapEvenWhenReturningToTheStart() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        gesture.onMove(130f, 100f)
        gesture.onMove(100f, 100f)
        assertTrue(gesture.directions.isEmpty())
        assertFalse(gesture.onUp(100))
    }

    @Test
    fun cancelledTouchIsNotATap() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        gesture.onCancel()
        assertFalse(gesture.onUp(50))
    }

    @Test
    fun fourWayDirections() {
        val expected = mapOf(0.0 to Input.RIGHT, 90.0 to Input.DOWN, 180.0 to Input.LEFT, 270.0 to Input.UP, 350.0 to Input.RIGHT, 30.0 to Input.RIGHT, 60.0 to Input.DOWN)
        expected.forEach { (angle, input) ->
            val gesture = gesture()
            gesture.onDown(100f, 100f, 0)
            gesture.moveToAngle(angle)
            assertEquals("$angle", setOf(input), gesture.directions)
        }
    }

    @Test
    fun eightWayDirections() {
        val expected = mapOf(45.0 to setOf(Input.RIGHT, Input.DOWN), 135.0 to setOf(Input.LEFT, Input.DOWN), 225.0 to setOf(Input.LEFT, Input.UP), 315.0 to setOf(Input.RIGHT, Input.UP), 0.0 to setOf(Input.RIGHT))
        expected.forEach { (angle, inputs) ->
            val gesture = gesture(allowDiagonals = true)
            gesture.onDown(100f, 100f, 0)
            gesture.moveToAngle(angle)
            assertEquals("$angle", inputs, gesture.directions)
        }
    }

    @Test
    fun directionDoesNotFlickerNearTheDiagonal() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        gesture.moveToAngle(40.0)
        assertEquals(setOf(Input.RIGHT), gesture.directions)
        gesture.moveToAngle(50.0)
        assertEquals(setOf(Input.RIGHT), gesture.directions)
        gesture.moveToAngle(60.0)
        assertEquals(setOf(Input.DOWN), gesture.directions)
        gesture.moveToAngle(40.0)
        assertEquals(setOf(Input.DOWN), gesture.directions)
        // Around the 0/360 wrap
        gesture.moveToAngle(355.0)
        assertEquals(setOf(Input.RIGHT), gesture.directions)
        gesture.moveToAngle(310.0)
        assertEquals(setOf(Input.RIGHT), gesture.directions)
    }

    @Test
    fun fullPushNeedsTheEdgeAndIsLostWhenReturning() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        gesture.onMove(140f, 100f)
        assertFalse(gesture.isFullyPushed)
        gesture.onMove(148f, 100f)
        assertTrue(gesture.isFullyPushed)
        // Small movements don't change it
        gesture.onMove(140f, 100f)
        assertTrue(gesture.isFullyPushed)
        gesture.onMove(130f, 100f)
        assertFalse(gesture.isFullyPushed)
        assertEquals(setOf(Input.RIGHT), gesture.directions)
        gesture.onMove(300f, 100f)
        assertTrue(gesture.isFullyPushed)
        gesture.onUp(1000)
        assertFalse(gesture.isFullyPushed)
    }

    @Test
    fun centreFollowsTheFingerSoReversingIsQuick() {
        val gesture = gesture()
        gesture.onDown(100f, 100f, 0)
        gesture.onMove(400f, 100f)
        assertEquals(50f, hypot(gesture.pointerX - gesture.centerX, gesture.pointerY - gesture.centerY), 0.01f)
        gesture.onMove(330f, 100f)
        assertEquals(setOf(Input.LEFT), gesture.directions)
    }
}
