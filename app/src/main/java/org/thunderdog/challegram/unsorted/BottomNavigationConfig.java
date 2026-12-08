/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.unsorted;

import java.util.Arrays;

/** Stable persisted identifiers; UI positions are never stored as destinations. */
@me.vkryl.annotation.MadeByLLM(value = "gpt-6", id = "configurable-home-navigation")
public final class BottomNavigationConfig {
  public static final int CHATS = 1,
      CONTACTS = 2,
      SETTINGS = 3,
      PROFILE = 4,
      CALLS = 5,
      SAVED = 6,
      ARCHIVE = 7,
      NEWS = 10;
  public static final int MIN_ITEMS = 2, MAX_ITEMS = 6;

  private BottomNavigationConfig () {}

  public static int[] defaults () {
    return new int[] {NEWS, CHATS, CONTACTS, SETTINGS, PROFILE};
  }

  public static boolean isDestination (int id) {
    return id >= CHATS && id <= ARCHIVE || id == NEWS;
  }

  public static int[] normalize (int[] stored) {
    if (stored == null) {
      return defaults();
    }
    int[] result = new int[MAX_ITEMS];
    int count = 0;
    for (int id : stored) {
      if (isDestination(id) && indexOf(result, count, id) == -1 && count < MAX_ITEMS) {
        result[count++] = id;
      }
    }
    return count < MIN_ITEMS ? defaults() : Arrays.copyOf(result, count);
  }

  private static int indexOf (int[] items, int count, int id) {
    for (int i = 0; i < count; i++) {
      if (items[i] == id) {
        return i;
      }
    }
    return -1;
  }

  public static int indexOf (int[] items, int id) {
    return indexOf(items, items.length, id);
  }

  public static int[] replace (int[] items, int index, int id) {
    int[] result = normalize(items);
    if (index >= 0 && index < result.length && isDestination(id)) {
      int existing = indexOf(result, id);
      if (existing != -1) {
        result[existing] = result[index];
      }
      result[index] = id;
    }
    return result;
  }

  public static int[] move (int[] items, int index, int delta) {
    int[] result = normalize(items);
    int next = index + delta;
    if (index >= 0 && index < result.length && next >= 0 && next < result.length) {
      int previous = result[index];
      result[index] = result[next];
      result[next] = previous;
    }
    return result;
  }

  public static int[] add (int[] items, int id) {
    int[] result = normalize(items);
    if (!isDestination(id) || result.length == MAX_ITEMS || indexOf(result, id) != -1) {
      return result;
    }
    result = Arrays.copyOf(result, result.length + 1);
    result[result.length - 1] = id;
    return result;
  }

  public static int[] remove (int[] items, int index) {
    int[] result = normalize(items);
    if (result.length <= MIN_ITEMS || index < 0 || index >= result.length) {
      return result;
    }
    int[] smaller = new int[result.length - 1];
    System.arraycopy(result, 0, smaller, 0, index);
    System.arraycopy(result, index + 1, smaller, index, result.length - index - 1);
    return smaller;
  }
}
