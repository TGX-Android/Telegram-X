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
package tgx.player

import androidx.media3.common.Format

enum class VideoFailureReason {
  DROPS_FRAMES,
  NO_FRAMES,
  NO_OUTPUT,
  NO_DECODER,
  CHOSEN_FAILED,
  NEEDS_CONNECTION
}

class VideoFailure(
  @JvmField val reason: VideoFailureReason,
  @JvmField val format: Format,
  @JvmField val decoderName: String?,
  @JvmField val decoder: VideoDecoderOption?,
  @JvmField val otherDecoders: List<VideoDecoderOption>,
  private val counters: String?,
  @JvmField val error: Throwable?
) {
  val formatName: String
    get() = videoCodecName(format)

  fun describe(): String = buildString {
    append("Reason: ").append(reason).append('\n')
    append("Format: ").append(Format.toLogString(format)).append('\n')
    append("Decoder: ").append(decoder?.describe() ?: decoderName ?: "none").append('\n')
    if (counters != null) {
      append("Frames: ").append(counters).append('\n')
    }
    for (other in otherDecoders) {
      append(other.describe()).append('\n')
    }
  }.trimEnd()

  private fun VideoDecoderOption.describe(): String {
    val type = when {
      isExtension -> "in-app"
      isHardware -> "hardware"
      else -> "software"
    }
    return "$name ($type, format: $claimsFormat)"
  }
}
