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
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

class VideoDecoderSelector(
  private val decoders: MediaCodecSelector = MediaCodecSelector.DEFAULT
) : MediaCodecSelector {
  private val startFailures: MutableMap<String, Throwable> = ConcurrentHashMap()
  private val decodingFailures: MutableMap<String, Throwable> = ConcurrentHashMap()
  private val leftOut: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())
  private val decodersByType = ConcurrentHashMap<String, List<MediaCodecInfo>>()

  @Volatile
  var chosenDecoder: String? = null

  override fun getDecoderInfos(
    mimeType: String,
    requiresSecureDecoder: Boolean,
    requiresTunnelingDecoder: Boolean
  ): List<MediaCodecInfo> {
    val all = decoders.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
    // ExoPlayer also asks for tunneling decoders while it checks a format
    if (!requiresSecureDecoder && !requiresTunnelingDecoder) {
      decodersByType[mimeType] = all
    }
    val chosen = all.filter {
      it.name == chosenDecoder
    }
    val left = chosen.ifEmpty {
      all.filter {
        it.name !in leftOut
      }
    }
    // Without decoders ExoPlayer would play the sound alone
    return left.ifEmpty { all }
  }

  fun decodersOf(format: Format): List<MediaCodecInfo> =
    typesOf(format).flatMap {
      decodersByType[it].orEmpty()
    }.distinctBy {
      it.name
    }

  fun findDecoder(decoderName: String, format: Format): MediaCodecInfo? {
    val isNamed = { decoder: MediaCodecInfo -> decoder.name == decoderName }
    return decodersOf(format).firstOrNull(isNamed)
      ?: decodersByType.values.flatten().firstOrNull(isNamed)
  }

  fun addStartFailure(decoder: MediaCodecInfo, error: Throwable) {
    startFailures[decoder.name] = error
  }

  fun startFailure(decoderName: String): Throwable? = startFailures[decoderName]

  fun decodingFailure(decoderName: String): Throwable? = decodingFailures[decoderName]

  fun addDecodingFailure(decoderName: String, error: Throwable) {
    decodingFailures[decoderName] = error
  }

  fun hasFailed(decoderName: String): Boolean =
    decoderName in startFailures || decoderName in decodingFailures

  fun leaveOut(decoder: MediaCodecInfo, error: Throwable): Boolean {
    // ExoPlayer starts them in this order, so those before it have failed to start
    val decoders = decodersByType[decoder.mimeType].orEmpty()
    val index = decoders.indexOfFirst {
      it.name == decoder.name
    }
    val hasNext = index >= 0 && decoders.drop(index + 1).any {
      it.name !in leftOut
    }
    decodingFailures[decoder.name] = error
    return hasNext && leftOut.add(decoder.name)
  }

  fun clear() {
    startFailures.clear()
    decodingFailures.clear()
    leftOut.clear()
  }

  companion object {
    fun typesOf(format: Format): List<String> {
      // ExoPlayer plays e.g. Dolby Vision by decoders of HEVC
      return listOfNotNull(
        format.sampleMimeType,
        MediaCodecUtil.getAlternativeCodecMimeType(format)
      )
    }
  }
}
