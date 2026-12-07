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

import kotlin.math.abs
import kotlin.math.max

class VideoFrameSample(
  @JvmField val timeMs: Long,
  @JvmField val positionMs: Long,
  // 0 when unknown
  @JvmField val durationMs: Long,
  @JvmField val bufferedMs: Long,
  @JvmField val isBufferedToEnd: Boolean,
  @JvmField val isPlaying: Boolean,
  @JvmField val isBuffering: Boolean,
  @JvmField val decoderName: String,
  // Of the whole video, 0 when the container doesn't tell it
  @JvmField val frameRate: Float,
  @JvmField val queued: Int,
  @JvmField val rendered: Int,
  @JvmField val skipped: Int,
  @JvmField val dropped: Int,
  // Those of dropped that weren't queued
  @JvmField val droppedInput: Int
) {
  internal val processed: Int
    get() = rendered + skipped + dropped

  internal val ahead: Int
    get() = queued - (processed - droppedInput)
}

/** Notices a decoder that fails without an error, by the player's counters sampled each second. */
class VideoFrameMonitor {
  private var last: VideoFrameSample? = null
  private var steadySteps = 0
  private var droppingSteps = 0
  private var silentMs = 0L
  private var swallowingMs = 0L
  private var waitingMs = 0L
  private var knownFrames = 0
  private var knownMs = 0L
  private var lastFrames = 0
  private var lastMs = 0L
  private var aheadBefore = -1
  private var aheadNow = -1

  fun reset() {
    last = null
    resetStreaks()
    knownFrames = 0
    knownMs = 0L
  }

  private fun resetStreaks() {
    steadySteps = 0
    droppingSteps = 0
    silentMs = 0L
    swallowingMs = 0L
    waitingMs = 0L
    lastFrames = 0
    lastMs = 0L
    aheadBefore = -1
    aheadNow = -1
  }

  fun add(sample: VideoFrameSample): VideoFailureReason? {
    val previous = last
    last = sample
    if (previous == null) {
      return null
    }
    if (sample.decoderName != previous.decoderName || sample.processed < previous.processed ||
      sample.queued < previous.queued) {
      reset()
      last = sample
      return null
    }
    return when {
      isSteady(previous, sample) -> {
        waitingMs = 0L
        onSteadyStep(previous, sample)
      }
      isWaitingForFirstFrame(previous, sample) -> {
        steadySteps = 0
        droppingSteps = 0
        silentMs = 0L
        swallowingMs = 0L
        waitingMs += sample.timeMs - previous.timeMs
        if (waitingMs >= WAITING_LIMIT_MS) VideoFailureReason.NO_FRAMES else null
      }
      else -> {
        // A seek, a pause, a loop, buffering or another speed
        resetStreaks()
        null
      }
    }
  }

  private fun onSteadyStep(
    previous: VideoFrameSample,
    sample: VideoFrameSample
  ): VideoFailureReason? {
    val elapsedMs = sample.timeMs - previous.timeMs
    val dropped = sample.dropped - previous.dropped
    val processed = sample.processed - previous.processed
    steadySteps++
    if (processed == 0) {
      droppingSteps = 0
      // None ever came out, though more frames are in than a decoder keeps for their order
      val isSwallowing = sample.processed == 0 && sample.ahead >= MIN_SWALLOWED_FRAMES
      swallowingMs = if (isSwallowing) swallowingMs + elapsedMs else 0L
      if (swallowingMs >= SWALLOWING_LIMIT_MS) {
        return VideoFailureReason.NO_OUTPUT
      }
      silentMs = if (hasUnshown(sample) && isFrameRateKnown(sample)) silentMs + elapsedMs else 0L
      val limitMs = max(SILENCE_LIMIT_MS, sample.durationMs / SILENCE_SHARE_OF)
      return if (silentMs >= limitMs) VideoFailureReason.NO_FRAMES else null
    }
    silentMs = 0L
    swallowingMs = 0L
    aheadBefore = aheadNow
    aheadNow = sample.ahead
    // The first step follows e.g. a start or a seek, whose first frames may come late
    if (steadySteps == 1) {
      return null
    }
    // Without the last step, as frames may have stopped in it
    knownFrames += lastFrames
    knownMs += lastMs
    // With those skipped, e.g. of a video with more frames than the screen shows
    lastFrames = processed
    lastMs = elapsedMs
    val isDropping = processed >= MIN_FRAMES && dropped * DROPPED_SHARE_OF > processed
    droppingSteps = if (isDropping) droppingSteps + 1 else 0
    return if (droppingSteps >= DROPPING_STEPS) VideoFailureReason.DROPS_FRAMES else null
  }

  private fun hasUnshown(sample: VideoFrameSample): Boolean {
    // A seek strands frames in the decoder, so compare with two steps back, before a possible end
    return aheadBefore >= 0 && sample.ahead >= aheadBefore
  }

  private fun isFrameRateKnown(sample: VideoFrameSample): Boolean {
    // Screen recordings pause for seconds: silence fails only at the frame rate of the whole video
    if (knownMs < MIN_KNOWN_MS || sample.frameRate <= 0f || sample.durationMs <= 0L) {
      return false
    }
    val shown = knownFrames * 1_000f / knownMs
    return abs(shown - sample.frameRate) <= sample.frameRate * MAX_FRAME_RATE_DIFFERENCE
  }

  private fun isSteady(previous: VideoFrameSample, sample: VideoFrameSample): Boolean {
    val elapsedMs = sample.timeMs - previous.timeMs
    val playedMs = sample.positionMs - previous.positionMs
    return previous.isPlaying && sample.isPlaying && elapsedMs in 1L..MAX_STEP_MS &&
      abs(playedMs - elapsedMs) <= MAX_STEP_DIFFERENCE_MS
  }

  private fun isWaitingForFirstFrame(
    previous: VideoFrameSample,
    sample: VideoFrameSample
  ): Boolean {
    val elapsedMs = sample.timeMs - previous.timeMs
    return previous.isBuffering && sample.isBuffering && elapsedMs in 1L..MAX_STEP_MS &&
      sample.positionMs == previous.positionMs && sample.processed == 0 &&
      (sample.bufferedMs >= MIN_BUFFERED_MS || sample.isBufferedToEnd)
  }

  companion object {
    private const val MAX_STEP_MS = 3_000L
    private const val MAX_STEP_DIFFERENCE_MS = 250L

    private const val DROPPING_STEPS = 3
    private const val MIN_FRAMES = 5

    // A third of the frames
    private const val DROPPED_SHARE_OF = 3

    private const val SILENCE_LIMIT_MS = 8_000L

    // 2 % of the video: still frames for so long change its frame rate more than allowed below
    private const val SILENCE_SHARE_OF = 50L
    private const val MIN_KNOWN_MS = 8_000L
    private const val MAX_FRAME_RATE_DIFFERENCE = 0.01f

    private const val WAITING_LIMIT_MS = 5_000L
    private const val MIN_BUFFERED_MS = 8_000L

    // H.264 and HEVC keep up to 16 frames for their order, decoders a few more for their work
    private const val MIN_SWALLOWED_FRAMES = 60
    private const val SWALLOWING_LIMIT_MS = 3_000L
  }
}
