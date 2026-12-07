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
 * File created on 07/02/2017
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Rect;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibContext;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.widget.FillingDecoration;
import org.thunderdog.challegram.widget.MaterialEditTextGroup;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.text.AcceptFilter;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import tgx.td.Td;

public class EditProxyController extends EditBaseController<EditProxyController.Args> implements SettingsAdapter.TextChangeListener, Menu, View.OnClickListener {
  public static final int MODE_SOCKS5 = 1;
  public static final int MODE_MTPROTO = 2;
  public static final int MODE_HTTP = 3;
  public static final int MODE_WEB = 4;

  public static class Args {
    public int mode;
    public Settings.Proxy existingProxy;

    public Args (int mode) {
      this.mode = mode;
    }

    public Args (Settings.Proxy proxy) {
      switch (proxy.proxy.type.getConstructor()) {
        case TdApi.ProxyTypeSocks5.CONSTRUCTOR:
          this.mode = MODE_SOCKS5;
          break;
        case TdApi.ProxyTypeMtproto.CONSTRUCTOR:
          this.mode = MODE_MTPROTO;
          break;
        case TdApi.ProxyTypeHttp.CONSTRUCTOR:
          this.mode = MODE_HTTP;
          break;
        case TdApi.ProxyTypeWeb.CONSTRUCTOR:
          this.mode = MODE_WEB;
          break;
        default:
          Td.assertProxyType_40673e07();
          // By the type only: the proxy itself holds its secret
          final int constructor = proxy.proxy.type.getConstructor();
          throw new UnsupportedOperationException(Integer.toString(constructor));
      }
      this.existingProxy = proxy;
    }
  }

  public EditProxyController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public CharSequence getName () {
    switch (getArgumentsStrict().mode) {
      case MODE_SOCKS5:
        return Lang.getString(R.string.Socks5Proxy);
      case MODE_MTPROTO:
        return Lang.getString(R.string.MtprotoProxy);
      case MODE_HTTP:
        return Lang.getString(R.string.HttpProxy);
      case MODE_WEB:
        return Lang.getString(R.string.WebProxy);
    }
    return "";
  }

  @Override
  public int getId () {
    return R.id.controller_proxy;
  }

  private SettingsAdapter adapter;
  private ListItem server, port, path;

  private ListItem username, password;
  private ListItem secret;
  private ListItem tcpOnly;

  @Override
  protected int getRecyclerBackgroundColorId () {
    return ColorId.background;
  }

