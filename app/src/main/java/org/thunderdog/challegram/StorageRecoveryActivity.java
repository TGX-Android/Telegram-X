/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.Formatter;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;

import me.vkryl.annotation.MadeByLLM;

/** Recovery must work before the language, account and settings databases can open. */
@MadeByLLM(value = "gpt-6", id = "disk-full-crash-recovery")
public final class StorageRecoveryActivity extends Activity {
  public static final long FULL_BYTES = 1024 * 1024;
  private TextView guide, result;
  private Button clear, launch, storageUsage;
  private File dataDir;

  @Override
  protected void onCreate (Bundle state) {
    super.onCreate(state);
    dataDir = new File(getApplicationInfo().dataDir);
    if (dataDir.getUsableSpace() > FULL_BYTES && state == null) {
      launchApp();
      return;
    }
    setTitle(R.string.LaunchSubtitleDiskFull);
    ScrollView scroll = new ScrollView(this);
    scroll.setFitsSystemWindows(true);
    LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    int padding = Math.round(24 * getResources().getDisplayMetrics().density);
    content.setPadding(padding, padding, padding, padding);
    scroll.addView(content);
    TextView title = new TextView(this);
    title.setText(R.string.LaunchSubtitleDiskFull);
    title.setTextSize(22);
    content.addView(title);
    guide = new TextView(this);
    guide.setPadding(0, padding, 0, padding);
    content.addView(guide);
    clear = addButton(content, R.string.SignOutAltClearCache, v ->
      new AlertDialog.Builder(this)
        .setMessage(R.string.AnimatedStickersInfo)
        .setNegativeButton(R.string.Cancel, null)
        .setPositiveButton(R.string.Clear, (dialog, which) -> clearCache())
        .show()
    );
    clear.setText(getString(R.string.ClearX, getString(R.string.AnimatedStickers)));
    result = new TextView(this);
    content.addView(result);
    addButton(content, R.string.StorageUsageHint, v -> {
      if (!open(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))) {
        open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
          Uri.fromParts("package", getPackageName(), null)));
      }
    });
    storageUsage = addButton(content, R.string.StorageUsage, v -> {
      if (refresh() && open(new Intent(this, ManageSpaceActivity.class)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
        finish();
      }
    });
    launch = addButton(content, R.string.LaunchApp, v -> {
      if (refresh()) {
        launchApp();
      }
    });
    setContentView(scroll);
  }

  private void launchApp () {
    // Never relay extras or URI permissions received by the exported launcher.
    startActivity(new Intent(this, MainActivity.class)
      .setAction(Intent.ACTION_MAIN)
      .addCategory(Intent.CATEGORY_LAUNCHER)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    finish();
  }

  private Button addButton (LinearLayout parent, int label, View.OnClickListener listener) {
    Button button = new Button(this);
    button.setText(label);
    button.setOnClickListener(listener);
    parent.addView(button);
    return button;
  }

  private boolean open (Intent intent) {
    try {
      startActivity(intent);
      return true;
    } catch (ActivityNotFoundException | SecurityException e) {
      result.setText(R.string.Error);
      return false;
    }
  }

  @Override
  protected void onResume () {
    super.onResume();
    if (launch != null) {
      refresh();
    }
  }

  private boolean refresh () {
    long available = dataDir.getUsableSpace();
    String size = Formatter.formatFileSize(this, available);
    guide.setText(getString(R.string.LaunchAppGuideDiskFull, size).replace("**", ""));
    launch.setEnabled(clear.isEnabled() && available > FULL_BYTES);
    storageUsage.setEnabled(launch.isEnabled());
    return launch.isEnabled();
  }

  private void clearCache () {
    clear.setEnabled(false);
    launch.setEnabled(false);
    storageUsage.setEnabled(false);
    result.setText(R.string.Calculating);
    new Thread(() -> {
      long before = dataDir.getUsableSpace();
      long removed;
      try {
        // Avoid getCacheDir() creating a missing directory on a full volume.
        File cache = new File(dataDir.getCanonicalFile(), "cache");
        removed = cache.equals(cache.getCanonicalFile()) ?
          clearFrames(new File(cache, "tgs"), 3) : -1;
      } catch (IOException | SecurityException e) {
        removed = -1;
      }
      long freed = Math.min(removed, Math.max(0, dataDir.getUsableSpace() - before));
      int message = removed < 0 ? R.string.Error : removed == 0 ? R.string.NoFiles : 0;
      runOnUiThread(() -> {
        clear.setEnabled(true);
        if (message != 0) {
          result.setText(message);
        } else {
          result.setText(getString(R.string.FreedX, Formatter.formatFileSize(this, freed)));
        }
        refresh();
      });
    }, "ClearStickerCache").start();
  }

  // Only LottieCache's tgs/<account>/<size>/<frame> is regenerable. Other cache
  // entries include uploads, edited media and WebView profiles.
  private static long clearFrames (File file, int depth) throws IOException {
    if (!file.exists()) {
      return 0;
    }
    if (!file.equals(file.getCanonicalFile())) {
      return -1;
    }
    if (depth == 0) {
      long size = file.length();
      return file.isFile() && file.delete() ? size : -1;
    }
    File[] children = file.listFiles();
    if (children == null) {
      return -1;
    }
    long removed = 0;
    for (File child : children) {
      long size = clearFrames(child, depth - 1);
      if (size < 0) {
        return -1;
      }
      removed += size;
    }
    return file.delete() ? removed : -1;
  }
}
