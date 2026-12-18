package tgx.gradle.task

import Sdk
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.*
import tgx.gradle.*
import java.io.File

private const val TAG = "FFmpeg"

// Decoding and scaling of video keep FFmpeg's -O3, the rest of it is built for size
private val SPEED_OBJECTS = listOf(
  "libavcodec/h26%.o",
  "libavcodec/mpeg%.o",
  "libavcodec/ituh263dec.o",
  "libavcodec/gifdec.o",
  "libavcodec/lzw.o",
  "libavcodec/libvpxdec.o",
  "libavcodec/%dsp.o",
  "libavcodec/%idct.o",
  "libavcodec/jrevdct.o",
  "libavcodec/me_cmp.o",
  "libavcodec/error_resilience.o",
  "libavcodec/rl.o",
  "libavcodec/cabac.o",
  "libavcodec/golomb.o",
  "libavcodec/startcode.o",
  "libavcodec/decode.o",
  "libavcodec/get_buffer.o",
  "libavcodec/packet.o",
  "libavcodec/pthread%.o",
  "libavcodec/aarch64/%.o",
  "libavcodec/arm/%.o",
  "libavcodec/x86/%.o",
  "libavutil/frame.o",
  "libavutil/buffer.o",
  "libavutil/mem.o",
  "libavutil/refstruct.o",
  "libavutil/imgutils.o",
  "libswscale/swscale.o",
  "libswscale/hscale.o",
  "libswscale/hscale_fast_bilinear.o",
  "libswscale/vscale.o",
  "libswscale/slice.o",
  "libswscale/input.o",
  "libswscale/output.o",
  "libswscale/yuv2rgb.o",
  "libswscale/aarch64/%.o",
  "libswscale/arm/%.o",
  "libswscale/x86/%.o"
)

@CacheableTask
abstract class BuildFfmpegTask : BuildNativeLibraryTask() {
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val libvpxDir: DirectoryProperty

