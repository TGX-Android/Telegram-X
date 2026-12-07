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
package tgx.flavor

import android.content.Context
import androidx.media3.common.Format
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil

@Suppress("UNUSED_PARAMETER")
internal fun claimsVideoFormat(context: Context, decoder: MediaCodecInfo, format: Format): Boolean =
  try {
    decoder.isFormatSupported(format)
  } catch (_: MediaCodecUtil.DecoderQueryException) {
    false
  }

@Suppress("UNUSED_PARAMETER")
internal fun claimsVideoProfile(
  context: Context,
  decoder: MediaCodecInfo,
  format: Format
): Boolean =
  decoder.isFormatFunctionallySupported(format)
