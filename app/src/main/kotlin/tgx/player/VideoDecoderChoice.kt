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
@file:JvmName("VideoDecoderChoice")

package tgx.player

import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import tgx.flavor.CHECKS_VP9_PROFILES

private const val VP9_FEATURE_PROFILE = 1
private const val VP9_FEATURE_BIT_DEPTH = 3
// Levels that decoders list are often below what they play, so only the profile is checked
private const val VP9_LOWEST_LEVEL = 10

fun withVp9Codecs(format: Format): Format {
  // Extractors give the profile of VP9 only in CodecPrivate, while decoders are checked by codecs
  val isVp9 = format.sampleMimeType == MimeTypes.VIDEO_VP9
  if (!CHECKS_VP9_PROFILES || !isVp9 || format.codecs != null) {
    return format
  }
  val features = format.initializationData.singleOrNull() ?: return format
  var profile = -1
  var bitDepth = -1
  var index = 0
  while (index + 2 < features.size) {
    val length = features[index + 1].toInt() and 0xFF
    if (length == 1) {
      val value = features[index + 2].toInt() and 0xFF
      when (features[index].toInt()) {
        VP9_FEATURE_PROFILE -> profile = value
        VP9_FEATURE_BIT_DEPTH -> bitDepth = value
      }
    }
    index += 2 + length
  }
  if (profile !in 0..3) {
    return format
  }
  if (bitDepth == -1) {
    bitDepth = if (profile < 2) 8 else 10
  }
  val codecs = intArrayOf(profile, VP9_LOWEST_LEVEL, bitDepth).joinToString(".", "vp09.") {
    it.toString().padStart(2, '0')
  }
  return format.buildUpon().setCodecs(codecs).build()
}

fun withVp9CodecsForSystem(format: Format): Format {
  // Without the app's libvpx to take the video, e.g. 10 bits, decoders keep their try as before
  val profileFormat = withVp9Codecs(format)
  return if (isDecodedInApp(profileFormat)) profileFormat else format
}
