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
 *
 * File created on 07/12/2026
 */
package org.thunderdog.challegram.filegen;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.N;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.FileUtils;

final class GifConverter {
  private static final long MAX_SOURCE_BYTES = 20 * 1024 * 1024;
  private static final long MAX_COPY_AGE_MS = TimeUnit.HOURS.toMillis(1);

  static final long MAX_STICKER_DURATION_MS = 3000;
  private static final int STICKER_SIZE = 512;
  private static final long MAX_STICKER_BYTES = 1024 * 1024;
  private static final int STICKER_BIT_RATE = 4_000_000;

  private static final int[] ANIMATION_FALLBACK_SIZES = {1280, 640};
  private static final long MIN_FRAME_DURATION_MS = 20;
  private static final int MAX_FRAMES = 10_000;

  static final class Source {
    final int width, height;
    final long durationMs;
    final int frameRate;
    final boolean isLong;
    final boolean isTransparent;

    Source (int width, int height, long durationMs, int frameCount, boolean isTransparent) {
      this.width = width;
      this.height = height;
      this.isLong = durationMs > MAX_STICKER_DURATION_MS;
      this.durationMs = durationMs;
      this.frameRate = (int) Math.max(1, Math.round(frameCount * 1000.0 / durationMs));
      this.isTransparent = isTransparent;
    }
  }

  private interface FrameConsumer {
    boolean onFrame (Bitmap frame, long timestampMs, long durationMs);
  }

  private static boolean readFrames (String path, AtomicBoolean cancelled, long maxDurationMs,
                                     FrameConsumer consumer) {
    long[] metadata = new long[N.DECODER_METADATA_ARRAY_SIZE];
    long decoder = N.createDecoder(path, metadata, 0, 0, true);
    if (decoder == 0) {
      return false;
    }
    Bitmap[] frames = new Bitmap[2];
    try {
      int width = (int) metadata[0];
      int height = (int) metadata[1];
      if (width <= 0 || height <= 0) {
        return false;
      }
      frames[0] = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      frames[1] = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      int frameCount = 0;
      long pendingTimestamp = -1, end = 0;
      int pending = 0;
      while (true) {
        if (cancelled != null && cancelled.get()) {
          return false;
        }
        Bitmap frame = frames[pendingTimestamp >= 0 ? 1 - pending : pending];
        // 2 is the first frame again, 0 the end of a broken file
        if (N.getVideoFrame(decoder, frame, metadata) != 1) {
          break;
        }
        if (++frameCount > MAX_FRAMES) {
          return false;
        }
        long timestamp = metadata[3];
        if (timestamp >= maxDurationMs) {
          end = maxDurationMs;
          break;
        }
        // The delay of its own, else the one of the frame before
        end = timestamp + (metadata[5] > 0 ? metadata[5] : metadata[4]);
        if (pendingTimestamp >= 0) {
          if (timestamp > pendingTimestamp &&
            !consumer.onFrame(frames[pending], pendingTimestamp, timestamp - pendingTimestamp)) {
            return false;
          }
          pending = 1 - pending;
        }
        pendingTimestamp = Math.max(pendingTimestamp, timestamp);
      }
      if (N.isVideoBroken(decoder) || pendingTimestamp < 0) {
        return false;
      }
      long lastDuration = Math.max(end - pendingTimestamp, MIN_FRAME_DURATION_MS);
      return consumer.onFrame(frames[pending], pendingTimestamp, lastDuration);
    } catch (Throwable t) {
      Log.e("Unable to read frames of %s", t, path);
      return false;
    } finally {
      N.destroyDecoder(decoder);
      U.recycle(frames[0]);
      U.recycle(frames[1]);
    }
  }

  private static File keyboardCopies () {
    return new File(UI.getContext().getCacheDir(), "keyboard");
  }

  static File keyboardCopy (long timestamp) {
    return new File(keyboardCopies(), timestamp + ".gif");
  }

  @Nullable
  static File copyKeyboardGif (Uri uri, long timestamp) {
    // FFmpeg reads files, not content URIs
    File folder = keyboardCopies();
    File[] copies = folder.listFiles();
    if (copies != null) {
      for (File copy : copies) {
        if (timestamp - copy.lastModified() > MAX_COPY_AGE_MS) {
          FileUtils.delete(copy, false);
        }
      }
    }
    if (!FileUtils.createDirectory(folder)) {
      return null;
    }
    return copyToCache(uri, keyboardCopy(timestamp));
  }

