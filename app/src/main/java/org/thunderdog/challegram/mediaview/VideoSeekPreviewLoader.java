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
package org.thunderdog.challegram.mediaview;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.util.concurrent.atomic.AtomicLong;

import me.vkryl.annotation.MadeByLLM;
import me.vkryl.core.StringUtils;

/**
 * Decodes nearest sync frames on a dedicated worker thread while scrubbing the video seek bar,
 * dropping superseded requests and releasing the MediaMetadataRetriever when scrubbing ends.
 */
@MadeByLLM(value = "gemini", id = "video-player-controls")
public class VideoSeekPreviewLoader {
  public interface Callback {
    void onSeekPreviewLoaded (@Nullable Bitmap bitmap);
  }

  private final Callback callback;
  private final AtomicLong requestGeneration = new AtomicLong();

  private @Nullable HandlerThread workerThread;
  private @Nullable Handler workerHandler;
  private @Nullable MediaMetadataRetriever retriever;
  private @Nullable String openedPath;
  private long lastRequestedBucket = Long.MIN_VALUE;

  public VideoSeekPreviewLoader (Callback callback) {
    this.callback = callback;
  }

  private void ensureWorker () {
    if (workerThread == null) {
      workerThread = new HandlerThread("VideoSeekPreviewLoader");
      workerThread.start();
      workerHandler = new Handler(workerThread.getLooper());
    }
  }

  public void requestFrame (@Nullable String filePath, long targetMs) {
    if (StringUtils.isEmpty(filePath)) {
      return;
    }
    // Deduplicate requests in 400ms buckets to avoid redundant decodes on small thumb jitters.
    long bucket = targetMs / 400L;
    if (bucket == lastRequestedBucket && filePath.equals(openedPath)) {
      return;
    }
    lastRequestedBucket = bucket;

    ensureWorker();
    final long token = requestGeneration.incrementAndGet();
    final long timeUs = Math.max(0L, targetMs) * 1000L;
    final int maxDim = Screen.dp(180f);

    if (workerHandler != null) {
      workerHandler.removeCallbacksAndMessages(null);
      workerHandler.post(() -> decodeFrame(filePath, timeUs, maxDim, token));
    }
  }

  private void decodeFrame (String filePath, long timeUs, int maxDim, long token) {
    if (requestGeneration.get() != token) {
      return;
    }
    File file = new File(filePath);
    if (!file.exists() || file.length() <= 0) {
      return;
    }

    try {
      if (!filePath.equals(openedPath) || retriever == null) {
        releaseRetrieverInternal();
        MediaMetadataRetriever newRetriever = new MediaMetadataRetriever();
        newRetriever.setDataSource(filePath);
        retriever = newRetriever;
        openedPath = filePath;
      }

      if (requestGeneration.get() != token) {
        return;
      }

      Bitmap frame;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        frame = retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, maxDim, maxDim);
      } else {
        Bitmap raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
        if (raw != null && (raw.getWidth() > maxDim || raw.getHeight() > maxDim)) {
          float scale = Math.min((float) maxDim / raw.getWidth(), (float) maxDim / raw.getHeight());
          int dstW = Math.max(1, Math.round(raw.getWidth() * scale));
          int dstH = Math.max(1, Math.round(raw.getHeight() * scale));
          frame = Bitmap.createScaledBitmap(raw, dstW, dstH, true);
          if (frame != raw) {
            raw.recycle();
          }
        } else {
          frame = raw;
        }
      }

      if (frame == null) {
        return;
      }

      if (requestGeneration.get() != token) {
        if (!frame.isRecycled()) {
          frame.recycle();
        }
        return;
      }

      final Bitmap result = frame;
      UI.post(() -> {
        if (requestGeneration.get() == token) {
          callback.onSeekPreviewLoaded(result);
        } else if (!result.isRecycled()) {
          result.recycle();
        }
      });
    } catch (Throwable ignored) {
      // Streaming videos may lack cached data or complete container indexes at the target offset.
      releaseRetrieverInternal();
    }
  }

  public void cancelAndReleaseRetriever () {
    requestGeneration.incrementAndGet();
    lastRequestedBucket = Long.MIN_VALUE;
    if (workerHandler != null) {
      workerHandler.removeCallbacksAndMessages(null);
      workerHandler.post(this::releaseRetrieverInternal);
    }
  }

  public void destroy () {
    requestGeneration.incrementAndGet();
    lastRequestedBucket = Long.MIN_VALUE;
    if (workerHandler != null) {
      HandlerThread thread = workerThread;
      workerHandler.removeCallbacksAndMessages(null);
      workerHandler.post(() -> {
        releaseRetrieverInternal();
        if (thread != null) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
            thread.quitSafely();
          } else {
            thread.quit();
          }
        }
      });
      workerHandler = null;
      workerThread = null;
    }
  }

  private void releaseRetrieverInternal () {
    openedPath = null;
    if (retriever != null) {
      try {
        retriever.release();
      } catch (Throwable ignored) { }
      retriever = null;
    }
  }
}
