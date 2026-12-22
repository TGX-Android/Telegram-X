/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import me.vkryl.annotation.MadeByLLM;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.HomeNavigationBar;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.unsorted.BottomNavigationConfig;
import org.thunderdog.challegram.unsorted.BottomNavigationPreferences;
import org.thunderdog.challegram.v.CustomRecyclerView;

@MadeByLLM(value = "gpt-6", id = "configurable-home-navigation")
public class SettingsBottomNavigationController extends RecyclerViewController<Void>
    implements View.OnClickListener {
  private SettingsAdapter adapter;

  public SettingsBottomNavigationController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgxBottomNavigation;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.TgxBottomNavigation);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter =
        new SettingsAdapter(this) {
          @Override
          protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
            if (item.getId() == R.id.btn_tgxBottomNavigationEnabled) {
              view.getToggler().setRadioEnabled(BottomNavigationPreferences.enabled(), isUpdate);
            } else if (item.getId() == R.id.btn_tgxBottomNavigationGlass) {
              view.getToggler().setRadioEnabled(BottomNavigationPreferences.glass(), isUpdate);
            }
          }
        };
    recyclerView.setAdapter(adapter);
    render();
  }

  private void render () {
    ArrayList<ListItem> rows = new ArrayList<>();
    rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxBottomNavigationHint));
    rows.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    rows.add(
        new ListItem(
            ListItem.TYPE_RADIO_SETTING,
            R.id.btn_tgxBottomNavigationEnabled,
            0,
            R.string.TgxBottomNavigationEnabled));
    rows.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    rows.add(
        new ListItem(
            ListItem.TYPE_RADIO_SETTING,
            R.id.btn_tgxBottomNavigationGlass,
            0,
            R.string.TgxBottomNavigationGlass));
    rows.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    int[] items = BottomNavigationPreferences.items();
    rows.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.TgxBottomNavigation));
    rows.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    for (int i = 0; i < items.length; i++) {
      if (i != 0) {
        rows.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      }
      rows.add(
          new ListItem(
                  ListItem.TYPE_SETTING,
                  R.id.btn_tgxBottomNavigationItem,
                  HomeNavigationBar.icon(items[i]),
                  (i + 1) + ". " + Lang.getString(HomeNavigationBar.title(items[i])))
              .setIntValue(i));
    }
    rows.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    if (items.length < BottomNavigationConfig.MAX_ITEMS) {
      rows.add(
          new ListItem(
              ListItem.TYPE_SETTING,
              R.id.btn_tgxBottomNavigationAdd,
              R.drawable.baseline_add_24,
              R.string.TgxBottomNavigationAdd));
    }
    rows.add(
        new ListItem(
            ListItem.TYPE_SETTING,
            R.id.btn_tgxBottomNavigationReset,
            R.drawable.baseline_settings_24,
            R.string.TgxBottomNavigationReset));
    rows.add(
        new ListItem(
            ListItem.TYPE_SETTING,
            R.id.btn_tgxNewsSources,
            R.drawable.baseline_public_24,
            R.string.TgxNewsSources));
    adapter.setItems(rows, false);
  }

  @Override
  public void onClick (View view) {
    int id = view.getId();
    if (id == R.id.btn_tgxBottomNavigationEnabled) {
      BottomNavigationPreferences.setEnabled(!BottomNavigationPreferences.enabled());
      render();
    } else if (id == R.id.btn_tgxBottomNavigationGlass) {
      BottomNavigationPreferences.setGlass(!BottomNavigationPreferences.glass());
      render();
    } else if (id == R.id.btn_tgxBottomNavigationReset) {
      BottomNavigationPreferences.setItems(BottomNavigationConfig.defaults());
      render();
    } else if (id == R.id.btn_tgxBottomNavigationAdd) {
      choose(-1);
    } else if (id == R.id.btn_tgxNewsSources) {
      navigateTo(new SettingsNewsSourcesController(context, tdlib));
    } else if (id == R.id.btn_tgxBottomNavigationItem && view.getTag() instanceof ListItem) {
      edit(((ListItem) view.getTag()).getIntValue());
    }
  }

  private void edit (int index) {
    int[] items = BottomNavigationPreferences.items();
    if (index < 0 || index >= items.length) {
      return;
    }
    ArrayList<Integer> actions = new ArrayList<>(), labels = new ArrayList<>();
    actions.add(1);
    labels.add(R.string.TgxBottomNavigationReplace);
    if (index > 0) {
      actions.add(2);
      labels.add(R.string.TgxBottomNavigationEarlier);
    }
    if (index + 1 < items.length) {
      actions.add(3);
      labels.add(R.string.TgxBottomNavigationLater);
    }
    if (items.length > BottomNavigationConfig.MIN_ITEMS) {
      actions.add(4);
      labels.add(R.string.TgxBottomNavigationRemove);
    }
    int[] ids = new int[actions.size()];
    String[] titles = new String[actions.size()];
    for (int i = 0; i < ids.length; i++) {
      ids[i] = actions.get(i);
      titles[i] = Lang.getString(labels.get(i));
    }
    showOptions(
        Lang.getString(HomeNavigationBar.title(items[index])),
        ids,
        titles,
        null,
        null,
        (v, action) -> {
          int[] current = BottomNavigationPreferences.items();
          if (action == 1) {
            choose(index);
          } else {
            BottomNavigationPreferences.setItems(
                action == 4
                    ? BottomNavigationConfig.remove(current, index)
                    : BottomNavigationConfig.move(current, index, action == 2 ? -1 : 1));
            render();
          }
          return true;
        });
  }

  private void choose (int index) {
    int[] current = BottomNavigationPreferences.items();
    ArrayList<Integer> available = new ArrayList<>();
    for (int id = BottomNavigationConfig.CHATS; id <= BottomNavigationConfig.NEWS; id++) {
      if (BottomNavigationConfig.isDestination(id)
          && (index >= 0 || BottomNavigationConfig.indexOf(current, id) == -1)) {
        available.add(id);
      }
    }
    int[] ids = new int[available.size()], icons = new int[available.size()];
    String[] titles = new String[available.size()];
    for (int i = 0; i < ids.length; i++) {
      ids[i] = available.get(i);
      icons[i] = HomeNavigationBar.icon(ids[i]);
      titles[i] = Lang.getString(HomeNavigationBar.title(ids[i]));
    }
    showOptions(
        Lang.getString(
            index < 0 ? R.string.TgxBottomNavigationAdd : R.string.TgxBottomNavigationReplace),
        ids,
        titles,
        null,
        icons,
        (view, id) -> {
          int[] items = BottomNavigationPreferences.items();
          BottomNavigationPreferences.setItems(
              index < 0
                  ? BottomNavigationConfig.add(items, id)
                  : BottomNavigationConfig.replace(items, index, id));
          render();
          return true;
        });
  }
}
