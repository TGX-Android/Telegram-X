package tgx.gradle.task

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.*
import org.gradle.process.ExecOperations
import tgx.gradle.requireDir
import tgx.gradle.requireFile
import tgx.gradle.validateDir
import javax.inject.Inject

@CacheableTask
abstract class GenerateOpusDnnWeightsTask : DefaultTask() {
  @get:Internal
  abstract val msys2Dir: DirectoryProperty

  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val opusDir: DirectoryProperty

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @get:Inject
  abstract val exec: ExecOperations

  @TaskAction
  fun generate() {
    val opus = requireDir(opusDir.get().asFile)
    val output = validateDir(outputDir.get().asFile)
    val (compiler, writer) = if (isWindowsHost()) {
      requireFile(msys2Dir.get().asFile.resolve("ucrt64/bin/gcc.exe")).absolutePath to
        temporaryDir.resolve("write_lpcnet_weights.exe")
    } else {
      "cc" to temporaryDir.resolve("write_lpcnet_weights")
    }
    exec.exec {
      commandLine(
        compiler,
        "-DDUMP_BINARY_WEIGHTS",
        "-DDISABLE_DEBUG_FLOAT",
        *arrayOf("dnn", "celt", "silk", "include").map {
          "-I${opus.resolve(it).absolutePath}"
        }.toTypedArray(),
        "-o", writer.absolutePath,
        opus.resolve("dnn/write_lpcnet_weights.c").absolutePath
      )
    }
    exec.exec {
      commandLine(writer.absolutePath)
      workingDir = temporaryDir
    }
    requireFile(temporaryDir.resolve("weights_blob.bin"))
      .copyTo(output.resolve(Config.OPUS_DNN_WEIGHTS_ASSET), overwrite = true)
  }
}
