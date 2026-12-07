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
import android.os.Handler
import androidx.media3.common.Format
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.mediacodec.MediaCodecAdapter
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer
import androidx.media3.exoplayer.video.VideoRendererEventListener
import tgx.player.withVp9CodecsForSystem

internal const val CHECKS_VP9_PROFILES = true

internal fun videoRendererException(
  cause: Throwable,
  rendererName: String,
  rendererIndex: Int,
  format: Format,
  formatSupport: Int,
  errorCode: Int
): ExoPlaybackException = ExoPlaybackException.createForRenderer(
  cause,
  rendererName,
  rendererIndex,
  format,
  formatSupport,
  null,
  false,
  errorCode
)

internal fun newVideoRenderer(
  context: Context,
  codecAdapterFactory: MediaCodecAdapter.Factory,
  mediaCodecSelector: MediaCodecSelector,
  allowedJoiningTimeMs: Long,
  enableDecoderFallback: Boolean,
  eventHandler: Handler,
  eventListener: VideoRendererEventListener,
  maxDroppedFramesToNotify: Int
): MediaCodecVideoRenderer? = object : MediaCodecVideoRenderer(
  MediaCodecVideoRenderer.Builder(context)
    .setCodecAdapterFactory(codecAdapterFactory)
    .setMediaCodecSelector(mediaCodecSelector)
    .setAllowedJoiningTimeMs(allowedJoiningTimeMs)
    .setEnableDecoderFallback(enableDecoderFallback)
    .setEventHandler(eventHandler)
    .setEventListener(eventListener)
    .setMaxDroppedFramesToNotify(maxDroppedFramesToNotify)
) {
  override fun supportsFormat(mediaCodecSelector: MediaCodecSelector, format: Format): Int =
    super.supportsFormat(mediaCodecSelector, withVp9CodecsForSystem(format))

  override fun getDecoderInfos(
    mediaCodecSelector: MediaCodecSelector,
    format: Format,
    requiresSecureDecoder: Boolean
  ): List<MediaCodecInfo> =
    super.getDecoderInfos(mediaCodecSelector, withVp9CodecsForSystem(format), requiresSecureDecoder)
}
