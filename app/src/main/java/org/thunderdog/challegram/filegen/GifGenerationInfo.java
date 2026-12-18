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

import android.net.Uri;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import org.drinkless.tdlib.TdApi;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import me.vkryl.core.FileUtils;

public class GifGenerationInfo extends GenerationInfo {
  private static final char FORMAT_WEBM = 'w';
  private static final char FORMAT_MP4 = 'm';
  private static final int MIN_STICKER_SIDE = 256;
  private static final int MAX_STICKER_SIDE = 512;

  private final boolean isSticker;
  private final Uri sourceUri;
  private final long timestamp;
  private final int width, height, frameRate;
  private final AtomicBoolean isCancelled = new AtomicBoolean();

  public GifGenerationInfo (long generationId, String originalPath, String destinationPath,
                            String conversion) {
    super(generationId, originalPath, destinationPath, conversion, false);
    int uriStart = conversion.indexOf(',');
    String[] values = conversion.substring(TYPE_GIF.length() + 1, uriStart).split("_");
    boolean hasSource = values.length == 4;
    this.isSticker = conversion.charAt(TYPE_GIF.length()) == FORMAT_WEBM;
    this.sourceUri = Uri.parse(conversion.substring(uriStart + 1));
    this.timestamp = Long.parseLong(values[0]);
    this.width = hasSource ? Integer.parseInt(values[1]) : 0;
    this.height = hasSource ? Integer.parseInt(values[2]) : 0;
    this.frameRate = hasSource ? Integer.parseInt(values[3]) : 0;
    setOnCancel(() -> isCancelled.set(true));
  }

  boolean convert (int accountId) {
    return width > 0 && GifConverter.convert(GifConverter.keyboardCopy(timestamp), sourceUri,
      destinationPath, isSticker, width, height, frameRate, isCancelled, accountId);
  }

  public static final class KeyboardGif {
    final List<Encoding> encodings;
    private final File copy;
    private final AtomicBoolean isCancelled = new AtomicBoolean();

    private KeyboardGif (List<Encoding> encodings, File copy) {
      this.encodings = encodings;
      this.copy = copy;
    }

    public TdApi.InputMessageContent getContent () {
      return encodings.get(0).content;
    }

    void deleteCopy () {
      FileUtils.delete(copy, false);
    }

    void cancel () {
      isCancelled.set(true);
    }

    boolean isCancelled () {
      return isCancelled.get();
    }
  }

  public static final class Encoding {
    public final TdApi.InputMessageContent content;
    final TdApi.InputFileGenerated file;
    final boolean isSticker;
    public TdApi.File generated;

    private Encoding (TdApi.InputMessageContent content, TdApi.InputFileGenerated file,
                      boolean isSticker) {
      this.content = content;
      this.file = file;
      this.isSticker = isSticker;
    }

    void setGeneratedFile (TdApi.File generated) {
      this.generated = generated;
      TdApi.InputFileId inputFile = new TdApi.InputFileId(generated.id);
      if (isSticker) {
        ((TdApi.InputMessageSticker) content).sticker.sticker = inputFile;
      } else {
        ((TdApi.InputMessageAnimation) content).animation.animation = inputFile;
      }
    }
  }

  public static boolean canEncode () {
    return GifConverter.canEncodeSticker() || Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP;
  }

  @Nullable
  public static File copyKeyboardGif (Uri uri, long timestamp) {
    return GifConverter.copyKeyboardGif(uri, timestamp);
  }

  @WorkerThread
  @Nullable
  public static KeyboardGif newKeyboardGif (Uri uri, File copy, long timestamp,
                                            boolean isSecretChat) {
    // Sent as it is, a GIF becomes an MP4 of 320 px at most on the server, or stays a file
    GifConverter.Source source = canEncode() ? GifConverter.analyze(copy.getPath()) : null;
    if (source == null) {
      return null;
    }
    String path = uri.toString();
    String conversion = timestamp + "_" + source.width + "_" + source.height + "_" +
      source.frameRate + "," + path;
    List<Encoding> encodings = new ArrayList<>(2);
    if (!source.isLong && GifConverter.canEncodeSticker() && isKeyboardSticker(path, source)) {
      encodings.add(newSticker(path, conversion, timestamp, source));
    }
    if (GifConverter.canEncodeAnimation(source.width, source.height)) {
      encodings.add(newAnimation(path, conversion, timestamp, source, isSecretChat));
    }
    return encodings.isEmpty() ? null : new KeyboardGif(encodings, copy);
  }

  private static boolean isKeyboardSticker (String path, GifConverter.Source source) {
    // Samsung Keyboard's stickers on white are squares of 360 px; Gboard's GIFs are e.g. 165x169
    return source.isTransparent || path.contains("sticker") || (source.width == source.height &&
      source.width >= MIN_STICKER_SIDE && source.width <= MAX_STICKER_SIDE);
  }

  private static Encoding newSticker (String path, String conversion, long timestamp,
                                      GifConverter.Source source) {
    // TDLib tells a video sticker from an MP4 by the extension of the original path
    TdApi.InputFileGenerated file = new TdApi.InputFileGenerated("sticker.webm",
      TYPE_GIF + FORMAT_WEBM + conversion, 0);
    int[] size = GifConverter.stickerSize(source.width, source.height);
    int resolution = TdlibFileGenerationManager.SMALL_THUMB_RESOLUTION;
    TdApi.InputFileGenerated thumbnail = PhotoGenerationInfo.newFile(path, 0, timestamp, true,
      resolution);
    return new Encoding(new TdApi.InputMessageSticker(new TdApi.InputSticker(
      file,
      TdlibFileGenerationManager.newThumbnail(thumbnail, resolution, size[0], size[1]),
      size[0], size[1]
    ), null), file, true);
  }

  private static Encoding newAnimation (String path, String conversion, long timestamp,
                                        GifConverter.Source source, boolean isSecretChat) {
    TdApi.InputFileGenerated file = new TdApi.InputFileGenerated("animation.mp4",
      TYPE_GIF + FORMAT_MP4 + conversion, 0);
    int resolution = isSecretChat ?
      TdlibFileGenerationManager.SMALL_THUMB_RESOLUTION :
      TdlibFileGenerationManager.BIG_THUMB_RESOLUTION;
    TdApi.InputFileGenerated thumbnail = PhotoGenerationInfo.newFile(path, 0, timestamp, false,
      resolution);
    int duration = source.isLong ? 0 :
      (int) Math.max(1, TimeUnit.MILLISECONDS.toSeconds(source.durationMs + 999));
    return new Encoding(new TdApi.InputMessageAnimation(new TdApi.InputAnimation(
      file,
      TdlibFileGenerationManager.newThumbnail(thumbnail, resolution, source.width, source.height),
      null, duration, source.width, source.height
    ), null, false, false), file, false);
  }
}
