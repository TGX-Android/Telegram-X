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
 * File created on 24/03/2019
 */
package org.thunderdog.challegram.service;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.TDLib;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibNotificationManager;
import org.thunderdog.challegram.telegram.TdlibNotificationUtils;
import org.thunderdog.challegram.tool.Intents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.RunnableBool;

public abstract class BaseForegroundService extends Service {
  private static final String EXTRA_TITLE      = "extra_title";
  private static final String EXTRA_TEXT      = "extra_subtitle";
  private static final String EXTRA_CHANNEL_ID = "extra_channel_id";
  private static final String EXTRA_ICON_RES   = "extra_icon_res";
  private static final String EXTRA_PUSH_ID    = "extra_push_id";
  private static final String EXTRA_ACCOUNT_ID = "extra_account_id";
  private static final String EXTRA_CALLBACK_ID = "extra_callback_id";

  private static final String ACTION_START = "start";
  private static final String ACTION_STOP  = "stop";

  private final List<TaskInfo> tasks = new ArrayList<>();
  private CharSequence activeTitle;
  private CharSequence activeText;
  private String activeChannelId;
  private int activeIconRes;
  private int lastStartId;

  @Override
  public int onStartCommand (Intent intent, int flags, int startId) {
    synchronized (BaseForegroundService.class) {
      lastStartId = startId;
      String callbackId = intent != null ? intent.getStringExtra(EXTRA_CALLBACK_ID) : null;
      String action = intent != null ? intent.getAction() : null;
      TDLib.Tag.notifications("%s: handling %s, startId=%d", getClass().getSimpleName(), action, startId);
      boolean success;
      if (ACTION_START.equals(action)) {
        success = handleStart(intent);
      } else if (ACTION_STOP.equals(action)) {
        success = handleStop(intent);
      } else {
        throw new IllegalStateException("Action needs to be START or STOP.");
      }
      if (!StringUtils.isEmpty(callbackId)) {
        invokeCallback(callbackId, success);
      }
      return START_NOT_STICKY;
    }
  }

  @Override
  @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
  public void onTimeout (int startId) {
    TDLib.Tag.notifications("%s.onTimeout(%d) received for service", getClass().getSimpleName(), startId);
  }

  @Override
  @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
  public void onTimeout (int startId, int fgsType) {
    // Android 15 limits the time of a dataSync service and crashes the app unless it stops within
    // seconds: its tasks end unfinished, and their work goes on or runs again without it
    TDLib.Tag.notifications("%s.onTimeout(%d, %d) received for service, %d tasks ended",
      getClass().getSimpleName(), startId, fgsType, tasks.size());
    synchronized (BaseForegroundService.class) {
      tasks.clear();
      finishService();
    }
  }

  private static class TaskInfo {
    public final CharSequence title, text;
    public final String channelId;
    public final int iconRes;
    public final long pushId;
    public final int accountId;

    public TaskInfo (CharSequence title, CharSequence text, String channelId, int iconRes, long pushId, int accountId) {
      this.title = title;
      this.text = text;
      this.channelId = channelId;
      this.iconRes = iconRes;
      this.pushId = pushId;
      this.accountId = accountId;
    }
  }

  private int indexOfTask (long pushId, int accountId) {
    for (int i = 0; i < tasks.size(); i++) {
      TaskInfo task = tasks.get(i);
      if (task.pushId == pushId && task.accountId == accountId) {
        return i;
      }
    }
    return -1;
  }

