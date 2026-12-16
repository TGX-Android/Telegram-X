/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
@file:Suppress("Unused", "NewApi")

package tgx.gradle.task

import com.android.build.api.dsl.SdkComponents
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFile
import org.gradle.api.internal.GeneratedSubclasses
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Provider
import tgx.gradle.fatal
import tgx.gradle.requireDir
import tgx.gradle.requireFile
import java.io.File
import java.io.Writer
import java.nio.file.CopyOption
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.*

fun isWindowsHost(): Boolean =
  System.getProperty("os.name").startsWith("Windows")

fun writeTextToFile(file: File, mkdirs: Boolean = true, block: () -> String) {
  writeToFileImpl(file, mkdirs) { outFile ->
    val text = block()
    outFile.writeText(text)
  }
}

fun writeToFile(file: File, mkdirs: Boolean = true, block: (Writer) -> Unit) {
  writeToFileImpl(file, mkdirs) { outFile ->
    try {
      outFile.bufferedWriter().use {
        block(it)
      }
    } catch (t: Throwable) {
      if (outFile.exists() && !outFile.delete()) {
        Logging.getLogger("TaskFunctions").apply {
          error("Unable to delete temp file: ${outFile.absolutePath}")
        }
      }
      throw t
    }
  }
}

private fun writeToFileImpl(file: File, mkdirs: Boolean = true, block: (File) -> Unit) {
  if (file.parentFile == null) {
    if (mkdirs) {
      fatal("Invalid file path: ${file.absolutePath}")
    }
  } else if (!file.parentFile.exists()) {
    if (mkdirs) {
      if (!file.parentFile.mkdirs())
        fatal("Could not create folder: ${file.parentFile.absolutePath}")
    } else {
      fatal("Folder does not exist: ${file.parentFile.absolutePath}")
    }
  }

  if (file.exists() && !file.isFile) {
    fatal("Not a file: ${file.absolutePath}")
  }
  val outFile = File(file.parentFile, "${file.name}.temp")
  if (outFile.exists()) {
    fatal("Temp file exists: ${outFile.absolutePath}")
  }
  block(outFile)

  if (file.exists()) {
    if (!areFileContentsIdentical(file, outFile)) {
      copyOrReplace(outFile, file)
    }
    if (!outFile.delete() && outFile.exists()) {
      // Give time to unlock the file and try again
      for (i in 0..7) {
        Thread.sleep(300)
        System.gc()
        if (outFile.delete()) return
      }

      error("Could not delete temp file: ${outFile.absolutePath}")
    }
  } else {
    outFile.renameTo(file)
  }
}

fun copyOrReplace(fromFile: File, toFile: File) {
  if (Files.isSameFile(fromFile.toPath(), toFile.toPath())) {
    fatal("Trying to copy into the same file: ${fromFile.absolutePath} -> ${toFile.absolutePath}")
  }
  fromFile.inputStream().use { input ->
    toFile.outputStream().use { output ->
      input.copyTo(output)
    }
  }
}

fun moveFile(fromFile: File, toFile: File, vararg copyOption: CopyOption = arrayOf(StandardCopyOption.REPLACE_EXISTING)) {
  Files.move(fromFile.toPath(), toFile.toPath(), *copyOption)
}

fun areFileContentsIdentical(a: File, b: File): Boolean =
  a.length() == b.length() && Files.mismatch(a.toPath(), b.toPath()) == -1L

fun String.camelCaseToUpperCase(): String {
  val upperCase = StringBuilder()
  var i = 0
  while (i < this.length) {
    val codePoint = this.codePointAt(i)
    if (Character.isUpperCase(codePoint)) {
      if (i > 0)
        upperCase.append('_')
      upperCase.appendCodePoint(codePoint)
    } else {
      upperCase.appendCodePoint(Character.toUpperCase(codePoint))
    }
    i += Character.charCount(codePoint)
  }
  return upperCase.toString()
}

fun String.stripUnderscoresWithCamelCase (): String {
  val upperCase = StringBuilder(this.length)
  var nextUpperCase = false
  for (c in this) {
    when {
      c == '_' -> nextUpperCase = true
      nextUpperCase -> {
        upperCase.append(c.uppercaseChar())
        nextUpperCase = false
      }
      else -> upperCase.append(c)
    }
  }
  return upperCase.toString()
}

