package me.magnum.melonds.ui.emulator.input

import me.magnum.melonds.domain.model.Input

/**
 * Presses and releases keys while making sure that each press lasts for at least [minimumHoldMs]. Games only read the buttons once per frame (and many only act on them every
 * other frame), so a very quick tap or flick could otherwise be missed.
 */
class TimedKeyPresser(
    private val minimumHoldMs: Long,
    private val scheduler: Scheduler,
    private val onPress: (Input) -> Unit,
    private val onRelease: (Input) -> Unit,
) {
    interface Scheduler {
        fun now(): Long
        fun schedule(delayMs: Long, action: Runnable)
        fun cancel(action: Runnable)
    }

    private val pressTimes = mutableMapOf<Input, Long>()
    private val pendingReleases = mutableMapOf<Input, Runnable>()

    fun press(key: Input) {
        pendingReleases.remove(key)?.let { scheduler.cancel(it) }
        if (key !in pressTimes) {
            pressTimes[key] = scheduler.now()
            onPress(key)
        }
    }

    fun release(key: Input) {
        val pressTime = pressTimes[key] ?: return
        if (key in pendingReleases) return

        val remaining = minimumHoldMs - (scheduler.now() - pressTime)
        if (remaining <= 0) {
            releaseNow(key)
        } else {
            val action = Runnable { releaseNow(key) }
            pendingReleases[key] = action
            scheduler.schedule(remaining, action)
        }
    }

    fun tap(key: Input) {
        press(key)
        release(key)
    }

    fun releaseAll() {
        pressTimes.keys.toList().forEach { releaseNow(it) }
    }

    private fun releaseNow(key: Input) {
        pendingReleases.remove(key)?.let { scheduler.cancel(it) }
        if (pressTimes.remove(key) != null) {
            onRelease(key)
        }
    }
}