  private boolean handleStart (@NonNull Intent intent) {
    CharSequence title = intent.getCharSequenceExtra(EXTRA_TITLE);
    if (StringUtils.isEmpty(title)) {
      title = intent.getStringExtra(EXTRA_TITLE);
    }
    CharSequence text  = intent.getCharSequenceExtra(EXTRA_TEXT);
    String channelId   = intent.getStringExtra(EXTRA_CHANNEL_ID);
    int    iconRes     = intent.getIntExtra(EXTRA_ICON_RES, R.drawable.baseline_sync_white_24);
    long pushId        = intent.getLongExtra(EXTRA_PUSH_ID, 0);
    int accountId      = intent.getIntExtra(EXTRA_ACCOUNT_ID, TdlibAccount.NO_ID);
    TaskInfo info = new TaskInfo(title, text, channelId, iconRes, pushId, accountId);
    if (indexOfTask(pushId, accountId) != -1) {
      // One push sends one stop, also when it asked for its start again
      TDLib.Tag.notifications(pushId, accountId, "Task of this push already runs");
    } else {
      this.tasks.add(info);
    }

    TDLib.Tag.notifications(pushId, accountId, "%s.handleStart() Title: %s  ChannelId: %s  Text: %s", getClass().getSimpleName(), title, channelId, text);

    if (tasks.size() == 1) {
      TDLib.Tag.notifications(pushId, accountId, "%s: First request. Title: %s  ChannelId: %s  Text: %s", getClass().getSimpleName(), title, channelId, text);
      activeTitle     = title;
      activeText      = text;
      activeChannelId = channelId;
      activeIconRes   = iconRes;
    }

    try {
      postObligatoryForegroundNotification(activeTitle, activeText, activeChannelId, activeIconRes);
      return true;
    } catch (Throwable t) {
      TDLib.Tag.notifications(pushId, accountId, "failed %s.handleStart() Title: %s  ChannelId: %s  Text: %s Error:\n%s", getClass().getSimpleName(), title, channelId, text, Log.toString(t));
      tasks.remove(info);
      if (tasks.isEmpty()) {
        TDLib.Tag.notifications(pushId, accountId, "%s: Ending foreground service because of failure.", getClass().getSimpleName());
        finishService();
      }
      return false;
    }
  }

  private void finishService () {
    stopForeground(true);
    // Not stopSelf(): a start that came meanwhile still waits for its startForeground
    if (!stopSelfResult(lastStartId)) {
      TDLib.Tag.notifications("%s: Started again after startId=%d, not stopping",
        getClass().getSimpleName(), lastStartId);
    }

    activeTitle = null;
    activeText = null;
    activeChannelId = null;
    activeIconRes = 0;
  }
  private boolean handleStop (@NonNull Intent intent) {
    long pushId      = intent.getLongExtra(EXTRA_PUSH_ID, 0);
    int accountId    = intent.getIntExtra(EXTRA_ACCOUNT_ID, TdlibAccount.NO_ID);
    TDLib.Tag.notifications(pushId, accountId, "%s.handleStop()", getClass().getSimpleName());

    int index = indexOfTask(pushId, accountId);
    TaskInfo task;
    if (index == -1) {
      TDLib.Tag.notifications(pushId, accountId, "Bug: %s.handleStop() without handleStart()", getClass().getSimpleName());
      task = null;
    } else {
      task = tasks.remove(index);
    }

    CharSequence title, text;
    String channelId;
    @DrawableRes int iconRes;

    if (!StringUtils.isEmpty(activeChannelId)) {
      title = activeTitle;
      text = activeText;
      channelId = activeChannelId;
      iconRes = activeIconRes;
    } else if (task != null) {
      title = task.title;
      text = task.text;
      channelId = task.channelId;
      iconRes = task.iconRes;
    } else {
      title = Lang.getString(R.string.RetrievingMessages);
      text = null;
      channelId = U.getOtherNotificationChannel();
      // A notification without an icon is refused by startForeground
      iconRes = R.drawable.baseline_sync_white_24;
    }

    if (StringUtils.isEmpty(channelId))
      throw new IllegalStateException();

    boolean success = false;
    try {
      postObligatoryForegroundNotification(title, text, channelId, iconRes);
      success = true;
    } catch (Throwable t) {
      TDLib.Tag.notifications(pushId, accountId, "%s: Failed to update foreground notification:\n%s", getClass().getSimpleName(), Log.toString(t));
    }

    if (tasks.isEmpty()) {
      TDLib.Tag.notifications(pushId, accountId, "%s: Last request. Ending foreground service.", getClass().getSimpleName());
      finishService();
    }

    return success;
  }

  private void postObligatoryForegroundNotification (CharSequence title, CharSequence text, String channelId, @DrawableRes int iconRes) {
    if (!tasks.isEmpty()) {
      TaskInfo info = tasks.get(tasks.size() - 1);
      title = info.title;
      channelId = info.channelId;
      iconRes = info.iconRes;
      text = info.text;
    }
    NotificationCompat.Builder b = new NotificationCompat.Builder(this, channelId)
      .setSmallIcon(iconRes)
      .setContentTitle(title)
      .setContentIntent(TdlibNotificationUtils.newActivityIntent(0,
        new Intent(this, MainActivity.class), Intents.mutabilityFlags(false)));
    if (!StringUtils.isEmpty(text)) {
      b.setContentText(text);
    }
    U.startForeground(this, TdlibNotificationManager.ID_FOREGROUND_PENDING_TASK, b.build());
  }