fun String.normalizeArgbHex(): String {
  if (!this.startsWith("#"))
    error("Invalid color: $this")
  val hex = this.substring(1)
  when (hex.length) {
    3 -> {
      val b = StringBuilder(8).append("ff")
      for (c in hex) {
        val l = c.lowercaseChar()
        b.append(l).append(l)
      }
      return b.toString()
    }
    4 -> {
      val r = hex[0].lowercaseChar()
      val g = hex[1].lowercaseChar()
      val b = hex[2].lowercaseChar()
      val a = hex[3].lowercaseChar()
      return StringBuilder(8)
        .append(a).append(a)
        .append(r).append(r)
        .append(g).append(g)
        .append(b).append(b).toString()
    }
    6 -> {
      return "ff${hex.lowercase(Locale.US)}"
    }
    8 -> {
      return hex.substring(6, 8).lowercase(Locale.US) + hex.take(6).lowercase(Locale.US)
    }
    else -> error("Invalid color: $this")
  }
}

fun String.parseArgbColor(): Int {
  val hex = this.normalizeArgbHex()
  val colors = mutableListOf<Int>()
  for (i in 0 .. (hex.length / 2)) {
    val x = hex.substring(i * 2, i * 2 + 1)
    colors.add(x.toInt(16))
  }
  return if (colors.size == 3) {
    rgb(colors[0], colors[1], colors[2])
  } else {
    argb(colors[0], colors[1], colors[2], colors[3])
  }
}

fun rgb(red: Int, green: Int, blue: Int): Int {
  return -0x1000000 or (red shl 16) or (green shl 8) or blue
}

fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int {
  return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
}

fun String.unwrapDoubleQuotes(): String {
  if (!this.startsWith("\"") || !this.endsWith("\""))
    error("Not wrapped: \"${this}\"")
  return this.substring(1, this.length - 1).replace("\\\"", "\"")
}

fun String.wrapInDoubleQuotes(): String = "\"$this\""

fun String.fixNewLines(): String =
  if (isWindowsHost()) {
    this.replace("\r\n", "\n")
  } else {
    this
  }

fun validateMsys2Dir(dir: File): File =
  requireDir(dir.resolve("usr/bin")).also { bin ->
    requireFile(bin.resolve("msys-2.0.dll"))
  }

fun msys2Directory(dir: String): File? =
  if (isWindowsHost()) {
    if (dir.isEmpty()) {
      fatal("msys2.dir is not set")
    }
    if (dir.any(Char::isWhitespace)) {
      fatal("msys2.dir contains whitespace: $dir")
    }
    File(dir).also { msys2 ->
      validateMsys2Dir(msys2)
    }
  } else {
    null
  }

fun msys2Path(dir: DirectoryProperty): String? =
  if (isWindowsHost()) {
    requireDir(dir.get().asFile.resolve("usr/bin")).absolutePath
  } else {
    null
  }

fun findBinary(name: String, msys2: DirectoryProperty): String? =
  if (isWindowsHost()) {
    msys2.get().asFile.resolve("usr/bin/$name.exe").takeIf(File::isFile)?.absolutePath
  } else {
    // Homebrew's folders too, which the PATH of a Gradle daemon that no shell started may lack
    val folders = System.getenv("PATH").orEmpty().split(File.pathSeparatorChar)
      .filter(String::isNotEmpty) + listOf("/opt/homebrew/bin", "/usr/local/bin")
    folders.map { File(it, name) }.firstOrNull { it.isFile && it.canExecute() }?.absolutePath
  }

fun resolveBinary(name: String, msys2: DirectoryProperty): String =
  findBinary(name, msys2) ?: if (isWindowsHost()) {
    fatal("$name not found in MSYS2: pacman -S $name")
  } else {
    fatal("$name not found in PATH or Homebrew: brew install $name, apt install $name")
  }

fun resolveScript(file: File, msys2: DirectoryProperty): Array<String> =
  if (isWindowsHost()) {
    arrayOf(
      resolveBinary("bash", msys2),
      requireFile(file).toPosixPath()
    )
  } else {
    arrayOf(requireFile(file).toPosixPath())
  }

private fun String.toPosixPath(): String =
  if (length >= 2 && this[1] == ':') {
    "/${this[0].lowercaseChar()}${substring(2).replace('\\', '/')}"
  } else {
    replace('\\', '/')
  }

fun File.toPosixPath(): String =
  if (isWindowsHost()) {
    absolutePath.toPosixPath()
  } else {
    absolutePath
  }

fun File.resolveNdkBinary(path: String): File =
  if (isWindowsHost()) {
    resolve("${path}.exe")
  } else {
    resolve(path)
  }

fun SdkComponents.resolveBuildToolsBinary(buildToolsVersion: String, name: String): Provider<RegularFile> =
  this.sdkDirectory.map {
    it.file("build-tools/$buildToolsVersion/$name${if (isWindowsHost()) ".exe" else ""}")
  }

val PATH =
  if (isWindowsHost())
    "Path"
  else
    "PATH"

fun Any.className(): String =
  GeneratedSubclasses.unpackType(this).simpleName