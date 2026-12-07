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
@file:JvmName("SoftwareVideos")

package tgx.player

import android.content.Context
import androidx.media3.common.ColorInfo
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import tgx.flavor.claimsVideoFormat
import tgx.flavor.claimsVideoProfile

enum class SoftwareVideoReason {
  NO_HARDWARE,
  PROFILE,
  SIZE,
  START_FAILED,
  DECODING_FAILED
}

interface VideoFormatSupport {
  fun claimsFormat(decoder: MediaCodecInfo, format: Format): Boolean
  fun claimsProfile(decoder: MediaCodecInfo, format: Format): Boolean
}

class SystemVideoFormatSupport(private val context: Context) : VideoFormatSupport {
  override fun claimsFormat(decoder: MediaCodecInfo, format: Format): Boolean =
    claimsVideoFormat(context, decoder, format)

  override fun claimsProfile(decoder: MediaCodecInfo, format: Format): Boolean =
    claimsVideoProfile(context, decoder, format)
}

class SoftwareVideo(
  @JvmField val reason: SoftwareVideoReason,
  @JvmField val format: Format,
  @JvmField val decoderName: String,
  @JvmField val error: Throwable?,
  private val decoders: List<MediaCodecInfo>,
  private val support: VideoFormatSupport
) {
  val formatName: String
    get() = when (reason) {
      SoftwareVideoReason.NO_HARDWARE -> videoCodecName(format)
      SoftwareVideoReason.PROFILE -> videoProfileName(format)
      else -> videoSizeName(format)
    }

  fun describe(): String = buildString {
    append("Reason: ").append(reason).append('\n')
    append("Format: ").append(Format.toLogString(format)).append('\n')
    append("Decoder: ").append(decoderName).append('\n')
    for (decoder in decoders) {
      append(decoder.name)
        .append(if (decoder.hardwareAccelerated) " (hardware" else " (software")
        .append(", format: ").append(support.claimsFormat(decoder, format))
        .append(", profile: ").append(support.claimsProfile(decoder, format))
        .append(")\n")
    }
  }.trimEnd()
}

fun findSoftwareVideo(
  decoderName: String,
  format: Format,
  selector: VideoDecoderSelector,
  support: VideoFormatSupport
): SoftwareVideo? {
  val current = selector.findDecoder(decoderName, format)
  if (current != null && (current.hardwareAccelerated ||
    current.mimeType !in VideoDecoderSelector.typesOf(format))) {
    return null
  }
  val decoders = selector.decodersOf(format)
  val hardware = decoders.filter {
    it.hardwareAccelerated
  }
  val claiming = hardware.filter {
    support.claimsFormat(it, format)
  }
  val error = hardware.firstNotNullOfOrNull {
    selector.decodingFailure(it.name) ?: selector.startFailure(it.name)
  }
  val claimsProfile = hardware.any {
    support.claimsProfile(it, format)
  }
  val hasFailedToDecode = claiming.any {
    selector.decodingFailure(it.name) != null
  }
  val hasFailedToStart = claiming.any {
    selector.startFailure(it.name) != null
  }
  val reason = when {
    hardware.isEmpty() -> SoftwareVideoReason.NO_HARDWARE
    !claimsProfile -> SoftwareVideoReason.PROFILE
    claiming.isEmpty() -> SoftwareVideoReason.SIZE
    hasFailedToDecode -> SoftwareVideoReason.DECODING_FAILED
    hasFailedToStart -> SoftwareVideoReason.START_FAILED
    else -> return null
  }
  return SoftwareVideo(reason, format, decoderName, error, decoders, support)
}

internal fun videoCodecName(format: Format): String = when (format.sampleMimeType) {
  MimeTypes.VIDEO_H263 -> "H.263"
  MimeTypes.VIDEO_H264 -> "H.264"
  MimeTypes.VIDEO_H265 -> "HEVC"
  MimeTypes.VIDEO_VP8 -> "VP8"
  MimeTypes.VIDEO_VP9 -> "VP9"
  MimeTypes.VIDEO_AV1 -> "AV1"
  MimeTypes.VIDEO_MP4V -> "MPEG-4"
  MimeTypes.VIDEO_DOLBY_VISION -> "Dolby Vision"
  else -> format.sampleMimeType.orEmpty().substringAfter('/')
}

private fun videoProfileName(format: Format): String {
  val codecs = format.codecs.orEmpty().substringBefore(',').split('.')
  val profile = codecs.getOrNull(1).orEmpty()
  val name = when (codecs.first()) {
    "avc1", "avc3" -> when (profile.take(2).toIntOrNull(16)) {
      66 -> "Baseline"
      77 -> "Main"
      88 -> "Extended"
      100 -> "High"
      110 -> "High 10"
      122 -> "High 4:2:2"
      244 -> "High 4:4:4"
      else -> null
    }
    "hvc1", "hev1" -> when (profile.trimStart('A', 'B', 'C')) {
      "1" -> "Main"
      "2" -> "Main 10"
      "4" -> "Range Extensions"
      else -> null
    }
    "vp09" -> profile.toIntOrNull()?.let {
      "Profile $it"
    }
    "av01" -> when (profile) {
      "0" -> "Main"
      "1" -> "High"
      "2" -> "Professional"
      else -> null
    }
    else -> null
  }
  val depth = if (codecs.first() == "av01") {
    codecs.getOrNull(3)?.toIntOrNull()?.let {
      "$it-bit"
    }
  } else {
    null
  }
  val hdr = if (ColorInfo.isTransferHdr(format.colorInfo)) "HDR" else null
  return listOfNotNull(videoCodecName(format), name, depth, hdr).joinToString(" ")
}

private fun videoSizeName(format: Format): String {
  val name = StringBuilder(videoCodecName(format))
  if (format.width > 0 && format.height > 0) {
    name.append(' ').append(format.width).append('×').append(format.height)
  }
  if (format.frameRate > 0) {
    name.append(", ").append(Math.round(format.frameRate)).append(" fps")
  }
  return name.toString()
}