  @Nullable
  @Override
  public IBinder onBind (Intent intent) {
    return null;
  }

  public static <T extends BaseForegroundService> boolean startTask (
    Class<T> clazz,
    @NonNull Context context,
    @NonNull CharSequence task,
    @Nullable CharSequence text,
    @NonNull String channelId,
    @DrawableRes int iconRes,
    long pushId,
    int accountId,
    RunnableBool after
  ) {
    if (StringUtils.isEmpty(channelId))
      throw new IllegalArgumentException(channelId);
    Intent intent = new Intent(context, clazz);
    intent.setAction(ACTION_START);
    intent.putExtra(EXTRA_TITLE, task);
    if (!StringUtils.isEmpty(text))
      intent.putExtra(EXTRA_TEXT, text);
    intent.putExtra(EXTRA_CHANNEL_ID, channelId);
    if (iconRes != 0)
      intent.putExtra(EXTRA_ICON_RES, iconRes);
    intent.putExtra(EXTRA_PUSH_ID, pushId);
    intent.putExtra(EXTRA_ACCOUNT_ID, accountId);
    if (after != null) {
      String callbackId = keyOf(accountId, pushId);
      if (putCallback(callbackId, after) != null) {
        TDLib.Tag.notifications(pushId, accountId, "Waiting for the pending start of this task");
        return true;
      }
      intent.putExtra(EXTRA_CALLBACK_ID, callbackId);
      if (!startForegroundService(context, intent, pushId, accountId)) {
        removeCallback(callbackId, after);
        return false;
      }
      return true;
    }
    return startForegroundService(context, intent, pushId, accountId);
  }

  public static <T extends BaseForegroundService> boolean stopTask (
    Class<T> clazz,
    @NonNull Context context,
    long pushId,
    int accountId
  ) {
    Intent intent = new Intent(context, clazz);
    intent.setAction(ACTION_STOP);
    intent.putExtra(EXTRA_PUSH_ID, pushId);
    intent.putExtra(EXTRA_ACCOUNT_ID, accountId);
    return startForegroundService(context, intent, pushId, accountId);
  }

  public static boolean startForegroundService (Context context, Intent intent, long pushId, int accountId) {
    try {
      ContextCompat.startForegroundService(context, intent);
      TDLib.Tag.notifications(pushId, accountId, "%s.startForegroundService(%s) executed successfully (SDK %d)", Intents.getIntentClassName(intent), intent.getAction(), Build.VERSION.SDK_INT);
      return true;
    } catch (Throwable t) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // caution: do not import to avoid crashes on pre-S
        if (t instanceof android.app.ForegroundServiceStartNotAllowedException) {
          TDLib.Tag.notifications(pushId, accountId, "%s.startForegroundService(%s) failed due to system settings restrictions (SDK %d):\n%s", Intents.getIntentClassName(intent), intent.getAction(), Build.VERSION.SDK_INT, Log.toString(t));
          return false;
        }
      }
      TDLib.Tag.notifications(pushId, accountId, "%s.startForegroundService(%s) failed due to error (SDK %d):\n%s", Intents.getIntentClassName(intent), intent.getAction(), Build.VERSION.SDK_INT, Log.toString(t));
      return false;
    }
  }

  private static final Map<String, RunnableBool> callbacks = new LinkedHashMap<>();
  private static RunnableBool putCallback (String key, RunnableBool callback) {
    synchronized (callbacks) {
      return callbacks.put(key, callback);
    }
  }

  private static void removeCallback (String key, RunnableBool callback) {
    synchronized (callbacks) {
      if (callbacks.get(key) == callback) {
        callbacks.remove(key);
      }
    }
  }

  private static String keyOf (int accountId, long pushId) {
    return accountId + "_" + pushId;
  }

  private static void invokeCallback (String key, boolean value) {
    RunnableBool runnable;
    synchronized (callbacks) {
      runnable = callbacks.remove(key);
    }
    if (runnable != null) {
      runnable.runWithBool(value);
    }
  }
}