  @TaskAction
  fun buildFfmpeg() {
    val input = requireDir(inputDir.get().asFile)
    val libvpx = requireDir(libvpxDir.get().asFile)

    val flavor = this.sdkFlavor.get()
    val abi = this.abi.get()
    val hostTag = this.hostTag.get()
    val ndkVersion = this.ndkVersion.get()
    val ndkVersionMajor = ndkVersion.ndkVersionMajor()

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
      "-O2",
      "-fPIC",
      "-fpie",
      "-ffunction-sections",
      "-fdata-sections",
      "-fvisibility=hidden",
      "-fvisibility-inlines-hidden",
      "-fno-strict-aliasing",
      "-fomit-frame-pointer",
      "-fstack-protector-strong",
      "-D_FORTIFY_SOURCE=2",
      "-flto=full",
      "-fno-fast-math",
      "-ftree-vectorize",
      "-funroll-loops",
      "-w",
      "-DCONFIG_LINUX_PERF=0",
      "-I${requireDir(
        libvpx.resolve("include")
      ).toPosixPath()}"
    )
    if (ndkVersionMajor >= 27) {
      cFlags.addAll(arrayOf(
        "-Wno-int-conversion",
        "-Wno-incompatible-function-pointer-types"
      ))
    }
    val ldFlags = mutableListOf(
      "-L${requireDir(
        libvpx.resolve("lib")
      ).toPosixPath()}",
      "-lvpx",
      "-fPIC",
      "-flto=full"
    )
    val clangLibs = requireDir(
      when (ndkVersionMajor) {
        23 ->
          prebuilt.resolve("lib64/clang/12.0.9/lib/linux")
        27 ->
          prebuilt.resolve("lib/clang/18/lib/linux")
        30 ->
          prebuilt.resolve("lib/clang/21/lib/linux")
        else ->
          fatal("Unsupported NDK version: $ndkVersion")
      }
    )
    val extraLibs = mutableListOf<String>()
    val ndkAbi: String
    when (abi) {
      "arm64-v8a" -> {
        ndkAbi = "aarch64-linux-android"
        cFlags += "-march=armv8-a"
        if (sdkVariant.usesBranchProtection) {
          cFlags += "-mbranch-protection=standard"
        }
        extraParams.addAll(arrayOf(
          "--disable-x86asm",
          "--enable-neon"
        ))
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
          "-marm",
          "-mtune=cortex-a8",
          "-I${cpuFeatures.toPosixPath()}"
        ))
        ldFlags.addAll(listOf(
          "-L${clangLibs.toPosixPath()}",
          "-Wl,--fix-cortex-a8"
        ))
        extraLibs.addAll(listOf(
          "-lunwind",
          "-lclang_rt.builtins-arm-android"
        ))
        extraParams.addAll(arrayOf(
          "--enable-neon",
          "--disable-x86asm"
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
        // FFmpeg assembles its x86 code only by nasm, which the NDK lacks
        extraParams.addAll(arrayOf(
          "--enable-x86asm",
          "--x86asmexe=${File(resolveBinary("nasm", msys2Dir)).toPosixPath()}"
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
        ldFlags += "-L${clangLibs.toPosixPath()}"
        extraLibs += "-lclang_rt.builtins-i686-android"
        extraParams.addAll(arrayOf(
          "--disable-asm",
          "--disable-x86asm"
        ))
      }
      else -> {
        fatal("Unsupported abi: $abi")
      }
    }
    if (!sdkVariant.isLegacy) {
      // Video stickers from GIFs of keyboards, encoded by libvpx of calls, which legacy lacks
      extraParams += "--enable-muxer=webm"
    }
    val cc = "${requireFile(prebuilt.resolveNdkBinary(
      "bin/clang"
    )).toPosixPath()} --target=${ndkAbi}${androidApiLevel}"
    val cxx = "${requireFile(prebuilt.resolveNdkBinary(
      "bin/clang++"
    )).toPosixPath()} --target=${ndkAbi}${androidApiLevel}"
    val cppFlags = cFlags.joinToString(" ")
    val env = mapOf(
      "CFLAGS" to cppFlags,
      "CPPFLAGS" to cppFlags,
      "CXXFLAGS" to "$cppFlags -std=c++11",
      "LDFLAGS" to "-L${requireDir(
        sysroot.resolve("usr/lib")
      ).toPosixPath()}",

      PATH to arrayOf(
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
      "AS" to cc,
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
      ).toPosixPath(),
    )

    val output = createEmptyDir(fs,
      outputDir.get().asFile
    )
    val build = createEmptyDir(fs,
      buildDir.get().asFile
    )

    // ffmpeg

    val configure = requireFile(
      input.resolve("configure")
    )
    val ffmpegArch = when (abi) {
      "arm64-v8a" ->
        "aarch64"
      "armeabi-v7a" ->
        "arm"
      "x86_64", "x86" ->
        abi
      else ->
        fatal("Unreachable")
    }

    val speedFlags = build.resolve("tgx-speed.mak")
    val speedObjects = when (abi) {
      // Frames of GIFs are converted there by the C of swscale, which has no SIMD for them
      "armeabi-v7a", "x86" -> SPEED_OBJECTS + "libswscale/rgb2rgb.o"
      else -> SPEED_OBJECTS
    }
    speedFlags.writeText(speedObjects.joinToString("") { "$it: CFLAGS += -O3\n" })

    val commands = linkedMapOf(
      "configure" to arrayOf(
        *resolveScript(configure, msys2Dir),
        "--prefix=${
          output.toPosixPath()
        }",
        "--sysroot=${
          sysroot.toPosixPath()
        }",
        *arrayOf(
          "nm",
          "ar",
          "as",
          "strip",
          "cc",
          "cxx",
          "ranlib"
        ).map {
          "--${it}=${env[it.uppercase()]!!}"
        }.toTypedArray(),
        "--arch=${ffmpegArch}",
        "--target-os=linux",
        "--enable-stripping",
        "--enable-cross-compile",
        "--enable-pic",
        "--optflags=-Os",
        "--disable-shared",
        "--enable-static",
        "--extra-cflags=$cppFlags",
        "--extra-ldflags=${
          ldFlags.joinToString(" ")
        }",
        "--extra-libs=${
          extraLibs.joinToString(" ")
        }",
        "--enable-version3",
        "--enable-gpl",
        "--disable-linux-perf",
        "--disable-everything",
        "--disable-doc",
        "--disable-htmlpages",
        "--disable-network",
        "--disable-zlib",
        "--disable-avdevice",
        // Experimental backends of swscale, used only by SWS_UNSTABLE
        "--disable-unstable",
        // Otherwise the MP4 demuxer parses boxes of immersive audio
        "--disable-iamf",
        "--disable-debug",
        "--disable-programs",
        "--enable-runtime-cpudetect",
        "--enable-pthreads",
        // Limits of decoders, see tgx_ff_posix_memalign in gif.cpp
        "--malloc-prefix=tgx_ff_",
        // configure refuses assembly without aligned allocations, which it finds by linking a
        // call to them, and only the app defines them; no program is linked otherwise
        "--extra-ldexeflags=-Wl,--defsym=tgx_ff_posix_memalign=main",

        "--enable-hwaccels",
        "--disable-vulkan",
        "--enable-protocol=file",
        *arrayOf(
          "scale",
          "overlay"
        ).map {
          "--enable-filter=$it"
        }.toTypedArray(),
        "--enable-libvpx",
        *arrayOf(
          "h264",
          "mpeg4",
          "gif",
          "alac",
          "aac",
          "libvpx_vp9"
        ).map {
          "--enable-decoder=$it"
        }.toTypedArray(),
        *arrayOf(
          "mov",
          "matroska",
          "gif"
        ).map {
          "--enable-demuxer=$it"
        }.toTypedArray(),
        // The GIF demuxer gives raw data, which only its parser splits into frames
        "--enable-parser=gif",
        *extraParams.toTypedArray()
      ),
      "make" to arrayOf(
        resolveBinary("make", msys2Dir),
        "-f", "Makefile",
        "-f", speedFlags.name,
        "-j${Runtime.getRuntime().availableProcessors()}"
      ),
      "install" to arrayOf(
        resolveBinary("make", msys2Dir),
        "-f", "Makefile",
        "-f", speedFlags.name,
        "-j${Runtime.getRuntime().availableProcessors()}",
        "install"
      )
    )

    val logFile = build.resolve("build.log")

    runCommands(
      TAG,
      env,
      build,
      logFile,
      commands
    )
  }
}