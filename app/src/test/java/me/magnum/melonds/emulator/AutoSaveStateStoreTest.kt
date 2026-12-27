package me.magnum.melonds.emulator

import me.magnum.melonds.impl.emulator.AutoSaveStateStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoSaveStateStoreTest {
    private val stateTime = 1_000_000L

    @Test
    fun resumesWhenThereIsNoSaveFileOrItIsOlder() {
        assertTrue(AutoSaveStateStore.isSafeToResume(stateTime, null))
        assertTrue(AutoSaveStateStore.isSafeToResume(stateTime, stateTime - 60_000))
    }

    @Test
    fun resumesWhenSaveFileWasFlushedRightAfterTheState() {
        assertTrue(AutoSaveStateStore.isSafeToResume(stateTime, stateTime + 3_000))
    }

    @Test
    fun neverResumesOverANewerSaveFile() {
        assertFalse(AutoSaveStateStore.isSafeToResume(stateTime, stateTime + 60_000))
    }
}
