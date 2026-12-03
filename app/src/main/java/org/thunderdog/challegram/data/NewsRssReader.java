/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.data;

import android.util.Xml;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.zip.GZIPInputStream;
import me.vkryl.annotation.MadeByLLM;
import org.thunderdog.challegram.unsorted.NewsSources;
import org.xmlpull.v1.XmlPullParser;

@MadeByLLM(value = "gpt-6", id = "configurable-news-sources")
public final class NewsRssReader {
  public static final int MAX_BYTES = 2 * 1024 * 1024;

  public static final class Article {
    public String title = "", summary = "", link = "", source = "";
    public long date;
  }

  private NewsRssReader () {}

  public static List<Article> fetch (String address) throws Exception {
    String url = NewsSources.feedUrl(address);
    if (url == null) {
      throw new IllegalArgumentException("Invalid feed URL");
    }
    for (int redirects = 0; redirects < 6; redirects++) {
      HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
      connection.setConnectTimeout(10000);
      connection.setReadTimeout(10000);
      connection.setInstanceFollowRedirects(false);
      connection.setRequestProperty(
          "Accept", "application/atom+xml, application/rss+xml, application/xml, text/xml");
      connection.setRequestProperty("Accept-Encoding", "gzip");
      try {
        int status = connection.getResponseCode();
        if (status >= 300 && status < 400) {
          String location = connection.getHeaderField("Location");
          url =
              location == null
                  ? null
                  : NewsSources.feedUrl(new URI(url).resolve(location).toString());
          if (url == null) {
            throw new IllegalArgumentException("Invalid redirect");
          }
          continue;
        }
        if (status != 200) {
          throw new java.io.IOException("HTTP " + status);
        }
        try (InputStream raw = connection.getInputStream();
            InputStream stream =
                "gzip".equalsIgnoreCase(connection.getContentEncoding())
                    ? new GZIPInputStream(raw)
                    : raw;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
          byte[] buffer = new byte[8192];
          int count;
          while ((count = stream.read(buffer)) != -1) {
            if (Thread.currentThread().isInterrupted()) {
              throw new java.io.InterruptedIOException();
            }
            if (bytes.size() + count > MAX_BYTES) {
              throw new java.io.IOException("Feed too large");
            }
            bytes.write(buffer, 0, count);
          }
          return parse(bytes.toByteArray(), url);
        }
      } finally {
        connection.disconnect();
      }
    }
    throw new java.io.IOException("Too many redirects");
  }

  public static List<Article> parse (byte[] data, String address) throws Exception {
    if (data.length > MAX_BYTES) {
      throw new java.io.IOException("Feed too large");
    }
    XmlPullParser parser = Xml.newPullParser();
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true);
    parser.setInput(new ByteArrayInputStream(data), null);
    List<Article> result = new ArrayList<>();
    Article article = null;
    String field = null;
    StringBuilder text = new StringBuilder();
    String feedTitle = new URI(address).getHost();
    int fieldDepth = -1;
    boolean recognized = false, rootClosed = false;
    for (int event = parser.getEventType();
        event != XmlPullParser.END_DOCUMENT;
        event = parser.nextToken()) {
      if (event == XmlPullParser.DOCDECL) {
        throw new java.io.IOException("Document types are not supported");
      }
      if (event == XmlPullParser.START_TAG) {
        String tag = parser.getName().toLowerCase(Locale.US);
        if (parser.getDepth() == 1) {
          recognized = tag.equals("rss") || tag.equals("feed") || tag.equals("rdf");
          if (!recognized) {
            throw new java.io.IOException("Not an RSS or Atom feed");
          }
        }
        if (tag.equals("item") || tag.equals("entry")) {
          article = new Article();
          article.source = feedTitle;
        } else if (tag.equals("link")
            && article != null
            && parser.getAttributeValue(null, "href") != null) {
          String rel = parser.getAttributeValue(null, "rel");
          if (rel == null || rel.equals("alternate")) {
            article.link = resolve(address, parser.getAttributeValue(null, "href"));
          }
        }
        if (field == null
            && (tag.equals("title")
                || article != null
                    && (tag.equals("description")
                        || tag.equals("summary")
                        || tag.equals("content")
                        || tag.equals("encoded")
                        || tag.equals("link")
                        || tag.equals("pubdate")
                        || tag.equals("published")
                        || tag.equals("updated")
                        || tag.equals("date")))) {
          field = tag;
          fieldDepth = parser.getDepth();
          text.setLength(0);
        }
      } else if ((event == XmlPullParser.TEXT
              || event == XmlPullParser.CDSECT
              || event == XmlPullParser.ENTITY_REF)
          && field != null
          && parser.getText() != null) {
        if (text.length() < 16000) {
          text.append(parser.getText());
        }
      } else if (event == XmlPullParser.END_TAG) {
        String tag = parser.getName().toLowerCase(Locale.US);
        if (parser.getDepth() == 1) {
          rootClosed = true;
        }
        if (field != null && parser.getDepth() == fieldDepth) {
          String value = plain(text.toString());
          if (article == null && field.equals("title")) {
            feedTitle = value;
          } else if (article != null) {
            if (field.equals("title")) {
              article.title = value;
            } else if (field.equals("link") && article.link.isEmpty()) {
              article.link = resolve(address, text.toString().trim());
            } else if (field.equals("description")
                || field.equals("summary")
                || field.equals("content")
                || field.equals("encoded")) {
              if (!value.isEmpty()) {
                article.summary = value;
              }
            } else if (article.date == 0) {
              article.date = date(value);
            }
          }
          field = null;
        }
        if ((tag.equals("item") || tag.equals("entry")) && article != null) {
          if (!article.link.isEmpty() && (!article.title.isEmpty() || !article.summary.isEmpty())) {
            if (article.title.isEmpty()) {
              article.title = article.summary.substring(0, Math.min(160, article.summary.length()));
            }
            result.add(article);
          }
          article = null;
          if (result.size() == 100) {
            break;
          }
        }
      }
    }
    if (!recognized || !rootClosed && result.size() < 100) {
      throw new java.io.IOException("Incomplete RSS or Atom feed");
    }
    return result;
  }

  private static String plain (String text) {
    return androidx.core.text.HtmlCompat.fromHtml(text, 0).toString().trim();
  }

  private static String resolve (String base, String link) {
    try {
      URI uri = new URI(base).resolve(link);
      return NewsSources.feedUrl(uri.toString()) == null ? "" : uri.toASCIIString();
    } catch (Exception ignored) {
      return "";
    }
  }

  public static long date (String value) {
    String normalized =
        value.trim().replaceAll("Z$", "+0000").replaceAll("([+-][0-9]{2}):([0-9]{2})$", "$1$2");
    for (String pattern :
        new String[] {
          "EEE, dd MMM yyyy HH:mm:ss Z",
          "EEE, dd MMM yyyy HH:mm Z",
          "dd MMM yyyy HH:mm:ss Z",
          "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
          "yyyy-MM-dd'T'HH:mm:ssZ",
          "yyyy-MM-dd"
        }) {
      try {
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        format.setLenient(false);
        java.text.ParsePosition position = new java.text.ParsePosition(0);
        java.util.Date parsed = format.parse(normalized, position);
        if (parsed != null && position.getIndex() == normalized.length()) {
          return parsed.getTime() / 1000;
        }
      } catch (Exception ignored) {
      }
    }
    return 0;
  }
}
