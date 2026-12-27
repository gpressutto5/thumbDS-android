package me.magnum.melonds.impl.layout

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * The file used to share layouts: a ZIP with the layouts' JSON and the images that they use as backgrounds. A file with just the JSON is also accepted.
 */
object LayoutPackage {

    private const val LAYOUTS_ENTRY = "layouts.json"
    private const val MAX_JSON_SIZE = 5L * 1024 * 1024
    private const val MAX_IMAGE_SIZE = 40L * 1024 * 1024
    private const val MAX_TOTAL_SIZE = 200L * 1024 * 1024

    /**
     * @param images The images, by the name that the JSON uses to refer to them
     */
    class Contents(val json: String, val images: Map<String, File>)

    fun write(output: OutputStream, json: String, images: Map<String, File>) {
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(LAYOUTS_ENTRY))
            zip.write(json.toByteArray())
            zip.closeEntry()
            images.forEach { (name, file) ->
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /**
     * @param imagesDirectory Where the images are extracted to. The names in the ZIP are never used as file names, since they can't be trusted
     */
    fun read(input: InputStream, imagesDirectory: File): Contents {
        val stream = BufferedInputStream(input)
        stream.mark(4)
        val isZip = stream.read() == 'P'.code && stream.read() == 'K'.code
        stream.reset()
        if (!isZip) {
            return Contents(readText(stream), emptyMap())
        }

        var json: String? = null
        val images = mutableMapOf<String, File>()
        var totalSize = 0L
        ZipInputStream(stream).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue

                if (entry.name == LAYOUTS_ENTRY) {
                    json = readText(zip)
                } else {
                    val file = File(imagesDirectory, "image_${images.size}")
                    totalSize += file.outputStream().use { copy(zip, it, MAX_IMAGE_SIZE) }
                    if (totalSize > MAX_TOTAL_SIZE) throw IOException("File is too big")
                    images[entry.name] = file
                }
            }
        }

        return Contents(json ?: throw IOException("The file has no layouts"), images)
    }

    private fun readText(input: InputStream): String {
        val output = ByteArrayOutputStream()
        copy(input, output, MAX_JSON_SIZE)
        return output.toString("UTF-8")
    }

    private fun copy(input: InputStream, output: OutputStream, maxSize: Long): Long {
        val buffer = ByteArray(16 * 1024)
        var size = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return size
            size += read
            if (size > maxSize) throw IOException("File is too big")
            output.write(buffer, 0, read)
        }
    }
}
