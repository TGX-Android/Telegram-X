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
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.StringUtils;
import tgx.app.PasskeyCallback;
import tgx.flavor.Passkeys;

public class SettingsPasskeysController
  extends RecyclerViewController<SettingsPasskeysController.Args>
  implements View.OnClickListener {
  public interface Listener {
    void onPasskeysChanged (TdApi.Passkey[] passkeys);
  }

  public static class Args {
    public final boolean addPasskey;
    public final @Nullable TdApi.Passkey[] passkeys;
    public final @Nullable Listener listener;

    public Args (
      boolean addPasskey,
      @Nullable TdApi.Passkey[] passkeys,
      @Nullable Listener listener
    ) {
      this.addPasskey = addPasskey;
      this.passkeys = passkeys;
      this.listener = listener;
    }
  }

  public static boolean isAvailable (Tdlib tdlib) {
    return Passkeys.isSupported() && tdlib.options().canUseLoginPasskey;
  }

  public static CharSequence passkeysValue (@Nullable TdApi.Passkey[] passkeys) {
    if (passkeys == null) {
      return Lang.getString(R.string.LoadingInformation);
    }
    switch (passkeys.length) {
      case 0:
        return Lang.getString(R.string.Off);
      case 1:
        return passkeyName(passkeys[0]);
      default:
        return Lang.pluralBold(R.string.xPasskeys, passkeys.length);
    }
  }

  private static String passkeyName (TdApi.Passkey passkey) {
    if (StringUtils.isEmpty(passkey.name)) {
      return Lang.getString(R.string.PasskeyUnnamed);
    }
    return passkey.name;
  }

  private static String passkeyDate (TdApi.Passkey passkey) {
    if (passkey.lastUsageDate != 0) {
      String date = Lang.getRelativeTimestamp(passkey.lastUsageDate, TimeUnit.SECONDS);
      return Lang.getString(R.string.PasskeyLastUsedDate, date);
    }
    String date = Lang.getRelativeTimestamp(passkey.additionDate, TimeUnit.SECONDS);
    return Lang.getString(R.string.PasskeyCreatedDate, date);
  }

  public SettingsPasskeysController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_passkeys;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Passkeys);
  }

  private SettingsAdapter adapter;
  private @Nullable List<TdApi.Passkey> passkeys;
  private @Nullable TdApi.Error error;
  private boolean needAddPasskey;
  private boolean isAddingPasskey;
  private @Nullable CancellationSignal passkeyCreation;

  @Override
  public void setArguments (Args args) {
    super.setArguments(args);
    needAddPasskey = args.addPasskey;
    if (args.passkeys != null) {
      passkeys = new ArrayList<>(Arrays.asList(args.passkeys));
    }
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return passkeys == null && error == null;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (item.getId() == R.id.btn_passkey) {
          view.setData(passkeyDate((TdApi.Passkey) item.getData()));
        }
      }
    };
    buildCells();
    recyclerView.setAdapter(adapter);
    if (passkeys == null) {
      tdlib.send(new TdApi.GetLoginPasskeys(), (result, error) -> runOnUiThreadOptional(() -> {
        if (error != null) {
          this.error = error;
        } else {
          passkeys = new ArrayList<>(Arrays.asList(result.passkeys));
          notifyPasskeysChanged();
        }
        buildCells();
        executeScheduledAnimation();
        addPasskeyIfNeeded();
      }));
    }
  }

  @Override
  public void onFocus () {
    super.onFocus();
    addPasskeyIfNeeded();
  }

  private void addPasskeyIfNeeded () {
    if (needAddPasskey && passkeys != null && isFocused()) {
      needAddPasskey = false;
      addPasskey();
    }
  }

  private void notifyPasskeysChanged () {
    Args args = getArguments();
    if (passkeys != null && args != null && args.listener != null) {
      args.listener.onPasskeysChanged(passkeys.toArray(new TdApi.Passkey[0]));
    }
  }

  private ListItem newPasskeyItem (TdApi.Passkey passkey) {
    return new ListItem(
      ListItem.TYPE_VALUED_SETTING,
      R.id.btn_passkey,
      R.drawable.baseline_vpn_key_24,
      passkeyName(passkey)
    ).setData(passkey);
  }

  private static ListItem newAddPasskeyItem () {
    return new ListItem(
      ListItem.TYPE_SETTING,
      R.id.btn_addPasskey,
      R.drawable.baseline_add_24,
      R.string.PasskeyAdd
    ).setTextColorId(ColorId.textNeutral);
  }

  private boolean canAddPasskey () {
    return passkeys != null && passkeys.size() < tdlib.options().loginPasskeyCountMax;
  }

  private void buildCells () {
    List<ListItem> items = new ArrayList<>();
    if (error != null) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, TD.toErrorString(error), false));
    } else if (passkeys == null) {
      return;
    } else if (passkeys.isEmpty()) {
      CharSequence intro = Strings.replaceBoldTokens(
        Lang.getString(R.string.PasskeysIntro),
        ColorId.background_textLight
      );
      int icon = R.drawable.baseline_vpn_key_96;
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, 0, icon, intro, false));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_addPasskey, 0, R.string.PasskeyCreate));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      if (Passcode.instance().isEnabled()) {
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.PasskeysPasscodeInfo));
      }
    } else {
      items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (TdApi.Passkey passkey : passkeys) {
        if (items.size() > 2) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        }
        items.add(newPasskeyItem(passkey));
      }
      if (canAddPasskey()) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(newAddPasskeyItem());
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.PasskeysInfo));
      if (Passcode.instance().isEnabled()) {
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.PasskeysPasscodeInfo));
      }
    }
    adapter.setItems(items, false);
  }

  @Override
  public void onClick (View v) {
    final int viewId = v.getId();
    if (viewId == R.id.btn_addPasskey) {
      addPasskey();
    } else if (viewId == R.id.btn_passkey) {
      confirmPasskeyRemoval((TdApi.Passkey) ((ListItem) v.getTag()).getData());
    }
  }

  private void confirmPasskeyRemoval (TdApi.Passkey passkey) {
    showOptions(
      Lang.getStringBold(R.string.PasskeyDeleteInfo, passkeyName(passkey)),
      new int[] {R.id.btn_deletePasskey, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.PasskeyDelete), Lang.getString(R.string.Cancel)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24},
      (itemView, id) -> {
        if (id == R.id.btn_deletePasskey) {
          removePasskey(passkey);
        }
        return true;
      }
    );
  }

  private void removePasskey (TdApi.Passkey passkey) {
    TdApi.Function<TdApi.Ok> function = new TdApi.RemoveLoginPasskey(passkey.id);
    tdlib.send(function, (ok, error) -> runOnUiThreadOptional(() -> {
      if (error != null) {
        UI.showError(error);
      } else {
        onPasskeyRemoved(passkey);
      }
    }));
  }

  private void onPasskeyRemoved (TdApi.Passkey passkey) {
    int index = passkeys != null ? passkeys.indexOf(passkey) : -1;
    if (index == -1) {
      return;
    }
    passkeys.remove(index);
    if (passkeys.isEmpty()) {
      buildCells();
    } else {
      int position = adapter.indexOfViewByData(passkey);
      adapter.removeRange(index == 0 ? position : position - 1, 2);
      if (canAddPasskey() && adapter.indexOfViewById(R.id.btn_addPasskey) == -1) {
        int lastPosition = adapter.indexOfViewByData(passkeys.get(passkeys.size() - 1));
        adapter.addItems(
          lastPosition + 1,
          new ListItem(ListItem.TYPE_SEPARATOR_FULL),
          newAddPasskeyItem()
        );
      }
    }
    notifyPasskeysChanged();
  }

  private void addPasskey () {
    if (isAddingPasskey || passkeys == null) {
      return;
    }
    if (!canAddPasskey()) {
      String max = Integer.toString(tdlib.options().loginPasskeyCountMax);
      UI.showToast(Lang.getString(R.string.PasskeysLimit, max), Toast.LENGTH_SHORT);
      return;
    }
    isAddingPasskey = true;
    TdApi.Function<TdApi.Text> function = new TdApi.GetPasskeyParameters();
    tdlib.send(function, (parameters, error) -> runOnUiThreadOptional(() -> {
      if (error != null) {
        isAddingPasskey = false;
        showPasskeyError(error);
        return;
      }
      passkeyCreation = Passkeys.createPasskey(context, parameters.text, newPasskeyCallback());
    }));
  }

  private PasskeyCallback<TdApi.AddLoginPasskey> newPasskeyCallback () {
    return new PasskeyCallback<TdApi.AddLoginPasskey>() {
      @Override
      public void onPasskey (TdApi.AddLoginPasskey request) {
        passkeyCreation = null;
        tdlib.send(request, (passkey, error) -> runOnUiThreadOptional(() -> {
          isAddingPasskey = false;
          if (error != null) {
            showPasskeyError(error);
          } else {
            onPasskeyAdded(passkey);
          }
        }));
      }

      @Override
      public void onPasskeyCancelled () {
        passkeyCreation = null;
        isAddingPasskey = false;
      }

      @Override
      public void onPasskeyUnavailable () {
        passkeyCreation = null;
        isAddingPasskey = false;
        openAlert(R.string.PasskeyNoProvider, Lang.getString(R.string.PasskeyNoProviderInfo));
      }

      @Override
      public void onPasskeyError (@NonNull String message) {
        passkeyCreation = null;
        isAddingPasskey = false;
        Log.w("Passkey creation failed: %s", message);
        UI.showToast(R.string.PasskeyCreateError, Toast.LENGTH_LONG);
      }
    };
  }

  private void onPasskeyAdded (TdApi.Passkey passkey) {
    if (passkeys == null) {
      return;
    }
    passkeys.add(passkey);
    if (passkeys.size() == 1) {
      buildCells();
    } else {
      int lastPosition = adapter.indexOfViewByData(passkeys.get(passkeys.size() - 2));
      adapter.addItems(
        lastPosition + 1,
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        newPasskeyItem(passkey)
      );
      int addPosition = adapter.indexOfViewById(R.id.btn_addPasskey);
      if (!canAddPasskey() && addPosition != -1) {
        adapter.removeRange(addPosition - 1, 2);
      }
    }
    notifyPasskeysChanged();
    UI.showToast(Lang.getString(R.string.PasskeyAdded, passkeyName(passkey)), Toast.LENGTH_LONG);
    for (TdApi.SuggestedAction action : tdlib.getSuggestedActions()) {
      if (action.getConstructor() == TdApi.SuggestedActionAddLoginPasskey.CONSTRUCTOR) {
        tdlib.send(new TdApi.HideSuggestedAction(action), tdlib.typedOkHandler());
      }
    }
  }

  private static void showPasskeyError (TdApi.Error error) {
    if ("FRESH_RESET_AUTHORISATION_FORBIDDEN".equals(error.message)) {
      UI.showToast(R.string.PasskeyFreshSession, Toast.LENGTH_LONG);
    } else {
      UI.showError(error);
    }
  }

  @Override
  public void destroy () {
    super.destroy();
    if (passkeyCreation != null) {
      passkeyCreation.cancel();
      passkeyCreation = null;
    }
  }
}
