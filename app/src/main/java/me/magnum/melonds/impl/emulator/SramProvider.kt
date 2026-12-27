package me.magnum.melonds.impl.emulator

import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import me.magnum.melonds.common.uridelegates.UriHandler
import me.magnum.melonds.domain.model.rom.Rom
import me.magnum.melonds.domain.repositories.SettingsRepository

class SramProvider(
    private val settingsRepository: SettingsRepository,
    private val uriHandler: UriHandler,
) {

    @Throws(SramLoadException::class)
    fun getSramForRom(rom: Rom): Uri {
        val rootDocument = getRootDocument(rom)
        val sramFileName = getSramFileName(rom)

        val sramDocument = rootDocument.findFile(sramFileName)
        return if (sramDocument != null) {
            sramDocument.uri
        } else {
            val newSramUri = rootDocument.createFile("application/*", sramFileName)?.uri
            if (newSramUri == null) {
                // It looks like some devices create the file just fine but return null. As a fallback, check if the SRAM file was actually created or not
                // Reference: https://www.ghisler.ch/board/viewtopic.php?p=370089#p370089
                rootDocument.findFile(sramFileName)?.uri ?: throw SramLoadException("Could not create temporary SRAM file at ${rootDocument.uri}")
            } else {
                newSramUri
            }
        }
    }

    /**
     * Returns when the ROM's save file was last modified or null if there is no save file yet. Unlike [getSramForRom], this never creates the file.
     */
    fun getSramLastModified(rom: Rom): Long? {
        return try {
            getRootDocument(rom).findFile(getSramFileName(rom))?.lastModified()
        } catch (_: SramLoadException) {
            null
        }
    }

    private fun getRootDocument(rom: Rom): DocumentFile {
        val rootDirUri = settingsRepository.getSaveFileDirectory(rom)
        return uriHandler.getUriTreeDocument(rootDirUri) ?: throw SramLoadException("Cannot create root document: $rootDirUri")
    }

    private fun getSramFileName(rom: Rom): String {
        val romDocument = uriHandler.getUriDocument(rom.uri)
        val romFileName = romDocument?.name ?: throw SramLoadException("Cannot determine SRAM file name: ${romDocument?.uri}")
        return romFileName.replaceAfterLast('.', "sav", "$romFileName.sav")
    }
}