/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.unsorted;

import java.util.ArrayList;
import java.util.List;
import me.vkryl.annotation.MadeByLLM;

@MadeByLLM(value = "gpt-6", id = "configurable-home-navigation")
public final class BottomNavigationPreferences {
  private static final String KEY_ENABLED = "home_navigation_enabled";
  private static final String KEY_GLASS = "home_navigation_glass";
  private static final String KEY_ITEMS = "home_navigation_items";
  private static final List<Runnable> listeners = new ArrayList<>();

  private BottomNavigationPreferences () {}

  public static boolean enabled () {
    return Settings.instance().getBoolean(KEY_ENABLED, false);
  }

  public static boolean glass () {
    return Settings.instance().getBoolean(KEY_GLASS, true);
  }

  public static int[] items () {
    return BottomNavigationConfig.normalize(Settings.instance().getIntArray(KEY_ITEMS));
  }

  public static void setEnabled (boolean enabled) {
    Settings.instance().putBoolean(KEY_ENABLED, enabled);
    notifyChanged();
  }

  public static void setGlass (boolean enabled) {
    Settings.instance().putBoolean(KEY_GLASS, enabled);
    notifyChanged();
  }

  public static void setItems (int[] items) {
    Settings.instance().putIntArray(KEY_ITEMS, BottomNavigationConfig.normalize(items));
    notifyChanged();
  }

  public static void addListener (Runnable listener) {
    listeners.add(listener);
  }

  public static void removeListener (Runnable listener) {
    listeners.remove(listener);
  }

  private static void notifyChanged () {
    for (Runnable listener : new ArrayList<>(listeners)) {
      listener.run();
    }
  }
}
