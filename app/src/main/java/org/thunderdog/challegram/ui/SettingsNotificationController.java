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
 * File created on 20/11/2016
 */
package org.thunderdog.challegram.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.util.SparseIntArray;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.IntDef;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.annotation.StringRes;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.component.base.TogglerView;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.config.Device;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.sync.SyncAdapter;
import org.thunderdog.challegram.telegram.CallProblems;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.GlobalCallProblemsListener;
import org.thunderdog.challegram.telegram.GlobalTokenStateListener;
import org.thunderdog.challegram.telegram.NotificationSettingsListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibNotificationChannelGroup;
import org.thunderdog.challegram.telegram.TdlibNotificationManager;
import org.thunderdog.challegram.telegram.TdlibNotificationUtils;
import org.thunderdog.challegram.telegram.TdlibOptionListener;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.telegram.TelegramCallRingtone;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.DeviceTokenRetrieverInstance;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.DrawModifier;
import org.thunderdog.challegram.util.EndIconModifier;
import org.thunderdog.challegram.util.RingtoneItem;
import org.thunderdog.challegram.util.SimpleStringItem;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.InfiniteRecyclerView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.RadioView;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.FutureBool;
import me.vkryl.core.lambda.RunnableData;
import tgx.bridge.DeviceTokenRetriever;
import tgx.td.ChatId;
import tgx.td.Td;