  @Nullable
  private static File copyToCache (Uri uri, File copy) {
    boolean copied = false;
    try (InputStream in = UI.getContext().getContentResolver().openInputStream(uri);
         OutputStream out = new FileOutputStream(copy)) {
      if (in != null) {
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1 && (total += read) <= MAX_SOURCE_BYTES) {
          out.write(buffer, 0, read);
        }
        copied = total <= MAX_SOURCE_BYTES;
      }
    } catch (Throwable t) {
      Log.e("Unable to copy a GIF of the keyboard", t);
    }
    if (!copied) {
      FileUtils.delete(copy, false);
      return null;
    }
    return copy;
  }

  static boolean convert (File keyboardCopy, Uri uri, String destinationPath, boolean isSticker,
                          int width, int height, int frameRate, AtomicBoolean cancelled,
                          int accountId) {
    if (cancelled.get()) {
      return false;
    }
    // One thread of each account generates GIFs
    File copy = keyboardCopy.exists() ? keyboardCopy :
      copyToCache(uri, new File(UI.getContext().getCacheDir(), "keyboard-" + accountId + ".gif"));
    if (copy == null) {
      return false;
    }
    boolean isConverted = false;
    try {
      isConverted = !cancelled.get() && (isSticker ?
        encodeSticker(copy.getPath(), destinationPath, width, height, cancelled) :
        encodeAnimation(copy.getPath(), destinationPath, width, height, frameRate, cancelled));
      return isConverted;
    } finally {
      if (copy != keyboardCopy) {
        FileUtils.delete(copy, false);
      }
      // TDLib deletes the file of a stopped generation once, maybe before an encoder made it
      if (!isConverted && cancelled.get()) {
        FileUtils.deleteFile(destinationPath);
      }
    }
  }

  @Nullable
  static Source analyze (String path) {
    AtomicInteger width = new AtomicInteger(), height = new AtomicInteger();
    AtomicInteger frameCount = new AtomicInteger();
    AtomicLong duration = new AtomicLong();
    AtomicBoolean isTransparent = new AtomicBoolean();
    FrameConsumer consumer = (frame, timestampMs, durationMs) -> {
      width.set(frame.getWidth());
      height.set(frame.getHeight());
      frameCount.incrementAndGet();
      duration.set(timestampMs + durationMs);
      if (!isTransparent.get()) {
        isTransparent.set(U.hasTransparentPixels(frame));
      }
      return true;
    };
    if (!readFrames(path, null, MAX_STICKER_DURATION_MS + 1, consumer)) {
      return null;
    }
    return new Source(width.get(), height.get(), duration.get(), frameCount.get(),
      isTransparent.get());
  }

  static int[] stickerSize (int width, int height) {
    float scale = (float) STICKER_SIZE / Math.max(width, height);
    return new int[] {
      Math.max(2, Math.round(width * scale / 2f) * 2),
      Math.max(2, Math.round(height * scale / 2f) * 2)
    };
  }

  static boolean canEncodeSticker () {
    // The encoder of VP9 is in the library of calls
    return BuildConfig.CALLS_AVAILABLE;
  }

  private static boolean encodeSticker (String sourcePath, String destinationPath, int width,
                                        int height, AtomicBoolean cancelled) {
    int[] size = stickerSize(width, height);
    if (!encodeWebm(sourcePath, destinationPath, size, STICKER_BIT_RATE, cancelled)) {
      return false;
    }
    long length = new File(destinationPath).length();
    if (length > MAX_STICKER_BYTES) {
      Log.i("Video sticker of %d bytes goes as an animation", length);
      return false;
    }
    return true;
  }

  private static boolean encodeWebm (String sourcePath, String destinationPath, int[] size,
                                     int bitRate, AtomicBoolean cancelled) {
    Bitmap scaled = Bitmap.createBitmap(size[0], size[1], Bitmap.Config.ARGB_8888);
    long encoder = 0, writer = 0;
    boolean encoded = false;
    try {
      Canvas canvas = new Canvas(scaled);
      Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
      Rect target = new Rect(0, 0, size[0], size[1]);
      encoder = N.createVp9Encoder(size[0], size[1], bitRate);
      if (encoder == 0) {
        return false;
      }
      writer = N.createWebmWriter(destinationPath, size[0], size[1]);
      if (writer == 0) {
        return false;
      }
      long vp9 = encoder, webm = writer;
      byte[][] packet = new byte[2][];
      FrameConsumer consumer = (frame, timestampMs, durationMs) -> {
        scaled.eraseColor(Color.TRANSPARENT);
        canvas.drawBitmap(frame, null, target, paint);
        int result = N.encodeVp9Frame(vp9, scaled, timestampMs, durationMs, packet);
        return result > 0 &&
          N.writeWebmFrame(webm, packet[0], packet[1], timestampMs, durationMs, result == 2);
      };
      encoded = readFrames(sourcePath, cancelled, MAX_STICKER_DURATION_MS, consumer);
    } finally {
      if (encoder != 0) {
        N.destroyVp9Encoder(encoder);
      }
      if (writer != 0) {
        encoded = N.finishWebmWriter(writer, encoded) && encoded;
      }
      U.recycle(scaled);
    }
    return encoded;
  }

  private static List<int[]> animationSizes (int width, int height) {
    List<int[]> sizes = new ArrayList<>(1 + ANIMATION_FALLBACK_SIZES.length);
    sizes.add(new int[] {width, height});
    int max = Math.max(width, height);
    for (int limit : ANIMATION_FALLBACK_SIZES) {
      if (max > limit) {
        float scale = (float) limit / max;
        sizes.add(new int[] {
          Math.max(2, Math.round(width * scale)),
          Math.max(2, Math.round(height * scale))
        });
      }
    }
    return sizes;
  }

  static boolean canEncodeAnimation (int width, int height) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
      return false;
    }
    for (int[] size : animationSizes(width, height)) {
      if (Mp4Encoder.findEncoder(size[0], size[1]) != null) {
        return true;
      }
    }
    return false;
  }

  private static boolean encodeAnimation (String sourcePath, String destinationPath, int width,
                                          int height, int frameRate, AtomicBoolean cancelled) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
      return false;
    }
    for (int[] size : animationSizes(width, height)) {
      if (encodeMp4(sourcePath, destinationPath, size, frameRate, cancelled)) {
        return true;
      }
      if (cancelled.get()) {
        return false;
      }
    }
    return false;
  }

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private static boolean encodeMp4 (String sourcePath, String destinationPath, int[] size,
                                    int frameRate, AtomicBoolean cancelled) {
    Mp4Encoder encoder = null;
    Bitmap opaque = null;
    try {
      encoder = Mp4Encoder.create(destinationPath, size[0], size[1], frameRate);
      if (encoder == null) {
        return false;
      }
      Mp4Encoder mp4 = encoder;
      opaque = Bitmap.createBitmap(encoder.width, encoder.height, Bitmap.Config.ARGB_8888);
      Bitmap target = opaque;
      Canvas canvas = new Canvas(target);
      Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
      Rect bounds = new Rect(0, 0, encoder.width, encoder.height);
      AtomicLong end = new AtomicLong();
      FrameConsumer consumer = (frame, timestampMs, durationMs) -> {
        // Transparent pixels on white, as keyboards show them
        target.eraseColor(Color.WHITE);
        canvas.drawBitmap(frame, null, bounds, paint);
        end.set(timestampMs + durationMs);
        return mp4.encode(target, timestampMs * 1000);
      };
      boolean read = readFrames(sourcePath, cancelled, Long.MAX_VALUE, consumer);
      return read && encoder.finish(target, end.get() * 1000);
    } catch (Throwable t) {
      Log.e("Unable to encode MP4 of %dx%d of %s", t, size[0], size[1], sourcePath);
      return false;
    } finally {
      if (encoder != null) {
        encoder.release();
      }
      U.recycle(opaque);
    }
  }

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private static final class Mp4Encoder {
    private static final long TIMEOUT_US = 10_000;
    private static final int MAX_DEQUEUE_TRIES = 500;

    final int width, height;
    private final MediaCodec codec;
    private final android.media.MediaMuxer muxer;
    private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    private int track = -1;
    private long lastTimestampUs = -1, lastIntervalUs;

    private Mp4Encoder (int width, int height, MediaCodec codec, android.media.MediaMuxer muxer) {
      this.width = width;
      this.height = height;
      this.codec = codec;
      this.muxer = muxer;
    }

    private static final class Choice {
      final String name;
      final int width, height;

      Choice (String name, int width, int height) {
        this.name = name;
        this.width = width;
        this.height = height;
      }
    }

    @Nullable
    static Choice findEncoder (int sourceWidth, int sourceHeight) {
      String type = MediaFormat.MIMETYPE_VIDEO_AVC;
      try {
        for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS)
          .getCodecInfos()) {
          if (!info.isEncoder() || !ArrayUtils.contains(info.getSupportedTypes(), type)) {
            continue;
          }
          MediaCodecInfo.CodecCapabilities capabilities = info.getCapabilitiesForType(type);
          if (!ArrayUtils.contains(capabilities.colorFormats,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)) {
            continue;
          }
          android.media.MediaCodecInfo.VideoCapabilities video =
            capabilities.getVideoCapabilities();
          int width = align(sourceWidth, video.getWidthAlignment());
          int height = align(sourceHeight, video.getHeightAlignment());
          if (video.isSizeSupported(width, height)) {
            return new Choice(info.getName(), width, height);
          }
        }
      } catch (Throwable t) {
        Log.e("Unable to find an encoder of AVC", t);
      }
      return null;
    }

    @Nullable
    static Mp4Encoder create (String path, int sourceWidth, int sourceHeight, int frameRate)
      throws Exception {
      Choice choice = findEncoder(sourceWidth, sourceHeight);
      if (choice == null) {
        return null;
      }
      String type = MediaFormat.MIMETYPE_VIDEO_AVC;
      MediaCodec codec = MediaCodec.createByCodecName(choice.name);
      try {
        android.media.MediaCodecInfo.VideoCapabilities capabilities = codec.getCodecInfo()
          .getCapabilitiesForType(type).getVideoCapabilities();
        int width = choice.width;
        int height = choice.height;
        // The frame rate only guides the bit rate: every frame is encoded at its own time
        int rate = (int) Math.round(capabilities.getSupportedFrameRatesFor(width, height)
          .clamp((double) frameRate));
        MediaFormat format = MediaFormat.createVideoFormat(type, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT,
          MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_BIT_RATE,
          capabilities.getBitrateRange().clamp(width * height * rate / 5));
        format.setInteger(MediaFormat.KEY_FRAME_RATE, rate);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        codec.start();
        android.media.MediaMuxer muxer = new android.media.MediaMuxer(path,
          android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        return new Mp4Encoder(width, height, codec, muxer);
      } catch (Throwable t) {
        codec.release();
        throw t;
      }
    }

    private static int align (int size, int alignment) {
      int aligned = Math.max(alignment, size - size % alignment);
      return aligned % 2 == 0 ? aligned : aligned + 1;
    }

    boolean encode (Bitmap frame, long timestampUs) {
      int index = dequeueInput();
      if (index < 0) {
        return false;
      }
      android.media.Image image = codec.getInputImage(index);
      if (image == null) {
        return false;
      }
      android.media.Image.Plane[] planes = image.getPlanes();
      if (planes.length < 3 || planes[1].getRowStride() != planes[2].getRowStride() ||
        planes[1].getPixelStride() != planes[2].getPixelStride() ||
        !N.copyBitmapToYuv(frame,
          planes[0].getBuffer(), planes[0].getRowStride(),
          planes[1].getBuffer(), planes[2].getBuffer(),
          planes[1].getRowStride(), planes[1].getPixelStride())) {
        return false;
      }
      codec.queueInputBuffer(index, 0, width * height * 3 / 2, timestampUs, 0);
      if (lastTimestampUs >= 0) {
        lastIntervalUs = timestampUs - lastTimestampUs;
      }
      lastTimestampUs = timestampUs;
      return drain(false);
    }

    boolean finish (Bitmap lastFrame, long endTimestampUs) {
      // The muxer gives the last frame the interval before it, so a copy of it makes it last
      long holdUs = endTimestampUs - lastTimestampUs;
      if (lastIntervalUs > 0 && holdUs > lastIntervalUs * 3 / 2 &&
        !encode(lastFrame, lastTimestampUs + holdUs / 2)) {
        return false;
      }
      int index = dequeueInput();
      if (index < 0) {
        return false;
      }
      long timestampUs = Math.max(0, lastTimestampUs);
      codec.queueInputBuffer(index, 0, 0, timestampUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
      if (!drain(true) || track == -1) {
        return false;
      }
      muxer.stop();
      return true;
    }

    private int dequeueInput () {
      for (int i = 0; i < MAX_DEQUEUE_TRIES; i++) {
        int index = codec.dequeueInputBuffer(TIMEOUT_US);
        if (index >= 0) {
          return index;
        }
        if (!drain(false)) {
          return -1;
        }
      }
      return -1;
    }

    private boolean drain (boolean untilEnd) {
      int tries = 0;
      while (true) {
        int index = codec.dequeueOutputBuffer(info, TIMEOUT_US);
        if (index == MediaCodec.INFO_TRY_AGAIN_LATER) {
          if (!untilEnd || ++tries > MAX_DEQUEUE_TRIES) {
            return !untilEnd;
          }
        } else if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          if (track != -1) {
            return false;
          }
          track = muxer.addTrack(codec.getOutputFormat());
          muxer.start();
        } else if (index >= 0) {
          ByteBuffer buffer = codec.getOutputBuffer(index);
          boolean isConfig = BitwiseUtils.hasFlag(info.flags, MediaCodec.BUFFER_FLAG_CODEC_CONFIG);
          if (buffer != null && info.size > 0 && !isConfig) {
            if (track == -1) {
              codec.releaseOutputBuffer(index, false);
              return false;
            }
            buffer.position(info.offset);
            buffer.limit(info.offset + info.size);
            muxer.writeSampleData(track, buffer, info);
          }
          codec.releaseOutputBuffer(index, false);
          if (BitwiseUtils.hasFlag(info.flags, MediaCodec.BUFFER_FLAG_END_OF_STREAM)) {
            return true;
          }
        }
      }
    }

    void release () {
      try {
        codec.stop();
      } catch (Throwable ignored) { }
      codec.release();
      try {
        muxer.release();
      } catch (Throwable ignored) { }
    }
  }
}