  @Override
  protected void onCreateView (Context context, FrameLayoutFix contentView, RecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void modifyEditText (ListItem item, ViewGroup parent, MaterialEditTextGroup editText) {
        final int itemId = item.getId();
        if (itemId == R.id.edit_proxy_server || itemId == R.id.edit_proxy_path) {
          editText.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
          editText.getEditText().setIsPassword(false);
        } else if (itemId == R.id.edit_proxy_port) {
          editText.getEditText().setInputType(InputType.TYPE_CLASS_NUMBER);
          editText.getEditText().setIsPassword(false);
        } else if (itemId == R.id.edit_proxy_username) {
          editText.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
          editText.getEditText().setIsPassword(false);
        } else if (itemId == R.id.edit_proxy_password) {
          editText.getEditText().setInputType(InputType.TYPE_TEXT_VARIATION_PASSWORD);
          editText.getEditText().setIsPassword(true);
        }
      }

      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (item.getId() == R.id.edit_proxy_tcpOnly) {
          view.getToggler().setRadioEnabled(tcpOnly.getBoolValue(), isUpdate);
        }
      }
    };
    adapter.setLockFocusOn(this, getArgumentsStrict().existingProxy == null);
    adapter.setTextChangeListener(this);

    final Settings.Proxy localProxy = getArgumentsStrict().existingProxy;
    final TdApi.Proxy proxy = localProxy != null ? localProxy.proxy : null;
    final int mode = getArgumentsStrict().mode;

    int baseFillCount = 2;

    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_HEADER_PADDED, 0, 0, R.string.Connection));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    final int serverHint = mode == MODE_WEB ? R.string.UseProxyDomain : R.string.UseProxyServer;
    items.add(server = new ListItem(
      ListItem.TYPE_EDITTEXT_NO_PADDING,
      R.id.edit_proxy_server,
      0,
      serverHint
    )
      .setStringValue(proxy != null ? proxy.server : "")
      .setInputFilters(new InputFilter[]{ new InputFilter.LengthFilter(255) }));
    if (mode == MODE_WEB) {
      items.add((path = new ListItem(
        ListItem.TYPE_EDITTEXT_NO_PADDING,
        R.id.edit_proxy_path,
        0,
        R.string.UseProxyPath
      )
        .setStringValue(proxy != null ? ((TdApi.ProxyTypeWeb) proxy.type).path : "")
        .setInputFilters(new InputFilter[] {new InputFilter.LengthFilter(128)})));
    } else {
      items.add((port = new ListItem(
        ListItem.TYPE_EDITTEXT_NO_PADDING,
        R.id.edit_proxy_port,
        0,
        R.string.UseProxyPort
      )
        .setStringValue(proxy != null ? Integer.toString(proxy.port) : "")
        .setInputFilters(new InputFilter[] {new InputFilter.LengthFilter(255)})));
    }
    if (mode == MODE_HTTP) {
      items.add((tcpOnly = new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.edit_proxy_tcpOnly, 0, R.string.HttpProxyTransparent, R.id.edit_proxy_tcpOnly, false).setBoolValue(proxy != null && !((TdApi.ProxyTypeHttp) proxy.type).httpOnly)));
      baseFillCount++;
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    if (mode == MODE_HTTP) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.HttpProxyTransparentHint));
    }

    final int fillIndex, fillCount;

    switch (mode) {
      case MODE_SOCKS5:
      case MODE_HTTP: {
        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.ProxyCredentialsOptional));
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        fillIndex = items.size();
        items.add(username = new ListItem(ListItem.TYPE_EDITTEXT_NO_PADDING, R.id.edit_proxy_username, 0, R.string.ProxyUsernameHint)
          .setStringValue(proxy != null ? Settings.getProxyUsername(proxy.type) : null));
        items.add(password = new ListItem(ListItem.TYPE_EDITTEXT_NO_PADDING, R.id.edit_proxy_password, 0, R.string.ProxyPasswordHint)
          .setOnEditorActionListener(new SimpleEditorActionListener(EditorInfo.IME_ACTION_DONE, this))
          .setStringValue(proxy != null ? Settings.getProxyPassword(proxy.type) : null));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        fillCount = 2;
        break;
      }
      case MODE_MTPROTO:
      case MODE_WEB: {
        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.ProxyCredentials));
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        fillIndex = items.size();
        final String secretValue;
        if (proxy == null) {
          secretValue = null;
        } else if (mode == MODE_WEB) {
          secretValue = ((TdApi.ProxyTypeWeb) proxy.type).secret;
        } else {
          secretValue = ((TdApi.ProxyTypeMtproto) proxy.type).secret;
        }
        items.add(secret = new ListItem(ListItem.TYPE_EDITTEXT_NO_PADDING, R.id.edit_proxy_secret, 0, R.string.ProxySecretHint)
          .setInputFilters(new InputFilter[] {new AcceptFilter() {
            @Override
            protected boolean accept (char c) {
              return Strings.isHex(c);
            }
          }})
          .setStringValue(secretValue));
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        fillCount = 1;
        break;
      }
      default:
        throw new IllegalStateException();
    }

    adapter.setItems(items, false);

    recyclerView.setOverScrollMode(View.OVER_SCROLL_NEVER);
    recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
      @Override
      public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
        ListItem item = (ListItem) view.getTag();
        int itemId = item != null ? item.getId() : 0;
        if (itemId == R.id.edit_proxy_port ||
          itemId == R.id.edit_proxy_path ||
          itemId == R.id.edit_proxy_password ||
          itemId == R.id.edit_proxy_secret) {
          outRect.bottom = Screen.dp(12f);
        } else {
          outRect.bottom = 0;
        }
      }
    });
    recyclerView.addItemDecoration(new FillingDecoration(recyclerView, this).addRange(2, 2 + baseFillCount).addRange(fillIndex, fillIndex + fillCount));
    recyclerView.setAdapter(adapter);

    setDoneVisible(false);
    setDoneIcon(R.drawable.baseline_check_24);
  }

  @Override
  public void onClick (View view) {
    ListItem item = (ListItem) view.getTag();
    if (item.getId() == R.id.edit_proxy_tcpOnly) {
      item.setBoolValue(adapter.toggleView(view));
      checkDoneVisibility(0);
    }
  }

  @Override
  public void onTextChanged (int id, ListItem item, MaterialEditTextGroup v) {
    if (id == R.id.edit_proxy_server ||
      id == R.id.edit_proxy_port ||
      id == R.id.edit_proxy_path ||
      id == R.id.edit_proxy_username ||
      id == R.id.edit_proxy_password ||
      id == R.id.edit_proxy_secret) {
      checkDoneVisibility(id);
    }
  }

  private void checkDoneVisibility (int id) {
    if (id != 0) {
      adapter.updateEditTextById(id, false, false);
    }
    final String server = this.server.getStringValue().trim();
    final String port = this.port != null ? this.port.getStringValue().trim() : "443";
    setDoneVisible(!server.isEmpty() && !port.isEmpty());
  }

  @Override
  protected int getMenuId () {
    return 0; // return getArgumentsStrict().existingProxy != null ? R.id.menu_proxy : 0;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_proxy) {
      if (tdlib.myUserId() != 0) {
        header.addForwardButton(menu, this, getHeaderIconColorId());
      }
      header.addDeleteButton(menu, this, getHeaderIconColorId());
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_forward) {
      Keyboard.hide(getLockFocusView());
      tdlib.getProxyLink(getArgumentsStrict().existingProxy, url -> {
        if (!StringUtils.isEmpty(url)) {
          tdlib.ui().shareProxyUrl(new TdlibContext(context, context.currentTdlib()), url);
        }
      });
    } else if (id == R.id.menu_btn_delete) {
      if (Settings.instance().removeProxy(getArgumentsStrict().existingProxy.id)) {
        onSaveCompleted();
      }
    }
  }

  private void addProxy (@NonNull TdApi.Proxy proxy) {
    setInProgress(true);
    // Calling TDLib method just to validate input
    tdlib.send(new TdApi.AddProxy(proxy, false, ""), (addedProxy, error) -> runOnUiThreadOptional(() -> {
      setInProgress(false);
      if (error != null) {
        String errorText = TD.toErrorString(error);
        context.tooltipManager()
          .builder(getDoneButton())
          .icon(R.drawable.baseline_warning_24)
          .show(tdlib, errorText)
          .hideDelayed();
      } else if (proxy.type.getConstructor() == TdApi.ProxyTypeWeb.CONSTRUCTOR) {
        confirmWebProxy(proxy);
      } else {
        saveProxy(proxy, true);
      }
    }));
  }

  private void confirmWebProxy (@NonNull TdApi.Proxy proxy) {
    confirmWebProxy(proxy, TdlibUi.newWebProxyWarning(context));
  }

  private void confirmWebProxy (@NonNull TdApi.Proxy proxy, TdlibUi.WebProxyWarning warning) {
    IntList ids = new IntList(3);
    StringList strings = new StringList(3);
    IntList colors = new IntList(3);
    IntList icons = new IntList(3);

    ids.append(R.id.btn_save);
    if (warning.hasRisks) {
      strings.append(warning.needsUpdate ? R.string.ProxySaveForLater : R.string.WebProxyProceed);
      colors.append(OptionColor.NORMAL);
      icons.append(R.drawable.baseline_check_24);
    } else {
      strings.append(R.string.ProxyEnable);
      colors.append(OptionColor.BLUE);
      icons.append(R.drawable.baseline_security_24);
    }

    if (warning.updatePackageName != null) {
      ids.append(R.id.btn_updateWebView);
      strings.append(Lang.getString(R.string.WebProxyUpdate, warning.webViewName));
      colors.append(OptionColor.BLUE);
      icons.append(R.drawable.baseline_system_update_24);
    }

    ids.append(R.id.btn_cancel);
    strings.append(R.string.Cancel);
    colors.append(OptionColor.NORMAL);
    icons.append(R.drawable.baseline_cancel_24);

    showOptions(warning.text, ids.get(), strings.get(), colors.get(), icons.get(), (view, id) -> {
      if (id == R.id.btn_save) {
        saveProxy(proxy, !warning.needsUpdate);
      } else if (id == R.id.btn_updateWebView) {
        Intents.openGooglePlay(warning.updatePackageName);
      }
      return true;
    });
  }

  private void saveProxy (@NonNull TdApi.Proxy proxy, boolean enable) {
    Settings.Proxy existingProxy = getArgumentsStrict().existingProxy;
    int proxyId = existingProxy != null ? existingProxy.id : Settings.PROXY_ID_NONE;
    // Assuming values passed to AddProxy do not differ from the received TdApi.Proxy object
    int savedProxyId = Settings.instance().addOrUpdateProxy(proxy, null, enable, proxyId);
    if (navigationController != null) {
      ViewController<?> c = navigationController.getPreviousStackItem();
      if (c != null && c.getId() != R.id.controller_proxyList) {
        navigationController.getStack().insertBack(new SettingsProxyController(context, tdlib));
      }
      ViewController<?> proxyList = navigationController.getPreviousStackItem();
      boolean isInUse = Settings.instance().getEffectiveProxyId() == savedProxyId;
      if (proxyList != null && isInUse) {
        tdlib.ui().requestLocalNetworkAccess(proxyList);
      }
    }
    navigateBack();
  }

  @Override
  protected void onProgressStateChanged (boolean inProgress) {
    setStackLocked(inProgress);
  }

  @Override
  protected boolean onDoneClick () {
    final String server = this.server.getStringValue().trim();
    final String portRaw = this.port != null ? this.port.getStringValue().trim() : "443";
    final String port = StringUtils.isNumeric(portRaw) ? portRaw : "";

    final boolean invalidServer = server.isEmpty();
    final boolean invalidPort = port.isEmpty();

    if (invalidServer)
      adapter.updateEditTextById(R.id.edit_proxy_server, false, true);
    if (invalidPort)
      adapter.updateEditTextById(R.id.edit_proxy_port, false, true);
    if (invalidServer || invalidPort)
      return false;

    TdApi.ProxyType type;
    switch (getArgumentsStrict().mode) {
      case MODE_SOCKS5:
        type = new TdApi.ProxyTypeSocks5(this.username.getStringValue(), this.password.getStringValue());
        break;
      case MODE_MTPROTO:
        type = new TdApi.ProxyTypeMtproto(this.secret.getStringValue());
        break;
      case MODE_HTTP:
        type = new TdApi.ProxyTypeHttp(this.username.getStringValue(), this.password.getStringValue(), !this.tcpOnly.getBoolValue());
        break;
      case MODE_WEB:
        type = new TdApi.ProxyTypeWeb(
          this.path.getStringValue().trim(),
          this.secret.getStringValue()
        );
        break;
      default:
        throw new IllegalStateException();
    }
    addProxy(new TdApi.Proxy(server, StringUtils.parseInt(port), type));
    return true;
  }
}
