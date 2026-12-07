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
 * File created on 22/10/2022
 */
package org.thunderdog.challegram.service;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;

import androidx.annotation.IntDef;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.TDLib;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.BaseThread;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.sync.SyncHelper;
import org.thunderdog.challegram.sync.SyncTask;
import org.thunderdog.challegram.sync.TemporaryNotification;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.unsorted.Settings;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.CancellableRunnable;

public class PushProcessor {
  private final Context context;
  private final boolean allowForegroundService;

  public PushProcessor (Context context) {
    this.context = context;
    this.allowForegroundService = Config.FOREGROUND_SYNC_ALWAYS_ENABLED ||
      Settings.instance().getNewSetting(Settings.SETTING_FLAG_FOREGROUND_SERVICE_ENABLED);
  }

  private static int determineAccountId (long pushId, String payload, long sentTime) {
    try {
      TdApi.PushReceiverId receiverId = Client.execute(new TdApi.GetPushReceiverId(payload));
      long pushReceiverId = receiverId.id;
      int accountId = Settings.instance().findAccountByReceiverId(pushReceiverId);
      if (accountId != TdlibAccount.NO_ID) {
        TDLib.Tag.notifications(pushId, accountId, "Found account for receiverId: %d, payload: %s, sentTime: %d", pushReceiverId, payload, sentTime);
      } else {
        TDLib.Tag.notifications(pushId, accountId, "Couldn't find account for receiverId: %d. Sending to all accounts, payload: %s, sentTime: %d", pushReceiverId, payload, sentTime);
      }
      return accountId;
    } catch (Client.ExecutionException error) {
      TDLib.Tag.notifications(pushId, TdlibAccount.NO_ID, "Couldn't fetch receiverId: %s, payload: %s. Sending to all instances.", TD.toErrorString(error.error), payload);
      return TdlibAccount.NO_ID;
    }
  }

  public void processPush (long pushId, String payload, long sentTime, int ttl) {
    boolean wasReceivingPushMessages = Settings.instance().isReceivingPushMessages();
    Settings.instance().trackPushMessageReceived(sentTime, System.currentTimeMillis(), ttl);
    if (wasReceivingPushMessages != Settings.instance().isReceivingPushMessages()) {
      SyncHelper.updatePeriodicSync(context);
    }

    final int accountId = determineAccountId(pushId, payload, sentTime);
    if (accountId == TdlibAccount.NO_ID && (StringUtils.isEmpty(payload) || payload.equals("{}") || payload.equals("{\"badge\":\"0\"}"))) {
      TDLib.Tag.notifications(pushId, accountId, "Empty payload: %s. Quitting task.", payload);
    } else {
      TdlibManager.instanceForAccountId(accountId, Tdlib.StartReason.PUSH)
        .runWithWakeLock(manager -> processPush(manager, pushId, payload, accountId));
    }
  }

  private boolean hasActiveNetwork () {
    ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
    NetworkInfo netInfo;
    try {
      netInfo = cm.getActiveNetworkInfo();
    } catch (Throwable ignored) {
      netInfo = null;
    }
    return netInfo != null && netInfo.isConnected();
  }

