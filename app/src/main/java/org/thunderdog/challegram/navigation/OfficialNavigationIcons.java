/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.navigation;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import me.vkryl.annotation.MadeByLLM;
import org.thunderdog.challegram.N;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.BottomNavigationConfig;

/** Original Telegram tab artwork, decoded by TGX's existing Lottie engine. */
@MadeByLLM(value = "gpt-6", id = "configurable-home-navigation")
final class OfficialNavigationIcons {
  private static final LruCache<String, Bitmap[]> cache = new LruCache<>(12);

  private OfficialNavigationIcons () {}

  static void load (ImageView view, int destination) {
    int resource;
    switch (destination) {
      case BottomNavigationConfig.CHATS:
        resource = R.raw.tgx_nav_chats;
        break;
      case BottomNavigationConfig.CONTACTS:
        resource = R.raw.tgx_nav_contacts;
        break;
      case BottomNavigationConfig.SETTINGS:
        resource = R.raw.tgx_nav_settings;
        break;
      case BottomNavigationConfig.NEWS:
        resource = R.raw.tgx_nav_news;
        break;
      default:
        return;
    }
    int size = Screen.dp(26);
    String key = resource + ":" + size;
    view.setTag(key);
    Bitmap[] cached = cache.get(key);
    if (cached != null) {
      apply(view, cached);
      return;
    }
    Background.instance()
        .post(() -> {
          Bitmap[] frames = cache.get(key);
          if (frames == null) {
            long decoder = 0;
            Bitmap outline = null, filled = null;
            try (InputStream stream = view.getResources().openRawResource(resource);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
              byte[] buffer = new byte[8192];
              int count;
              while ((count = stream.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
              }
              double[] metadata = new double[3];
              decoder =
                  N.createLottieDecoder(
                      "tgx-navigation-" + key, bytes.toString("UTF-8"), metadata, 0);
              if (decoder == 0) {
                return;
              }
              outline = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
              filled = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
              if (!N.getLottieFrame(decoder, outline, 0)
                  || !N.getLottieFrame(decoder, filled, Math.max(0, (long) metadata[0] - 1))) {
                outline.recycle();
                filled.recycle();
                return;
              }
              frames = new Bitmap[] {outline, filled};
              cache.put(key, frames);
            } catch (Exception e) {
              if (outline != null && !outline.isRecycled()) {
                outline.recycle();
              }
              if (filled != null && !filled.isRecycled()) {
                filled.recycle();
              }
              return;
            } finally {
              if (decoder != 0) {
                N.destroyLottieDecoder(decoder);
              }
            }
          }
          final Bitmap[] result = frames;
          view.post(() -> {
            if (key.equals(view.getTag())) {
              apply(view, result);
            }
          });
        });
  }

  private static void apply (ImageView view, Bitmap[] frames) {
    StateListDrawable drawable = new StateListDrawable();
    drawable.addState(
        new int[] {android.R.attr.state_selected},
        new BitmapDrawable(view.getResources(), frames[1]));
    drawable.addState(new int[] {}, new BitmapDrawable(view.getResources(), frames[0]));
    view.setImageDrawable(drawable);
  }
}
