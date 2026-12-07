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

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.N;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.MediaBottomBaseController;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class CodeLanguageController extends MediaBottomBaseController<Void>
  implements View.OnClickListener, Menu {
  public interface Delegate {
    // An empty language for a block without one
    void onLanguageSelected (String language);
  }

  // Each language as its id, its name and its other names separated by commas
  private static String[] languages;

  private final String currentLanguage;
  private final @Nullable String detectedLanguage;
  private final Delegate delegate;
  private SettingsAdapter adapter;
  private String query = "";

  public CodeLanguageController (
    MediaLayout context,
    String currentLanguage,
    @Nullable String detectedLanguage,
    Delegate delegate
  ) {
    super(context, Lang.getString(R.string.CodeLanguage));
    final String currentId = idOf(currentLanguage);
    this.currentLanguage = currentId != null ? currentId : currentLanguage;
    this.detectedLanguage = detectedLanguage != null ? idOf(detectedLanguage) : null;
    this.delegate = delegate;
  }

  public static boolean isSameLanguage (String a, String b) {
    if (a.equalsIgnoreCase(b)) {
      return true;
    }
    final String id = idOf(a);
    return id != null && id.equals(idOf(b));
  }

  @Nullable
  private static String idOf (String language) {
    // By any of its names, e.g. javascript for js
    if (language.isEmpty()) {
      return null;
    }
    final String name = "," + language.toLowerCase(Locale.ROOT) + ",";
    final String[] languages = getLanguages();
    for (int i = 0; i + 2 < languages.length; i += 3) {
      if (name.equals("," + languages[i] + ",") || ("," + languages[i + 2] + ",").contains(name)) {
        return languages[i];
      }
    }
    return null;
  }

  private static String[] getLanguages () {
    if (languages == null) {
      final String[] found = N.getCodeLanguages();
      final ArrayList<String[]> sorted = new ArrayList<>();
      for (int i = 0; found != null && i + 2 < found.length; i += 3) {
        sorted.add(new String[] {found[i], found[i + 1], found[i + 2]});
      }
      // By name, as the grammars come in the order of their dependencies
      Collections.sort(sorted, (a, b) -> a[1].compareToIgnoreCase(b[1]));
      languages = new String[sorted.size() * 3];
      for (int i = 0; i < sorted.size(); i++) {
        System.arraycopy(sorted.get(i), 0, languages, i * 3, 3);
      }
    }
    return languages;
  }

  @Nullable
  private static String nameOf (String language) {
    final String[] languages = getLanguages();
    for (int i = 0; i + 2 < languages.length; i += 3) {
      if (languages[i].equalsIgnoreCase(language)) {
        return languages[i + 1];
      }
    }
    return null;
  }

  private ListItem newItem (String language, String name) {
    return new ListItem(
      ListItem.TYPE_RADIO_OPTION,
      R.id.language,
      0,
      name,
      R.id.language,
      language.equalsIgnoreCase(currentLanguage)
    ).setStringValue(language);
  }

  private ArrayList<ListItem> buildItems () {
    final ArrayList<ListItem> items = new ArrayList<>();
    if (query.isEmpty()) {
      items.add(newItem("", Lang.getString(R.string.CodeLanguageNone)));
      final String detectedName = detectedLanguage != null ? nameOf(detectedLanguage) : null;
      if (detectedName != null) {
        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.CodeLanguageDetected));
        items.add(newItem(detectedLanguage, detectedName));
      }
      boolean hasRecents = false;
      for (String language : Settings.instance().getCodeLanguageRecents()) {
        final String name = nameOf(language);
        if (name == null) {
          continue;
        }
        if (!hasRecents) {
          items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Recent));
          hasRecents = true;
        }
        items.add(newItem(language, name));
      }
      items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.CodeLanguages));
    }
    // By its name or by any of its ids, which are in lower case
    final String lowerQuery = query.toLowerCase(Locale.ROOT);
    final String[] languages = getLanguages();
    for (int i = 0; i + 2 < languages.length; i += 3) {
      if (query.isEmpty() || languages[i + 1].toLowerCase(Locale.ROOT).contains(lowerQuery) ||
        languages[i].contains(lowerQuery) || languages[i + 2].contains(lowerQuery)) {
        items.add(newItem(languages[i], languages[i + 1]));
      }
    }
    if (items.isEmpty()) {
      // Never empty, as an empty adapter shows an endless progress
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.CodeLanguageNotFound));
    }
    return items;
  }

  @Override
  protected View onCreateView (Context context) {
    buildContentView(false);
    setLayoutManager(new LinearLayoutManager(context(), RecyclerView.VERTICAL, false));
    adapter = new SettingsAdapter(this);
    adapter.setItems(buildItems(), false);
    ViewSupport.setThemedBackground(recyclerView, ColorId.background);
    initMetrics();
    setAdapter(adapter);
    return contentView;
  }

  @Override
  protected boolean opensExpanded () {
    // With the header, whose search finds a language among hundreds
    return true;
  }

  @Override
  public void onClick (View v) {
    final ListItem item = (ListItem) v.getTag();
    if (item == null || item.getId() != R.id.language) {
      return;
    }
    final String language = item.getStringValue();
    if (!language.isEmpty()) {
      Settings.instance().addCodeLanguageRecent(language);
    }
    mediaLayout.hide(false);
    delegate.onLanguageSelected(language);
  }

  @Override
  public int getId () {
    return R.id.controller_codeLanguage;
  }

  @Override
  protected ViewGroup createCustomBottomBar () {
    return new FrameLayout(context);
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_CLOSE;
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (mediaLayout.getHeaderView().inSearchMode()) {
      if (commit) {
        mediaLayout.getHeaderView().closeSearchMode(true, null);
        headerView = mediaLayout.getHeaderView();
      }
      return true;
    }
    if (!mediaLayout.isHidden()) {
      if (commit) {
        mediaLayout.hide(false);
      }
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  // Search

  @Override
  protected int getMenuId () {
    return R.id.menu_search;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      mediaLayout.getHeaderView().openSearchMode();
      headerView = mediaLayout.getHeaderView();
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    }
  }

  @Override
  protected void onLeaveSearchMode () {
    onSearchInputChanged("");
  }

  @Override
  protected void onSearchInputChanged (String query) {
    final String trimmed = query.trim();
    if (!trimmed.equals(this.query)) {
      this.query = trimmed;
      adapter.setItems(buildItems(), false);
    }
  }
}
