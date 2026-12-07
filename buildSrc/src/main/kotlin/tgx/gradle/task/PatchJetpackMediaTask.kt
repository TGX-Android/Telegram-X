package tgx.gradle.task

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.*
import tgx.gradle.fatal
import tgx.gradle.validateDir
import java.io.File

@CacheableTask
abstract class PatchJetpackMediaTask : DefaultTask() {
  @get:InputFiles
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val inputDirs: ConfigurableFileCollection

  @get:OutputDirectory abstract val outputDir: DirectoryProperty

  @TaskAction
  fun patchJetpackMedia() {
    val output = validateDir(outputDir.get().asFile)
    if (!output.mkdirs() && !output.isDirectory) {
      fatal("mkdirs failed: ${output.absolutePath}")
    }

    val copiedFiles = mutableSetOf<String>()
    inputDirs.filter { input ->
      validateDir(input)
      input.isDirectory
    }.forEach { input ->
      input.resolve("include").walkTopDown().filter {
        it.isFile
      }.forEach { inputFile ->
        val outputFile = output.resolve(inputFile.relativeTo(input))
        if (!outputFile.parentFile.isDirectory && !outputFile.parentFile.mkdirs())
          fatal("mkdirs failed: ${outputFile.parentFile.absolutePath}")
        inputFile.copyTo(outputFile,
          overwrite = true
        )
        copiedFiles += inputFile.relativeTo(input).path
      }

      input.walkTopDown().onEnter {
        it.parentFile != input || it.name != "include"
      }.filter {
        it.isFile && it.name != "CMakeLists.txt" && it.extension != "sh" && it.extension != "mk"
      }.forEach { file ->
        require(file.isFile)
        val target = output.resolve(file.relativeTo(input))
        writeToFile(target) { out ->
          out.append(patchSourceCode(file))
        }
        copiedFiles += file.name
      }
    }

    var deletedFiles = false
    output.walkTopDown().filter {
      it.isFile
    }.forEach { file ->
      val relative = file.relativeTo(output)
      if (!copiedFiles.contains(relative.path)) {
        logger.lifecycle("Deleting rudimentary file: ${relative.path} / ${file.absolutePath}")
        if (!file.delete()) {
          error("Rudimentary file could not be deleted: ${file.absolutePath}")
        }
        deletedFiles = true
      }
    }
    if (deletedFiles) {
      logger.lifecycle("Copied files include:\n${copiedFiles.joinToString("\n")}")
    }
  }

  private fun patchSourceCode(file: File): String {
    val fileName = file.nameWithoutExtension
    val source = file.readText()
    return (if (file.name == "vpx_jni.cc") patchVpxChroma(source) else source)
      .replace(Regex("^#define LOG_TAG \"[^\"]+\"\n", RegexOption.MULTILINE), "")
      .replace(Regex("(?<=^#include <)android/(?=log.h)", RegexOption.MULTILINE), "")
      .replace(Regex("^jint JNI(?=_OnLoad\\s*\\(JavaVM\\s*\\*)", RegexOption.MULTILINE), "extern \"C\" jint ${fileName}")
      .replace(Regex("(?<=^extern \"C\" JNIEXPORT jint JNICALL )JNI(?=_OnLoad\\s*\\(JavaVM\\s*\\*)", RegexOption.MULTILINE), fileName)
      .replace(
        "__android_log_assert(NULL, LOG_TAG, ##",
        "loga(TAG_NDK, "
      )
      .replace(
        Regex("__android_log_print\\(ANDROID_LOG_(ERROR|WARNING|DEBUG|VERBOSE),\\s*LOG_TAG,")
      ) {
        val func = when (
          val level = it.groupValues[1]
        ) {
          "ERROR" -> "loge"
          "WARNING" -> "logw"
          "DEBUG" -> "logd"
          "VERBOSE" -> "logv"
          else -> error("Unknown level: $level")
        }
        "${func}(TAG_NDK,"
    }
  }

  private fun patchVpxChroma(source: String): String {
    // It copies the chroma of every frame to the surface as 4:2:0, so 4:4:4 got wrong colors
    return source
      .replace("\r\n", "\n")
      .replaceOnce(
        "struct JniFrameBuffer {\n",
        """
        |static void copyChromaAs420(uint8_t* dest, int destStride, const uint8_t* src,
        |                            int srcStride, int width, int height, int xShift,
        |                            int yShift, int srcWidth, int srcHeight) {
        |  if (xShift == 1 && yShift == 1) {
        |    for (int y = 0; y < height; y++) {
        |      memcpy(dest, src + y * srcStride, width);
        |      dest += destStride;
        |    }
        |    return;
        |  }
        |  const int xStep = 2 >> xShift;
        |  const int yStep = 2 >> yShift;
        |  for (int y = 0; y < height; y++) {
        |    const uint8_t* row0 = src + std::min(y * yStep, srcHeight - 1) * srcStride;
        |    const uint8_t* row1 =
        |        src + std::min(y * yStep + yStep - 1, srcHeight - 1) * srcStride;
        |    for (int x = 0; x < width; x++) {
        |      const int x0 = std::min(x * xStep, srcWidth - 1);
        |      const int x1 = std::min(x * xStep + xStep - 1, srcWidth - 1);
        |      dest[x] = (row0[x0] + row0[x1] + row1[x0] + row1[x1] + 2) >> 2;
        |    }
        |    dest += destStride;
        |  }
        |}
        |
        |struct JniFrameBuffer {
        |""".trimMargin()
      )
      .replaceOnce(
        "  int d_h;\n\n private:",
        "  int d_h;\n  int x_chroma_shift;\n  int y_chroma_shift;\n\n private:"
      )
      .replaceOnce(
        "    jfb->d_h = img->d_h;\n",
        "    jfb->d_h = img->d_h;\n" +
          "    jfb->x_chroma_shift = img->x_chroma_shift;\n" +
          "    jfb->y_chroma_shift = img->y_chroma_shift;\n"
      )
      .replaceOnce(
        """
        |  for (int y = 0; y < height; y++) {
        |    memcpy(dest_base, src_base, stride);
        |    memcpy(dest_v_base, src_v_base, stride);
        |    src_base += src_uv_stride;
        |    src_v_base += src_uv_stride;
        |    dest_base += dest_uv_stride;
        |    dest_v_base += dest_uv_stride;
        |  }
        |""".trimMargin(),
        """
        |  const int x_shift = srcBuffer->x_chroma_shift;
        |  const int y_shift = srcBuffer->y_chroma_shift;
        |  const int src_uv_width = (srcBuffer->d_w + x_shift) >> x_shift;
        |  const int src_uv_height = (srcBuffer->d_h + y_shift) >> y_shift;
        |  copyChromaAs420(dest_base, dest_uv_stride, src_base, src_uv_stride, stride, height,
        |                  x_shift, y_shift, src_uv_width, src_uv_height);
        |  copyChromaAs420(dest_v_base, dest_uv_stride, src_v_base, src_uv_stride, stride,
        |                  height, x_shift, y_shift, src_uv_width, src_uv_height);
        |""".trimMargin()
      )
  }

  private fun String.replaceOnce(oldValue: String, newValue: String): String {
    val index = indexOf(oldValue)
    if (index == -1 || indexOf(oldValue, index + 1) != -1) {
      fatal("Expected exactly one occurrence of: $oldValue")
    }
    return replaceRange(index, index + oldValue.length, newValue)
  }
}