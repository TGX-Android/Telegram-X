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
 * File created on 26/01/2017
 */
package org.thunderdog.challegram;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.text.TextUtils;

import androidx.annotation.Keep;
import androidx.media3.common.C;
import androidx.media3.decoder.ffmpeg.FfmpegLibrary;
import androidx.media3.decoder.flac.FlacLibrary;
import androidx.media3.decoder.opus.OpusLibrary;
import androidx.media3.decoder.vp9.VpxLibrary;

import org.thunderdog.challegram.config.Config;

import java.nio.ByteBuffer;
import java.util.Locale;

import me.vkryl.leveldb.LevelDB;
import tgx.flavor.NLoader;

@SuppressWarnings ({"JniMissingFunction", "SpellCheckingInspection"})
public final class N {
  private N () { }

  // image.c
  public native static void calcCDT (ByteBuffer hsvBuffer, int width, int height, ByteBuffer buffer);
  public native static int pinBitmap (Bitmap bitmap);
  public native static int blurBitmap (Bitmap bitmap, int radius, int unpin, int forceLess);

  public native static boolean hasBuiltInWebpSupport ();
  public native static boolean loadWebpImage (Bitmap bitmap, ByteBuffer buffer, int len, BitmapFactory.Options options, boolean unpin);

  public static int pinBitmapIfNeeded (Bitmap bitmap) {
    if (Config.PIN_BITMAP_ENABLED) {
      return pinBitmap(bitmap);
    }
    return 0;
  }

  // views.c
  public native static float iimg (float input);

  // intro/render_wrapper.c
  public static native void onDrawFrame ();
  public static native void setScrollOffset (float a_offset);
  public static native void setPage (int page);
  public static native void setDate (float a);
  public static native void setColor (float red, float green, float blue);
  public static native void setIcTextures (int a_ic_bubble_dot, int a_ic_bubble, int a_ic_cam_lens, int a_ic_cam, int a_ic_pencil, int a_ic_pin, int a_ic_smile_eye, int a_ic_smile, int a_ic_videocam);
  public static native void setTelegramTextures (int a_telegram_sphere, int a_telegram_plane);
  public static native void setFastTextures (int a_fast_body, int a_fast_spiral, int a_fast_arrow, int a_fast_arrow_shadow);
  public static native void setFreeTextures (int a_knot_up, int a_knot_down);
  public static native void setPowerfulTextures (int a_powerful_mask, int a_powerful_star, int a_powerful_infinity, int a_powerful_infinity_white);
  public static native void setPrivateTextures (int a_private_door, int a_private_screw);
  public static native void onSurfaceCreated ();
  public static native void onSurfaceChanged (int a_width_px, int a_height_px, float a_scale_factor, int a1);

  // gif.c
  public static final int DECODER_METADATA_ARRAY_SIZE = 6;
  public static native long createDecoder (
    String path,
    long[] metadata,
    double startMediaTimestamp,
    // The longest side to play, 0 for animations
    int maxSourceSize,
    // Transparent pixels of a GIF kept, as stickers show them, or black, as the server makes them
    // in the MP4 of an animation
    boolean keepsTransparency
  );
  public static native long createLottieDecoder (String path, String jsonData, double[] metadata, int fitzpatrickType);
  public static native void getLottieSize (long ptr, int[] size);
  public static native void cancelLottieDecoder (long ptr);
  public static native int createLottieCache (long ptr, String cachePath, Bitmap firstFrame, Bitmap bitmap, boolean allowCreate, boolean limitFps); // 0 = ok, 1 = need create, 2 = error
  public static native void destroyDecoder (long ptr);
  public static native boolean destroyLottieDecoder (long ptr);
  public static native int getVideoFrame (long ptr, Bitmap bitmap, long[] metadata);
  public static native boolean getLottieFrame (long ptr, Bitmap bitmap, long frameNo);
  public static native boolean isVideoBroken (long ptr);
  public static native boolean seekVideoToStart (long ptr);
  public static native boolean decodeLottieFirstFrame (String path, String jsonData, Bitmap bitmap);

