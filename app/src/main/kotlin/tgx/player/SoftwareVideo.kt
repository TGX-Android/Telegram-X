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
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import tgx.flavor.claimsVideoFormat
import tgx.flavor.claimsVideoProfile
import tgx.flavor.videoRendererException

enum class SoftwareVideoReason(@JvmField val isFailure: Boolean) {
  NO_HARDWARE(false),
  PROFILE(false),
  SIZE(false),
  START_FAILED(true),
  DECODING_FAILED(true)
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
    appendVideoDecoders(format, decoders, support)
  }.trimEnd()
}

private fun StringBuilder.appendVideoDecoders(
  format: Format,
  decoders: List<MediaCodecInfo>,
  support: VideoFormatSupport
) {
  for (decoder in decoders) {
    append(decoder.name)
      .append(if (decoder.hardwareAccelerated) " (hardware" else " (software")
      .append(", format: ").append(support.claimsFormat(decoder, format))
      .append(", profile: ").append(support.claimsProfile(decoder, format))
      .append(")\n")
  }
}

private fun failedVideoFormat(error: PlaybackException): Format? {
  val exception = error as? ExoPlaybackException ?: return null
  val format = exception.rendererFormat
  return if (exception.type == ExoPlaybackException.TYPE_RENDERER && format != null &&
    MimeTypes.isVideo(format.sampleMimeType)) format else null
}

private fun failedVideoDecoders(format: Format): List<MediaCodecInfo> {
  // Players wait for this query, so the failure doesn't depend on what was opened before
  return VideoDecoderSelector.typesOf(format).flatMap(::queriedVideoDecoders).distinctBy {
    it.name
  }
}

fun describeFailedVideoDecoders(context: Context, error: PlaybackException): String? {
  val format = failedVideoFormat(error) ?: return null
  val decoders = failedVideoDecoders(format)
  return buildString {
    append("Decoders of the format:")
    if (decoders.isEmpty()) {
      append(" none queried")
    } else {
      append('\n')
      appendVideoDecoders(format, decoders, SystemVideoFormatSupport(context))
    }
  }.trimEnd()
}

fun noVideoPictureError(
  message: String,
  rendererName: String,
  rendererIndex: Int,
  format: Format
): ExoPlaybackException {
  // As a renderer whose decoders exceed the format, so that the failure names it
  return videoRendererException(
    IllegalStateException(message),
    rendererName,
    rendererIndex,
    format,
    C.FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
  )
}

fun exceededVideoFormatName(context: Context, error: PlaybackException): String? {
  val exception = error as? ExoPlaybackException ?: return null
  val format = failedVideoFormat(exception) ?: return null
  val exceeds = exception.rendererFormatSupport == C.FORMAT_EXCEEDS_CAPABILITIES ||
    exception.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
  if (!exceeds) {
    return null
  }
  // A decoder claiming the format may have been dropped after failing, leaving those it exceeded
  val decoders = failedVideoDecoders(format)
  if (decoders.isEmpty() || decoders.any { claimsVideoFormat(context, it, format) }) {
    return null
  }
  val claimingProfile = decoders.filter {
    claimsVideoProfile(context, it, format)
  }
  if (claimingProfile.isEmpty()) {
    return videoProfileName(format)
  }
  // Otherwise its level or frame rate exceeds, which users wouldn't make sense of
  if (format.width <= 0 || format.height <= 0 || claimingProfile.any {
      claimsVideoDecoderSize(it, format.width, format.height)
    }) {
    return null
  }
  return videoSizeName(format)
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
  else -> format.sampleMimeType.orEmpty().substringAfter('/').uppercase()
}

private fun videoProfileName(format: Format): String {
  val codecs = format.codecs.orEmpty().substringBefore(',').split('.')
  val profile = codecs.getOrNull(1).orEmpty()
  val name = when (codecs.first()) {
    "avc1", "avc3" -> profile.take(2).toIntOrNull(16)?.let {
      when (it) {
        66 -> "Baseline"
        77 -> "Main"
        88 -> "Extended"
        100 -> "High"
        110 -> "High 10"
        122 -> "High 4:2:2"
        244 -> "High 4:4:4"
        else -> "Profile $it"
      }
    }
    "hvc1", "hev1" -> profile.trimStart('A', 'B', 'C').toIntOrNull()?.let {
      when (it) {
        1 -> "Main"
        2 -> "Main 10"
        4 -> "Range Extensions"
        else -> "Profile $it"
      }
    }
    "vp09" -> profile.toIntOrNull()?.let {
      "Profile $it"
    }
    "av01" -> profile.toIntOrNull()?.let {
      when (it) {
        0 -> "Main"
        1 -> "High"
        2 -> "Professional"
        else -> "Profile $it"
      }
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
