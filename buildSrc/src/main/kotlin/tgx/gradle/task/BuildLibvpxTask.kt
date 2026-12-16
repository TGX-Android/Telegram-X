package tgx.gradle.task

import Sdk
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.TaskAction
import tgx.gradle.createEmptyDir
import tgx.gradle.fatal
import tgx.gradle.requireDir
import tgx.gradle.requireFile
import java.io.File

private const val TAG = "libvpx"

@CacheableTask
abstract class BuildLibvpxTask : BuildNativeLibraryTask() {
  @TaskAction
  fun buildLibvpx() {
    val input = requireDir(inputDir.get().asFile)

    val flavor = this.sdkFlavor.get()
    val abi = this.abi.get()
    val hostTag = this.hostTag.get()
    val ndkVersion = this.ndkVersion.get()

    val ndk = requireDir(
      sdkDir.get().asFile.resolve("ndk/$ndkVersion")
    )
    val prebuilt = requireDir(ndk.resolve(
      "toolchains/llvm/prebuilt/$hostTag"
    ))
    val sysroot = requireDir(prebuilt.resolve(
      "sysroot"
    ))
    val sdkVariant = Sdk.VARIANTS.values.firstOrNull() {
      it.flavor == flavor
    } ?: fatal("Unknown flavor: $flavor")
    val androidApiLevel = sdkVariant.minSdk

    val extraParams = mutableListOf<String>()
    val cFlags = mutableListOf(
      "-O3",
      "-fpic",
      "-fpie",
      "-ffunction-sections",
      "-fdata-sections",
      "-fvisibility=hidden",
      "-fvisibility-inlines-hidden",
      "-fno-strict-aliasing",
      "-fomit-frame-pointer",
      "-fstack-protector-strong",
      "-D_FORTIFY_SOURCE=2"
    )
    val ldFlags = mutableListOf(
      "-L${requireDir(
        sysroot.resolve("usr/lib")
      ).toPosixPath()}"
    )
    val ndkAbi: String
    when (abi) {
      "arm64-v8a" -> {
        ndkAbi = "aarch64-linux-android"
        cFlags += "-march=armv8-a"
        if (sdkVariant.usesBranchProtection) {
          cFlags += "-mbranch-protection=standard"
        }
        extraParams += "--enable-neon"
      }
      "armeabi-v7a" -> {
        ndkAbi = "armv7a-linux-androideabi"
        extraParams += "--enable-neon"

        val cpuFeatures = requireDir(
          ndk.resolve("sources/android/cpufeatures")
        )
        cFlags.addAll(listOf(
          "-march=armv7-a",
          "-mfloat-abi=softfp",
          "-mfpu=neon",
          "-mthumb",
          "-mtune=cortex-a8",
          "-I${cpuFeatures.toPosixPath()}"
        ))
      }
      "x86_64" -> {
        ndkAbi = "x86_64-linux-android"
        cFlags.addAll(listOf(
          "-march=x86-64",
          "-msse4.2",
          "-mpopcnt",
          "-fPIC"
        ))
      }
      "x86" -> {
        ndkAbi = "i686-linux-android"
        cFlags.addAll(listOf(
          "-march=i686",
          "-msse3",
          "-mfpmath=sse",
          "-fPIC"
        ))
      }
      else -> {
        fatal("Unsupported abi: $abi")
      }
    }
    val cc = "${requireFile(prebuilt.resolveNdkBinary(
      "bin/clang"
    )).toPosixPath()} --target=${ndkAbi}${androidApiLevel}"
    val cxx = "${requireFile(prebuilt.resolveNdkBinary(
      "bin/clang++"
    )).toPosixPath()} --target=${ndkAbi}${androidApiLevel}"
    val cppFlags = cFlags.joinToString(" ")
    val nasm = if (abi == "x86" || abi == "x86_64") {
      File(resolveBinary("nasm", msys2Dir)).toPosixPath()
    } else {
      null
    }
    // configure checks nasm by readelf, which the NDK has as llvm-readelf: a script, as a copy
    // wouldn't find the NDK's libc++ by its rpath
    val readelfDir = if (nasm != null) {
      createEmptyDir(fs, temporaryDir.resolve("readelf")).also { dir ->
        val llvmReadelf = requireFile(prebuilt.resolveNdkBinary("bin/llvm-readelf"))
        val readelf = dir.resolve("readelf")
        writeToFile(readelf) { sh ->
          sh.append("#!/bin/sh\nexec \"${llvmReadelf.toPosixPath()}\" \"\$@\"\n")
        }
        readelf.setExecutable(true)
      }
    } else {
      null
    }
    val env = mapOf(
      "CFLAGS" to cppFlags,
      "CPPFLAGS" to cppFlags,
      "CXXFLAGS" to "$cppFlags -std=c++17",
      "LDFLAGS" to ldFlags.joinToString(" "),

      PATH to arrayOf(
        readelfDir?.absolutePath,
        requireDir(
          prebuilt.resolve("bin")
        ).absolutePath,
        msys2Path(msys2Dir),
        System.getenv("PATH")?.takeIf { it.isNotEmpty() }
      ).filterNotNull().joinToString(File.pathSeparator),

      "AR" to requireFile(
        prebuilt.resolveNdkBinary("bin/llvm-ar")
      ).toPosixPath(),

      "CC" to cc,
      "AS" to (nasm ?: "$cc -c"), // libvpx/build/make/configure.sh:1179
      "LD" to cc,

      "CXX" to cxx,
      "CPP" to cxx,

      "ASFLAGS" to "-D__ANDROID__",

      "STRIP" to requireFile(
        prebuilt.resolveNdkBinary("bin/llvm-strip")
      ).toPosixPath(),
      "RANLIB" to requireFile(
        prebuilt.resolveNdkBinary("bin/llvm-ranlib")
      ).toPosixPath(),
      "NM" to requireFile(
        prebuilt.resolveNdkBinary("bin/llvm-nm")
      ).toPosixPath()
    )

    // Output

    val output = createEmptyDir(fs,
      outputDir.get().asFile
    )
    val build = createEmptyDir(fs,
      buildDir.get().asFile
    )

    // libvpx

    val configure = requireFile(
      input.resolve("configure")
    )
    val libvpxTarget = when (abi) {
      "arm64-v8a" ->
        "arm64-android-gcc"
      "armeabi-v7a" ->
        "armv7-android-gcc"
      "x86_64" ->
        "x86_64-android-gcc"
      "x86" ->
        "x86-android-gcc"
      else ->
        fatal("Unreachable")
    }
    extraParams +=
      if (abi != "armeabi-v7a" || flavor != "legacy") {
        "--enable-runtime-cpu-detect"
      } else {
        "--disable-runtime-cpu-detect"
      }

    val logFile = build.resolve("build.log")

    runCommands(
      TAG,
      env,
      build,
      logFile,
      mapOf(
        "configure" to arrayOf(
          *resolveScript(configure, msys2Dir),
          "--libc=${sysroot.toPosixPath()}",
          "--prefix=${output.toPosixPath()}",
          "--target=${libvpxTarget}",
          *extraParams.toTypedArray(),
          "--disable-docs",
          "--enable-pic",
          "--enable-static",
          "--enable-small",
          "--enable-optimizations",
          "--enable-better-hw-compatibility",
          "--enable-realtime-only",
          "--enable-vp8",
          "--enable-vp9",
          "--disable-webm-io",
          "--disable-examples",
          "--disable-tools",
          "--disable-debug",
          "--disable-unit-tests",
          "--disable-libyuv",
          "--size-limit=8192x8192"
        )
      )
    )

    // set CONFIG_LIBYUV to 1
    val configHeader = requireFile(
      build.resolve("vpx_config.h")
    )
    val newHeaderContent = configHeader.readText().replace(
      Regex("(?<=^#define CONFIG_LIBYUV )(\\d+)", RegexOption.MULTILINE)
    ) {
      require(it.groupValues[1] == "0")
      "1"
    }
    writeToFile(configHeader) { h ->
      h.append(newHeaderContent)
    }

    // Remove NDK path
    val configSource = requireFile(
      build.resolve("vpx_config.c")
    )
    val newSourceContent = configSource.readText()
      .replace(sysroot.toPosixPath(), "\$SYSROOT")
      .replace(output.toPosixPath(), "${output.parentFile.name}/${output.name}")
    writeToFile(configSource) { c ->
      c.append(newSourceContent)
    }

    val makeParams = mutableListOf<String>()
    if (isWindowsHost() && abi == "armeabi-v7a") {
      val converter = requireFile(input.resolve("build/make/ads2gas.pl"))
      val script = build.resolve("ads2gas.sh")
      // Keep shell escapes out of the Windows command line.
      writeToFile(script) { sh ->
        sh.append("set -o pipefail\n")
        sh.append("tr -d '\\r' | perl \"${converter.toPosixPath()}\"\n")
      }
      makeParams += "ASM_CONVERSION=bash ${script.toPosixPath()}"
    }

    runCommands(
      TAG,
      env,
      build,
      logFile,
      mapOf(
        "make" to arrayOf(
          resolveBinary("make", msys2Dir),
          "-j${Runtime.getRuntime().availableProcessors()}",
          *makeParams.toTypedArray(),
          "install"
        )
      )
    )
  }
}