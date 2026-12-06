package tgx.gradle.task

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.*
import tgx.gradle.requireFile
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream

@CacheableTask
abstract class DeflateFileTask : DefaultTask() {
  @get:InputFile
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val inputFile: RegularFileProperty

  @get:OutputFile
  abstract val outputFile: RegularFileProperty

  @TaskAction
  fun deflate() {
    val input = requireFile(inputFile.get().asFile)
    val deflater = Deflater(Deflater.BEST_COMPRESSION)
    try {
      DeflaterOutputStream(outputFile.get().asFile.outputStream(), deflater).use { output ->
        input.inputStream().use { it.copyTo(output) }
      }
    } finally {
      deflater.end()
    }
  }
}