  // encoders.cpp
  public static native long createWebmWriter (String path, int width, int height);
  public static native boolean writeWebmFrame (long ptr, byte[] frame, byte[] alpha,
                                               long timestampMs, long durationMs,
                                               boolean isKeyFrame);
  public static native boolean finishWebmWriter (long ptr, boolean save);
  public static native boolean copyBitmapToYuv (Bitmap bitmap, ByteBuffer y, int yRowStride,
                                                ByteBuffer u, ByteBuffer v, int uvRowStride,
                                                int uvPixelStride);

  // TODO remove rendering, because it is no longer used
  // audio.c
  public static int startRecord (String path) {
    return startRecord(path, 48000);
  }

  public static int resumeRecord (String path) {
    return resumeRecord(path, 48000);
  }

  public static void stopRecord () {
    stopRecord(false);
  }

  public static native int startRecord (String path, int sampleRate);
  public static native int resumeRecord (String path, int sampleRate);
  public static native int writeFrame (ByteBuffer frame, int len);
  public static native void stopRecord (boolean allowResuming);
  public static native int openOpusFile (String path);
  public static native int seekOpusFile (float position);
  public static native int isOpusFile (String path);
  public static native void readOpusFile (ByteBuffer buffer, int capacity, int[] args);
  public static native long getTotalPcmDuration ();
  public static native byte[] getWaveform (String path);
  public static native byte[] getWaveform2 (short[] array, int length);

  // utils.cpp
  public native static String readlink (String path);
  public static final int HARDENING_NOT_BUILT = -1;
  public static final int HARDENING_PAC = 1;
  public static final int HARDENING_BTI = 1 << 1;
  public native static int getHardwareHardening ();

  // emoji.cpp
  public native static int getEmojiSuggestionMaxLength ();
  public native static Suggestion[] getEmojiSuggestions (String query);
  // public native static String getSuggestionEmoji (byte[] replacement);

  @Keep
  public static class Suggestion {
    public final String emoji;
    public final String label;
    public final String replacement;

    public Suggestion (String emoji, String label, String replacement) {
      this.emoji = emoji;
      this.label = label;
      this.replacement = replacement;
    }
  }

  // syntax.cpp
  public native static int[] highlightCode (String code, String language);
  public native static String getLanguageName (String language);
  public native static String[] getCodeLanguages ();

  public native static void onFatalError (String msg, int cause);

  // Unavailable in legacy flavor
  public static native String[] getTgCallsVersions ();
  public static native String toHexString (byte[] array);
  public static native long createVp9Encoder (int width, int height, int bitRate);
  public static native int encodeVp9Frame (long ptr, Bitmap bitmap, long timestampMs,
                                           long durationMs, byte[][] frame);
  public static native void destroyVp9Encoder (long ptr);

  private static boolean loaded;

  public static boolean init () {
    if (!loaded) {
      NLoader.loadLibraries();
      loaded = true;
    }
    return true;
  }

  public static boolean isLoaded () {
    return loaded;
  }

  public static void setupLibraries () {
    // Crashes if any of the libraries were not properly loaded
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
      OpusLibrary.setLibraries(C.CRYPTO_TYPE_UNSUPPORTED);
      VpxLibrary.setLibraries(C.CRYPTO_TYPE_UNSUPPORTED);
      FlacLibrary.setLibraries();
      FfmpegLibrary.setLibraries();
      if (BuildConfig.DEBUG) {
        android.util.Log.v("tgx", String.format(Locale.US,
          "leveldb %s, libopus %s, libvpx %s, ffmpeg %s, tgcalls %s",
          LevelDB.getVersion(),
          OpusLibrary.getVersion(),
          VpxLibrary.getVersion(),
          FfmpegLibrary.getVersion(),
          BuildConfig.CALLS_AVAILABLE ?
            TextUtils.join("+", N.getTgCallsVersions()) :
            "disabled"
        ));
      }
    }
  }
}
