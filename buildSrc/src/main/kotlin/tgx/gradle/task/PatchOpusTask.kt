package tgx.gradle.task

import okhttp3.OkHttpClient
import okhttp3.Request
import org.gradle.api.DefaultTask
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.*
import org.gradle.process.ExecOperations
import tgx.gradle.fatal
import tgx.gradle.requireDir
import tgx.gradle.validateDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest
import javax.inject.Inject

private val MODEL_HASH = Regex("download_model\\.sh \"([0-9a-f]{64})\"")
private val MODEL_FILES = listOf(
  "pitchdnn_data",
  "fargan_data",
  "plc_data",
  "dred_rdovae_enc_data",
  "dred_rdovae_dec_data",
  "dred_rdovae_stats_data"
).flatMap {
  listOf("dnn/$it.c", "dnn/$it.h")
} + "dnn/dred_rdovae_constants.h"

@CacheableTask
abstract class PatchOpusTask : DefaultTask() {
  @get:Internal
  abstract val msys2Dir: DirectoryProperty

  @get:Internal
  abstract val inputDir: DirectoryProperty

  @get:InputFiles
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val inputSources: ConfigurableFileCollection

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @get:Internal
  abstract val modelCacheDir: DirectoryProperty

  @get:Inject
  abstract val exec: ExecOperations

  @get:Inject
  abstract val fs: FileSystemOperations

  @get:Inject
  abstract val archives: ArchiveOperations

  @TaskAction
  fun patchOpus() {
    val input = requireDir(inputDir.get().asFile)
    val output = validateDir(outputDir.get().asFile)

    val converter = input.resolve("celt/arm/arm2gnu.pl")
    require(converter.isFile)

    fs.delete( {
      delete(output)
    })
    fs.copy {
      from(input) {
        exclude(
          ".git",
          ".github",
          ".gitlab-ci.yml"
        )
      }
      into(output)
    }
    fetchModel(input, output)

    output.resolve("celt/arm")
      .walkTopDown()
      .filter {
        it.isFile && it.extension == "s" && !it.name.endsWith("_gnu.s", ignoreCase = true)
      }
      .forEach { file ->
        val patched = File(file.parentFile, "${file.nameWithoutExtension}_gnu.s")
        convert(converter, file, patched)
        require(file.delete()) {
          "Unable to delete ${file.absolutePath}"
        }
      }

    val armopts = output.resolve("celt/arm/armopts.s.in")
    val temp = File(armopts.parentFile, "${armopts.name}.temp")
    writeToFile(temp) { temp ->
      temp.append(armopts.readText()
        .replace("@OPUS_ARM_MAY_HAVE_EDSP@", "1")
        .replace("@OPUS_ARM_MAY_HAVE_MEDIA@", "1")
        .replace("@OPUS_ARM_MAY_HAVE_NEON@", "1")
      )
    }
    convert(converter, temp, File(armopts.parentFile, "armopts_gnu.s"))
    require(temp.delete()) {
      "Unable to delete ${temp.absolutePath}"
    }
  }

  private fun fetchModel(input: File, output: File) {
    val hash = MODEL_HASH.find(input.resolve("autogen.sh").readText())?.groupValues?.get(1)
      ?: fatal("No model of opus in its autogen.sh")
    val archive = modelCacheDir.get().asFile.resolve("opus_data-$hash.tar.gz")
    if (!archive.isFile || sha256(archive) != hash) {
      val download = temporaryDir.resolve(archive.name)
      OkHttpClient().newCall(Request.Builder()
        .url("https://media.xiph.org/opus/models/${archive.name}")
        .build()
      ).execute().use { response ->
        if (!response.isSuccessful) {
          fatal("Unable to download ${archive.name}: HTTP ${response.code}")
        }
        download.outputStream().use {
          response.body.byteStream().copyTo(it)
        }
      }
      val downloadedHash = sha256(download)
      if (downloadedHash != hash) {
        fatal("${archive.name} has SHA-256 $downloadedHash")
      }
      archive.parentFile.mkdirs()
      Files.move(download.toPath(), archive.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
    fs.copy {
      from(archives.tarTree(archives.gzip(archive))) {
        include(MODEL_FILES)
      }
      into(output)
    }
    for (file in MODEL_FILES) {
      if (!output.resolve(file).isFile) {
        fatal("$file not found in ${archive.name}")
      }
    }
  }

  private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    DigestInputStream(file.inputStream(), digest).use {
      it.copyTo(OutputStream.nullOutputStream())
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  private fun convert(converter: File, input: File, output: File) {
    val out = ByteArrayOutputStream()
    exec.exec {
      commandLine(
        resolveBinary("perl", msys2Dir),
        converter.toPosixPath(),
        input.toPosixPath()
      )
      standardOutput = out
    }
    val patched = out.toString()
      .fixNewLines()
      .replace(Regex("[-_]gnu\\.S", RegexOption.IGNORE_CASE), "_gnu.s")
    writeToFile(output) { s ->
      s.append(patched)
    }
  }
}
