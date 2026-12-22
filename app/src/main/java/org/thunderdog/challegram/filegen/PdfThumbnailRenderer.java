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
package org.thunderdog.challegram.filegen;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

import me.vkryl.annotation.MadeByLLM;

@MadeByLLM(value = "sonnet-5.5", id = "pdf-thumbnails")
@RequiresApi(Build.VERSION_CODES.LOLLIPOP)
final class PdfThumbnailRenderer {
  private PdfThumbnailRenderer () {
  }

  static String resolveSource (String originalPath, @Nullable String conversion) {
    if (conversion != null) {
      int uriStart = conversion.indexOf("content://");
      int uriEnd = conversion.lastIndexOf(',');
      if (uriStart != -1 && uriEnd > uriStart) {
        return conversion.substring(uriStart, uriEnd);
      }
    }
    return originalPath;
  }

  @Nullable
  static Bitmap render (String path, int resolution) {
    try (
      ParcelFileDescriptor descriptor = open(path);
      PdfRenderer renderer = new PdfRenderer(descriptor)
    ) {
      if (renderer.getPageCount() == 0) {
        return null;
      }
      try (PdfRenderer.Page page = renderer.openPage(0)) {
        int[] size = fit(page, resolution);
        Bitmap bitmap = Bitmap.createBitmap(size[0], size[1], Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        return bitmap;
      }
    } catch (IOException | RuntimeException e) {
      Log.w("Unable to render pdf thumb", e);
      return null;
    }
  }

  @Nullable
  static int[] getSize (String path, int resolution) {
    try (
      ParcelFileDescriptor descriptor = open(path);
      PdfRenderer renderer = new PdfRenderer(descriptor)
    ) {
      if (renderer.getPageCount() == 0) {
        return null;
      }
      try (PdfRenderer.Page page = renderer.openPage(0)) {
        return fit(page, resolution);
      }
    } catch (IOException | RuntimeException e) {
      Log.w("Unable to read pdf page size", e);
      return null;
    }
  }

  private static ParcelFileDescriptor open (String path) throws IOException {
    if (!path.startsWith("content://")) {
      return ParcelFileDescriptor.open(new File(path), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    ParcelFileDescriptor descriptor =
      UI.getContext().getContentResolver().openFileDescriptor(Uri.parse(path), "r");
    if (descriptor == null) {
      throw new FileNotFoundException(path);
    }
    return descriptor;
  }

  private static int[] fit (PdfRenderer.Page page, int resolution) {
    float scale = (float) resolution / Math.max(page.getWidth(), page.getHeight());
    return new int[] {
      Math.max(1, Math.round(page.getWidth() * scale)),
      Math.max(1, Math.round(page.getHeight() * scale))
    };
  }
}
