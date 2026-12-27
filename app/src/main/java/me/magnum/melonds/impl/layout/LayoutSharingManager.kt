package me.magnum.melonds.impl.layout

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.magnum.melonds.domain.model.layout.LayoutConfiguration
import me.magnum.melonds.domain.repositories.LayoutsRepository
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

class LayoutSharingManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val layoutsRepository: LayoutsRepository,
    gson: Gson,
) {

    companion object {
        private const val MAX_FILE_SIZE = 5 * 1024 * 1024

        fun getFileName(layout: LayoutConfiguration): String {
            val name = layout.name.orEmpty().replace("[^\\p{L}\\p{N} _.-]".toRegex(), "").trim(' ', '.').take(60)
            return "${name.ifEmpty { "layout" }}.json"
        }
    }

    private val serializer = LayoutFileSerializer(gson)

    suspend fun exportLayout(layout: LayoutConfiguration, destination: Uri) = withContext(Dispatchers.IO) {
        val content = serializer.serialize(listOf(layout))
        val stream = context.contentResolver.openOutputStream(destination, "wt") ?: throw IOException("Could not open $destination")
        stream.use { it.write(content.toByteArray()) }
    }

    /**
     * Creates a temporary file with the layout that other apps can read once they are given permission to do so.
     */
    suspend fun createShareableFile(layout: LayoutConfiguration): Uri = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "shared_layouts")
        directory.deleteRecursively()
        directory.mkdirs()
        val file = File(directory, getFileName(layout))
        file.writeText(serializer.serialize(listOf(layout)))
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /**
     * @return The number of imported layouts
     */
    suspend fun importLayouts(source: Uri): Int {
        val layouts = withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openInputStream(source) ?: throw IOException("Could not open $source")
            serializer.deserialize(stream.use { readText(it) })
        }
        layouts.forEach { layoutsRepository.saveLayout(it) }
        return layouts.size
    }

    private fun readText(stream: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            if (output.size() > MAX_FILE_SIZE) throw IOException("File is too big to be a layout")
        }
        return output.toString("UTF-8")
    }
}
