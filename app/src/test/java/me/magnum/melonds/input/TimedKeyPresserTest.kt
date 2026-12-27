package me.magnum.melonds.input

import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.ui.emulator.input.TimedKeyPresser
import org.junit.Assert.assertEquals
import org.junit.Test

class TimedKeyPresserTest {
    private class FakeScheduler : TimedKeyPresser.Scheduler {
        var time = 0L
        private val actions = mutableListOf<Pair<Long, Runnable>>()

        override fun now() = time
        override fun schedule(delayMs: Long, action: Runnable) { actions.add(time + delayMs to action) }
        override fun cancel(action: Runnable) { actions.removeAll { it.second === action } }

        fun advanceTo(newTime: Long) {
            while (true) {
                val next = actions.filter { it.first <= newTime }.minByOrNull { it.first } ?: break
                actions.remove(next)
                time = next.first
                next.second.run()
            }
            time = newTime
        }
    }

    private val scheduler = FakeScheduler()
    private val events = mutableListOf<String>()
    private val presser = TimedKeyPresser(70, scheduler, { events.add("+$it@${scheduler.time}") }, { events.add("-$it@${scheduler.time}") })

    @Test
    fun tapIsHeldForTheMinimumTime() {
        presser.tap(Input.A)
        scheduler.advanceTo(500)
        assertEquals(listOf("+A@0", "-A@70"), events)
    }

    @Test
    fun longPressIsReleasedImmediately() {
        presser.press(Input.UP)
        scheduler.advanceTo(200)
        presser.release(Input.UP)
        assertEquals(listOf("+UP@0", "-UP@200"), events)
    }

    @Test
    fun consecutiveTapsAreSeparatePresses() {
        presser.tap(Input.A)
        scheduler.advanceTo(120)
        presser.tap(Input.A)
        scheduler.advanceTo(500)
        assertEquals(listOf("+A@0", "-A@70", "+A@120", "-A@190"), events)
    }

    @Test
    fun pressingAgainBeforeTheReleaseKeepsTheKeyDown() {
        presser.press(Input.LEFT)
        scheduler.advanceTo(20)
        presser.release(Input.LEFT)
        scheduler.advanceTo(40)
        presser.press(Input.LEFT)
        scheduler.advanceTo(300)
        assertEquals(listOf("+LEFT@0"), events)
        presser.release(Input.LEFT)
        assertEquals(listOf("+LEFT@0", "-LEFT@300"), events)
    }

    @Test
    fun releaseAllLeavesNothingPressedOrPending() {
        presser.press(Input.UP)
        presser.tap(Input.A)
        presser.releaseAll()
        scheduler.advanceTo(500)
        assertEquals(setOf("+UP@0", "+A@0", "-UP@0", "-A@0"), events.toSet())
        assertEquals(4, events.size)
    }
}
