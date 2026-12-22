/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.unsorted;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import me.vkryl.annotation.MadeByLLM;
import org.json.JSONArray;
import org.json.JSONObject;

@MadeByLLM(value = "gpt-6", id = "configurable-news-sources")
public final class NewsSources {
  public static final int MAX_SOURCES = 20;

  public static final class Source {
    public final String value, title;
    public final boolean channel, enabled;

    public Source (String value, String title, boolean channel, boolean enabled) {
      this.value = value;
      this.title = title;
      this.channel = channel;
      this.enabled = enabled;
    }

    public String key () {
      return (channel ? "channel:" : "rss:") + value;
    }
  }

  private NewsSources () {}

  private static String key (long account) {
    return "news_sources_" + account;
  }

  public static boolean following (long account) {
    return Settings.instance().getBoolean(key(account) + "_following", true);
  }

  public static void setFollowing (long account, boolean enabled) {
    Settings.instance().putBoolean(key(account) + "_following", enabled);
  }

  public static String fingerprint (long account) {
    return following(account) + Settings.instance().getString(key(account), "[]");
  }

  public static List<Source> get (long account) {
    List<Source> sources = new ArrayList<>();
    try {
      JSONArray array = new JSONArray(Settings.instance().getString(key(account), "[]"));
      for (int i = 0; i < Math.min(array.length(), MAX_SOURCES); i++) {
        JSONObject object = array.getJSONObject(i);
        sources.add(
            new Source(
                object.getString("value"),
                object.getString("title"),
                object.optBoolean("channel"),
                object.optBoolean("enabled", true)));
      }
    } catch (Exception ignored) {
      // A damaged preference must not prevent opening the source editor.
    }
    return sources;
  }

  public static void save (long account, List<Source> sources) {
    JSONArray array = new JSONArray();
    try {
      for (int i = 0; i < Math.min(sources.size(), MAX_SOURCES); i++) {
        Source source = sources.get(i);
        JSONObject object = new JSONObject();
        object.put("value", source.value);
        object.put("title", source.title);
        object.put("channel", source.channel);
        object.put("enabled", source.enabled);
        array.put(object);
      }
    } catch (Exception e) {
      throw new IllegalArgumentException(e);
    }
    Settings.instance().putString(key(account), array.toString());
  }

  public static boolean add (long account, Source source) {
    List<Source> sources = get(account);
    for (Source existing : sources) {
      if (existing.key().equals(source.key())) {
        return false;
      }
    }
    if (sources.size() >= MAX_SOURCES) {
      return false;
    }
    sources.add(source);
    save(account, sources);
    return true;
  }

  public static String feedUrl (String input) {
    try {
      URI uri = new URI(input.trim()).normalize();
      String scheme = uri.getScheme();
      if (("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
          && uri.getHost() != null
          && uri.getUserInfo() == null) {
        String path = uri.getRawPath();
        return new URI(
                scheme.toLowerCase(java.util.Locale.US)
                    + "://"
                    + uri.getRawAuthority().toLowerCase(java.util.Locale.US)
                    + (path == null || path.isEmpty() ? "/" : path)
                    + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery()))
            .toASCIIString();
      }
    } catch (Exception ignored) {
    }
    return null;
  }
}