  private boolean inIdleMode () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
      return powerManager.isDeviceIdleMode();
    }
    return false;
  }

  private static BaseThread queue;
  private static BaseThread queue () {
    if (queue == null)
      queue = new BaseThread("PushProcessorTimer");
    return queue;
  }

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    State.RUNNING,
    State.VISIBLE,
    State.FINISHED,
    State.DEADLINE_REACHED
  })
  public @interface State {
    int
      RUNNING = 0,
      VISIBLE = 1,
      FINISHED = 2,
      DEADLINE_REACHED = 3;
  }

  private static String stateToString (@State int state) {
    switch (state) {
      case State.RUNNING:
        return "running";
      case State.VISIBLE:
        return "visible";
      case State.FINISHED:
        return "finished";
      case State.DEADLINE_REACHED:
        return "deadline_reached";
    }
    return "state_" + state;
  }

  private final Object foregroundLock = new Object();

  private void processPush (final TdlibManager manager, final long pushId, final String payload, final int accountId) {
    TDLib.trackPushState(pushId, true);
    TDLib.Tag.notifications(pushId, accountId, "Begin processing push");

    // Checking current environment
    final boolean doze = inIdleMode();
    final boolean network = hasActiveNetwork();

    final long startTimeMs = SystemClock.uptimeMillis();

    final AtomicInteger state = new AtomicInteger(State.RUNNING);
    final CountDownLatch latch = new CountDownLatch(1);
    final CountDownLatch foregroundServiceLatch = new CountDownLatch(1);
    final AtomicReference<CancellableRunnable> timeout = new AtomicReference<>();

    final boolean inRecoveryMode = manager.inRecoveryMode();
    final boolean shown;
    final AtomicBoolean foregroundNotificationMayBeShown = new AtomicBoolean(false);

    if ((Build.VERSION.SDK_INT < Build.VERSION_CODES.S && (doze || !network)) || inRecoveryMode) {
      synchronized (foregroundLock) {
        TDLib.Tag.notifications(pushId, accountId, "Trying to start a foreground task because we may be operating in a constrained environment, doze: %b, network: %b, recovery: %b", doze, network, inRecoveryMode);
        int showStatus = showForegroundNotification(manager, inRecoveryMode, pushId, accountId, false, foregroundServiceLatch);
        shown = showStatus == ShowStatus.OK;
        if (showStatus != ShowStatus.NOT_SHOWN) {
          foregroundNotificationMayBeShown.set(true);
        }
        if (shown) {
          state.set(State.VISIBLE);
          latch.countDown();
        }
      }
    } else {
      shown = false;
    }

    manager.processPushOrSync(pushId, accountId, payload, () -> {
      foregroundServiceLatch.countDown();
      TDLib.Tag.notifications(pushId, accountId, "processPushOrSync finished in %dms", SystemClock.uptimeMillis() - startTimeMs);
      synchronized (foregroundLock) {
        if (state.compareAndSet(State.VISIBLE, State.FINISHED)) {
          TDLib.Tag.notifications(pushId, accountId, "Stopping a foreground task");
          FetchNotificationService.stopForegroundTask(context, pushId, accountId);
          SyncTask.cancel(accountId);
        } else if (foregroundNotificationMayBeShown.get() && state.compareAndSet(State.DEADLINE_REACHED, State.FINISHED)) {
          TDLib.Tag.notifications(pushId, accountId, "Foreground task was requested, but it did not launch yet. Requesting to stop it so it would hide immediately after being shown.");
          FetchNotificationService.stopForegroundTask(context, pushId, accountId);
          SyncTask.cancel(accountId);
        } else {
          int currentState = state.get();
          TDLib.Tag.notifications(pushId, accountId, "Finishing without a foreground task, state: %s", stateToString(currentState));
          state.set(State.FINISHED);
          latch.countDown();
          if (foregroundNotificationMayBeShown.get()) {
            // A start that wasn't refused at once may run, e.g. one that answers after the wait
            TDLib.Tag.notifications(pushId, accountId, "Foreground task requested, stopping it");
            FetchNotificationService.stopForegroundTask(context, pushId, accountId);
          }

          CancellableRunnable act = timeout.get();
          if (act != null) {
            act.cancel();
            queue().cancel(act);
          }
        }
      }
      TDLib.Tag.notifications(pushId, accountId, "Finished push processing task in %dms", SystemClock.uptimeMillis() - startTimeMs);
    });

    if (!shown) {
      synchronized (foregroundLock) {
        if (state.get() != State.FINISHED) {
          CancellableRunnable timeoutRunnable = new CancellableRunnable() {
            @Override
            public void act () {
              boolean releaseLoaders = false;
              synchronized (foregroundLock) {
                if (timeout.compareAndSet(this, null) && state.get() == State.RUNNING) {
                  String lastPushState = TDLib.lastPushState(pushId);
                  TDLib.Tag.notifications(pushId, accountId, "Trying to start a foreground task because the job is running too long: %dms, lastPushState: %s", SystemClock.uptimeMillis() - startTimeMs, lastPushState);
                  manager.givePushNetwork(accountId, "foreground task");
                  int showStatus = showForegroundNotification(manager, inRecoveryMode, pushId, accountId, true, foregroundServiceLatch);
                  if (showStatus != ShowStatus.NOT_SHOWN) {
                    foregroundNotificationMayBeShown.set(true);
                  }
                  if (showStatus == ShowStatus.OK) {
                    state.set(State.VISIBLE);
                    latch.countDown();
                  } else {
                    releaseLoaders = true;
                    state.set(State.DEADLINE_REACHED);
                  }
                }
              }
              if (releaseLoaders) {
                if (manager.notifyPushProcessingTakesTooLong(accountId, pushId)) {
                  // Allow final 500ms to show notification, if it was stuck because of some media download
                  queue().post(() -> {
                    synchronized (foregroundLock) {
                      int currentState = state.get();
                      if (currentState != State.FINISHED) {
                        TDLib.Tag.notifications(pushId, accountId, "Releasing push processing to avoid ANR. Notification may be missing (intentionally).");
                        if (!allowForegroundService) {
                          TDLib.Tag.notifications(pushId, accountId, "Showing \"You may have a new message\" notification.");
                          String title = Lang.getString(R.string.MissingMessages);
                          String text;
                          if (accountId != TdlibAccount.NO_ID && manager.isMultiUser()) {
                            text = Lang.getString(R.string.MissingMessagesText, manager.account(accountId).getLongName());
                          } else {
                            text = null;
                          }
                          TemporaryNotification.showNotification(context, U.getMaybeNotificationChannel(), title, text);
                        }
                      } else {
                        TDLib.Tag.notifications(pushId, accountId, "Push was processed by canceling some of operations");
                      }
                    }
                    latch.countDown();
                  }, 500);
                } else {
                  TDLib.Tag.notifications(pushId, accountId, "Allowing ANR because one of Tdlib instances is in critical state");
                }
              }
            }
          };
          timeout.set(timeoutRunnable);
          queue().post(timeoutRunnable, TimeUnit.SECONDS.toMillis(7));
        }
      }
    }

    try {
      latch.await();
    } catch (InterruptedException e) {
      TDLib.Tag.notifications(pushId, accountId, "Interrupted.");
    }

    synchronized (foregroundLock) {
      String lastPushState = TDLib.trackPushState(pushId, false);
      int currentState = state.get();
      TDLib.Tag.notifications(pushId, accountId, "Quitting processPush() with state: %s, lastPushState: %s", stateToString(currentState), currentState == State.FINISHED ? "finished" : lastPushState);
      if (currentState != State.FINISHED) {
        SyncTask.schedule(pushId, accountId);
      }
    }
  }

  @IntDef({
    ShowStatus.NOT_SHOWN,
    ShowStatus.OK,
    ShowStatus.MAYBE
  })
  @Retention(RetentionPolicy.SOURCE)
  public @interface ShowStatus {
    int
      NOT_SHOWN = 0,
      OK = 1,
      MAYBE = 2;
  }

  @ShowStatus
  private int showForegroundNotification (TdlibManager manager, boolean inRecovery, long pushId, int accountId, boolean critical, CountDownLatch foregroundServiceLatch) {
    if (!allowForegroundService) {
      TDLib.Tag.notifications(pushId, accountId, "Can't show foreground notification, because user didn't provide explicit permission. inRecovery: %b", inRecovery);
      return ShowStatus.NOT_SHOWN;
    }
    return showForegroundNotification(context, manager, inRecovery, pushId, accountId, critical, foregroundServiceLatch);
  }

  @ShowStatus
  public static int showForegroundNotification (Context context, TdlibManager manager, boolean inRecovery, long pushId, int accountId, boolean critical, CountDownLatch foregroundServiceLatch) {
    String text;
    if (accountId != TdlibAccount.NO_ID && manager.isMultiUser()) {
      text = Lang.getString(R.string.RetrievingText, manager.account(accountId).getLongName());
    } else {
      text = null;
    }
    final AtomicBoolean success = new AtomicBoolean(false);
    if (FetchNotificationService.startForegroundTask(context,
      Lang.getString(inRecovery ? R.string.RetrieveMessagesError : R.string.RetrievingMessages), text,
      U.getOtherNotificationChannel(),
      0,
      pushId,
      accountId,
      (done) -> {
        success.set(done);
        foregroundServiceLatch.countDown();
      }
    )) {
      TDLib.Tag.notifications(pushId, accountId, "Foreground service start requested, waiting for notification to appear first");
      try {
        long seconds = critical ? 10 : 5;
        TDLib.Tag.notifications(pushId, accountId, "Giving %d seconds for foreground service to start. critical: %b, inRecovery: %b", seconds, critical, inRecovery);
        long time = SystemClock.uptimeMillis();
        if (foregroundServiceLatch.await(seconds, TimeUnit.SECONDS)) {
          boolean result = success.get();
          if (result) {
            TDLib.Tag.notifications(pushId, accountId, "Foreground service started in %dms. critical: %b, inRecovery: %b", (SystemClock.uptimeMillis() - time), critical, inRecovery);
          } else {
            TDLib.Tag.notifications(pushId, accountId, "Foreground service was not started in %dms. critical: %b, inRecovery: %b", (SystemClock.uptimeMillis() - time), critical, inRecovery);
          }
          return result ? ShowStatus.OK : ShowStatus.MAYBE;
        }
        TDLib.Tag.notifications(pushId, accountId, "Foreground service did not start within %d seconds. critical: %b, inRecovery: %b", seconds, critical, inRecovery);
      } catch (InterruptedException ignored) { }
      return ShowStatus.MAYBE;
    } else {
      TDLib.Tag.notifications(pushId, accountId, "startForegroundTask() failed");
    }
    return ShowStatus.NOT_SHOWN;
  }
}
