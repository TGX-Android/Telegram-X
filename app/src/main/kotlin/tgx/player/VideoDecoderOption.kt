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
@file:JvmName("VideoDecoderOptions")

package tgx.player

import androidx.annotation.StringRes
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.decoder.vp9.VpxLibrary
import org.thunderdog.challegram.R

class VideoDecoderOption(
  @JvmField val name: String,
  @JvmField val isHardware: Boolean,
  @JvmField val isExtension: Boolean,
  @JvmField val claimsFormat: Boolean
) {
  @get:StringRes
  val titleRes: Int
    get() = when {
      isExtension -> R.string.VideoDecoderInApp
      isHardware -> {
        if (claimsFormat) R.string.VideoDecoderHardware else R.string.VideoDecoderHardwareLimit
      }
      claimsFormat -> R.string.VideoDecoderSoftware
      else -> R.string.VideoDecoderSoftwareLimit
    }
}

fun findVideoDecoders(
  format: Format,
  selector: VideoDecoderSelector,
  support: VideoFormatSupport,
  currentDecoder: String?
): List<VideoDecoderOption> {
  val isOffered = { name: String -> name == currentDecoder || !selector.hasFailed(name) }
  val system = selector.decodersOf(format).filter {
    isOffered(it.name)
  }.map {
    VideoDecoderOption(
      name = it.name,
      isHardware = it.hardwareAccelerated,
      isExtension = false,
      claimsFormat = support.claimsFormat(it, format)
    )
  }
  val name = if (isDecodedInApp(format)) "libvpx${VpxLibrary.getVersion()}" else null
  if (name == null || !isOffered(name)) {
    return system
  }
  return system + VideoDecoderOption(
    name = name,
    isHardware = false,
    isExtension = true,
    claimsFormat = true
  )
}

internal fun isDecodedInApp(format: Format): Boolean =
  format.sampleMimeType == MimeTypes.VIDEO_VP9 && VpxLibrary.isAvailable() &&
    (VpxLibrary.isHighBitDepthSupported() || !isHighBitDepthVp9(format))

internal fun isHighBitDepthVp9(format: Format): Boolean {
  val profile = format.codecs.orEmpty()
    .substringAfter("vp09.", "")
    .substringBefore('.')
    .toIntOrNull() ?: 0
  return profile >= 2 || (format.colorInfo?.lumaBitdepth ?: 0) > 8
}
