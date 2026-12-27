package me.magnum.melonds.impl.emulator

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import me.magnum.melonds.domain.model.rom.Rom
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps one save state per ROM in the app's private storage, separate from the slots that the user manages.
 */
@Singleton
class AutoSaveStateStore @Inject constructor(@param:ApplicationContext private val context: Context) {

    companion object {
        /**
         * The game's save file is written a couple of seconds after the game saves, so it can be slightly newer than a save state that already includes the same data.
         */
        private const val SAVE_FILE_TOLERANCE_MS = 30_000L
        private val SAVE_STATE_MAGIC = "MELN".toByteArray()

        /**
         * A save state also contains the game's save data. Loading a state that is older than the save file would undo that save, so it must not be used.
         */
        fun isSafeToResume(stateLastModified: Long, saveFileLastModified: Long?): Boolean {
            return saveFileLastModified == null || saveFileLastModified <= stateLastModified + SAVE_FILE_TOLERANCE_MS
        }
    }

    fun getState(rom: Rom): File? {
        return getStateFile(rom).takeIf { isValidState(it) }
    }

    /**
     * Writes the state to a temporary file and only replaces the previous one if everything went well.
     */
    suspend fun write(rom: Rom, saveState: suspend (Uri) -> Boolean): Boolean {
        val stateFile = getStateFile(rom)
        stateFile.parentFile?.mkdirs()
        val temporaryFile = File(stateFile.path + ".tmp")
        temporaryFile.delete()
        if (!temporaryFile.createNewFile()) return false

        val success = saveState(temporaryFile.toUri()) && isValidState(temporaryFile) && temporaryFile.renameTo(stateFile)
        if (!success) {
            temporaryFile.delete()
        }
        return success
    }

    /**
     * Loading a state makes the emulator write the game's save file again. Refresh the state's date so that it isn't seen as older than that file.
     */
    fun markAsCurrent(state: File) {
        state.setLastModified(System.currentTimeMillis())
    }

    private fun isValidState(file: File): Boolean {
        if (file.length() <= SAVE_STATE_MAGIC.size) return false

        val header = ByteArray(SAVE_STATE_MAGIC.size)
        val read = file.inputStream().use { it.read(header) }
        return read == header.size && header.contentEquals(SAVE_STATE_MAGIC)
    }

    private fun getStateFile(rom: Rom): File {
        val digest = MessageDigest.getInstance("SHA-1").digest(rom.uri.toString().toByteArray())
        val name = digest.joinToString("") { "%02x".format(it) }
        // Not included in Android's cloud backups. The states are too big for them
        return File(File(context.noBackupFilesDir, "auto_states"), "$name.mln")
    }
}
