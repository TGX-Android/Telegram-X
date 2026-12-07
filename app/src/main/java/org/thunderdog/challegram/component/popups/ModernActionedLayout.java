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
package org.thunderdog.challegram.component.popups;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.component.attach.MediaBottomBaseController;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.UI;

public class ModernActionedLayout extends MediaLayout {
  private MediaBottomBaseController<?> curController;

  public static void showGiftCode (ViewController<?> context, String code, @Nullable TdApi.MessagePremiumGiftCode giftCodeContent, @NonNull TdApi.PremiumGiftCodeInfo giftCodeInfo) {
    if (context.getKeyboardState()) {
      context.hideSoftwareKeyboard();
      UI.post(() -> showGiftCode(context, code, giftCodeContent, giftCodeInfo), 100);
      return;
    }
    showMal(context, (mal) -> new GiftCodeController(mal, code, giftCodeContent, giftCodeInfo));
  }

  public static void showMessageSeen (ViewController<?> context, TGMessage msg, TdApi.MessageViewers viewers) {
    showMal(context, (mal) -> new MessageSeenController(mal, msg, viewers));
  }

  public static void showJoinRequests (ViewController<?> context, long chatId, TdApi.ChatJoinRequestsInfo requestsInfo) {
    showDeferredMal(context, (mal) -> new JoinRequestsController(mal, chatId, requestsInfo));
  }

  public static void showCodeLanguages (
    ViewController<?> context,
    boolean overlayStatusBar,
    String language,
    @Nullable String detectedLanguage,
    CodeLanguageController.Delegate delegate
  ) {
    final Runnable show = () -> showMal(context, overlayStatusBar, (mal) ->
      new CodeLanguageController(mal, language, detectedLanguage, delegate)
    );
    final BaseActivity activity = context.context();
    if (activity.isCodeLanguagesWaiting()) {
      return;
    }
    if (!context.getKeyboardState()) {
      show.run();
      return;
    }
    // At its full height, so only once the keyboard has closed and the window stopped changing
    activity.setCodeLanguagesWaiting(true);
    context.hideSoftwareKeyboard();
    final View root = activity.getRootView();
    root.postOnAnimation(new Runnable() {
      private int lastHeight = -1, stableFrames, frames;

      @Override
      public void run () {
        final int height = root.getHeight();
        stableFrames = height == lastHeight && !context.getKeyboardState() ? stableFrames + 1 : 0;
        lastHeight = height;
        if (context.isDestroyed()) {
          activity.setCodeLanguagesWaiting(false);
        } else if (stableFrames >= 3 || ++frames >= 60) {
          activity.setCodeLanguagesWaiting(false);
          show.run();
        } else {
          root.postOnAnimation(this);
        }
      }
    });
  }

  public static void showJoinDialog (ViewController<?> context, TdApi.ChatInviteLinkInfo inviteLinkInfo, Runnable onJoinClicked) {
    showMal(context, (mal) -> new JoinDialogController(mal, inviteLinkInfo, onJoinClicked));
  }

  public ModernActionedLayout (ViewController<?> context) {
    super(context);
  }

  public void setController (MediaBottomBaseController<?> controller) {
    controller.getValue();
    curController = controller;
  }

  @Override
  public MediaBottomBaseController<?> createControllerForIndex (int index) {
    return curController;
  }

  // Helpers

  interface MalDataProvider <VC extends MediaBottomBaseController<?>> {
    VC provide(ModernActionedLayout layout);
  }

  private static void showMal (ViewController<?> context, MalDataProvider<?> provider) {
    showMal(context, false, provider);
  }

  private static void showMal (
    ViewController<?> context,
    boolean overlayStatusBar,
    MalDataProvider<?> provider
  ) {
    ModernActionedLayout mal = new ModernActionedLayout(context);
    mal.setController(provider.provide(mal));
    mal.initCustom();
    mal.show(overlayStatusBar);
  }

  private static void showDeferredMal (ViewController<?> context, MalDataProvider<?> provider) {
    ModernActionedLayout mal = new ModernActionedLayout(context);
    MediaBottomBaseController<?> controller = provider.provide(mal);
    controller.postOnAnimationExecute(mal::show);
    mal.setController(controller);
    mal.initCustom();
  }
}