public class SettingsNotificationController extends RecyclerViewController<SettingsNotificationController.Args> implements
  View.OnClickListener, View.OnLongClickListener,
  ViewController.SettingsIntDelegate,
  ViewController.SettingsStringDelegate,
  NotificationSettingsListener, TdlibOptionListener, ActivityResultHandler,
  PopupLayout.DismissListener, MoreDelegate, TdlibSettingsManager.NotificationProblemListener,
  GlobalTokenStateListener, ChatListener, GlobalCallProblemsListener {
  public static class Args {
    public final long chatId;
    public final TdApi.NotificationSettingsScope scope;
    public final @Section int section;

    public Args (@Section int section, long chatId) {
      this.section = section;
      this.chatId = chatId;
      this.scope = null;
    }

    public Args (long chatId) {
      this.section = Section.DEFAULT;
      this.chatId = chatId;
      this.scope = null;
    }

    public Args (TdApi.NotificationSettingsScope scope) {
      this.section = Section.DEFAULT;
      this.scope = scope;
      this.chatId = 0;
    }
  }

  public SettingsNotificationController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_notificationSettings;
  }

  @Override
  protected int getMenuId () {
    return isCommonScreen() ? R.id.menu_more : 0;
  }

  @Override
  protected void openMoreMenu () {
    IntList ids = new IntList(1);
    StringList strings = new StringList(1);

    ids.append(R.id.btn_resetNotifications);
    strings.append(R.string.ResetNotifications);

    showMore(ids.get(), strings.get(), 0);
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_resetNotifications) {
      showResetNotificationsConfirm();
    }
  }

  @Override
  public boolean saveInstanceState (Bundle outState, String keyPrefix) {
    super.saveInstanceState(outState, keyPrefix);
    outState.putLong(keyPrefix + "chat_id", customChatId);
    outState.putInt(keyPrefix + "scope", scope != null ? scope.getConstructor() : 0);
    outState.putInt(keyPrefix + KEY_SECTION, specificSection);
    return true;
  }

  @Override
  public boolean restoreInstanceState (Bundle in, String keyPrefix) {
    long chatId = in.getLong(keyPrefix + "chat_id", 0);
    if (chatId != 0 && tdlib.chatSync(chatId) == null) {
      return false;
    }
    super.restoreInstanceState(in, keyPrefix);
    setCustomChatId(chatId);
    setScope(in.getInt(keyPrefix + "scope", 0));
    this.specificSection = in.getInt(keyPrefix + KEY_SECTION, Section.DEFAULT);
    return true;
  }

  @Override
  protected boolean needPersistentScrollPosition () {
    return true;
  }

  private ListItem pinnedMessagesInfo, mentionsInfo, mergeInfo, dismissedHint, notificationModeHint, enabledInfo, secretInfo, errorHint, errorButton;

  @Override
  public CharSequence getName () {
    if (specificSection != Section.DEFAULT) {
      switch (specificSection) {
        case Section.APP_BADGE:
          return Lang.getString(R.string.BadgeCounter);
        case Section.CALLS:
          return Lang.getString(R.string.Calls);
        case Section.DEFAULT:
        default:
          throw new IllegalStateException(Integer.toString(specificSection));
      }
    }
    if (customChatId != 0)
      return Lang.getString(R.string.CustomNotifications);
    if (scope != null) {
      switch (scope.getConstructor()) {
        case TdApi.NotificationSettingsScopePrivateChats.CONSTRUCTOR:
          return Lang.getString(R.string.PrivateChats);
        case TdApi.NotificationSettingsScopeGroupChats.CONSTRUCTOR:
          return Lang.getString(R.string.Groups);
        case TdApi.NotificationSettingsScopeChannelChats.CONSTRUCTOR:
          return Lang.getString(R.string.Channels);
      }
    }
    return Lang.getString(R.string.Notifications);
  }

  private SettingsAdapter adapter;
  private ArrayList<RingtoneItem> notificationSounds;
  private ArrayList<RingtoneItem> voiceRingtones;
  private @Nullable RunnableData<Uri> pendingCallRingtonePicker;

  private long customChatId, callChatId;
  private boolean customHasMore, callHasMore;
  private TdApi.NotificationSettingsScope scope;
  private int specificSection = Section.DEFAULT;

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    Section.DEFAULT, Section.APP_BADGE, Section.CALLS
  })
  public @interface Section {
    int DEFAULT = 0, APP_BADGE = 1, CALLS = 2;
  }

  private static final String KEY_SECTION = "section";

  private void setCustomChatId (long chatId) {
    this.customChatId = chatId;
    long callChatId = 0;
    if (BuildConfig.CALLS_AVAILABLE && chatId != 0 && ChatId.isUserChat(chatId)) {
      long userId = tdlib.chatUserId(chatId);
      if (userId != 0) {
        TdApi.User user = tdlib.cache().user(userId);
        if (user != null && user.type.getConstructor() == TdApi.UserTypeRegular.CONSTRUCTOR) {
          callChatId = ChatId.fromUserId(userId);
        }
      }
    }
    this.callChatId = callChatId;
  }

  private void setScope (int scopeConstructor) {
    switch (scopeConstructor) {
      case TdApi.NotificationSettingsScopePrivateChats.CONSTRUCTOR:
        setScope(new TdApi.NotificationSettingsScopePrivateChats());
        break;
      case TdApi.NotificationSettingsScopeGroupChats.CONSTRUCTOR:
        setScope(new TdApi.NotificationSettingsScopeGroupChats());
        break;
      case TdApi.NotificationSettingsScopeChannelChats.CONSTRUCTOR:
        setScope(new TdApi.NotificationSettingsScopeChannelChats());
        break;
      case 0:
        setScope(null);
        break;
      default:
        Td.assertNotificationSettingsScope_edff9c28();
        throw new UnsupportedOperationException("constructor == " + scopeConstructor);
    }
  }

  private void setScope (TdApi.NotificationSettingsScope scope) {
    this.scope = scope;
  }

  @Override
  public void setArguments (Args args) {
    super.setArguments(args);
    setCustomChatId(args.chatId);
    setScope(args.scope);
    this.specificSection = args.section;
  }

  public boolean compareArguments (Args args) {
    int scopeConstructor = scope != null ? scope.getConstructor() : 0;
    int argsScopeConstructor = args.scope != null ? args.scope.getConstructor() : 0;
    return customChatId == args.chatId && specificSection == args.section &&
      scopeConstructor == argsScopeConstructor;
  }

  private ArrayList<RingtoneItem> getCallRingtones () {
    if (voiceRingtones == null || voiceRingtones.isEmpty()) {
      voiceRingtones = getRingtones(context(), RingtoneManager.TYPE_RINGTONE, customChatId != 0 ? tdlib.notifications().getCallRingtone() : null);
    }
    return voiceRingtones;
  }

  private ArrayList<RingtoneItem> getNotificationSounds () {
    if (notificationSounds == null || notificationSounds.isEmpty()) {
      String customDefaultUri = customChatId != 0 ? tdlib.notifications().getDefaultSound(tdlib.notifications().scope(customChatId)) : null;
      notificationSounds = getRingtones(context(), RingtoneManager.TYPE_NOTIFICATION, customDefaultUri);
    }
    return notificationSounds;
  }

  private static ListItem newPrioritySetting () {
    return new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_priorityOrImportance, 0, Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? R.string.NotificationImportance : R.string.NotificationsPriority);
  }

  private boolean hasPrioritySetting;

  private boolean needPriorityOrImportanceSetting () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (scope != null) {
        if (scope.getConstructor() != TdApi.NotificationSettingsScopePrivateChats.CONSTRUCTOR)
          return true;
        int importance = tdlib.notifications().getDefaultPriorityOrImportance(scope);
        return importance != TdlibNotificationManager.DEFAULT_PRIORITY_OR_IMPORTANCE;
      }
      return customChatId != 0;
    }
    return true;
  }

  private void checkPrioritySetting () {
    if (hasPrioritySetting) {
      adapter.updateValuedSettingById(R.id.btn_notifications_priorityOrImportance);
      return;
    }
    if (customChatId != 0 || scope == null)
      return;
    boolean need = needPriorityOrImportanceSetting();
    if (hasPrioritySetting != need) {
      saveRecyclerPosition();
      if (need) {
        int i = adapter.indexOfViewById(R.id.btn_notifications_led);
        if (i == -1)
          return;
        adapter.getItems().add(i + 1, new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        adapter.getItems().add(i + 2, newPrioritySetting());
        adapter.notifyItemRangeInserted(i + 1, 2);
      } else {
        int i = adapter.indexOfViewById(R.id.btn_notifications_priorityOrImportance);
        if (i == -1)
          return;
        adapter.removeRange(i, 2);
      }
      this.hasPrioritySetting = need;
      applySavedRecyclerPosition();
    }
  }

  private boolean hasVibrateAndSound;

  private void checkVibrateAndSoundSettings () {
    boolean need = needVibrateAndSoundSettings();
    if (this.hasVibrateAndSound != need) {
      int vibrateId, soundId, nextId;
      if (customChatId != 0) {
        nextId = R.id.btn_customChat_priorityOrImportance;
        vibrateId = R.id.btn_customChat_vibrate;
        soundId = R.id.btn_customChat_sound;
      } else {
        nextId = R.id.btn_notifications_led;
        vibrateId = R.id.btn_notifications_vibrate;
        soundId = R.id.btn_notifications_sound;
      }
      saveRecyclerPosition();
      if (need) {
        int i = adapter.indexOfViewById(nextId);
        if (i == -1)
          return;
        adapter.getItems().add(i, new ListItem(ListItem.TYPE_VALUED_SETTING, vibrateId, 0, R.string.Vibrate));
        adapter.getItems().add(i + 1, new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        adapter.getItems().add(i + 2, new ListItem(ListItem.TYPE_VALUED_SETTING, soundId, 0, R.string.Sound));
        adapter.getItems().add(i + 3, new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        adapter.notifyItemRangeInserted(i, 4);
      } else {
        int i = adapter.indexOfViewById(vibrateId);
        if (i == -1)
          return;
        adapter.removeRange(i, 4);
      }
      this.hasVibrateAndSound = need;
      applySavedRecyclerPosition();
    }
  }

  private boolean needVibrateAndSoundSettings () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (customChatId != 0) {
        return tdlib.notifications().getEffectivePriorityOrImportance(customChatId) >= android.app.NotificationManager.IMPORTANCE_DEFAULT;
      } else if (scope != null) {
        return tdlib.notifications().getDefaultPriorityOrImportance(scope) >= android.app.NotificationManager.IMPORTANCE_DEFAULT;
      } else {
        return false;
      }
    }
    return true;
  }

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    NotificationError.NONE, NotificationError.GLOBAL, NotificationError.OTHER
  })
  private @interface NotificationError {
    int NONE = 0, GLOBAL = 1, OTHER = 2;
  }

  private @NotificationError int notificationError;
  private @CallProblems.Type int callProblem;
  private int errorBlockItemCount;
  private boolean isSystemRowRemoved;

  private @DrawableRes int getErrorIcon (@TdlibNotificationManager.Status int status) {
    switch (status) {
      case TdlibNotificationManager.Status.DISABLED_APP_SYNC:
      case TdlibNotificationManager.Status.DISABLED_SYNC:
        return R.drawable.baseline_sync_problem_24;
      case TdlibNotificationManager.Status.PUSH_SERVICE_MISSING:
        return R.drawable.baseline_system_update_24;
      case TdlibNotificationManager.Status.PUSH_SERVICE_ERROR:
        return R.drawable.baseline_bug_report_24;
      case TdlibNotificationManager.Status.ACCOUNT_NOT_SELECTED:
      case TdlibNotificationManager.Status.MISSING_PERMISSION:
      case TdlibNotificationManager.Status.BLOCKED_ALL:
      case TdlibNotificationManager.Status.BLOCKED_CATEGORY:
      case TdlibNotificationManager.Status.BACKGROUND_RESTRICTED:
      case TdlibNotificationManager.Status.INTERNAL_ERROR:
      case TdlibNotificationManager.Status.NOT_BLOCKED:
        break;
    }
    return R.drawable.baseline_notification_important_24;
  }

  private @StringRes int getErrorText (@TdlibNotificationManager.Status int status) {
    switch (status) {
      case TdlibNotificationManager.Status.DISABLED_SYNC:
        return R.string.TurnSyncOnSystem;
      case TdlibNotificationManager.Status.DISABLED_APP_SYNC:
        return R.string.TurnSyncOnApp;
      case TdlibNotificationManager.Status.PUSH_SERVICE_MISSING:
        return R.string.InstallGooglePlayServices;
      case TdlibNotificationManager.Status.INTERNAL_ERROR:
        return R.string.ShareNotificationError;
      case TdlibNotificationManager.Status.PUSH_SERVICE_ERROR:
        return R.string.FirebaseErrorResolve;
      case TdlibNotificationManager.Status.BACKGROUND_RESTRICTED:
        return R.string.CallProblemBackgroundAction;
      case TdlibNotificationManager.Status.ACCOUNT_NOT_SELECTED:
        return R.string.NotificationsAccountTurnOn;
      case TdlibNotificationManager.Status.NOT_BLOCKED:
        return R.string.NotificationsUnblockInSystem;
      case TdlibNotificationManager.Status.MISSING_PERMISSION:
      case TdlibNotificationManager.Status.BLOCKED_ALL:
      case TdlibNotificationManager.Status.BLOCKED_CATEGORY:
        break;
    }
    return R.string.SystemNotificationSettings;
  }

  private @DrawableRes int getCallErrorIcon () {
    if (callProblem == CallProblems.Type.PUSH_UNAVAILABLE) {
      return getErrorIcon(tdlib.notifications().getCallBlockStatus());
    }
    return R.drawable.baseline_call_alert_24;
  }

  private @StringRes int getCallErrorText () {
    if (CallProblems.isOfNotifications(callProblem)) {
      return getErrorText(tdlib.notifications().getCallBlockStatus());
    }
    return CallProblems.getAction(callProblem);
  }

  private CharSequence makeCallErrorDescription () {
    if (CallProblems.isOfNotifications(callProblem)) {
      int guideRes = CallProblems.getNotificationsGuide(tdlib);
      if (guideRes == R.string.CallProblemFirebaseErrorGuide) {
        return Lang.getMarkdownString(this, guideRes, Lang.boldCreator(),
          tdlib.context().getTokenError());
      }
      return Lang.getMarkdownString(this, guideRes);
    }
    CharSequence guide = Lang.getMarkdownString(this, CallProblems.getGuide(callProblem));
    int steps = CallProblems.getGuideSteps(callProblem);
    return steps != 0 ?
      TextUtils.concat(guide, "\n\n", Lang.getMarkdownString(this, steps)) :
      guide;
  }

  private CharSequence makeErrorDescription (@TdlibNotificationManager.Status int status) {
    if (notificationError != NotificationError.GLOBAL) {
      return Lang.getMarkdownString(this,
        status == TdlibNotificationManager.Status.ACCOUNT_NOT_SELECTED ?
          R.string.NotificationsGuideUnselected :
          tdlib.notifications().getBlockedScopesGuide()
      );
    }
    int guideRes = R.string.NotificationsGuideBlockedApp;
    switch (status) {
      case TdlibNotificationManager.Status.MISSING_PERMISSION:
        guideRes = R.string.NotificationsGuidePermission;
        break;
      case TdlibNotificationManager.Status.BLOCKED_ALL:
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          guideRes = R.string.NotificationsGuideBlockedAll;
        }
        break;
      case TdlibNotificationManager.Status.BLOCKED_CATEGORY:
        guideRes = R.string.NotificationsGuideBlockedCategory;
        break;
      case TdlibNotificationManager.Status.BACKGROUND_RESTRICTED:
        guideRes = R.string.NotificationsGuideBackgroundRestricted;
        break;
      case TdlibNotificationManager.Status.DISABLED_SYNC:
        guideRes = R.string.NotificationsGuideSyncGlobalOff;
        break;
      case TdlibNotificationManager.Status.DISABLED_APP_SYNC:
        guideRes = R.string.NotificationsGuideSyncAppOff;
        break;
      case TdlibNotificationManager.Status.PUSH_SERVICE_MISSING:
        guideRes = R.string.NotificationsGuideFirebaseUnavailable;
        break;
      case TdlibNotificationManager.Status.PUSH_SERVICE_ERROR:
        return Lang.getMarkdownString(this, R.string.NotificationsGuideFirebaseError, Lang.boldCreator(), tdlib.context().getTokenError());
      case TdlibNotificationManager.Status.INTERNAL_ERROR: {
        @StringRes int
          specificChatRes = R.string.NotificationsGuideErrorChat,
          commonRes = R.string.NotificationsGuideError;

        TdlibSettingsManager.NotificationProblems problems = tdlib.settings().notificationProblems();
        if (problems != null && !problems.isEmpty()) {
          Set<String> messages = problems.allMessages();
          if (messages.size() == 1) {
            String message = messages.iterator().next();
            if (message.toLowerCase(Locale.ROOT).contains("Limit exceed; cannot create more channels".toLowerCase(Locale.ROOT))) {
              specificChatRes = R.string.NotificationsGuideCategoryLimitErrorChat;
              commonRes = R.string.NotificationsGuideCategoryLimit;
            } else {
              // TODO: add more detailed guides, as they're going to be found.
            }
          }
        }

        long chatId = tdlib.settings().getLastNotificationProblematicChat();
        if (chatId != 0) {
          TdApi.Chat chat = tdlib.chatSync(chatId);
          if (chat != null) {
            return Lang.getMarkdownString(this, specificChatRes, Lang.boldCreator(), tdlib.chatTitle(chat));
          }
        }
        guideRes = commonRes;
        break;
      }
      case TdlibNotificationManager.Status.ACCOUNT_NOT_SELECTED:
      case TdlibNotificationManager.Status.NOT_BLOCKED:
        break;
    }
    CharSequence text = Lang.getMarkdownString(this, guideRes);
    if (guideRes == R.string.NotificationsGuideBlockedCategory) {
      String name = tdlib.accountName();
      if (text instanceof String) {
        return Lang.getStringBold(guideRes, name);
      }
      if (text instanceof SpannableStringBuilder) {
        SpannableStringBuilder spannable = (SpannableStringBuilder) text;
        int i = StringUtils.indexOf(text, "%1$s", 0);
        if (i != -1) {
          spannable.replace(i, i + "%1$s".length(), name);
          spannable.setSpan(Lang.newBoldSpan(Text.needFakeBold(name)), i, i + name.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
          return spannable;
        }
      }
    }
    return text;
  }

  private List<ListItem> newErrorItems () {
    if (callProblem != CallProblems.Type.NONE) {
      errorButton = new ListItem(
        ListItem.TYPE_SETTING,
        R.id.btn_showAdvanced,
        getCallErrorIcon(),
        getCallErrorText()
      ).setTextColorId(ColorId.textNegative);
      errorHint = new ListItem(
        ListItem.TYPE_DESCRIPTION,
        0,
        0,
        makeCallErrorDescription(),
        false
      );
    } else {
      @TdlibNotificationManager.Status int status =
        tdlib.notifications().getNotificationBlockStatus();
      errorButton = new ListItem(
        ListItem.TYPE_SETTING,
        R.id.btn_showAdvanced,
        getErrorIcon(status),
        getErrorText(status)
      ).setTextColorId(ColorId.textNegative);
      errorHint = new ListItem(
        ListItem.TYPE_DESCRIPTION,
        0,
        0,
        makeErrorDescription(status),
        false
      );
    }
    List<ListItem> items = new ArrayList<>();
    items.add(errorButton);
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(errorHint);
    if (specificSection == Section.CALLS) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    }
    return items;
  }

  private void checkCallsInErrorMode () {
    boolean hadErrors = errorBlockItemCount > 0;
    boolean hasErrors = findErrors();
    if (hadErrors == hasErrors) {
      if (hasErrors) {
        updateErrorItems();
      }
      return;
    }
    if (hadErrors) {
      adapter.removeRange(adapter.indexOfView(errorButton), errorBlockItemCount);
      errorButton = errorHint = null;
      errorBlockItemCount = 0;
    } else {
      List<ListItem> itemsToAdd = newErrorItems();
      int index = adapter.indexOfViewById(R.id.btn_calls_vibrate);
      errorBlockItemCount = itemsToAdd.size();
      adapter.getItems().addAll(index, itemsToAdd);
      adapter.notifyItemRangeInserted(index, itemsToAdd.size());
      ((LinearLayoutManager) getRecyclerView().getLayoutManager()).scrollToPositionWithOffset(0, 0);
    }
  }

  private void checkInErrorMode () {
    if (specificSection == Section.CALLS) {
      checkCallsInErrorMode();
      return;
    }
    @NotificationError int oldNotificationError = notificationError;
    boolean hadErrors = errorBlockItemCount > 0;
    boolean hasErrors = findErrors();
    if (notificationError == oldNotificationError) {
      if (hasErrors) {
        setSystemRowRemoved(notificationError == NotificationError.GLOBAL);
        updateErrorItems();
      }
      return;
    }
    saveRecyclerPosition();
    boolean keepHeader = notificationModeHint != null;
    if (hadErrors) {
      int removedCount = hasErrors || keepHeader ? errorBlockItemCount : errorBlockItemCount + 2;
      adapter.removeRange(0, removedCount);
      if (!hasErrors) {
        if (keepHeader) {
          adapter.getItems().get(0).setViewType(ListItem.TYPE_HEADER_PADDED);
          adapter.notifyItemChanged(0);
        }
        applySavedRecyclerPosition(removedCount);
      }
    }
    if (hasErrors) {
      List<ListItem> itemsToAdd = newErrorItems();
      errorBlockItemCount = itemsToAdd.size();
      if (!hadErrors && !keepHeader) {
        itemsToAdd.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.NotificationSettings));
        itemsToAdd.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      }
      adapter.getItems().addAll(0, itemsToAdd);
      adapter.notifyItemRangeInserted(0, itemsToAdd.size());
      if (!hadErrors && keepHeader) {
        final int index = itemsToAdd.size();
        adapter.getItems().get(index).setViewType(ListItem.TYPE_HEADER);
        adapter.notifyItemChanged(index);
      }
      ((LinearLayoutManager) getRecyclerView().getLayoutManager()).scrollToPositionWithOffset(0, 0);
    } else {
      errorButton = errorHint = null;
      errorBlockItemCount = 0;
    }
    setSystemRowRemoved(notificationError == NotificationError.GLOBAL);
  }

  private void updateErrorItems () {
    if (errorButton == null) {
      return;
    }
    CharSequence description;
    @StringRes int text;
    @DrawableRes int icon;
    if (callProblem != CallProblems.Type.NONE) {
      description = makeCallErrorDescription();
      text = getCallErrorText();
      icon = getCallErrorIcon();
    } else {
      @TdlibNotificationManager.Status int status =
        tdlib.notifications().getNotificationBlockStatus();
      description = makeErrorDescription(status);
      text = getErrorText(status);
      icon = getErrorIcon(status);
    }
    if (errorHint.setStringIfChanged(description)) {
      adapter.updateValuedSetting(errorHint);
    }
    boolean update = errorButton.setStringIfChanged(text);
    update = errorButton.setIconRes(icon) || update;
    if (update) {
      adapter.updateValuedSetting(errorButton);
    }
  }

  private void setSystemRowRemoved (boolean isRemoved) {
    if (this.isSystemRowRemoved == isRemoved) {
      return;
    }
    List<ListItem> items = adapter.getItems();
    if (isRemoved) {
      for (int i = items.size() - 1; i > 0; i--) {
        ListItem item = items.get(i);
        if (item.getId() == R.id.btn_showAdvanced && item != errorButton) {
          adapter.removeRange(i - 1, 3);
          this.isSystemRowRemoved = true;
          return;
        }
      }
    } else {
      int index = items.size();
      items.addAll(Arrays.asList(
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_showAdvanced, 0,
          R.string.SystemNotificationSettings),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM)
      ));
      adapter.notifyItemRangeInserted(index, 3);
      this.isSystemRowRemoved = false;
    }
  }

  private boolean findErrors () {
    notificationError = NotificationError.NONE;
    callProblem = CallProblems.Type.NONE;
    if (specificSection == Section.CALLS) {
      callProblem = CallProblems.getOfSettings(tdlib);
      return callProblem != CallProblems.Type.NONE;
    }
    if (!isCommonScreen()) {
      return false;
    }
    TdlibNotificationManager notifications = tdlib.notifications();
    if (notifications.areNotificationsBlockedGlobally()) {
      notificationError = NotificationError.GLOBAL;
    } else if (isAccountNotSelected() ||
      notifications.areNotificationsBlocked(notifications.scopePrivate()) ||
      notifications.areNotificationsBlocked(notifications.scopeGroup()) ||
      notifications.areNotificationsBlocked(notifications.scopeChannel())) {
      notificationError = NotificationError.OTHER;
    }
    return notificationError != NotificationError.NONE;
  }

  private boolean isAccountNotSelected () {
    return tdlib.notifications().getNotificationBlockStatus() ==
      TdlibNotificationManager.Status.ACCOUNT_NOT_SELECTED;
  }

  private void fixNotificationError () {
    TdlibNotificationManager notifications = tdlib.notifications();
    if (isAccountNotSelected()) {
      tdlib.context().setForceEnableNotifications(tdlib.id(), true);
      adapter.updateCheckOptionById(tdlib.id() + 1, true);
      context.getDrawer().checkSettingsClickBait();
      updateNotificationModeHint(true);
      tdlib.context().onUpdateNotifications(null, account -> account.id == tdlib.id());
      checkInErrorMode();
      return;
    }
    TdApi.NotificationSettingsScope blockedScope = notifications.findSingleBlockedScope();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && blockedScope != null) {
      openChannelSettings(blockedScope);
    } else {
      openSystemNotificationSettings();
    }
  }

  private void openSystemNotificationSettings () {
    Intent intent = new Intent();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      intent.setAction(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
      intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.getPackageName());
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      intent.setAction("android.settings.APP_NOTIFICATION_SETTINGS");
      intent.putExtra("app_package", context.getPackageName());
      intent.putExtra("app_uid", context.getApplicationInfo().uid);
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      intent.setAction(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
      intent.addCategory(Intent.CATEGORY_DEFAULT);
      intent.setData(Uri.parse("package:" + context.getPackageName()));
    } else {
      return;
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try {
      context().startActivity(intent);
    } catch (Throwable t) {
      Log.e("Unable to launch system activity", t);
      UI.showToast(R.string.NoAppToOpen, Toast.LENGTH_SHORT);
    }
  }

  private static ArrayList<RingtoneItem> getRingtones (Context context, int type,
    @Nullable String defaultRingtone) {
    ArrayList<RingtoneItem> ringtoneItems = new ArrayList<>();
    Uri defaultRingtoneUri;
    try {
      defaultRingtoneUri = RingtoneManager.getActualDefaultRingtoneUri(context, type);
    } catch (SecurityException e) {
      Log.w("Unable to get the default ringtone", e);
      defaultRingtoneUri = null;
    }
    String customDefaultRingtoneUri = defaultRingtone;
    if (type == RingtoneManager.TYPE_RINGTONE) {
      Uri telegramCall = TdlibNotificationManager.getTelegramCallRingtone();
      if (customDefaultRingtoneUri == null) {
        customDefaultRingtoneUri = telegramCall.toString();
      }
      ringtoneItems.add(new RingtoneItem(-2, Lang.getString(R.string.RingtoneTelegramCall),
        telegramCall, customDefaultRingtoneUri.equals(telegramCall.toString())));
      Uri systemDefault = android.provider.Settings.System.DEFAULT_RINGTONE_URI;
      ringtoneItems.add(new RingtoneItem(-3, Lang.getString(R.string.RingtoneSystemDefault),
        systemDefault, customDefaultRingtoneUri.equals(systemDefault.toString())));
    }

    Cursor cursor = null;
    try {
      RingtoneManager manager = new RingtoneManager(context);

      manager.setType(type);
      cursor = manager.getCursor();
      ringtoneItems.ensureCapacity(cursor.getCount());
      while (cursor.moveToNext()) {
        int id = cursor.getInt(RingtoneManager.ID_COLUMN_INDEX);
        String title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX);
        Uri ringtoneURI = manager.getRingtoneUri(cursor.getPosition());
        if (type == RingtoneManager.TYPE_RINGTONE &&
          TelegramCallRingtone.isTelegramCall(ringtoneURI)) {
          continue;
        }
        if (title != null && !title.isEmpty() && ringtoneURI != null) {
          boolean isDefault = customDefaultRingtoneUri != null ? customDefaultRingtoneUri.equals(ringtoneURI.toString()) : defaultRingtoneUri != null && defaultRingtoneUri.equals(ringtoneURI);
          ringtoneItems.add(new RingtoneItem(id, title, ringtoneURI, isDefault));
        }
      }
    } catch (Throwable t) {
      Log.e(t);
    }

    if (!ringtoneItems.isEmpty()) {
      Collections.sort(ringtoneItems, (o1, o2) -> {
        boolean d1 = o1.isDefault();
        boolean d2 = o2.isDefault();
        return d1 && !d2 ? -1 : !d1 && d2 ? 1 : 0;
      });
      ringtoneItems.add(1, new RingtoneItem(
        -1,
        Lang.getString(
          type == RingtoneManager.TYPE_RINGTONE ? R.string.RingtoneSilent : R.string.SoundDisabled
        ),
        Uri.EMPTY,
        customDefaultRingtoneUri != null && customDefaultRingtoneUri.isEmpty()
      ));
    }

    // Java in a nutshell
    if (cursor != null) { try { cursor.close(); } catch (Throwable ignored) { } }

    return ringtoneItems;
  }

  private TdApi.NotificationSettingsScope getScope (ListItem item) {
    return item != null && item.getData() instanceof TdApi.NotificationSettingsScope ? (TdApi.NotificationSettingsScope) item.getData() : scope;
  }

  private TdApi.NotificationSettingsScope getScope (ListItem item, TdApi.NotificationSettingsScope defaultScope) {
    TdApi.NotificationSettingsScope scope = getScope(item);
    return scope != null ? scope : defaultScope;
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private void openChannelSettings (TdApi.NotificationSettingsScope channelScope) {
    openChannelSettings(tdlib.notifications().getSystemChannelId(channelScope, customChatId));
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private void openChannelSettings (String channelId) {
    Intent intent = new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
    intent.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, channelId);
    intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.getPackageName());
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    context().startActivity(intent);
  }

  private int getSnoozeViewType () {
    int muteFor = tdlib.scopeMuteFor(scope);
    boolean needValue = (muteFor != 0 && !TD.isMutedForever(muteFor)) || (muteFor == 0 && tdlib.notifications().areNotificationsBlocked(scope));
    return needValue ? ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER : ListItem.TYPE_RADIO_SETTING;
  }

  private void checkSnoozeStyle () {
    if (scope != null) {
      int res = tdlib.scopeMuteFor(scope) == 0 ? (tdlib.notifications().areNotificationsBlocked(scope) ? R.string.NotificationsSettingBlocked : R.string.NotificationsSettingOn) : R.string.NotificationsSettingOff;
      if (enabledInfo != null && enabledInfo.setStringIfChanged(res)) {
        adapter.updateValuedSetting(enabledInfo);
      }

      int i = adapter.indexOfViewById(R.id.btn_notifications_snooze);
      if (i != -1) {
        int viewType = getSnoozeViewType();
        if (adapter.getItems().get(i).setViewType(viewType)) {
          adapter.notifyItemChanged(i);
          return;
        }
      }
      adapter.updateValuedSettingById(R.id.btn_notifications_snooze);
    }
  }

  private static final int NOTIFICATION_MODE_ALL = 0;
  private static final int NOTIFICATION_MODE_ACTIVE = 1;
  private static final int NOTIFICATION_MODE_SELECTED = 2;

  private int getNotificationMode () {
    if (Settings.instance().checkNotificationFlag(Settings.NOTIFICATION_FLAG_ONLY_ACTIVE_ACCOUNT))
      return NOTIFICATION_MODE_ACTIVE;
    if (Settings.instance().checkNotificationFlag(Settings.NOTIFICATION_FLAG_ONLY_SELECTED_ACCOUNTS))
      return NOTIFICATION_MODE_SELECTED;
    return NOTIFICATION_MODE_ALL;
  }

  private void updateNotificationModeHint (boolean isUpdate) {
    if (notificationModeHint == null)
      return;
    int mode = getNotificationMode();
    boolean changed;
    switch (mode) {
      case NOTIFICATION_MODE_ALL:
        changed = notificationModeHint.setStringIfChanged(R.string.NotificationsModeAllHint);
        break;
      case NOTIFICATION_MODE_ACTIVE:
        changed = notificationModeHint.setStringIfChanged(Lang.getStringBold(R.string.NotificationsModeActiveHint, tdlib.accountName()));
        break;
      case NOTIFICATION_MODE_SELECTED:
        changed = notificationModeHint.setStringIfChanged(Lang.pluralBold(R.string.NotificationsModeSelectedHint, tdlib.context().getNumberOfAccountsWithEnabledNotifications()));
        break;
      default:
        throw new IllegalArgumentException(Integer.toString(mode));
    }
    if (changed) {
      int position = adapter.indexOfView(notificationModeHint);
      if (position != -1) {
        if (isUpdate) {
          adapter.updateValuedSettingByPosition(position);
        } else {
          adapter.notifyItemChanged(position);
        }
      }
    }
  }

  private static int notificationModeToId (int mode) {
    switch (mode) {
      case NOTIFICATION_MODE_ACTIVE:
        return R.id.btn_notificationMode_active;
      case NOTIFICATION_MODE_SELECTED:
        return R.id.btn_notificationMode_selected;
      case NOTIFICATION_MODE_ALL:
        return R.id.btn_notificationMode_all;
    }
    throw new IllegalArgumentException(Integer.toString(mode));
  }

  private List<TdlibAccount> displayingAccounts;
  private int collapsedAccountsCount;

  private boolean updateNotificationMode (int oldMode, int newMode, boolean updateToggle) {
    if (updateToggle) {
      int oldIndex = adapter.indexOfViewById(notificationModeToId(oldMode));
      int newIndex = adapter.indexOfViewById(notificationModeToId(newMode));
      if (oldIndex != newIndex) {
        adapter.processToggle(null, adapter.getItems().get(newIndex), true);
      }
    }
    if (oldMode != newMode && newMode != -1) {
      switch (newMode) {
        case NOTIFICATION_MODE_ALL: {
          Settings.instance().setNotificationFlag(oldMode == NOTIFICATION_MODE_SELECTED ? Settings.NOTIFICATION_FLAG_ONLY_SELECTED_ACCOUNTS : Settings.NOTIFICATION_FLAG_ONLY_ACTIVE_ACCOUNT, false);
          break;
        }
        case NOTIFICATION_MODE_ACTIVE: {
          Settings.instance().setNotificationFlag(Settings.NOTIFICATION_FLAG_ONLY_ACTIVE_ACCOUNT, true);
          break;
        }
        case NOTIFICATION_MODE_SELECTED: {
          Settings.instance().setNotificationFlag(Settings.NOTIFICATION_FLAG_ONLY_SELECTED_ACCOUNTS, true);
          break;
        }
      }

      updateNotificationModeHint(false);

      boolean hadAccountsList = oldMode == NOTIFICATION_MODE_SELECTED;
      boolean hasAccountsList = newMode == NOTIFICATION_MODE_SELECTED;

      if (hadAccountsList != hasAccountsList) {
        int notificationModeHintPosition = adapter.indexOfView(notificationModeHint);;
        if (notificationModeHintPosition == -1)
          throw new IllegalStateException();
        if (hasAccountsList) {
          List<ListItem> newItems = generateAccountsList();
          adapter.getItems().addAll(notificationModeHintPosition + 1, newItems);
          adapter.notifyItemRangeInserted(notificationModeHintPosition + 1, newItems.size());
        } else if (displayingAccounts != null) {
          adapter.removeRange(notificationModeHintPosition + 1, 1 + (displayingAccounts.size() - collapsedAccountsCount + (collapsedAccountsCount > 0 ? 1 : 0)) * 2);
          displayingAccounts = null;
          collapsedAccountsCount = 0;
        }
        adapter.resetCheckedItems();
      }

      return true;
    }

    return false;
  }

  private List<ListItem> generateAccountsList () {
    displayingAccounts = getDisplayingAccounts();
    collapsedAccountsCount = 0;
    int addedCount = 0;
    List<ListItem> newItems = new ArrayList<>(1 + displayingAccounts.size() * 2);
    for (TdlibAccount account : displayingAccounts) {
      if (newItems.isEmpty()) {
        newItems.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      } else {
        newItems.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      }
      if (addedCount >= 1 && displayingAccounts.size() - addedCount > 1 && (!account.forceEnableNotifications() || addedCount >= MAXIMUM_DISPLAY_ACCOUNTS_NUM)) {
        collapsedAccountsCount = displayingAccounts.size() - addedCount;
        newItems.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_showMore, R.drawable.baseline_direction_arrow_down_24, Lang.pluralBold(account.forceEnableNotifications() ? R.string.NotificationsModeSelectedMore : R.string.NotificationsModeSelectedMoreMuted, collapsedAccountsCount), false));
        break;
      } else {
        newItems.add(newAccountItem(account));
      }
      addedCount++;
    }
    newItems.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    return newItems;
  }

  private static final int MAXIMUM_DISPLAY_ACCOUNTS_NUM = 3;

  private List<TdlibAccount> getDisplayingAccounts () {
    List<TdlibAccount> accounts = tdlib.context().accountsQueue();
    Collections.sort(accounts, (a, b) -> {
      int currentAccountId = tdlib.context().preferredAccountId();
      return (a.id == currentAccountId) != (b.id == currentAccountId) ? Boolean.compare((b.id == currentAccountId), (a.id == currentAccountId)) :
      a.forceEnableNotifications() != b.forceEnableNotifications() ? Boolean.compare(b.forceEnableNotifications(), a.forceEnableNotifications()) :
      0;
    });
    return accounts;
  }

  private ListItem newAccountItem (TdlibAccount account) {
    CharSequence name = Emoji.instance().replaceEmoji(account.getLongName());
    return new ListItem(
      ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR,
      account.id + 1, 0,
      account.id == tdlib.id() ? Lang.getCharSequence(R.string.CurrentAccount, name) : name,
      account.id + 1,
      account.forceEnableNotifications()
    ).setData(account)
     .setLongValue(account.getKnownUserId());
  }

  private TdApi.ArchiveChatListSettings archiveChatListSettings;

  private DoubleHeaderView headerCell;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    if (customChatId != 0) {
      DoubleHeaderView headerCell = new DoubleHeaderView(context);
      headerCell.setThemedTextColor(this);
      headerCell.initWithMargin(Screen.dp(49f), true);
      headerCell.setTitle(getName());
      headerCell.setSubtitle(tdlib.chatTitle(customChatId));
      this.headerCell = headerCell;
    }
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        @ColorId int dataColorId = ColorId.NONE;
        boolean hasCallProblem = hasCallProblem(item.getId());
        if (item.getViewType() == ListItem.TYPE_SETTING) {
          boolean isProblem = item.getId() == R.id.btn_showAdvanced ||
            item.getId() == R.id.btn_calls_acceptOnDevice;
          view.setIconColorId(isProblem ? ColorId.iconNegative : ColorId.NONE);
          view.setDrawModifier(hasCallProblem ? callChannelProblemModifier : null);
        } else if (item.getViewType() == ListItem.TYPE_VALUED_SETTING) {
          view.setIconColorId(hasCallProblem ? ColorId.iconNegative : ColorId.NONE);
        }
        final int itemId = item.getId();
        if (itemId == R.id.btn_passcode) {
          view.setData(Passcode.instance().getModeName());
          return;
        }
        if (itemId == R.id.btn_passcodeCalls) {
          boolean hasPasscode = Passcode.instance().isEnabled();
          view.setIgnoreEnabled(true);
          view.setVisuallyEnabled(hasPasscode, isUpdate);
          view.getToggler().setRadioEnabled(
            hasPasscode && Passcode.instance().requireForIncomingCalls(),
            isUpdate
          );
          return;
        }
        if (itemId == R.id.btn_notifications_preview) {
          view.getToggler().setRadioEnabled(tdlib.notifications().defaultShowPreview(getScope(item)), isUpdate);
        } else if (itemId == R.id.btn_notifications_contentPreview) {
          view.getToggler().setRadioEnabled(tdlib.notifications().isContentPreviewEnabled(getScope(item)), isUpdate);
        } else if (itemId == R.id.btn_notifications_includeDismissed) {
          view.getToggler().setRadioEnabled(Settings.instance().checkNotificationFlag(item.getIntValue()), isUpdate);
        } else if (itemId == R.id.btn_notifications_snooze) {
          TdApi.NotificationSettingsScope scope = getScope(item);
          TdApi.ScopeNotificationSettings settings = tdlib.notifications().getScopeNotificationSettings(scope);

          TogglerView togglerView = view.getToggler();
          if (togglerView != null) {
            togglerView.setRadioEnabled(settings == null || settings.muteFor == 0, isUpdate);
          }
          if (SettingsNotificationController.this.scope == null || item.getViewType() == ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER) {
            tdlib.ui().setValueForSetting(view, scope, SettingsNotificationController.this.scope == null);
          }
        } else if (itemId == R.id.btn_hideSecretChats) {
          view.getToggler().setRadioEnabled(!Settings.instance().needHideSecretChats(), isUpdate);
        } else if (itemId == R.id.btn_notifications_priorityOrImportance) {
          TdApi.NotificationSettingsScope scope = getScope(item);
          int priorityOrImportance = tdlib.notifications().getDefaultPriorityOrImportance(scope);
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            boolean hasSound = tdlib.notifications().isDefaultSoundEnabled(scope);
            boolean hasVibration = tdlib.notifications().isDefaultVibrateModeEnabled(scope);
            view.setData(TdlibUi.getPriorityOrImportanceString(priorityOrImportance, hasSound, hasVibration));
            view.setDataColorId(priorityOrImportance == NotificationManager.IMPORTANCE_NONE ? ColorId.textNegative : 0);
          } else {
            view.setData(TdlibUi.getPriorityOrImportanceString(priorityOrImportance, true, true));
          }
        } else if (itemId == R.id.btn_customChat_priorityOrImportance) {
          int priorityOrImportance = tdlib.notifications().getCustomPriorityOrImportance(customChatId, TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET);
          int defaultPriorityOrImportance = tdlib.notifications().getDefaultPriorityOrImportance(tdlib.notifications().scope(customChatId));
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            boolean hasSound = tdlib.notifications().isSoundEnabled(customChatId);
            boolean hasVibration = tdlib.notifications().isVibrateModeEnabled(customChatId);
            boolean isBlockedDefault = priorityOrImportance == TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET && tdlib.notifications().areNotificationsBlocked(tdlib.notifications().scope(customChatId));
            boolean isBlocked = priorityOrImportance == NotificationManager.IMPORTANCE_NONE || isBlockedDefault;
            if (isBlockedDefault) {
              view.setData(Lang.getString(R.string.IsDefault, Lang.getString(R.string.NotificationImportanceNone)));
            } else {
              view.setData(priorityOrImportance == defaultPriorityOrImportance ? R.string.Default : TdlibUi.getPriorityOrImportanceString(priorityOrImportance, hasSound, hasVibration));
            }
            view.setDataColorId(isBlocked ? ColorId.textNegative : 0);
          } else {
            view.setData(priorityOrImportance == defaultPriorityOrImportance ? R.string.Default : TdlibUi.getPriorityOrImportanceString(priorityOrImportance, true, true));
          }
          /*case R.id.btn_appBadge:
            view.getToggler().setRadioEnabled(Settings.instance().needBadgeCounter(), isUpdate);
            break;*/
        } else if (itemId == R.id.btn_appBadgeCountMessages || itemId == R.id.btn_appBadgeCountMuted || itemId == R.id.btn_appBadgeCountArchive) {
          view.getToggler().setRadioEnabled((Settings.instance().getBadgeFlags() & item.getIntValue()) != 0, isUpdate);
        } else if (itemId == R.id.btn_customChat_preview) {
          view.getToggler().setRadioEnabled(tdlib.notifications().isShowPreviewEnabled(customChatId, false), isUpdate);
          if (!ChatId.isSecret(customChatId)) {
            TdApi.ChatNotificationSettings settings = tdlib.chatSettings(customChatId);
            boolean defaultShowPreview = tdlib.notifications().defaultShowPreview(customChatId);
            boolean showPreview = settings == null || settings.useDefaultShowPreview ? defaultShowPreview : settings.showPreview;
            String info = Lang.getString(settings == null || settings.useDefaultShowPreview ? R.string.MessagePreviewDefault : showPreview ? R.string.MessagePreviewEnabled : R.string.MessagePreviewDisabled);
            view.setData(info);
          }
        } else if (itemId == R.id.btn_calls_vibrate && hasCallVibrateToggle()) {
          int mode = tdlib.notifications().getCallVibrateMode();
          view.getToggler().setRadioEnabled(isCallVibrateOn(itemId, mode), isUpdate);
        } else if (itemId == R.id.btn_notifications_vibrate || itemId == R.id.btn_calls_vibrate || itemId == R.id.btn_customChat_vibrate || itemId == R.id.btn_customChat_calls_vibrate) {
          final int mode;
          final boolean onlyIfSilent;

          if (itemId == R.id.btn_notifications_vibrate) {
            TdApi.NotificationSettingsScope scope = getScope(item);
            mode = tdlib.notifications().getDefaultVibrateMode(scope);
            onlyIfSilent = tdlib.notifications().getDefaultVibrateOnlyIfSilent(scope);
          } else if (itemId == R.id.btn_calls_vibrate) {
            mode = tdlib.notifications().getCallVibrateMode();
            onlyIfSilent = tdlib.notifications().getCallVibrateOnlyIfSilent();
          } else if (itemId == R.id.btn_customChat_vibrate) {
            mode = tdlib.notifications().getCustomVibrateMode(customChatId, TdlibNotificationManager.VIBRATE_MODE_DEFAULT);
            onlyIfSilent = mode != TdlibNotificationManager.VIBRATE_MODE_DEFAULT && tdlib.notifications().getCustomVibrateOnlyIfSilent(customChatId);
          } else if (itemId == R.id.btn_customChat_calls_vibrate) {
            mode = tdlib.notifications().getCustomCallVibrateModeForChat(callChatId);
            onlyIfSilent = mode != TdlibNotificationManager.VIBRATE_MODE_DEFAULT && tdlib.notifications().getCustomCallVibrateOnlyIfSilentForChat(callChatId);
          } else {
            throw new RuntimeException();
          }

          switch (isRingtone(itemId) ? getCallVibrateChoice(itemId, mode) : mode) {
            case TdlibNotificationManager.VIBRATE_MODE_DISABLED: {
              view.setData(R.string.VibrateDisabled);
              break;
            }
            case TdlibNotificationManager.VIBRATE_MODE_ENABLED: {
              view.setData(R.string.VibrateEnabled);
              break;
            }
            case TdlibNotificationManager.VIBRATE_MODE_LONG: {
              if (onlyIfSilent) {
                view.setData(Lang.getString(R.string.XOnlyIfSilent, Lang.getString(R.string.Long)));
              } else {
                view.setData(R.string.Long);
              }
              break;
            }
            case TdlibNotificationManager.VIBRATE_MODE_SHORT: {
              if (onlyIfSilent) {
                view.setData(Lang.getString(R.string.XOnlyIfSilent, Lang.getString(R.string.DoubleShort)));
              } else {
                view.setData(R.string.DoubleShort);
              }
              break;
            }
            case TdlibNotificationManager.VIBRATE_MODE_DEFAULT: {
              if (onlyIfSilent) {
                view.setData(Lang.getString(R.string.XButOnlyIfSilent, Lang.getString(R.string.Default)));
              } else {
                view.setData(R.string.Default);
              }
              break;
            }
          }
          if (itemId == R.id.btn_customChat_calls_vibrate && hasCallVibrateToggle()) {
            view.getToggler().setRadioEnabled(isCallVibrateOn(itemId, mode), isUpdate);
          }
        } else if (itemId == R.id.btn_notifications_led || itemId == R.id.btn_customChat_led) {
          final int id = view.getId();
          final int color;
          if (id == R.id.btn_notifications_led) {
            color = tdlib.notifications().getDefaultLedColor(getScope(item));
          } else if (id == R.id.btn_customChat_led) {
            color = tdlib.notifications().getCustomLedColor(customChatId, TdlibNotificationManager.LED_COLOR_UNSET);
            if (color == TdlibNotificationManager.LED_COLOR_UNSET || color == tdlib.notifications().getDefaultLedColor(tdlib.notifications().scope(customChatId))) {
              view.setColorDataId(ColorId.NONE);
              view.setData(R.string.LedDefault);
              return;
            }
          } else {
            throw new UnsupportedOperationException();
          }
          int i = color != TdlibNotificationManager.LED_COLOR_UNSET ? ArrayUtils.indexOf(TdlibNotificationManager.LED_COLORS, color) : -1;
          dataColorId = i != -1 ? TdlibNotificationManager.LED_COLORS_IDS[i] : ColorId.NONE;
          view.setData(i != -1 ? TdlibNotificationManager.LED_COLORS_STRINGS[i] : R.string.LedDisabled);
        } else if (itemId == R.id.btn_notifications_sound || itemId == R.id.btn_calls_ringtone ||
          itemId == R.id.btn_customChat_sound || itemId == R.id.btn_customChat_calls_ringtone) {
          String sound;
          if (itemId == R.id.btn_notifications_sound) {
            sound = tdlib.notifications().getDefaultSoundName(getScope(item));
          } else if (itemId == R.id.btn_calls_ringtone) {
            sound = tdlib.notifications().getCallRingtoneName();
            if (sound == null) {
              sound = Lang.getString(R.string.RingtoneTelegramCall);
            }
          } else if (itemId == R.id.btn_customChat_sound) {
            String customSound = tdlib.notifications().getCustomSound(customChatId, null);
            if (customSound != null && customSound.equals(tdlib.notifications().getDefaultSound(tdlib.notifications().scope(customChatId)))) {
              sound = customSound.isEmpty() ? Lang.getString(R.string.IsDefault, Lang.lowercase(Lang.getString(R.string.SoundDisabled))) : null;
            } else {
              sound = tdlib.notifications().getCustomSoundName(customChatId);
            }
          } else if (itemId == R.id.btn_customChat_calls_ringtone) {
            String customRingtone = tdlib.notifications().getCustomCallRingtone(callChatId);
            if (customRingtone != null &&
              tdlib.notifications().getSavedCustomCallRingtone(callChatId) == null &&
              customRingtone.equals(tdlib.notifications().getCallRingtone())) {
              String silent = Lang.lowercase(Lang.getString(R.string.RingtoneSilent));
              sound = customRingtone.isEmpty() ?
                Lang.getString(R.string.IsDefault, silent) :
                null;
            } else {
              sound = tdlib.notifications().getCustomCallRingtoneName(callChatId);
            }
          } else {
            throw new UnsupportedOperationException();
          }
          if (sound != null) {
            view.setData(sound.isEmpty() ?
              Lang.getString(
                isRingtone(item.getId()) ? R.string.RingtoneSilent : R.string.SoundDisabled
              ) :
              sound);
          } else {
            view.setData(R.string.Default);
          }
        } else if (itemId == R.id.btn_foregroundSync) {
          boolean value = Settings.instance().getNewSetting(Settings.SETTING_FLAG_FOREGROUND_SERVICE_ENABLED);
          view.getToggler().setRadioEnabled(value, isUpdate);
        } else if (itemId == R.id.btn_inApp_chatSounds) {
          view.getToggler().setRadioEnabled(tdlib.notifications().areInAppChatSoundsEnabled(), isUpdate);
        } else if (itemId == R.id.btn_customChat_pinnedMessages) {
          view.getToggler().setRadioEnabled(!tdlib.notifications().arePinnedMessagesDisabled(customChatId), isUpdate);
          TdApi.ChatNotificationSettings settings = tdlib.chatSettings(customChatId);
          boolean defaultDisablePinned = tdlib.notifications().defaultDisablePinnedMessages(customChatId);
          boolean useDefault = settings == null || settings.useDefaultDisablePinnedMessageNotifications;
          boolean disablePinned = useDefault ? defaultDisablePinned : settings.disablePinnedMessageNotifications;
          String info = Lang.getString(useDefault ? R.string.PinnedDefault : disablePinned ? R.string.PinnedDisabled : R.string.PinnedEnabled);
          view.setData(info);
        } else if (itemId == R.id.btn_mergeCategories) {
          view.getToggler().setRadioEnabled(!Settings.instance().needSplitNotificationCategories(), isUpdate);
        } else if (itemId == R.id.btn_customChat_mentions) {
          view.getToggler().setRadioEnabled(!tdlib.notifications().areMentionsDisabled(customChatId), isUpdate);
          TdApi.ChatNotificationSettings settings = tdlib.chatSettings(customChatId);
          boolean defaultDisableMentions = tdlib.notifications().defaultDisableMentions(customChatId);
          boolean useDefault = settings == null || settings.useDefaultDisableMentionNotifications;
          boolean disableMentions = useDefault ? defaultDisableMentions : settings.disableMentionNotifications;
          String info = Lang.getString(useDefault ? R.string.MentionsDefault : disableMentions ? R.string.MentionsDisabled : R.string.MentionsEnabled);
          view.setData(info);
        } else if (itemId == R.id.btn_events_mentions) {
          view.getToggler().setRadioEnabled(!tdlib.notifications().defaultDisableMentions(getScope(item, tdlib.notifications().scopeGroup())), isUpdate);
        } else if (itemId == R.id.btn_events_pinnedMessages) {
          view.getToggler().setRadioEnabled(!tdlib.notifications().defaultDisablePinnedMessages(getScope(item, tdlib.notifications().scopeGroup())), isUpdate);
        } else if (itemId == R.id.btn_events_contactJoined) {
          view.getToggler().setRadioEnabled(!tdlib.disableContactRegisteredNotifications(false), isUpdate);
        } else if (itemId == R.id.btn_events_sentScheduled) {
          view.getToggler().setRadioEnabled(!tdlib.areSentScheduledMessageNotificationsDisabled(), isUpdate);
        } else if (itemId == R.id.btn_silenceNonContacts) {
          view.getToggler().setRadioEnabled(tdlib.settings().needMuteNonContacts(), isUpdate);
        } else if (itemId == R.id.btn_archiveMuteNonContacts) {
          view.getToggler().setRadioEnabled(archiveChatListSettings != null && archiveChatListSettings.archiveAndMuteNewChatsFromUnknownUsers, isUpdate);
        } else if (itemId == R.id.btn_repeatNotifications) {
          int minutes = tdlib.notifications().getRepeatNotificationMinutes();
          if (minutes == 0) {
            view.setData(R.string.RepeatNotificationsDisabled);
          } else if (minutes >= 60) {
            minutes /= 60;
            view.setData(Lang.plural(R.string.xHours, minutes));
          } else {
            view.setData(Lang.plural(R.string.xMinutes, minutes));
          }
        }
        view.setColorDataId(dataColorId);
      }
    };
    adapter.setOnLongClickListener(this);

    ArrayList<ListItem> items = new ArrayList<>();
    boolean hasOptions = false;

    if (specificSection != Section.DEFAULT) {
      switch (specificSection) {
        case Section.APP_BADGE:
          addBadgeCounterItems(items);
          break;
        case Section.CALLS:
          if (findErrors()) {
            items.addAll(newErrorItems());
            errorBlockItemCount = items.size();
          }
          addCallItems(items);
          break;
        case Section.DEFAULT:
        default:
          throw new IllegalStateException(Integer.toString(specificSection));
      }
    } else if (customChatId != 0) {
      if (hasVibrateAndSound = needVibrateAndSoundSettings()) {
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_customChat_vibrate, 0, R.string.Vibrate));
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_customChat_sound, 0, R.string.Sound));
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      }
      items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_customChat_priorityOrImportance, 0, Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? R.string.NotificationImportance : R.string.NotificationsPriority));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_customChat_led, 0, R.string.NotificationsLed));
      if (Config.SECRET_PREVIEWS_AVAILABLE || !ChatId.isSecret(customChatId)) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ChatId.isSecret(customChatId) ? ListItem.TYPE_RADIO_SETTING : ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_customChat_preview, 0, R.string.MessagePreview));
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && (customHasMore = tdlib.notifications().hasCustomChatSettings(customChatId))) {
        customHasMore = true;
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_customChat_channel, 0, R.string.NotificationChannelMore));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

      if (callChatId != 0) {
        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.VoiceCalls));
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(
          hasCallVibrateToggle() ?
            ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER :
            ListItem.TYPE_VALUED_SETTING_COMPACT,
          R.id.btn_customChat_calls_vibrate,
          0,
          R.string.Vibrate
        ));
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_customChat_calls_ringtone, 0, R.string.Ringtone));
        callHasMore = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
          tdlib.notifications().hasCustomCallSettings(callChatId);
        if (callHasMore) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(newCallChannelItem());
        }
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      }

      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getString(R.string.CustomNotificationsHint), false));

      boolean isChannel = tdlib.isChannel(customChatId);
      boolean canDisablePinned = tdlib.canDisablePinnedMessageNotifications(customChatId);
      if (isChannel && canDisablePinned) {
        canDisablePinned = tdlib.notifications().arePinnedMessagesDisabled(customChatId); // This is needed, because in beta version it was possible for a while
      }
      boolean canDisableMentions = tdlib.canDisableMentions(customChatId);
      if (canDisablePinned || canDisableMentions) {
        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Prioritize));
      }
      if (canDisableMentions) {
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_customChat_mentions, 0, R.string.Mentions));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(mentionsInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, !tdlib.notifications().areMentionsDisabled(customChatId) ? R.string.MentionsOff : R.string.MentionsOn));
      }
      if (canDisablePinned) {
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_customChat_pinnedMessages, 0, R.string.PinnedMessages));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(pinnedMessagesInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, !tdlib.notifications().arePinnedMessagesDisabled(customChatId) ? R.string.PinnedMessagesOff : R.string.PinnedMessagesOn));
      }
    } else {
      if (scope != null) {
        items.add(new ListItem(getSnoozeViewType(), R.id.btn_notifications_snooze, 0, R.string.NotificationsSetting));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(enabledInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, tdlib.scopeMuteFor(scope) == 0 ? R.string.NotificationsSettingOn : R.string.NotificationsSettingOff));

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_notifications_preview, 0, R.string.MessagePreview));
        if (Config.NEED_NOTIFICATION_CONTENT_PREVIEW && tdlib.notifications().defaultShowPreview(scope)) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_notifications_contentPreview, 0, R.string.MessageContentPreview));
        }
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        if (hasVibrateAndSound = needVibrateAndSoundSettings()) {
          items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_vibrate, 0, R.string.Vibrate));
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_sound, 0, R.string.Sound));
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        }
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_led, 0, R.string.NotificationsLed));
        if (hasPrioritySetting = needPriorityOrImportanceSetting()) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(newPrioritySetting());
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_notifications_channel, 0, R.string.NotificationChannelMore));
        }
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

        int descRes, includeFlag;
        switch (scope.getConstructor()) {
          case TdApi.NotificationSettingsScopePrivateChats.CONSTRUCTOR:
            descRes = R.string.NotificationsPrivateInfo;
            includeFlag = Settings.NOTIFICATION_FLAG_INCLUDE_PRIVATE;
            break;
          case TdApi.NotificationSettingsScopeGroupChats.CONSTRUCTOR:
            descRes = R.string.NotificationsGroupInfo;
            includeFlag = Settings.NOTIFICATION_FLAG_INCLUDE_GROUPS;
            break;
          case TdApi.NotificationSettingsScopeChannelChats.CONSTRUCTOR:
            descRes = R.string.NotificationsChannelInfo;
            includeFlag = Settings.NOTIFICATION_FLAG_INCLUDE_CHANNELS;
            break;
          default:
            throw new RuntimeException();
        }
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, descRes));

        switch (scope.getConstructor()) {
          case TdApi.NotificationSettingsScopePrivateChats.CONSTRUCTOR: {
            items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
            items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_hideSecretChats, 0, R.string.ShowSecret));
            items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
            items.add(secretInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Settings.instance().needHideSecretChats() ? R.string.ShowSecretOff : R.string.ShowSecretOn));
            break;
          }
          case TdApi.NotificationSettingsScopeGroupChats.CONSTRUCTOR: {
            // items.add(new SettingItem(SettingItem.TYPE_HEADER, 0, 0, R.string.Prioritize));
            items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
            items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_events_mentions, 0, R.string.Mentions).setData(tdlib.notifications().scopeGroup()));
            items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
            items.add(mentionsInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, !tdlib.notifications().defaultDisableMentions(tdlib.notifications().scopeGroup()) ? R.string.MentionsOff : R.string.MentionsOn));

            items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
            items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_events_pinnedMessages, 0, R.string.PinnedMessages).setData(tdlib.notifications().scopeGroup()));
            items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
            items.add(pinnedMessagesInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, !tdlib.notifications().defaultDisablePinnedMessages(tdlib.notifications().scopeGroup()) ? R.string.PinnedMessagesOff : R.string.PinnedMessagesOn));
            // items.add(new SettingItem(SettingItem.TYPE_HEADER, 0, 0, R.string.NotificationAdvanced));
            break;
          }
          case TdApi.NotificationSettingsScopeChannelChats.CONSTRUCTOR:
            break;
          default:
            Td.assertNotificationSettingsScope_edff9c28();
            throw Td.unsupported(scope);
        }

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_notifications_includeDismissed, 0, R.string.IncludeDismissed).setIntValue(includeFlag));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(dismissedHint = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Settings.instance().checkNotificationFlag(includeFlag) ? R.string.IncludeDismissedHintOff : R.string.IncludeDismissedHintOn));
      } else {
        if (findErrors()) {
          items.addAll(newErrorItems());
          errorBlockItemCount = items.size();
        }

        final int notificationMode = getNotificationMode();
        if (notificationMode == NOTIFICATION_MODE_SELECTED || tdlib.context().isMultiUser()) {
          hasOptions = true;

          items.add(new ListItem(items.isEmpty() ? ListItem.TYPE_HEADER_PADDED : ListItem.TYPE_HEADER, 0, 0, R.string.NotificationsMode));
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          items.add(new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_notificationMode_all, 0, R.string.NotificationsModeAll, R.id.btn_notificationMode, notificationMode == NOTIFICATION_MODE_ALL));
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_notificationMode_active, 0, R.string.NotificationsModeActive, R.id.btn_notificationMode, notificationMode == NOTIFICATION_MODE_ACTIVE));
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_notificationMode_selected, 0, R.string.NotificationsModeSelected, R.id.btn_notificationMode, notificationMode == NOTIFICATION_MODE_SELECTED));
          items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

          switch (notificationMode) {
            case NOTIFICATION_MODE_ALL: {
              items.add(notificationModeHint = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NotificationsModeAllHint));
              break;
            }
            case NOTIFICATION_MODE_ACTIVE: {
              items.add(notificationModeHint = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getStringBold(R.string.NotificationsModeActiveHint, tdlib.accountName()), false));
              break;
            }
            case NOTIFICATION_MODE_SELECTED: {
              items.add(notificationModeHint = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.pluralBold(R.string.NotificationsModeSelectedHint, tdlib.context().getNumberOfAccountsWithEnabledNotifications()), false));
              break;
            }
          }

          if (notificationMode == NOTIFICATION_MODE_SELECTED) {
            items.addAll(generateAccountsList());
          }
        }

        if (!items.isEmpty()) {
          items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.NotificationSettings));
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        }
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_snooze, R.drawable.baseline_person_24, R.string.PrivateChats).setData(tdlib.notifications().scopePrivate()));
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_snooze, R.drawable.baseline_group_24, R.string.Groups).setData(tdlib.notifications().scopeGroup()));
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_notifications_snooze, R.drawable.baseline_bullhorn_24, R.string.Channels).setData(tdlib.notifications().scopeChannel()));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

        if (!Config.FOREGROUND_SYNC_ALWAYS_ENABLED) {
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_foregroundSync, 0, R.string.ForegroundSync));
          items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
          items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getMarkdownString(this, R.string.ForegroundSyncDesc)));
        }

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_archiveSettings, 0, R.string.ArchiveSettings));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.ArchiveSettingsDesc));

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_inApp_chatSounds, 0, R.string.InChatSound));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.InChatSoundInfo));

        // items.add(new SettingItem(SettingItem.TYPE_SEPARATOR_FULL));
        // items.add(new SettingItem(SettingItem.TYPE_SETTING, R.id.btn_resetNotifications, 0, R.string.ResetNotifications).setTextColorId(ColorId.textNegative));
        // items.add(new SettingItem(SettingItem.TYPE_DESCRIPTION, 0, 0, R.string.UndoAllCustom));
      }

      if (scope == null) {
        // items.add(new SettingItem(SettingItem.TYPE_HEADER, 0, 0, R.string.Events));

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_events_contactJoined, 0, R.string.EventNewContact2));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.EventNewContactInfo));

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_events_sentScheduled, 0, R.string.EventScheduledMessage));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.EventScheduledMessageDesc));

        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.UnknownChats));

        if (tdlib.autoArchiveAvailable()) {
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_archiveMuteNonContacts, 0, R.string.ArchiveNonContacts));
          items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
          items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.ArchiveNonContactsInfo));
          tdlib.send(new TdApi.GetArchiveChatListSettings(), (archiveSettings, error) -> runOnUiThreadOptional(() -> {
            if (archiveSettings != null) {
              this.archiveChatListSettings = archiveSettings;
              adapter.updateValuedSettingById(R.id.btn_archiveMuteNonContacts);
            }
          }));
        }

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_silenceNonContacts, 0, R.string.MuteNonContacts));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.MuteNonContactsInfo));

        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.BadgeCounter));
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        addBadgeCounterItems(items);

        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.NotificationAdvanced));
        boolean split = Settings.instance().needSplitNotificationCategories();
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_mergeCategories, 0, R.string.NotificationMerge));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(mergeInfo = new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, split ? R.string.NotificationMergeOn : R.string.NotificationMergeOff));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
          if (notificationError != NotificationError.GLOBAL) {
            items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
            items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_showAdvanced, 0, R.string.SystemNotificationSettings));
            items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
          } else {
            isSystemRowRemoved = true;
          }
        }
      }
    }

    adapter.setItems(items, hasOptions);
    recyclerView.setAdapter(adapter);
    checkCallsForDevice(true);

    tdlib.listeners().subscribeToSettingsUpdates(this);
    tdlib.settings().addNotificationProblemAvailabilityChangeListener(this);
    tdlib.context().global().addTokenStateListener(this);
    tdlib.context().global().addCallProblemsListener(this);
    if (customChatId != 0) {
      tdlib.listeners().subscribeToChatUpdates(customChatId, this);
    }

    if (isCommonScreen()) {
      tdlib.listeners().addOptionsListener(this);
      tdlib.disableContactRegisteredNotifications(true);
    }
  }

  private final DrawModifier callChannelProblemModifier =
    new EndIconModifier(R.drawable.baseline_error_24, ColorId.iconNegative);

  private boolean areCallsOffForDevice;
  private long currentSessionId;
  private int sessionsRequestId;
  private boolean wasFocused, isAcceptingCallsOnDevice;

  private void checkCallsForDevice (boolean allowCached) {
    if (specificSection != Section.CALLS) {
      return;
    }
    int requestId = ++sessionsRequestId;
    tdlib.getSessions(allowCached, sessions -> runOnUiThreadOptional(() -> {
      TdApi.Session session = sessions != null ? sessions.currentSession : null;
      if (session != null && requestId == sessionsRequestId) {
        setCallsOffForDevice(session.id, !session.canAcceptCalls);
      }
      executeScheduledAnimation();
    }));
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return specificSection == Section.CALLS && currentSessionId == 0 && !wasFocused;
  }

  @Override
  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    return 400l;
  }

  private void setCallsOffForDevice (long sessionId, boolean areCallsOff) {
    this.currentSessionId = sessionId;
    if (this.areCallsOffForDevice == areCallsOff || adapter == null) {
      return;
    }
    this.areCallsOffForDevice = areCallsOff;
    if (areCallsOff) {
      List<ListItem> hintItems = Arrays.asList(
        new ListItem(
          ListItem.TYPE_SETTING,
          R.id.btn_calls_acceptOnDevice,
          R.drawable.baseline_call_24,
          R.string.CallsOffForDeviceAction
        ).setTextColorId(ColorId.textNegative),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.CallsOffForDevice),
        new ListItem(ListItem.TYPE_SHADOW_TOP)
      );
      adapter.getItems().addAll(0, hintItems);
      adapter.notifyItemRangeInserted(0, hintItems.size());
      ((LinearLayoutManager) getRecyclerView().getLayoutManager()).scrollToPositionWithOffset(0, 0);
    } else {
      adapter.removeRange(0, 4);
    }
  }

  private void acceptCallsOnDevice () {
    if (isAcceptingCallsOnDevice) {
      return;
    }
    isAcceptingCallsOnDevice = true;
    long sessionId = currentSessionId;
    int requestId = ++sessionsRequestId;
    tdlib.send(new TdApi.ToggleSessionCanAcceptCalls(sessionId, true), (ok, error) -> {
      if (error == null) {
        tdlib.onSessionCanAcceptCallsChanged(sessionId, true);
        UI.showToast(R.string.CallsAllowedForDevice, Toast.LENGTH_SHORT);
      }
      runOnUiThreadOptional(() -> {
        isAcceptingCallsOnDevice = false;
        if (error != null) {
          UI.showError(error);
        } else if (requestId == sessionsRequestId) {
          setCallsOffForDevice(sessionId, false);
        }
      });
    });
  }

  private boolean hasCallProblem (int itemId) {
    if (itemId == R.id.btn_fullScreenAlerts) {
      return CallProblems.isFullScreenIntentDenied(tdlib);
    }
    if (itemId == R.id.btn_calls_channel) {
      return !tdlib.notifications().canCallChannelRing(0);
    }
    if (itemId == R.id.btn_customChat_calls_channel) {
      return !tdlib.notifications().canCallChannelRing(callChatId);
    }
    return false;
  }

  private static ListItem newCallChannelItem () {
    return new ListItem(
      ListItem.TYPE_SETTING,
      R.id.btn_customChat_calls_channel,
      0,
      R.string.NotificationChannelMore
    );
  }

  private void addCallItems (List<ListItem> items) {
    items.add(new ListItem(
      hasCallVibrateToggle() ? ListItem.TYPE_RADIO_SETTING : ListItem.TYPE_VALUED_SETTING,
      R.id.btn_calls_vibrate,
      0,
      R.string.Vibrate
    ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(
      ListItem.TYPE_VALUED_SETTING,
      R.id.btn_calls_ringtone,
      0,
      R.string.Ringtone
    ));
    if (isFullScreenAlertsShown()) {
      addFullScreenAlerts(items);
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(
        ListItem.TYPE_SETTING,
        R.id.btn_calls_channel,
        0,
        R.string.NotificationChannelMore
      ));
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.CallRingtoneUserHint));

    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(
      ListItem.TYPE_VALUED_SETTING_COMPACT,
      R.id.btn_passcode,
      0,
      R.string.PasscodeTitle
    ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(
      ListItem.TYPE_RADIO_SETTING,
      R.id.btn_passcodeCalls,
      0,
      R.string.PasscodeRequireForCalls
    ));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.PasscodeRequireForCallsInfo));

    if (tdlib.notifications().hasNonDefaultCallSettings()) {
      addCallSettingsReset(items);
    }
  }

  private static void addCallSettingsReset (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_resetCallSettings, 0,
      R.string.CallSettingsReset).setTextColorId(ColorId.textNegative));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
  }

  private boolean isFullScreenAlertsShown () {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
      CallProblems.isFullScreenIntentDenied(tdlib);
  }

  private static void addFullScreenAlerts (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    // By the name of the page of the system
    items.add(new ListItem(
      ListItem.TYPE_SETTING,
      R.id.btn_fullScreenAlerts,
      0,
      Device.IS_SAMSUNG ? R.string.FullScreenAlerts : R.string.FullScreenNotifications
    ));
  }

  private void updateFullScreenAlerts () {
    if (specificSection != Section.CALLS) {
      return;
    }
    int index = adapter.indexOfViewById(R.id.btn_fullScreenAlerts);
    boolean isShown = isFullScreenAlertsShown();
    if (index == -1) {
      if (isShown) {
        List<ListItem> items = new ArrayList<>();
        addFullScreenAlerts(items);
        adapter.addItems(adapter.indexOfViewById(R.id.btn_calls_ringtone) + 1,
          items.toArray(new ListItem[0]));
      }
    } else if (isShown) {
      adapter.updateValuedSettingById(R.id.btn_fullScreenAlerts);
    } else {
      adapter.removeRange(index - 1, 2);
    }
  }

  private void updateCallSettingsReset () {
    if (specificSection != Section.CALLS) {
      return;
    }
    int index = adapter.indexOfViewById(R.id.btn_resetCallSettings);
    boolean isShown = index != -1;
    if (isShown == tdlib.notifications().hasNonDefaultCallSettings()) {
      return;
    }
    if (isShown) {
      adapter.removeRange(index - 1, 3);
    } else {
      List<ListItem> items = new ArrayList<>();
      addCallSettingsReset(items);
      adapter.addItems(adapter.getItems().size(), items.toArray(new ListItem[0]));
    }
  }

  private @Nullable String getAccountCallRingtoneOriginal () {
    // As the picker lists it: the copy of the app is neither in its list nor readable by it
    TdlibNotificationManager notifications = tdlib.notifications();
    String ringtone = notifications.getCallRingtone();
    String path = notifications.getCallRingtonePath();
    boolean isCopy = !StringUtils.isEmpty(ringtone) &&
      ringtone.equals(notifications.getSavedCallRingtone());
    return isCopy && path != null ? path : ringtone;
  }

  private @Nullable Uri getExistingCallRingtone (@Nullable String ringtone,
    @Nullable Uri telegramCallCopy) {
    // Without the copy Default of the picker stands for Telegram Call, so that it's chosen and
    // OK doesn't return nothing, which is Silent
    if (ringtone == null ||
      TdlibNotificationManager.getTelegramCallRingtone().toString().equals(ringtone)) {
      return telegramCallCopy != null ? telegramCallCopy :
        android.provider.Settings.System.DEFAULT_RINGTONE_URI;
    }
    if (ringtone.isEmpty()) {
      return null;
    }
    return Uri.parse(ringtone);
  }

  private boolean openCallRingtonePicker (@Nullable String ringtone,
    @Nullable Uri telegramCallCopy) {
    Uri systemDefault = android.provider.Settings.System.DEFAULT_RINGTONE_URI;
    Uri defaultRingtone = telegramCallCopy != null || systemDefault.toString().equals(ringtone) ?
      systemDefault : TdlibNotificationManager.getTelegramCallRingtone();
    return openRingtonePicker(Lang.getString(R.string.Ringtone), RingtoneManager.TYPE_RINGTONE,
      defaultRingtone, getExistingCallRingtone(ringtone, telegramCallCopy),
      Intents.ACTIVITY_RESULT_RINGTONE);
  }

  private boolean openRingtonePicker (String title, int ringtoneType, Uri defaultRingtone,
    @Nullable Uri existingRingtone, int requestCode) {
    try {
      Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
      intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title);
      intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true);
      intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
      intent.putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultRingtone);
      intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, ringtoneType);
      intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingRingtone);
      context.startActivityForResult(intent, requestCode);
      return true;
    } catch (Throwable t) {
      Log.e("Couldn't start system sound picker");
      return false;
    }
  }

  private void showRingtones (int id, @Nullable String uri) {
    ArrayList<RingtoneItem> ringtoneItems =
      isRingtone(id) ? getCallRingtones() : getNotificationSounds();
    ListItem[] items = new ListItem[ringtoneItems.size()];
    int i = 0;
    for (RingtoneItem ringtoneItem : ringtoneItems) {
      String ringtoneUri = ringtoneItem.getUri().toString();
      boolean isCurrent = uri == null ? ringtoneItem.isDefault() : uri.equals(ringtoneUri);
      String name = ringtoneItem.isDefault() ?
        Lang.getString(R.string.IsDefault, ringtoneItem.getName()) : ringtoneItem.getName();
      items[i++] = new ListItem(ListItem.TYPE_RADIO_OPTION, 0, 0, name, id, isCurrent)
        .setStringKey(ringtoneUri);
    }

    showSettings(new SettingsWrapBuilder(id).setRawItems(items).setStringDelegate(this)
      .setOnSettingItemClick((view, settingId, settingItem, doneButton, settingsAdapter,
        window) -> {
        String path = settingItem.getStringCheckResult();
        if (path != null) {
          for (RingtoneItem ringtoneItem : ringtoneItems) {
            if (path.equals(ringtoneItem.getUri().toString())) {
              playRingtone(ringtoneItem);
              return;
            }
          }
        }
      }).setDismissListener(this));
  }

  private void showResetCallSettingsConfirm () {
    int customCount = tdlib.notifications().getCustomCallSettingsCount();
    String text = customCount > 0 ?
      Lang.plural(R.string.CallSettingsResetConfirmCustom, customCount) :
      Lang.getString(R.string.CallSettingsResetConfirm);
    List<TdlibAccount> others = new ArrayList<>();
    for (TdlibAccount account : TdlibManager.instance().getActiveAccounts()) {
      if (account.id != tdlib.id()) {
        others.add(account);
      }
    }
    if (others.isEmpty()) {
      showOptions(text, new int[] {R.id.btn_resetCallSettings, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Reset), Lang.getString(R.string.Cancel)},
        new int[] {OptionColor.RED, OptionColor.NORMAL},
        new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24},
        (itemView, id) -> {
          if (id == R.id.btn_resetCallSettings) {
            resetCallSettings();
          }
          return true;
        });
      return;
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_resetCallSettings)
      .addHeaderItem(text)
      .setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_resetOtherAccounts, 0,
          Lang.plural(R.string.CallSettingsResetOthers, others.size()), false)
      })
      .setIntDelegate((id, result) -> {
        if (id == R.id.btn_resetCallSettings) {
          if (result.get(R.id.btn_resetOtherAccounts) != 0) {
            for (TdlibAccount account : others) {
              account.tdlib().notifications().resetCallSettings();
            }
          }
          resetCallSettings();
        }
      })
      .setSaveStr(R.string.Reset)
      .setSaveColorId(ColorId.textNegative)
      .setAllowResize(false));
  }

  private void resetCallSettings () {
    tdlib.notifications().resetCallSettings();
    adapter.updateValuedSettingById(R.id.btn_calls_vibrate);
    adapter.updateValuedSettingById(R.id.btn_calls_ringtone);
    adapter.updateValuedSettingById(R.id.btn_passcodeCalls);
    int index = adapter.indexOfViewById(R.id.btn_resetCallSettings);
    if (index != -1) {
      adapter.removeRange(index - 1, 3);
    }
  }

  private static void addBadgeCounterItems (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_appBadgeCountMuted, 0, R.string.BadgeCounterMuted).setIntValue(Settings.BADGE_FLAG_MUTED));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_appBadgeCountArchive, 0, R.string.BadgeCounterArchive).setIntValue(Settings.BADGE_FLAG_ARCHIVED));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_appBadgeCountMessages, 0, R.string.BadgeCounterMessages).setIntValue(Settings.BADGE_FLAG_MESSAGES));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, R.id.btn_appBadgeCountMessagesInfo, 0, (Settings.instance().getBadgeFlags() & Settings.BADGE_FLAG_MESSAGES) != 0 ? R.string.BadgeCounterMessagesOff : R.string.BadgeCounterMessagesOn));
    /*items.add(new SettingItem(SettingItem.TYPE_SHADOW_TOP));
    items.add(new SettingItem(SettingItem.TYPE_RADIO_SETTING, R.id.btn_appBadge, 0, R.string.BadgeCounterSetting));
    items.add(new SettingItem(SettingItem.TYPE_SHADOW_BOTTOM));
    items.add(new SettingItem(SettingItem.TYPE_DESCRIPTION, 0, 0, R.string.AppBadgeHint));*/
  }

  @Override
  public void onContactRegisteredNotificationsDisabled (boolean areDisabled) {
    runOnUiThreadOptional(() -> adapter.updateValuedSettingById(R.id.btn_events_contactJoined), this::isCommonScreen);
  }

  @Override
  public void onSentScheduledMessageNotificationsDisabled (boolean areDisabled) {
    runOnUiThreadOptional(() -> adapter.updateValuedSettingById(R.id.btn_events_sentScheduled), this::isCommonScreen);
  }

  @Override
  public void onNotificationGlobalSettingsChanged () {
    runOnUiThreadOptional(() -> adapter.updateValuedSettingById(R.id.btn_archiveMuteNonContacts), this::isCommonScreen);
  }

  @Override
  public void onArchiveChatListSettingsChanged (TdApi.ArchiveChatListSettings settings) {
    runOnUiThreadOptional(() -> {
      this.archiveChatListSettings = settings;
      adapter.updateValuedSettingById(R.id.btn_archiveMuteNonContacts);
    });
  }

  private void checkContentPreview (boolean showPreview, int afterId, int id) {
    int i = adapter.indexOfViewById(id);
    if (showPreview) {
      if (i == -1) {
        i = adapter.indexOfViewById(afterId);
        if (i != -1) {
          adapter.getItems().add(i + 1, new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          adapter.getItems().add(i + 2, new ListItem(ListItem.TYPE_RADIO_SETTING, id, 0, R.string.MessageContentPreview));
          adapter.notifyItemRangeInserted(i + 1, 2);
        }
      }
    } else {
      if (i != -1) {
        adapter.removeRange(i - 1, 2);
      }
    }
  }

  @Override
  public boolean onLongClick (View v) {
    final ListItem item = (ListItem) v.getTag();
    if (item == null)
      return false;
    if (v.getId() == R.id.btn_notifications_snooze) {
      if (scope == null) {
        tdlib.ui().showMuteOptions(this, getScope(item), true);
        return true;
      }
    }
    return false;
  }

  private void shareTokenError () {
    if (!tdlib.context().hasTokenError()) {
      return;
    }
    Throwable fullError = tdlib.context().getTokenFullError();
    String error = tdlib.context().getTokenError();
    if (!StringUtils.isEmpty(error) || fullError != null) {
      DeviceTokenRetriever retriever = DeviceTokenRetrieverInstance.get();
      String report = "#" + retriever.name + "_error";
      if (!StringUtils.isEmpty(error)) {
        report += " " + error;
      }
      report += "\n\n";
      int quoteStart = report.length();
      String configuration = retriever.getConfiguration();
      if (!StringUtils.isEmpty(configuration)) {
        report += "Configuration:\n" + configuration;
      } else {
        report += "Configuration unavailable!";
      }
      report += "\n" + U.getUsefulMetadata(tdlib);
      if (fullError != null) {
        report += "\n\n" + Log.toString(fullError);
      }
      tdlib.ui().shareQuote(this, report, quoteStart);
    }
  }

  @Override
  public void onClick (View v) {
    final ListItem item = (ListItem) v.getTag();
    if (item == null)
      return;
    final int viewId = v.getId();
    if (viewId != R.id.btn_calls_ringtone && viewId != R.id.btn_customChat_calls_ringtone) {
      pendingCallRingtonePicker = null;
    }
    if (item.getViewType() == ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR) {
      TdlibAccount selectedAccount = (TdlibAccount) item.getData();
      if (item.isSelected() && tdlib.context().getNumberOfAccountsWithEnabledNotifications() == 1) {
        context.tooltipManager()
          .builder(((SettingView) v).findCheckBox())
          .show(this, tdlib, R.drawable.baseline_error_24,
            Lang.getString(R.string.TooManySelectedAccounts)
          );
        return;
      }
      boolean toggleValue = adapter.toggleView(v);
      adapter.processToggle(v, item, toggleValue);
      tdlib.context().setForceEnableNotifications(selectedAccount.id, toggleValue);
      if (selectedAccount.id == tdlib.id()) {
        context.getDrawer().checkSettingsClickBait(); // FIXME re-work to listeners
      }
      updateNotificationModeHint(true);
      tdlib.context().onUpdateNotifications(null, notificationAccount -> notificationAccount.id == selectedAccount.id);
      checkInErrorMode();
      return;
    }
    if (viewId == R.id.btn_notifications_preview) {
      TdApi.NotificationSettingsScope scope = getScope(item);
      tdlib.notifications().toggleDefaultShowPreview(scope);
      adapter.updateValuedSetting(item);
      checkContentPreview(tdlib.notifications().defaultShowPreview(scope), R.id.btn_notifications_preview, R.id.btn_notifications_contentPreview);
    } else if (viewId == R.id.btn_notifications_contentPreview) {
      TdApi.NotificationSettingsScope scope = getScope(item);
      tdlib.notifications().toggleContentPreview(scope);
      adapter.updateValuedSetting(item);
    } else if (viewId == R.id.btn_hideSecretChats) {
      boolean hide = !adapter.toggleView(v);
      boolean updated = Settings.instance().setNeedHideSecretChats(hide);
      if (secretInfo != null) {
        secretInfo.setString(hide ? R.string.ShowSecretOff : R.string.ShowSecretOn);
        adapter.updateValuedSetting(secretInfo);
      }
      if (updated) {
        tdlib.context().onUpdateSecretChatNotifications();
      }
    } else if (viewId == R.id.btn_customChat_preview) {
      tdlib.notifications().toggleShowPreview(customChatId);
      adapter.updateValuedSettingById(R.id.btn_customChat_preview);
    } else if (viewId == R.id.btn_foregroundSync) {
      boolean value = adapter.toggleView(v);
      Settings.instance().setNewSetting(Settings.SETTING_FLAG_FOREGROUND_SERVICE_ENABLED, value);
      context.tooltipManager().builder(v).icon(R.drawable.baseline_info_24)
        .show(tdlib, Lang.getMarkdownString(this, value ? R.string.ForegroundSyncDescOn : R.string.ForegroundSyncDescOff))
        .hideDelayed(true, 5, TimeUnit.SECONDS);
    } else if (viewId == R.id.btn_inApp_chatSounds) {
      tdlib.notifications().toggleInAppChatSoundsEnabled();
      adapter.updateValuedSettingById(R.id.btn_inApp_chatSounds);
    } else if (viewId == R.id.btn_notifications_snooze) {
      if (scope != null) {
        TdApi.ScopeNotificationSettings settings = tdlib.notifications().getScopeNotificationSettings(scope);
        if (settings != null) {
          if (settings.muteFor > 0) {
            tdlib.setScopeMuteFor(scope, 0);
          } else {
            tdlib.ui().showMuteOptions(this, scope, false);
          }
        }
      } else {
        SettingsNotificationController c = new SettingsNotificationController(context, tdlib);
        c.setArguments(new Args(getScope(item)));
        navigateTo(c);
      }
    } else if (viewId == R.id.btn_customChat_calls_channel) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        String channelId = tdlib.notifications().ensureCallChannel(callChatId);
        if (channelId != null) {
          openChannelSettings(channelId);
        } else {
          context.tooltipManager().builder(v).icon(R.drawable.baseline_error_24)
            .show(tdlib, Lang.getString(R.string.Error));
        }
      }
    } else if (viewId == R.id.btn_calls_channel) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        tdlib.notifications().createChannels(error -> runOnUiThreadOptional(() -> {
          if (error != null) {
            context.tooltipManager().builder(v).icon(R.drawable.baseline_error_24)
              .show(tdlib, Log.toString(error));
          } else {
            openChannelSettings(tdlib.notifications().getSystemCallChannelId(0));
          }
        }));
      }
    } else if (viewId == R.id.btn_fullScreenAlerts) {
      CallProblems.openSettings(context, CallProblems.Type.FULL_SCREEN_INTENT_DENIED);
    } else if (viewId == R.id.btn_passcode) {
      tdlib.ui().openPasscodeSetup(this);
    } else if (viewId == R.id.btn_passcodeCalls) {
      if (!Passcode.instance().isEnabled()) {
        context.tooltipManager().builder(v).icon(R.drawable.baseline_lock_24)
          .show(tdlib, Lang.getString(R.string.RequirePasscodeToAnswerDisabled))
          .hideDelayed(true, 3, TimeUnit.SECONDS);
        return;
      }
      if (Passcode.instance().requireForIncomingCalls()) {
        PasscodeController passcode = new PasscodeController(context, tdlib);
        passcode.setPasscodeMode(PasscodeController.MODE_UNLOCK_SETUP);
        // Its row and Reset to Default follow in onFocus, with the animation of the toggle
        passcode.setOnUnlocked(() -> Passcode.instance().setRequireForIncomingCalls(false));
        navigateTo(passcode);
        return;
      }
      Passcode.instance().setRequireForIncomingCalls(adapter.toggleView(v));
      updateCallSettingsReset();
    } else if (viewId == R.id.btn_resetCallSettings) {
      showResetCallSettingsConfirm();
    } else if (viewId == R.id.btn_calls_acceptOnDevice) {
      acceptCallsOnDevice();
    } else if (viewId == R.id.btn_showAdvanced) {
      @TdlibNotificationManager.Status int status;
      if (item == errorButton && callProblem != CallProblems.Type.NONE) {
        if (!CallProblems.isOfNotifications(callProblem)) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            callProblem == CallProblems.Type.CHANNEL_SILENCED) {
            openChannelSettings(tdlib.notifications().getSystemCallChannelId(0));
          } else if (callProblem == CallProblems.Type.DISPLAY_FAILED) {
            String report = tdlib.settings().buildCallReport();
            if (!StringUtils.isEmpty(report)) {
              tdlib.ui().shareQuote(this, report);
            }
          } else {
            CallProblems.openSettings(context, callProblem);
          }
          return;
        }
        status = tdlib.notifications().getCallBlockStatus();
      } else if (item == errorButton && notificationError != NotificationError.GLOBAL) {
        fixNotificationError();
        return;
      } else {
        status = tdlib.notifications().getNotificationBlockStatus();
      }
      switch (status) {
        case TdlibNotificationManager.Status.DISABLED_APP_SYNC:
        case TdlibNotificationManager.Status.DISABLED_SYNC: {
          SyncAdapter.turnOnSync(context, tdlib, status == TdlibNotificationManager.Status.DISABLED_SYNC);
          checkInErrorMode();
          break;
        }
        case TdlibNotificationManager.Status.INTERNAL_ERROR: {
          String report = tdlib.settings().buildNotificationReport();
          if (!StringUtils.isEmpty(report)) {
            tdlib.ui().shareQuote(this, report);
          }
          break;
        }
        case TdlibNotificationManager.Status.PUSH_SERVICE_ERROR: {
          showOptions(new Options.Builder()
            .item(new OptionItem(R.id.btn_retry, Lang.getString(R.string.FirebaseErrorResolveTryAgain), OptionColor.BLUE, R.drawable.baseline_sync_problem_24))
            .item(new OptionItem(R.id.btn_share, Lang.getString(R.string.FirebaseErrorResolveShareError), OptionColor.NORMAL, R.drawable.baseline_forward_24))
            .build(), (optionView, optionId) -> {
            if (optionId == R.id.btn_retry) {
              tdlib.context().checkDeviceToken(0, null);
            } else if (optionId == R.id.btn_share) {
              shareTokenError();
            }
            return true;
          });
          break;
        }
        case TdlibNotificationManager.Status.PUSH_SERVICE_MISSING: {
          Intents.openLink("https://play.google.com/store/apps/details?id=com.google.android.gms");
          break;
        }
        case TdlibNotificationManager.Status.BACKGROUND_RESTRICTED: {
          CallProblems.openSettings(context, CallProblems.Type.BACKGROUND_RESTRICTED);
          break;
        }
        default: {
          openSystemNotificationSettings();
          break;
        }
      }
      /*case R.id.btn_appBadge: {
        boolean enabled = adapter.toggleView(v);
        if (Settings.instance().setNeedBadgeCounter(enabled)) {
          tdlib.context().resetBadge();
        }
        break;
      }*/
    } else if (viewId == R.id.btn_notifications_includeDismissed) {
      boolean enabled = adapter.toggleView(v);
      int flag = item.getIntValue();
      if (Settings.instance().setNotificationFlag(flag, enabled)) {
        TdApi.NotificationSettingsScope scope = getScope(item);
        tdlib.context().onUpdateNotifications(scope, null);
        if (dismissedHint != null) {
          dismissedHint.setString(enabled ? R.string.IncludeDismissedHintOff : R.string.IncludeDismissedHintOn);
          adapter.updateValuedSetting(dismissedHint);
        }
      }
    } else if (viewId == R.id.btn_notificationMode_all || viewId == R.id.btn_notificationMode_active || viewId == R.id.btn_notificationMode_selected) {
      boolean enabled = adapter.processToggle(v);
      int oldMode = getNotificationMode();
      int newMode =
        (viewId == R.id.btn_notificationMode_active && enabled) ? NOTIFICATION_MODE_ACTIVE :
          (viewId == R.id.btn_notificationMode_selected && enabled) ? NOTIFICATION_MODE_SELECTED :
            (viewId == R.id.btn_notificationMode_all && enabled) ? NOTIFICATION_MODE_ALL : -1;
      if (updateNotificationMode(oldMode, newMode, false)) {
        tdlib.context().onUpdateAllNotifications();
        checkInErrorMode();
      }
    } else if (viewId == R.id.btn_showMore) {
      if (getNotificationMode() == NOTIFICATION_MODE_SELECTED && collapsedAccountsCount > 0) {
        int position = adapter.indexOfView(notificationModeHint);
        if (position != -1) {
          position += 2 + (displayingAccounts.size() - collapsedAccountsCount) * 2;
          List<ListItem> items = new ArrayList<>(collapsedAccountsCount * 2);
          for (int i = displayingAccounts.size() - collapsedAccountsCount; i < displayingAccounts.size(); i++) {
            TdlibAccount account = displayingAccounts.get(i);
            if (!items.isEmpty()) {
              items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
            }
            items.add(newAccountItem(account));
          }
          adapter.getItems().remove(position); // "show more" button
          adapter.getItems().addAll(position, items);
          adapter.notifyItemChanged(position);
          if (items.size() > 1) {
            adapter.notifyItemRangeInserted(position + 1, items.size() - 1);
          }
          adapter.resetCheckedItems();
          collapsedAccountsCount = 0;
        }
      }
    } else if (viewId == R.id.btn_appBadgeCountMuted || viewId == R.id.btn_appBadgeCountArchive || viewId == R.id.btn_appBadgeCountMessages) {
      boolean enabled = adapter.toggleView(v);
      int flag = item.getIntValue();
      int flags = Settings.instance().getBadgeFlags();
      int newFlags = BitwiseUtils.setFlag(flags, flag, enabled);
      /* No longer needed as unmuted chats may remain archived
      switch (item.getIntValue()) {
        case Settings.BADGE_FLAG_MUTED:
          if (!enabled) {
            newFlags = BitwiseUtils.setFlag(newFlags, Settings.BADGE_FLAG_ARCHIVED, false);
          }
          break;
        case Settings.BADGE_FLAG_ARCHIVED:
          if (enabled) {
            newFlags = BitwiseUtils.setFlag(newFlags, Settings.BADGE_FLAG_MUTED, true);
          }
          break;
      }*/
      if (Settings.instance().setBadgeFlags(newFlags)) {
        tdlib.context().resetBadge(true);
        switch (flag) {
          case Settings.BADGE_FLAG_MESSAGES: {
            int i = adapter.indexOfViewById(R.id.btn_appBadgeCountMessagesInfo);
            if (i != -1) {
              adapter.getItems().get(i).setString((Settings.instance().getBadgeFlags() & Settings.BADGE_FLAG_MESSAGES) != 0 ? R.string.BadgeCounterMessagesOff : R.string.BadgeCounterMessagesOn);
              adapter.updateValuedSettingByPosition(i);
            }
            break;
          }
          case Settings.BADGE_FLAG_MUTED: {
            adapter.updateValuedSettingById(R.id.btn_appBadgeCountArchive);
            break;
          }
          case Settings.BADGE_FLAG_ARCHIVED: {
            adapter.updateValuedSettingById(R.id.btn_appBadgeCountMuted);
            break;
          }
        }
      }
    } else if (viewId == R.id.btn_customChat_led || viewId == R.id.btn_notifications_led) {
      final int currentLedColor, defaultLedColor;
      if (viewId == R.id.btn_notifications_led) {
        currentLedColor = tdlib.notifications().getDefaultLedColor(getScope(item));
        defaultLedColor = TdlibNotificationManager.LED_COLOR_DEFAULT;
      } else if (viewId == R.id.btn_customChat_led) {
        currentLedColor = tdlib.notifications().getEffectiveLedColor(customChatId);
        defaultLedColor = tdlib.notifications().getDefaultLedColor(tdlib.notifications().scope(customChatId));
      } else {
        throw new RuntimeException();
      }

      boolean isCustom = viewId == R.id.btn_customChat_led;

      ListItem disabledItem = new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_ledDisabled, 0, R.string.LedDisabled, viewId, currentLedColor == 0);
      if (isCustom && defaultLedColor == TdlibNotificationManager.LED_COLOR_UNSET)
        disabledItem.setString(Lang.getString(R.string.IsDefault, disabledItem.getString()));

      int suffixSize = 0;
      int prefixSize = 1;
      ListItem[] rawItems = new ListItem[TdlibNotificationManager.LED_COLORS.length + prefixSize + suffixSize];
      rawItems[0] = disabledItem;

      for (int i = 0; i < TdlibNotificationManager.LED_COLORS_IDS.length; i++) {
        int id = TdlibNotificationManager.LED_COLORS_IDS[i];
        int color = TdlibNotificationManager.LED_COLORS[i];
        int string = TdlibNotificationManager.LED_COLORS_STRINGS[i];
        ListItem colorItem = new ListItem(ListItem.TYPE_RADIO_OPTION, id, 0, string, viewId, currentLedColor == color).setRadioColorId(id);
        if (isCustom && defaultLedColor == color)
          colorItem.setString(Lang.getString(R.string.IsDefault, colorItem.getString()));
        rawItems[i + prefixSize] = colorItem;
      }

      showSettings(
        new SettingsWrapBuilder(viewId)
          .setRawItems(rawItems)
          .setSettingProcessor((settingItem, view, isUpdate) -> ((RadioView) view.getChildAt(0)).setApplyColor(true))
          .setIntDelegate((id, result) -> {
            int colorId = result.get(id);
            int resultColor = TdlibNotificationManager.LED_COLOR_UNSET;
            if (colorId != R.id.btn_ledDisabled) {
              int foundIndex = -1;
              int i = 0;
              for (int existingColorId : TdlibNotificationManager.LED_COLORS_IDS) {
                if (existingColorId == colorId) {
                  foundIndex = i;
                  resultColor = TdlibNotificationManager.LED_COLORS[i];
                  break;
                }
                i++;
              }
              if (foundIndex == -1) {
                throw new RuntimeException();
              }
            }
            if (isCustom) {
              int ledColor = resultColor == defaultLedColor ?
                TdlibNotificationManager.LED_COLOR_UNSET : resultColor;
              boolean isChanged = ledColor != tdlib.notifications()
                .getCustomLedColor(customChatId, TdlibNotificationManager.LED_COLOR_UNSET);
              FutureBool makesChannel = () -> ledColor != TdlibNotificationManager.LED_COLOR_UNSET;
              changeChannel(null, customChatId, makesChannel, isChanged, () -> {
                tdlib.notifications().setCustomLedColor(customChatId, ledColor);
                adapter.updateValuedSettingById(viewId);
                onNotificationSettingsChanged();
              });
            } else {
              TdApi.NotificationSettingsScope ledScope = getScope(item);
              int ledColor = resultColor;
              boolean isChanged = tdlib.notifications().getDefaultLedColor(ledScope) != ledColor;
              changeChannel(ledScope, 0, isChanged, () -> {
                tdlib.notifications().setDefaultLedColor(ledScope, ledColor);
                adapter.updateValuedSettingById(viewId);
                onNotificationSettingsChanged();
              });
            }
          })
      );
    } else if ((viewId == R.id.btn_calls_vibrate || viewId == R.id.btn_customChat_calls_vibrate) &&
      hasCallVibrateToggle()) {
      toggleCallVibrate(viewId);
    } else if (viewId == R.id.btn_notifications_vibrate || viewId == R.id.btn_calls_vibrate || viewId == R.id.btn_customChat_vibrate || viewId == R.id.btn_customChat_calls_vibrate) {
      final int currentVibrateOption;
      final boolean currentSilentOnly;

      if (viewId == R.id.btn_notifications_vibrate) {
        TdApi.NotificationSettingsScope scope = getScope(item);
        currentVibrateOption = tdlib.notifications().getDefaultVibrateMode(scope);
        currentSilentOnly = tdlib.notifications().getDefaultVibrateOnlyIfSilent(scope);
      } else if (viewId == R.id.btn_calls_vibrate) {
        currentVibrateOption = tdlib.notifications().getCallVibrateMode();
        currentSilentOnly = tdlib.notifications().getCallVibrateOnlyIfSilent();
      } else if (viewId == R.id.btn_customChat_vibrate) {
        currentVibrateOption = tdlib.notifications().getCustomVibrateMode(customChatId, TdlibNotificationManager.VIBRATE_MODE_DEFAULT);
        currentSilentOnly = currentVibrateOption != TdlibNotificationManager.VIBRATE_MODE_DEFAULT && tdlib.notifications().getCustomVibrateOnlyIfSilent(customChatId);
      } else if (viewId == R.id.btn_customChat_calls_vibrate) {
        currentVibrateOption = tdlib.notifications().getCustomCallVibrateModeForChat(callChatId);
        currentSilentOnly = currentVibrateOption != TdlibNotificationManager.VIBRATE_MODE_DEFAULT && tdlib.notifications().getCustomCallVibrateOnlyIfSilentForChat(callChatId);
      } else {
        throw new RuntimeException();
      }
      final int id = v.getId();

      List<ListItem> items = new ArrayList<>();
      int choice = isRingtone(id) ?
        getCallVibrateChoice(id, currentVibrateOption) :
        currentVibrateOption;
      items.add(newVibrateOption(R.id.btn_default, R.string.Default, id,
        choice == TdlibNotificationManager.VIBRATE_MODE_DEFAULT));
      int accountMode = tdlib.notifications().getCallVibrateMode();
      boolean isAccountOn = accountMode != TdlibNotificationManager.VIBRATE_MODE_DISABLED;
      if (!isRingtone(id) || id == R.id.btn_calls_vibrate || isAccountOn) {
        items.add(newVibrateOption(R.id.btn_disabled, R.string.VibrateDisabled, id,
          choice == TdlibNotificationManager.VIBRATE_MODE_DISABLED));
      } else {
        items.add(newVibrateOption(R.id.btn_enabled, R.string.VibrateEnabled, id,
          choice == TdlibNotificationManager.VIBRATE_MODE_ENABLED));
      }
      if (!isRingtone(id)) {
        items.add(newVibrateOption(R.id.btn_short, R.string.DoubleShort, id,
          choice == TdlibNotificationManager.VIBRATE_MODE_SHORT));
        items.add(newVibrateOption(R.id.btn_long, R.string.Long, id,
          choice == TdlibNotificationManager.VIBRATE_MODE_LONG));
      }
      if (Config.VIBRATE_ONLY_IF_SILENT_AVAILABLE) {
        items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_vibrateOnlyIfSilent, 0,
          R.string.OnlyIfSilent, R.id.btn_vibrateOnlyIfSilent, currentSilentOnly));
      }
      ListItem[] rawItems = items.toArray(new ListItem[0]);

      showSettings(new SettingsWrapBuilder(id).setRawItems(rawItems).setIntDelegate(this).setOnSettingItemClick((view, settingId, settingItem, doneButton, settingsAdapter, window) -> {
        final int settingItemId = settingItem.getId();
        if (settingItemId == R.id.btn_short) {
          try {
            Vibrator v1 = (Vibrator) UI.getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (v1 != null) {
              v1.vibrate(TdlibNotificationManager.VIBRATE_SHORT_PATTERN, -1);
            }
          } catch (Throwable t) {
            Log.w("Cannot vibrate", t);
          }
        } else if (settingItemId == R.id.btn_long) {
          try {
            Vibrator v1 = (Vibrator) UI.getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (v1 != null) {
              v1.vibrate(TdlibNotificationManager.VIBRATE_LONG_PATTERN, -1);
            }
          } catch (Throwable t) {
            Log.w("Cannot vibrate", t);
          }
        }
      }).setDismissListener(this));
    } else if (viewId == R.id.btn_notifications_channel || viewId == R.id.btn_customChat_channel) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        TdApi.NotificationSettingsScope channelScope = getScope(item);
        if (customChatId == 0) {
          tdlib.notifications().createChannels(error -> runOnUiThreadOptional(() -> {
            if (error != null) {
              context.tooltipManager().builder(v).icon(R.drawable.baseline_error_24)
                .show(tdlib, Log.toString(error));
            } else {
              openChannelSettings(channelScope);
            }
          }));
        } else {
          openChannelSettings(channelScope);
        }
      }
    } else if (viewId == R.id.btn_notifications_priorityOrImportance || viewId == R.id.btn_customChat_priorityOrImportance) {
      int currentPriorityOrImportance, defaultPriorityOrImportance;
      if (viewId == R.id.btn_notifications_priorityOrImportance) {
        currentPriorityOrImportance = defaultPriorityOrImportance = tdlib.notifications().getDefaultPriorityOrImportance(getScope(item));
      } else if (viewId == R.id.btn_customChat_priorityOrImportance) {
        currentPriorityOrImportance = tdlib.notifications().getCustomPriorityOrImportance(customChatId, TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET);
        defaultPriorityOrImportance = tdlib.notifications().getDefaultPriorityOrImportance(tdlib.notifications().scope(customChatId));
        if (currentPriorityOrImportance == TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET) {
          currentPriorityOrImportance = defaultPriorityOrImportance;
        }
      } else {
        throw new IllegalStateException();
      }
      boolean hasSound, hasVibration;
      ListItem descriptionItem;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        descriptionItem = null;
        if (customChatId != 0) {
          hasSound = tdlib.notifications().isSoundEnabled(customChatId);
          hasVibration = tdlib.notifications().isVibrateModeEnabled(customChatId);
        } else {
          hasSound = tdlib.notifications().isDefaultSoundEnabled(getScope(item));
          hasVibration = tdlib.notifications().isDefaultVibrateModeEnabled(getScope(item));
        }
      } else {
        descriptionItem = new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.PriorityAboutUrgentAndLow);
        hasSound = hasVibration = true;
      }
      int baseId = v.getId();
      int[] availableList = TdlibUi.getAvailablePriorityOrImportanceList();
      ListItem[] items = new ListItem[availableList.length + (descriptionItem != null ? 1 : 0)];
      int i = 0;
      if (descriptionItem != null) {
        items[i++] = descriptionItem;
      }
      for (int priorityOrImportance : availableList) {
        int id = TdlibUi.getPriorityOrImportanceId(priorityOrImportance);
        int stringRes = TdlibUi.getPriorityOrImportanceString(priorityOrImportance, hasSound, hasVibration);
        boolean isDefault = (customChatId != 0 && priorityOrImportance == defaultPriorityOrImportance) || (customChatId == 0 && priorityOrImportance == TdlibNotificationManager.DEFAULT_PRIORITY_OR_IMPORTANCE);
        boolean isCurrent = priorityOrImportance == currentPriorityOrImportance;
        if (isDefault) {
          items[i++] = new ListItem(ListItem.TYPE_RADIO_OPTION, id, 0, Lang.getString(R.string.IsDefault, Lang.getString(stringRes)), baseId, isCurrent);
        } else {
          items[i++] = new ListItem(ListItem.TYPE_RADIO_OPTION, id, 0, stringRes, baseId, isCurrent);
        }
      }
      showSettings(v.getId(), items, this, false);
    } else if (viewId == R.id.btn_notifications_sound || viewId == R.id.btn_calls_ringtone || viewId == R.id.btn_customChat_sound || viewId == R.id.btn_customChat_calls_ringtone) {
      int ringtoneType;

      String uri, savedUri, originalUri;
      if (viewId == R.id.btn_notifications_sound) {
        ringtoneType = RingtoneManager.TYPE_NOTIFICATION;
        TdApi.NotificationSettingsScope scope = getScope(item);
        uri = tdlib.notifications().getDefaultSound(scope);
        savedUri = tdlib.notifications().getSavedDefaultSound(scope);
        originalUri = tdlib.notifications().getDefaultSoundPath(scope);
      } else if (viewId == R.id.btn_calls_ringtone) {
        ringtoneType = RingtoneManager.TYPE_RINGTONE;
        uri = tdlib.notifications().getCallRingtone();
        savedUri = tdlib.notifications().getSavedCallRingtone();
        originalUri = tdlib.notifications().getCallRingtonePath();
      } else if (viewId == R.id.btn_customChat_sound) {
        ringtoneType = RingtoneManager.TYPE_NOTIFICATION;
        uri = tdlib.notifications().getCustomSound(customChatId, null);
        savedUri = tdlib.notifications().getSavedCustomSound(customChatId, null);
        originalUri = tdlib.notifications().getCustomSoundPath(customChatId);
      } else if (viewId == R.id.btn_customChat_calls_ringtone) {
        ringtoneType = RingtoneManager.TYPE_RINGTONE;
        uri = tdlib.notifications().getCustomCallRingtone(callChatId);
        savedUri = tdlib.notifications().getSavedCustomCallRingtone(callChatId);
        originalUri = tdlib.notifications().getCustomCallRingtonePath(callChatId);
      } else {
        throw new IllegalStateException("Stub");
      }

      String accountRingtone = tdlib.notifications().getCallRingtone();
      boolean isUserRingtone = viewId == R.id.btn_customChat_calls_ringtone;
      boolean isInheritedRingtone = isUserRingtone && (uri == null || uri.equals(accountRingtone));

      // check against user changes through system channel
      if (savedUri != null && !savedUri.isEmpty() && savedUri.equals(uri) &&
        !TdlibNotificationManager.getTelegramCallRingtone().toString().equals(savedUri)) {
        if (originalUri != null) {
          // if it's the one user picked, use original uri to highlight selected ringtone
          uri = originalUri;
        }
      }

      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (ringtoneType == RingtoneManager.TYPE_RINGTONE) {
          if (pendingCallRingtonePicker == null) {
            String ringtone = isInheritedRingtone ? getAccountCallRingtoneOriginal() : uri;
            String currentUri = uri;
            pendingCallRingtonePicker = new RunnableData<Uri>() {
              @Override
              public void runWithData (Uri copy) {
                runOnUiThreadOptional(() -> {
                  if (pendingCallRingtonePicker == this) {
                    pendingCallRingtonePicker = null;
                    if (!openCallRingtonePicker(ringtone, copy)) {
                      showRingtones(viewId, currentUri);
                    }
                  }
                });
              }
            };
            TelegramCallRingtone.installForPicker(pendingCallRingtonePicker);
          }
          return;
        }
        Uri systemDefaultSound = android.provider.Settings.System.DEFAULT_NOTIFICATION_URI;
        Uri existingSound =
          uri != null ? (uri.isEmpty() ? null : Uri.parse(uri)) : systemDefaultSound;
        if (openRingtonePicker(Lang.getString(R.string.Sound), ringtoneType, systemDefaultSound,
          existingSound, Intents.ACTIVITY_RESULT_RINGTONE_NOTIFICATION)) {
          return;
        }
      }
      showRingtones(viewId, uri);
    } else if (viewId == R.id.btn_events_contactJoined) {
      tdlib.setDisableContactRegisteredNotifications(!adapter.toggleView(v));
    } else if (viewId == R.id.btn_events_sentScheduled) {
      tdlib.setDisableSentScheduledMessageNotifications(!adapter.toggleView(v));
    } else if (viewId == R.id.btn_silenceNonContacts) {
      tdlib.settings().setUserPreference(TdlibSettingsManager.PREFERENCE_MUTE_NON_CONTACTS, adapter.toggleView(v));
    } else if (viewId == R.id.btn_archiveMuteNonContacts) {
      if (archiveChatListSettings != null) {
        archiveChatListSettings.archiveAndMuteNewChatsFromUnknownUsers = adapter.toggleView(v);
        tdlib.send(new TdApi.SetArchiveChatListSettings(archiveChatListSettings), (ok, error) -> {
          if (ok != null) {
            tdlib.listeners().notifyArchiveChatListSettingsChanged(archiveChatListSettings);
          }
        });
      }
    } else if (viewId == R.id.btn_archiveSettings) {
      SettingsArchiveChatListController c = new SettingsArchiveChatListController(context, tdlib);
      navigateTo(c);
    } else if (viewId == R.id.btn_events_pinnedMessages) {
      boolean disabled = !adapter.toggleView(v);
      tdlib.notifications().setDefaultDisablePinnedMessages(tdlib.notifications().scopeGroup(), disabled);
      if (pinnedMessagesInfo != null) {
        pinnedMessagesInfo.setString(!disabled ? R.string.PinnedMessagesOff : R.string.PinnedMessagesOn);
        adapter.updateValuedSetting(pinnedMessagesInfo);
      }
    } else if (viewId == R.id.btn_customChat_pinnedMessages) {
      boolean disabled = !adapter.toggleView(v);
      tdlib.notifications().setDisablePinnedMessages(customChatId, disabled);
      adapter.updateValuedSettingById(v.getId());
      if (pinnedMessagesInfo != null) {
        pinnedMessagesInfo.setString(!disabled ? R.string.PinnedMessagesOff : R.string.PinnedMessagesOn);
        adapter.updateValuedSetting(pinnedMessagesInfo);
      }
    } else if (viewId == R.id.btn_events_mentions) {
      boolean disabled = !adapter.toggleView(v);
      tdlib.notifications().setDefaultDisableMentions(getScope(item, tdlib.notifications().scopeGroup()), disabled);
      if (mentionsInfo != null) {
        mentionsInfo.setString(!disabled ? R.string.MentionsOff : R.string.MentionsOn);
        adapter.updateValuedSetting(mentionsInfo);
      }
    } else if (viewId == R.id.btn_customChat_mentions) {
      boolean disabled = !adapter.toggleView(v);
      tdlib.notifications().setMentionsDisabled(customChatId, disabled);
      adapter.updateValuedSettingById(v.getId());
      if (mentionsInfo != null) {
        mentionsInfo.setString(!disabled ? R.string.MentionsOff : R.string.MentionsOn);
        adapter.updateValuedSetting(mentionsInfo);
      }
    } else if (viewId == R.id.btn_mergeCategories) {
      boolean enabled = adapter.toggleView(v);
      boolean updated = Settings.instance().setNeedSplitNotificationCategories(!enabled);
      if (mergeInfo != null) {
        mergeInfo.setString(enabled ? R.string.NotificationMergeOff : R.string.NotificationMergeOn);
        adapter.updateValuedSetting(mergeInfo);
      }
      if (updated) {
        tdlib.context().onUpdateAllNotifications();
      }
    } else if (viewId == R.id.btn_repeatNotifications) {
      final ArrayList<SimpleStringItem> items = new ArrayList<>();
      items.add(new SimpleStringItem(R.id.btn_disabled, R.string.RepeatNotificationsDisabled));
      items.add(new SimpleStringItem(R.id.btn_5minutes, Lang.plural(R.string.xMinutes, 5)).setArg1(5));
      items.add(new SimpleStringItem(R.id.btn_10minutes, Lang.plural(R.string.xMinutes, 10)).setArg1(10));
      items.add(new SimpleStringItem(R.id.btn_15minutes, Lang.plural(R.string.xMinutes, 15)).setArg1(15));
      items.add(new SimpleStringItem(R.id.btn_30minutes, Lang.plural(R.string.xMinutes, 30)).setArg1(30));
      items.add(new SimpleStringItem(R.id.btn_1hour, Lang.plural(R.string.xHours, 1)).setArg1(60));
      items.add(new SimpleStringItem(R.id.btn_2hours, Lang.plural(R.string.xHours, 2)).setArg1(180));
      items.add(new SimpleStringItem(R.id.btn_4hours, Lang.plural(R.string.xHours, 4)).setArg1(360));

      int foundIndex = 0;
      int index = 0;
      for (SimpleStringItem stringItem : items) {
        if (stringItem.getArg1() == tdlib.notifications().getRepeatNotificationMinutes()) {
          foundIndex = index;
          break;
        }
        index++;
      }

      final InfiniteRecyclerView<SimpleStringItem> infiniteView = new InfiniteRecyclerView<>(context(), true);
      infiniteView.addThemeListeners(this);
      infiniteView.initWithItems(items, foundIndex);

      AlertDialog.Builder b = new AlertDialog.Builder(context(), Theme.dialogTheme());
      b.setTitle(Lang.getString(R.string.RepeatNotifications));
      b.setPositiveButton(Lang.getOK(), (dialog, which) -> {
        SimpleStringItem currentItem = infiniteView.getCurrentItem();
        if (currentItem != null && tdlib.notifications().setRepeatNotificationMinuted((int) currentItem.getArg1())) {
          adapter.updateValuedSettingById(R.id.btn_repeatNotifications);
        }
      });
      b.setView(infiniteView);
      showAlert(b);
    } else if (viewId == R.id.btn_resetNotifications) {
      showResetNotificationsConfirm();
    }
  }

  private static boolean isRingtone (int id) {
    return id == R.id.btn_calls_ringtone || id == R.id.btn_calls_vibrate ||
      id == R.id.btn_customChat_calls_ringtone || id == R.id.btn_customChat_calls_vibrate;
  }

  private static ListItem newVibrateOption (int id, int stringRes, int groupId, boolean isChecked) {
    return new ListItem(ListItem.TYPE_RADIO_OPTION, id, 0, stringRes, groupId, isChecked);
  }

  private int getCallVibrateChoice (int itemId, int mode) {
    // On or off, as calls of the system, a user's as the account or the opposite; a short or a
    // long vibration saved before is on
    boolean isOn = mode != TdlibNotificationManager.VIBRATE_MODE_DISABLED;
    if (itemId == R.id.btn_calls_vibrate) {
      return isOn ?
        TdlibNotificationManager.VIBRATE_MODE_DEFAULT :
        TdlibNotificationManager.VIBRATE_MODE_DISABLED;
    }
    boolean isAccountOn =
      tdlib.notifications().getCallVibrateMode() != TdlibNotificationManager.VIBRATE_MODE_DISABLED;
    if (mode == TdlibNotificationManager.VIBRATE_MODE_DEFAULT || isOn == isAccountOn) {
      return TdlibNotificationManager.VIBRATE_MODE_DEFAULT;
    }
    return isOn ?
      TdlibNotificationManager.VIBRATE_MODE_ENABLED :
      TdlibNotificationManager.VIBRATE_MODE_DISABLED;
  }

  private static boolean hasCallVibrateToggle () {
    return !Config.VIBRATE_ONLY_IF_SILENT_AVAILABLE;
  }

  private boolean isCallVibrateOn (int itemId, int mode) {
    switch (getCallVibrateChoice(itemId, mode)) {
      case TdlibNotificationManager.VIBRATE_MODE_DISABLED:
        return false;
      case TdlibNotificationManager.VIBRATE_MODE_ENABLED:
        return true;
    }
    return itemId == R.id.btn_calls_vibrate ||
      tdlib.notifications().getCallVibrateMode() != TdlibNotificationManager.VIBRATE_MODE_DISABLED;
  }

  private void toggleCallVibrate (int viewId) {
    if (viewId == R.id.btn_calls_vibrate) {
      boolean isOn = isCallVibrateOn(viewId, tdlib.notifications().getCallVibrateMode());
      tdlib.notifications().setCallVibrate(isOn ?
        TdlibNotificationManager.VIBRATE_MODE_DISABLED :
        TdlibNotificationManager.VIBRATE_MODE_DEFAULT, false);
    } else {
      int mode = tdlib.notifications().getCustomCallVibrateModeForChat(callChatId);
      boolean isOn = !isCallVibrateOn(viewId, mode);
      boolean isAccountOn = isCallVibrateOn(R.id.btn_calls_vibrate,
        tdlib.notifications().getCallVibrateMode());
      tdlib.notifications().setCustomCallVibrate(callChatId,
        isOn == isAccountOn ? TdlibNotificationManager.VIBRATE_MODE_DEFAULT :
          isOn ? TdlibNotificationManager.VIBRATE_MODE_ENABLED :
            TdlibNotificationManager.VIBRATE_MODE_DISABLED, false);
    }
    adapter.updateValuedSettingById(viewId);
    onNotificationSettingsChanged();
  }

  private void showResetNotificationsConfirm () {
    showOptions(Lang.getString(R.string.ResetNotificationsConfirm), new int[] {R.id.btn_resetNotifications, R.id.btn_cancel}, new String[] {Lang.getString(R.string.ResetNotifications), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
      if (id == R.id.btn_resetNotifications) {
        resetNotificationSettings();
      }
      return true;
    });
  }

  private void resetNotificationSettings () {
    tdlib.notifications().resetNotificationSettings(false);
    tdlib.setDisableContactRegisteredNotifications(false);
    tdlib.send(new TdApi.ResetAllNotificationSettings(), tdlib.typedOkHandler());
    int oldMode = getNotificationMode();
    boolean update = Settings.instance().resetNotificationFlags();
    if (update) {
      int newMode = getNotificationMode();
      if (oldMode != newMode && updateNotificationMode(oldMode, newMode, true)) {
        tdlib.context().onUpdateAllNotifications();
      }
    }
    adapter.updateAllValuedSettings();
    checkInErrorMode();
  }

  private boolean oneShot;

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    pendingCallRingtonePicker = null;
  }

  @Override
  public void onBlur () {
    super.onBlur();
    pendingCallRingtonePicker = null;
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    if (adapter != null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        makeChannelChecks();
      } else {
        checkInErrorMode();
      }
    }
    checkCallsForDevice(false);
  }

  @Override
  public void onCallProblemsChanged () {
    if (specificSection == Section.CALLS && adapter != null) {
      updateFullScreenAlerts();
      checkInErrorMode();
    }
  }

  @Override
  public void onFocus () {
    super.onFocus();
    wasFocused = true;
    checkCallsForDevice(false);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (oneShot && adapter != null) {
        makeChannelChecks();
      } else {
        oneShot = true;
      }
    }
    if (specificSection == Section.CALLS && adapter != null) {
      adapter.updateValuedSettingById(R.id.btn_passcode);
      adapter.updateValuedSettingById(R.id.btn_passcodeCalls);
      updateCallSettingsReset();
      CallProblems.refresh(tdlib);
    }
  }

  @Override
  public void onActivityResult (int requestCode, int resultCode, Intent data) {
    if (resultCode == Activity.RESULT_OK && (requestCode == Intents.ACTIVITY_RESULT_RINGTONE || requestCode == Intents.ACTIVITY_RESULT_RINGTONE_NOTIFICATION)) {
      final Uri originalUri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);

      String ringtoneUri;
      String name;
      boolean isCallRingtone = requestCode == Intents.ACTIVITY_RESULT_RINGTONE;
      String accountRingtone = isCallRingtone && customChatId != 0 ?
        getAccountCallRingtoneOriginal() : null;
      boolean isAccountRingtone = accountRingtone != null && (originalUri != null ?
        !accountRingtone.isEmpty() &&
          TdlibNotificationManager.isSameCallSound(originalUri, Uri.parse(accountRingtone)) :
        accountRingtone.isEmpty());
      if (isAccountRingtone) {
        ringtoneUri = null;
        name = null;
      } else if (originalUri == null) {
        ringtoneUri = ""; // disabled
        name = null;
      } else if (isCallRingtone &&
        originalUri.equals(android.provider.Settings.System.DEFAULT_RINGTONE_URI)) {
        // System Default as itself, which rings whatever ringtone the system has
        ringtoneUri = originalUri.toString();
        name = null;
      } else if (isCallRingtone && TelegramCallRingtone.isTelegramCall(originalUri)) {
        // The default of the account, or a user's own while the account rings another one
        ringtoneUri = accountRingtone != null ?
          TdlibNotificationManager.getTelegramCallRingtone().toString() :
          null;
        name = null;
      } else {
        name = U.getRingtoneName(originalUri, null);
        String forcedFileName;
        if (customChatId != 0) {
          forcedFileName = null;
        } else if (requestCode == Intents.ACTIVITY_RESULT_RINGTONE) {
          forcedFileName = tdlib.id() + "_ringtone.ogg";
        } else {
          switch (scope.getConstructor()) {
            case TdApi.NotificationSettingsScopePrivateChats.CONSTRUCTOR:
              forcedFileName = tdlib.id() + "_private.ogg";
              break;
            case TdApi.NotificationSettingsScopeGroupChats.CONSTRUCTOR:
              forcedFileName = tdlib.id() + "_group.ogg";
              break;
            case TdApi.NotificationSettingsScopeChannelChats.CONSTRUCTOR:
              forcedFileName = tdlib.id() + "_channel.ogg";
              break;
            default:
              Td.assertNotificationSettingsScope_edff9c28();
              throw Td.unsupported(scope);
          }
        }
        if (TdlibNotificationManager.needsSoundCopy(originalUri)) {
          setCopiedRingtone(getRingtoneViewId(requestCode), originalUri, name, forcedFileName);
          return;
        }
        Uri uri = TdlibNotificationManager.fixSoundUri(originalUri, true, forcedFileName);
        ringtoneUri = uri != null ? uri.toString() : null;
        if (name == null && uri != null) {
          name = uri.getLastPathSegment();
        } else if (StringUtils.isEmpty(ringtoneUri)) {
          name = null;
        }
      }
      int viewId = getRingtoneViewId(requestCode);
      setRingtone(viewId, ringtoneUri, name, !StringUtils.isEmpty(ringtoneUri) && originalUri != null && !originalUri.toString().equals(ringtoneUri) ? originalUri.toString() : null);
    }
  }

  private int getRingtoneViewId (int requestCode) {
    switch (requestCode) {
      case Intents.ACTIVITY_RESULT_RINGTONE:
        return customChatId != 0 ? R.id.btn_customChat_calls_ringtone : R.id.btn_calls_ringtone;
      case Intents.ACTIVITY_RESULT_RINGTONE_NOTIFICATION:
        return customChatId != 0 ? R.id.btn_customChat_sound : R.id.btn_notifications_sound;
      default:
        throw new RuntimeException();
    }
  }

  private void setCopiedRingtone (
    int id,
    Uri originalUri,
    @Nullable String name,
    @Nullable String fileName
  ) {
    String path = originalUri.toString();
    Runnable copy = () -> {
      Uri uri = TdlibNotificationManager.fixSoundUri(originalUri, true, fileName);
      String ringtone = uri != null ? uri.toString() : null;
      String ringtoneName = uri == null ? null : name != null ? name : uri.getLastPathSegment();
      String ringtonePath = uri != null ? path : null;
      if (id == R.id.btn_notifications_sound || id == R.id.btn_customChat_sound) {
        applySound(id, ringtone, ringtoneName, ringtonePath);
      } else {
        setRingtone(id, ringtone, ringtoneName, ringtonePath);
      }
    };
    String savedPath, savedSound, sound;
    if (id == R.id.btn_notifications_sound) {
      savedPath = tdlib.notifications().getDefaultSoundPath(scope);
      savedSound = tdlib.notifications().getSavedDefaultSound(scope);
      sound = tdlib.notifications().getDefaultSound(scope);
    } else if (id == R.id.btn_customChat_sound) {
      savedPath = tdlib.notifications().getCustomSoundPath(customChatId);
      savedSound = tdlib.notifications().getSavedCustomSound(customChatId, null);
      sound = tdlib.notifications().getCustomSound(customChatId, null);
    } else {
      copy.run();
      return;
    }
    boolean isSame = path.equals(savedPath) && savedSound != null && savedSound.equals(sound);
    if (!isSame) {
      boolean isCustom = id == R.id.btn_customChat_sound;
      FutureBool makesChannel =
        () -> isCustom && tdlib.notifications().needsCustomChannel(customChatId);
      changeChannel(isCustom ? null : scope, isCustom ? customChatId : 0, makesChannel, true, copy);
    }
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private void checkCallChannelSetting () {
    boolean hasMore = callChatId != 0 && tdlib.notifications().hasCustomCallSettings(callChatId);
    if (hasMore == callHasMore) {
      return;
    }
    callHasMore = hasMore;
    if (hasMore) {
      int i = adapter.indexOfViewById(R.id.btn_customChat_calls_ringtone);
      if (i == -1) {
        throw new IllegalStateException();
      }
      adapter.getItems().add(i + 1, new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      adapter.getItems().add(i + 2, newCallChannelItem());
      adapter.notifyItemRangeInserted(i + 1, 2);
    } else {
      int i = adapter.indexOfViewById(R.id.btn_customChat_calls_channel);
      if (i == -1) {
        throw new IllegalStateException();
      }
      adapter.removeRange(i - 1, 2);
    }
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private void makeChannelChecks () {
    adapter.updateAllValuedSettings(); // TODO optimize
    onNotificationSettingsChanged();
  }

  private void onNotificationSettingsChanged () {
    updateFullScreenAlerts();
    updateCallSettingsReset();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (customChatId != 0) {
        boolean hasCustomSettings = tdlib.notifications().hasCustomChatSettings(customChatId);
        if (hasCustomSettings != this.customHasMore) {
          this.customHasMore = hasCustomSettings;
          if (hasCustomSettings) {
            int i;
            i = adapter.indexOfViewById(ChatId.isSecret(customChatId) ? R.id.btn_customChat_led : R.id.btn_customChat_preview);
            if (i == -1) {
              throw new IllegalStateException();
            }
            adapter.getItems().add(i + 1, new ListItem(ListItem.TYPE_SEPARATOR_FULL));
            adapter.getItems().add(i + 2, new ListItem(ListItem.TYPE_SETTING, R.id.btn_customChat_channel, 0, R.string.NotificationChannelMore));
            adapter.notifyItemRangeInserted(i + 1, 2);
          } else {
            int i = adapter.indexOfViewById(R.id.btn_customChat_channel);
            if (i == -1) {
              throw new IllegalStateException();
            }
            adapter.removeRange(i - 1, 2);
          }
        }
        checkCallChannelSetting();
      } else {
        checkPrioritySetting();
      }
      checkVibrateAndSoundSettings();
      checkInErrorMode();
      checkSnoozeStyle();
    }
  }

  private long lastPlayTime;
  private HashMap<String, Ringtone> ringtoneMap;

  private void playRingtone (RingtoneItem item) {
    if (item.getUri().equals(Uri.EMPTY)) {
      return;
    }

    if (System.currentTimeMillis() - lastPlayTime <= 100) {
      return;
    }
    lastPlayTime = System.currentTimeMillis();

    Ringtone ringtone = null;
    if (ringtoneMap == null) {
      ringtoneMap = new HashMap<>();
    } else {
      ringtone = ringtoneMap.get(item.getUri().toString());
    }

    try {
      if (ringtone == null) {
        ringtone = RingtoneManager.getRingtone(context(), item.getUri());
        if (ringtone != null) {
          ringtoneMap.put(item.getUri().toString(), ringtone);
        }
      } else {
        ringtone.stop();
      }
      stopSounds();
    } catch (Throwable t) {
      Log.w(t);
    }
    if (ringtone != null) {
      try {
        ringtone.play();
      } catch (Throwable t) {
        Log.w(t);
      }
    }
  }

  @Override
  public void onPopupDismiss (PopupLayout popup) {
    try {
      Vibrator v = (Vibrator) UI.getContext().getSystemService(Context.VIBRATOR_SERVICE);
      if (v != null) {
        v.cancel();
      }
    } catch (Throwable t) {
      Log.w("Cannot vibrate", t);
    }
    stopSounds();
  }

  private void stopSounds () {
    if (ringtoneMap != null) {
      for (Ringtone ringtoneSound : ringtoneMap.values()) {
        try { ringtoneSound.stop(); } catch (Throwable ignored) { }
      }
    }
  }

  private boolean isCommonScreen () {
    return scope == null && customChatId == 0 && specificSection == Section.DEFAULT;
  }

  @Override
  public void destroy () {
    super.destroy();
    stopSounds();
    tdlib.listeners().unsubscribeFromSettingsUpdates(this);
    tdlib.settings().removeNotificationProblemAvailabilityChangeListener(this);
    tdlib.context().global().removeTokenStateListener(this);
    tdlib.context().global().removeCallProblemsListener(this);
    if (customChatId != 0) {
      tdlib.listeners().unsubscribeFromChatUpdates(customChatId, this);
    }
    if (isCommonScreen()) {
      tdlib.listeners().removeOptionListener(this);
    }
  }

  @Override
  public void onChatTitleChanged (long chatId, String title) {
    runOnUiThreadOptional(() -> {
      if (headerCell != null) {
        headerCell.setSubtitle(tdlib.chatTitle(chatId));
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (TdApi.NotificationSettingsScope scope, TdApi.ScopeNotificationSettings settings) {
    invalidateNotificationSettings(scope, false);
  }

  @Override
  public void onNotificationSettingsChanged (long chatId, TdApi.ChatNotificationSettings settings) {
    invalidateNotificationSettings(chatId, false);
  }

  private void invalidateNotificationSettings (TdApi.NotificationSettingsScope scope, boolean channelChanged) {
    tdlib.ui().post(() -> {
      if (!isDestroyed()) {
        TdApi.NotificationSettingsScope currentScope = this.scope != null ? this.scope : this.customChatId != 0 ? tdlib.notifications().scope(customChatId) : null;
        if (currentScope == null) {
          adapter.updateAllValuedSettingsById(R.id.btn_notifications_snooze);
          adapter.updateValuedSettingById(R.id.btn_calls_vibrate);
          adapter.updateValuedSettingById(R.id.btn_calls_ringtone);
          adapter.updateValuedSettingById(R.id.btn_calls_channel);
          if (channelChanged) {
            checkInErrorMode();
          }
        } else if (currentScope.getConstructor() == scope.getConstructor()) {
          if (customChatId != 0) {
            invalidateNotificationSettings(customChatId, channelChanged);
          } else {
            checkSnoozeStyle();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channelChanged) {
              makeChannelChecks();
            } else {
              adapter.updateValuedSettingById(R.id.btn_notifications_preview);
              checkContentPreview(tdlib.notifications().defaultShowPreview(scope), R.id.btn_notifications_preview, R.id.btn_notifications_contentPreview);
            }
          }
        }
      }
    });
  }

  private void invalidateNotificationSettings (long chatId, boolean channelChanged) {
    tdlib.ui().post(() -> {
      if (!isDestroyed()) {
        if (chatId != 0 && customChatId == chatId) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channelChanged) {
            makeChannelChecks();
          } else {
            adapter.updateValuedSettingById(R.id.btn_customChat_preview);
          }
        }
      }
    });
  }

  @Override
  @RequiresApi(Build.VERSION_CODES.O)
  public void onNotificationChannelChanged (TdApi.NotificationSettingsScope scope) {
    invalidateNotificationSettings(scope, true);
  }

  @Override
  public void onNotificationChannelChanged (long chatId) {
    invalidateNotificationSettings(chatId, true);
  }

  @Override
  public void onApplySettings (@IdRes int id, SparseArrayCompat<String> result) {
    if (id == R.id.btn_notifications_sound ||
      id == R.id.btn_calls_ringtone ||
      id == R.id.btn_customChat_sound ||
      id == R.id.btn_customChat_calls_ringtone) {
      if (result.size() == 1) {
        ArrayList<RingtoneItem> ringtoneItems = isRingtone(id) ? getCallRingtones() : getNotificationSounds();
        final String ringtonePath = result.valueAt(0);
        for (RingtoneItem item : ringtoneItems) {
          if (ringtonePath.equals(item.getUri().toString())) {
            boolean isDefault = item.isDefault();
            String ringtone = isDefault ? null : item.getUri().toString();
            String name = isDefault ? null : item.getName();
            setRingtone(id, ringtone, name, null);
            break;
          }
        }
      }
    }
  }

  private void setRingtone (int id, @Nullable String ringtone, @Nullable String name, @Nullable String path) {
    if (id == R.id.btn_notifications_sound) {
      boolean isChanged = tdlib.notifications().isDefaultSoundChanged(scope, ringtone, name, path);
      changeChannel(scope, 0, isChanged, () -> applySound(id, ringtone, name, path));
      return;
    }
    boolean ok;
    if (id == R.id.btn_calls_ringtone) {
      ok = tdlib.notifications().setCallRingtone(ringtone, name, path);
    } else if (id == R.id.btn_customChat_sound) {
      boolean isChanged = !TdlibNotificationManager.compareSounds(
        TdlibNotificationManager.fixSoundUri(ringtone),
        tdlib.notifications().getCustomSound(customChatId, null)
      );
      FutureBool makesChannel =
        () -> ringtone != null && tdlib.notifications().needsCustomChannel(customChatId);
      changeChannel(
        null,
        customChatId,
        makesChannel,
        isChanged,
        () -> applySound(id, ringtone, name, path)
      );
      return;
    } else if (id == R.id.btn_customChat_calls_ringtone) {
      tdlib.notifications().setCustomCallRingtone(callChatId, ringtone, name, path);
      ok = true;
    } else {
      throw new IllegalStateException("Stub");
    }
    if (ok) {
      adapter.updateValuedSettingById(id);
      onNotificationSettingsChanged();
    }
  }

  private void applySound (
    int id,
    @Nullable String ringtone,
    @Nullable String name,
    @Nullable String path
  ) {
    if (id == R.id.btn_notifications_sound) {
      if (!tdlib.notifications().setDefaultSound(scope, ringtone, name, path)) {
        return;
      }
    } else {
      tdlib.notifications().setCustomSound(customChatId, ringtone, name, path);
    }
    adapter.updateValuedSettingById(id);
    onNotificationSettingsChanged();
  }

  private void changeChannel (
    @Nullable TdApi.NotificationSettingsScope scope,
    long customChatId,
    boolean isChanged,
    Runnable change
  ) {
    changeChannel(scope, customChatId, null, isChanged, change);
  }

  private void changeChannel (
    @Nullable TdApi.NotificationSettingsScope scope,
    long customChatId,
    @Nullable FutureBool makesChannel,
    boolean isChanged,
    Runnable change
  ) {
    CharSequence warning = null;
    if (isChanged && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      boolean isNewCustomChannel = customChatId != 0 && makesChannel != null &&
        makesChannel.getBoolValue() &&
        !tdlib.notifications().hasCustomChatSettings(customChatId);
      warning = findConversationSettingsReset(scope, customChatId, isNewCustomChannel);
    }
    if (warning != null) {
      showWarning(warning, isConfirmed -> {
        if (isConfirmed) {
          change.run();
        }
      });
    } else {
      change.run();
    }
  }

  @RequiresApi(Build.VERSION_CODES.R)
  @Nullable
  private CharSequence findConversationSettingsReset (
    @Nullable TdApi.NotificationSettingsScope scope,
    long customChatId,
    boolean isNewCustomChannel
  ) {
    StringBuilder conversations = new StringBuilder();
    for (android.app.NotificationChannel channel :
      tdlib.notifications().findConversationChannels(scope, customChatId, isNewCustomChannel)) {
      List<String> settings = new ArrayList<>();
      int changedInSystem = TdlibNotificationChannelGroup.getSystemSettings(channel) ^
        TdlibNotificationChannelGroup.findMadeSystemSettings(tdlib, channel);
      if (BitwiseUtils.hasFlag(changedInSystem, TdlibNotificationChannelGroup.SYSTEM_PRIORITY)) {
        settings.add(Lang.getString(R.string.ConversationPriority));
      }
      if (BitwiseUtils.hasFlag(changedInSystem, TdlibNotificationChannelGroup.SYSTEM_BUBBLES)) {
        settings.add(Lang.getString(R.string.ConversationBubbles));
      }
      if (BitwiseUtils.hasFlag(changedInSystem,
        TdlibNotificationChannelGroup.SYSTEM_OVERRIDE_DND)) {
        settings.add(Lang.getString(R.string.ConversationOverrideDnd));
      }
      if (BitwiseUtils.hasFlag(changedInSystem, TdlibNotificationChannelGroup.SYSTEM_LOCK_SCREEN)) {
        settings.add(Lang.getString(R.string.ConversationLockScreen));
      }
      if (BitwiseUtils.hasFlag(changedInSystem, TdlibNotificationChannelGroup.SYSTEM_DEMOTED)) {
        settings.add(Lang.getString(R.string.ConversationDemoted));
      }
      if (isNewCustomChannel) {
        int changed = TdlibNotificationChannelGroup.findChangedSettings(channel);
        if ((changed & TdlibNotificationChannelGroup.CHANGED_IMPORTANCE) != 0) {
          settings.add(Lang.getString(R.string.ConversationImportance));
        }
        if ((changed & TdlibNotificationChannelGroup.CHANGED_SOUND) != 0) {
          settings.add(Lang.getString(R.string.ConversationSound));
        }
        if ((changed & TdlibNotificationChannelGroup.CHANGED_VIBRATION) != 0) {
          settings.add(Lang.getString(R.string.ConversationVibration));
        }
        if ((changed & TdlibNotificationChannelGroup.CHANGED_LIGHTS) != 0) {
          settings.add(Lang.getString(R.string.ConversationLights));
        }
        if ((changed & TdlibNotificationChannelGroup.CHANGED_BADGE) != 0) {
          settings.add(Lang.getString(R.string.ConversationBadge));
        }
      }
      if (settings.isEmpty()) {
        continue;
      }
      long chatId = TdlibNotificationUtils.findShortcutChatId(tdlib, channel.getConversationId());
      String title = chatId != 0 ? tdlib.chatTitle(chatId) : null;
      if (StringUtils.isEmpty(title)) {
        title = channel.getName().toString();
      }
      if (conversations.length() > 0) {
        conversations.append('\n');
      }
      conversations.append(Lang.getString(
        R.string.format_conversationSettings,
        title,
        TextUtils.join(Lang.getConcatSeparator(), settings)
      ));
    }
    if (conversations.length() == 0) {
      return null;
    }
    return Lang.getString(
      isNewCustomChannel ?
        R.string.ConversationSettingsNewChannelWarning :
        R.string.ConversationSettingsResetWarning,
      conversations
    );
  }

  private static int convertIdToPriorityOrImportance (@IdRes int id) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (id == R.id.btn_importanceHigh) {
        return NotificationManager.IMPORTANCE_HIGH;
      } else if (id == R.id.btn_importanceDefault) {
        return NotificationManager.IMPORTANCE_DEFAULT;
      } else if (id == R.id.btn_importanceLow) {
        return NotificationManager.IMPORTANCE_LOW;
      } else if (id == R.id.btn_importanceMin) {
        return NotificationManager.IMPORTANCE_MIN;
      }
    } else {
      if (id == R.id.btn_priorityLow) {
        return Notification.PRIORITY_LOW;
      } else if (id == R.id.btn_priorityMax) {
        return Notification.PRIORITY_MAX;
      } else if (id == R.id.btn_priorityHigh) {
        return Notification.PRIORITY_HIGH;
      }
    }
    throw new IllegalArgumentException("id == " + Lang.getResourceEntryName(id));
  }

  @Override
  public void onApplySettings (@IdRes int id, SparseIntArray result) {
    if (id == R.id.btn_notifications_priorityOrImportance || id == R.id.btn_customChat_priorityOrImportance) {
      int resultId = result.get(id);
      if (resultId == 0)
        return;
      int priorityOrImportance = convertIdToPriorityOrImportance(resultId);
      if (id == R.id.btn_notifications_priorityOrImportance) {
        boolean isChanged =
          tdlib.notifications().getDefaultPriorityOrImportance(scope) != priorityOrImportance;
        changeChannel(scope, 0, isChanged, () -> {
          if (tdlib.notifications().setDefaultPriorityOrImportance(scope, priorityOrImportance)) {
            adapter.updateValuedSettingById(id);
            onNotificationSettingsChanged();
          }
        });
        return;
      } else if (id == R.id.btn_customChat_priorityOrImportance) {
        int defaultPriorityOrImportance = tdlib.notifications().getDefaultPriorityOrImportance(tdlib.notifications().scope(customChatId));
        int customPriorityOrImportance = priorityOrImportance == defaultPriorityOrImportance ?
          TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET : priorityOrImportance;
        boolean isChanged = customPriorityOrImportance !=
          tdlib.notifications().getCustomPriorityOrImportance(
            customChatId,
            TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET
          );
        FutureBool makesChannel =
          () -> customPriorityOrImportance != TdlibNotificationManager.PRIORITY_OR_IMPORTANCE_UNSET;
        changeChannel(null, customChatId, makesChannel, isChanged, () -> {
          tdlib.notifications()
            .setCustomPriorityOrImportance(customChatId, customPriorityOrImportance);
          adapter.updateValuedSettingById(id);
          onNotificationSettingsChanged();
        });
      } else {
        throw new IllegalStateException();
      }
    } else if (id == R.id.btn_notifications_vibrate || id == R.id.btn_customChat_vibrate ||
      id == R.id.btn_calls_vibrate || id == R.id.btn_customChat_calls_vibrate) {
      boolean vibrateOnlyIfSilent = false;
      if (result.get(R.id.btn_vibrateOnlyIfSilent) != 0) {
        result.delete(R.id.btn_vibrateOnlyIfSilent);
        vibrateOnlyIfSilent = true;
      }
      if (result.size() == 1) {
        int vibrateType;
        final int resultId = result.valueAt(0);
        if (resultId == R.id.btn_long) {
          vibrateType = TdlibNotificationManager.VIBRATE_MODE_LONG;
        } else if (resultId == R.id.btn_short) {
          vibrateType = TdlibNotificationManager.VIBRATE_MODE_SHORT;
        } else if (resultId == R.id.btn_disabled) {
          vibrateType = TdlibNotificationManager.VIBRATE_MODE_DISABLED;
        } else if (resultId == R.id.btn_enabled) {
          vibrateType = TdlibNotificationManager.VIBRATE_MODE_ENABLED;
        } else {
          vibrateType = TdlibNotificationManager.VIBRATE_MODE_DEFAULT;
        }
        if (isRingtone(id)) {
          int savedMode = id == R.id.btn_calls_vibrate ?
            tdlib.notifications().getCallVibrateMode() :
            tdlib.notifications().getCustomCallVibrateModeForChat(callChatId);
          // A short or a long vibration saved before shows as on, which keeps it when chosen
          if (getCallVibrateChoice(id, savedMode) == vibrateType) {
            vibrateType = savedMode;
          }
        }
        boolean ok;
        if (id == R.id.btn_notifications_vibrate) {
          int vibrateMode = vibrateType;
          boolean onlyIfSilent = vibrateOnlyIfSilent;
          boolean isChanged =
            tdlib.notifications().isDefaultVibrateModeChanged(scope, vibrateMode, onlyIfSilent);
          changeChannel(scope, 0, isChanged, () -> {
            if (tdlib.notifications().setDefaultVibrateMode(scope, vibrateMode, onlyIfSilent)) {
              adapter.updateValuedSettingById(id);
              onNotificationSettingsChanged();
            }
          });
          return;
        } else if (id == R.id.btn_calls_vibrate) {
          ok = tdlib.notifications().setCallVibrate(vibrateType, vibrateOnlyIfSilent);
        } else if (id == R.id.btn_customChat_vibrate) {
          int vibrateMode = vibrateType;
          boolean onlyIfSilent = vibrateOnlyIfSilent;
          boolean isChanged = vibrateMode != tdlib.notifications()
            .getCustomVibrateMode(customChatId, TdlibNotificationManager.VIBRATE_MODE_DEFAULT);
          FutureBool makesChannel = () ->
            vibrateMode != TdlibNotificationManager.VIBRATE_MODE_DEFAULT &&
              tdlib.notifications().needsCustomChannel(customChatId);
          changeChannel(null, customChatId, makesChannel, isChanged, () -> {
            tdlib.notifications().setCustomVibrateMode(customChatId, vibrateMode, onlyIfSilent);
            adapter.updateValuedSettingById(id);
            onNotificationSettingsChanged();
          });
          return;
        } else if (id == R.id.btn_customChat_calls_vibrate) {
          tdlib.notifications().setCustomCallVibrate(callChatId, vibrateType, vibrateOnlyIfSilent);
          ok = true;
        } else {
          throw new IllegalStateException();
        }
        if (ok) {
          adapter.updateValuedSettingById(id);
          onNotificationSettingsChanged();
        }
      }
    }
  }

  @Override
  public void onNotificationProblemsAvailabilityChanged (Tdlib tdlib, boolean available) {
    runOnUiThreadOptional(this::checkInErrorMode);
  }

  @Override
  public void onTokenStateChanged (int newState, @Nullable String error, @Nullable Throwable fullError) {
    runOnUiThreadOptional(this::checkInErrorMode);
  }
}
