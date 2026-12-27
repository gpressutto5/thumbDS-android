package me.magnum.melonds.impl.layout

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.magnum.melonds.domain.model.Background
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.repositories.BackgroundRepository
import me.magnum.melonds.domain.repositories.LayoutsRepository
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject

class LayoutSharingManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val layoutsRepository: LayoutsRepository,
    private val backgroundsRepository: BackgroundRepository,
    gson: Gson,
) {

    companion object {
        private const val TAG = "LayoutSharingManager"

        fun getFileName(layout: LayoutConfiguration): String {
            val name = layout.name.orEmpty().replace("[^\\p{L}\\p{N} _.-]".toRegex(), "").trim(' ', '.').take(60)
            return "ThumbDS - ${name.ifEmpty { "layout" }}.zip"
        }
    }

    private val serializer = LayoutFileSerializer(gson)

    suspend fun exportLayout(layout: LayoutConfiguration, destination: Uri) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(destination, "wt") ?: throw IOException("Could not open $destination")
        writePackage(layout, stream)
    }

    /**
     * Creates a temporary file with the layout that other apps can read once they are given permission to do so.
     */
    suspend fun createShareableFile(layout: LayoutConfiguration): Uri = withContext(Dispatchers.IO) {
        val file = File(createEmptyDirectory("shared_layouts"), getFileName(layout))
        writePackage(layout, file.outputStream())
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    private suspend fun writePackage(layout: LayoutConfiguration, output: OutputStream) = output.use {
        val directory = createEmptyDirectory("exported_backgrounds")
        val images = mutableMapOf<String, File>()
        val backgrounds = serializer.getBackgroundIds(layout).mapNotNull { id ->
            val background = backgroundsRepository.getBackground(id) ?: return@mapNotNull null
            val image = File(directory, id.toString())
            try {
                val input = context.contentResolver.openInputStream(background.uri) ?: return@mapNotNull null
                input.use { stream -> image.outputStream().use { stream.copyTo(it) } }
            } catch (e: Exception) {
                // The image may have been moved or deleted, in which case it isn't displayed in the layout either
                Log.w(TAG, "Failed to read background ${background.uri}", e)
                return@mapNotNull null
            }

            val name = "backgrounds/$id"
            images[name] = image
            LayoutFileSerializer.SharedBackground(id, background.name, name)
        }

        LayoutPackage.write(output, serializer.serialize(listOf(layout), backgrounds), images)
        directory.deleteRecursively()
    }

    /**
     * @return The number of imported layouts
     */
    suspend fun importLayouts(source: Uri): Int = withContext(Dispatchers.IO) {
        val directory = createEmptyDirectory("imported_backgrounds")
        try {
            val stream = context.contentResolver.openInputStream(source) ?: throw IOException("Could not open $source")
            val contents = stream.use { LayoutPackage.read(it, directory) }
            val (layouts, backgrounds) = serializer.deserialize(contents.json)

            val usedBackgrounds = layouts.flatMap { serializer.getBackgroundIds(it) }.toSet()
            val newBackgroundIds = backgrounds.filter { it.id in usedBackgrounds }.mapNotNull { background ->
                contents.images[background.file]?.let { image -> addBackground(background.name, image) }?.let { background.id to it }
            }.toMap()

            layouts.forEach {
                layoutsRepository.saveLayout(serializer.replaceBackgrounds(it, newBackgroundIds))
            }
            layouts.size
        } finally {
            directory.deleteRecursively()
        }
    }

    private suspend fun addBackground(name: String, image: File): UUID? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(image.path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        val id = UUID.randomUUID()
        val directory = File(context.filesDir, "backgrounds").apply { mkdirs() }
        val file = image.copyTo(File(directory, id.toString()))
        backgroundsRepository.addBackground(Background(id, name, file.toUri()))
        return id
    }

    private fun createEmptyDirectory(name: String): File {
        return File(context.cacheDir, name).apply {
            deleteRecursively()
            mkdirs()
        }
    }
}
