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

import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.decoder.vp9.VpxLibrary

class VideoDecoderOption(
  @JvmField val name: String,
  @JvmField val isHardware: Boolean,
  @JvmField val isExtension: Boolean,
  @JvmField val claimsFormat: Boolean
)

fun findVideoDecoders(
  format: Format,
  selector: VideoDecoderSelector,
  support: VideoFormatSupport
): List<VideoDecoderOption> {
  val system = selector.decodersOf(format).map {
    VideoDecoderOption(
      name = it.name,
      isHardware = it.hardwareAccelerated,
      isExtension = false,
      claimsFormat = support.claimsFormat(it, format)
    )
  }
  val vpxVersion = if (format.sampleMimeType == MimeTypes.VIDEO_VP9 && VpxLibrary.isAvailable()) {
    VpxLibrary.getVersion()
  } else {
    null
  }
  if (vpxVersion == null) {
    return system
  }
  return system + VideoDecoderOption(
    name = "libvpx$vpxVersion",
    isHardware = false,
    isExtension = true,
    claimsFormat = true
  )
}
