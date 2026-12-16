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
 * File created on 29/02/2016 at 22:45
 */
package org.thunderdog.challegram.loader.gif;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.unsorted.Settings;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;

public class GifFile {
  public static final int TYPE_GIF = 1;
  public static final int TYPE_MPEG4 = 2;
  public static final int TYPE_WEBM = 2;
  public static final int TYPE_TG_LOTTIE = 3;

  // Telegram makes video stickers 512 on the longer side and emoji 100x100
  public static final int MAX_VIDEO_STICKER_SIZE = 576, MAX_VIDEO_EMOJI_SIZE = 128;

  public static final int FIT_CENTER = 1;
  public static final int CENTER_CROP = 2;

  public static final int FLAG_ROUND_VIDEO = 1;
  public static final int FLAG_STILL = 1 << 1;
  public static final int FLAG_PLAY_ONCE = 1 << 2;
  public static final int FLAG_UNIQUE = 1 << 3;
  public static final int FLAG_DECODE_LAST_FRAME = 1 << 4;
  public static final int FLAG_HIGH_PRIORITY_FOR_DECODE = 1 << 5;
  public static final int FLAG_KEEPS_TRANSPARENCY = 1 << 6;

  private static final String KEY_PREFIX_DEBUG = "debug_";
  private static final String KEY_PREFIX_UNIQUE_ID = "unique_";

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    OptimizationMode.NONE,
    OptimizationMode.STICKER_PREVIEW,
    OptimizationMode.EMOJI,
    OptimizationMode.EMOJI_PREVIEW
  })
  public @interface OptimizationMode {
    int NONE = 0, STICKER_PREVIEW = 1,
      EMOJI = 2,          // for text media
      EMOJI_PREVIEW = 3;  // for emoji keyboard
  }

  protected final Tdlib tdlib;
  protected final TdApi.File file;
  private final int type;
  private int scaleType;
  private int flags;
  private String playOnceId;
  private @OptimizationMode int optimizationMode;
  private long chatId, messageId;
  private boolean isLooped, isFrozen;
  private int vibrationPattern = Emoji.VIBRATION_PATTERN_NONE;
  private int fitzpatrickType;
  private double startMediaTimestamp;
  private int maxSourceSize;

  private static final AtomicLong lastInstanceId = new AtomicLong();
  private final long instanceId;

  public GifFile (Tdlib tdlib, TdApi.Animation gif) {
    this(tdlib, gif.animation,
      "video/webm".equals(gif.mimeType) ? GifFile.TYPE_WEBM :
      "video/mp4".equals(gif.mimeType) ? GifFile.TYPE_MPEG4 :
      "image/gif".equals(gif.mimeType) ? GifFile.TYPE_GIF :
      TD.isAnimatedSticker(gif.mimeType) ? GifFile.TYPE_TG_LOTTIE :
      0
    );
  }

  public GifFile (Tdlib tdlib, TdApi.AnimatedChatPhoto animatedChatPhoto) {
    this(tdlib, animatedChatPhoto.file, GifFile.TYPE_MPEG4);
    if (animatedChatPhoto.mainFrameTimestamp != 0) {
      this.startMediaTimestamp = animatedChatPhoto.mainFrameTimestamp;
    }
  }

  public GifFile (Tdlib tdlib, TdApi.Sticker sticker) {
    this(tdlib, sticker.sticker, sticker.format);
    if (sticker.fullType.getConstructor() == TdApi.StickerFullTypeCustomEmoji.CONSTRUCTOR) {
      this.maxSourceSize = MAX_VIDEO_EMOJI_SIZE;
    }
  }

  public GifFile (Tdlib tdlib, TdApi.File file, TdApi.StickerFormat format) {
    this(tdlib, file, toFileType(format));
    if (format.getConstructor() == TdApi.StickerFormatWebm.CONSTRUCTOR) {
      this.maxSourceSize = MAX_VIDEO_STICKER_SIZE;
    }
  }

  public GifFile (Tdlib tdlib, TdApi.File file, int type) {
    this.tdlib = tdlib;
    this.file = file;
    this.type = type;
    this.instanceId = lastInstanceId.incrementAndGet();
  }

  public boolean isLottie () {
    return type == TYPE_TG_LOTTIE;
  }

  private static int toFileType (TdApi.StickerFormat format) {
    switch (format.getConstructor()) {
      case TdApi.StickerFormatTgs.CONSTRUCTOR:
        return TYPE_TG_LOTTIE;
      case TdApi.StickerFormatWebm.CONSTRUCTOR:
        return TYPE_MPEG4;
      case TdApi.StickerFormatWebp.CONSTRUCTOR:
        break;
    }
    throw new IllegalArgumentException(format.toString());
  }

  public int getFitzpatrickType () {
    return fitzpatrickType;
  }

  public void setFitzpatrickType (int fitzpatrickType) {
    this.fitzpatrickType = fitzpatrickType;
  }

  public double getStartMediaTimestamp () {
    return startMediaTimestamp;
  }

  public int getMaxSourceSize () {
    return maxSourceSize;
  }

  public void setMaxSourceSize (int maxSourceSize) {
    this.maxSourceSize = maxSourceSize;
  }

  public boolean keepsTransparency () {
    return BitwiseUtils.hasFlag(flags, FLAG_KEEPS_TRANSPARENCY);
  }

  public void setKeepsTransparency (boolean keepsTransparency) {
    // Of a GIF shown where it's not an animation, e.g. a sticker: an animation is black there,
    // as the MP4 that the server makes of it. A flag, so that the two have decoders of their own
    this.flags = BitwiseUtils.setFlag(flags, FLAG_KEEPS_TRANSPARENCY, keepsTransparency);
  }

  public interface FrameChangeListener {
    void onFrameChanged (GifFile file, double frameNo, double frameDelta);
  }

  private long totalFrameCount;

  public void setTotalFrameCount (long totalFrameCount) {
    this.totalFrameCount = totalFrameCount;
    if (onTotalFrameCountLoadListener != null) {
      tdlib.ui().post(() -> {
        if (onTotalFrameCountLoadListener != null) {
          onTotalFrameCountLoadListener.run();
        }
      });
    }
  }

  private Runnable onTotalFrameCountLoadListener;

  public void setOnTotalFrameCountLoadListener (Runnable onTotalFrameCountLoadListener) {
    this.onTotalFrameCountLoadListener = onTotalFrameCountLoadListener;
  }

  public boolean hasFrame (long frameNo) {
    return frameNo >= 0 && frameNo < totalFrameCount;
  }

  private FrameChangeListener frameChangeListener;

  public void setFrameChangeListener (FrameChangeListener listener) {
    this.frameChangeListener = listener;
  }

  public void onFrameChange (double frameNo, double frameDelta) {
    if (frameChangeListener != null) {
      frameChangeListener.onFrameChanged(this, frameNo, frameDelta);
    }
  }

  public boolean setLooped (boolean isLooped) {
    if (this.isLooped != isLooped) {
      this.isLooped = isLooped;
      if (isLooped) {
        this.vibrationPattern = Emoji.VIBRATION_PATTERN_NONE;
        onLoop();
      }
      return true;
    }
    return false;
  }

  public boolean isFrozen () {
    return isFrozen;
  }

  public void setFrozen (boolean isFrozen) {
    this.isFrozen = isFrozen;
  }

  public int getVibrationPattern () {
    return vibrationPattern;
  }

  public boolean setVibrationPattern (int vibrationPattern) {
    if (this.vibrationPattern != vibrationPattern) {
      this.vibrationPattern = vibrationPattern;
      return true;
    }
    return false;
  }

  public void setHighPriorityForDecode () {
    flags = BitwiseUtils.setFlag(flags, FLAG_HIGH_PRIORITY_FOR_DECODE, true);
  }

  public boolean isHighPriorityForDecode () {
    return BitwiseUtils.hasFlag(flags, FLAG_HIGH_PRIORITY_FOR_DECODE);
  }

  public void setOptimizationMode (@OptimizationMode int optimizationMode) {
    this.optimizationMode = optimizationMode;
  }

  public @OptimizationMode int getOptimizationMode () {
    return optimizationMode;
  }

  public boolean isOneTimeCache () { // Delete cache file as soon as file no longer displayed
    return optimizationMode == OptimizationMode.EMOJI || optimizationMode == OptimizationMode.STICKER_PREVIEW || optimizationMode == OptimizationMode.EMOJI_PREVIEW;
  }

  @Deprecated()
  public boolean hasOptimizations () {
    return optimizationMode != OptimizationMode.NONE;
  }

  public void setPlayOnce (boolean playOnce) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_PLAY_ONCE, playOnce);
  }

  public void setPlayOnceId (String playOnceId) {
    this.playOnceId = playOnceId;
  }

  public void setPlayOnce () {
    setPlayOnce(Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_STICKERS_LOOP));
  }

  public boolean isPlayOnce () {
    return BitwiseUtils.hasFlag(flags, FLAG_PLAY_ONCE);
  }

  public void setDecodeLastFrame (boolean decodeLastFrame) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_DECODE_LAST_FRAME, decodeLastFrame);
  }

  private List<Runnable> loopListeners;

  public void addLoopListener (Runnable callback) {
    if (hasLooped() && isPlayOnce()) {
      callback.run();
      return;
    }
    if (loopListeners == null) {
      loopListeners = new ArrayList<>();
    }
    loopListeners.add(callback);
  }


  private int repeatsCounter = -1;

  public void setRepeatCount (int count) {
    setPlayOnce(true);
    setLooped(false);
    repeatsCounter = count;
  }

  public void onLoop () {
    if (repeatsCounter >= 0) {
      repeatsCounter -= 1;
      if (repeatsCounter > 0) {
        setLooped(false);
      }
    }

    if (loopListeners != null) {
      tdlib.ui().post(() -> {
        if (loopListeners != null) {
          for (Runnable callback : loopListeners) {
            callback.run();
          }
          loopListeners = null;
        }
      });
    }
  }

  public boolean needDecodeLastFrame () {
    return BitwiseUtils.hasFlag(flags, FLAG_DECODE_LAST_FRAME);
  }

  public boolean hasLooped () {
    return isLooped;
  }

  public void setUnique (boolean isUnique) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_UNIQUE, isUnique);
  }

  public boolean isUnique () {
    return BitwiseUtils.hasFlag(flags, FLAG_UNIQUE);
  }

  public boolean isStill () {
    return (flags & FLAG_STILL) != 0;
  }

  public void setIsStill (boolean isStill) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_STILL, isStill);
  }

  public Tdlib tdlib () {
    return tdlib;
  }

  public void setScaleType (int scaleType) {
    this.scaleType = scaleType;
  }

  private int requestedSize;

  public void setRequestedSize (int size) {
    this.requestedSize = size;
  }

  public int getRequestedSize () {
    return requestedSize;
  }

  public TdApi.File getFile () {
    return file;
  }

  public String getFilePath () {
    return file.local != null ? file.local.path : null;
  }

  public int getFileId () {
    return file.id;
  }

  private String fileKey;

  public String getFileKey () {
    if (fileKey == null) {
      fileKey = toFileKey(tdlib, file);
    }
    return fileKey;
  }

  static String toFileKey (Tdlib tdlib, TdApi.File file) {
    StringBuilder b = new StringBuilder();
    if (tdlib != null && tdlib.account().isDebug()) {
      b.append(KEY_PREFIX_DEBUG);
    }
    if (!StringUtils.isEmpty(file.remote.uniqueId)) {
      b.append(KEY_PREFIX_UNIQUE_ID).append(file.remote.uniqueId);
    } else {
      b.append(accountId(tdlib)).append('_').append(file.id);
    }
    return b.toString();
  }

  static int accountId (Tdlib tdlib) {
    return tdlib != null ? tdlib.accountId() : TdlibAccount.NO_ID;
  }

  /*public String getPersistentId () {
    return file.remote.id;
  }*/

  public int getGifType () {
    return type;
  }

  public int getScaleType () {
    return scaleType;
  }

  private String key;
  private boolean keyHasFileId;

  @Override
  public int hashCode () {
    return toString().hashCode();
  }

  protected final StringBuilder makeCommonKey (StringBuilder b) {
    b.append(tdlib != null ? tdlib.id() : TdlibAccount.NO_ID);
    b.append('_');
    keyHasFileId = TD.appendFileKey(b, file);
    if (flags != 0) {
      b.append(',').append(flags);
    }
    if (optimizationMode != OptimizationMode.NONE) {
      b.append(",o").append(optimizationMode);
    }
    if (fitzpatrickType != 0) {
      b.append(",f").append(fitzpatrickType);
    }
    if (isUnique() || (isPlayOnce() && StringUtils.isEmpty(playOnceId))) {
      b.append(",o").append(instanceId);
    } else if (isPlayOnce()) {
      b.append(",p").append(playOnceId);
    }
    if (startMediaTimestamp != 0) {
      b.append(",t").append(startMediaTimestamp);
    }
    return b;
  }

  protected String makeGifKey () {
    return makeCommonKey(new StringBuilder()).toString();
  }

  public final boolean isKeyOfInstance () {
    // The key, once built, tells whether it has the id of the file
    toString();
    return keyHasFileId;
  }

  @Override
  @NonNull
  public final String toString () {
    return key != null ? key : (key = makeGifKey());
  }

  // Round video

  public void setIsRoundVideo (long chatId, long messageId) {
    this.flags |= FLAG_ROUND_VIDEO;
    this.chatId = chatId;
    this.messageId = messageId;
  }

  public boolean isRoundVideo () {
    return (flags & FLAG_ROUND_VIDEO) != 0;
  }

  public long getChatId () {
    return chatId;
  }

  public long getMessageId () {
    return messageId;
  }
}
