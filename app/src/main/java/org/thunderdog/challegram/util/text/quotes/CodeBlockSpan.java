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
 * File created on 28/11/2026
 */

package org.thunderdog.challegram.util.text.quotes;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.os.Build;
import android.text.Editable;
import android.text.Layout;
import android.text.NoCopySpan;
import android.text.Spannable;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.text.style.LineHeightSpan;
import android.text.style.ReplacementSpan;
import android.text.style.SuggestionSpan;
import android.text.style.UpdateAppearance;
import android.text.style.UpdateLayout;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.CustomTypefaceSpan;
import org.thunderdog.challegram.util.text.CodeHighlighter;
import org.thunderdog.challegram.util.text.RippleDrawable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;

import me.vkryl.android.util.ViewProvider;
import tgx.td.Td;

public class CodeBlockSpan implements NoCopySpan {
  private static final long FAST_HIGHLIGHT_MS = 20;
  private static final long HIGHLIGHT_DELAY_MS = 600;
  private static final int SPAN_FLAGS = Spanned.SPAN_INCLUSIVE_INCLUSIVE;

  public final CustomTypefaceSpan entitySpan;
  private @Nullable Spannable text;
  private @Nullable ThemeDelegate colorTheme;
  private boolean isDestroyed;

  private final EdgeSpan header = new EdgeSpan(this, true);
  private final EdgeSpan footer = new EdgeSpan(this, false);
  private final RippleDrawable background = new RippleDrawable();
  private final RippleDrawable headerRipple = new RippleDrawable();
  private final RectF barRect = new RectF();
  private String title;
  private int laidMarginTop = -1, laidMarginBottom = -1;
  private boolean isRangeChanged;
  private int lineStart, top, headerBottom, bottom;
  private int boundsLeft, boundsTop, boundsRight, boundsBottom;

  private @Nullable String code, language;
  private int version;
  private @Nullable Runnable highlightTask;
  private final Runnable delayedHighlight = this::requestTokens;
  private long highlightMs = -1;
  private @Nullable String cachedCode, cachedLanguage;

  // Colors only near the visible lines: the field looks through all spans on each key and frame
  private final ColoredPart coloredPart = new ColoredPart();
  private @Nullable int[] tokens;
  private int tokensVersion = -1;
  private int aroundStart, aroundEnd;
  private boolean isColoringPosted;
  private final Runnable colorVisiblePart = () -> {
    isColoringPosted = false;
    colorPart();
  };

  private CodeBlockSpan (CustomTypefaceSpan entitySpan) {
    this.entitySpan = entitySpan;
  }

  public static boolean isBlockSpan (Object span) {
    if (!(span instanceof CustomTypefaceSpan)) {
      return false;
    }
    final TdApi.TextEntityType type = ((CustomTypefaceSpan) span).getTextEntityType();
    return type != null && (Td.isPre(type) || Td.isPreCode(type));
  }

  static boolean isMovedWithText (Object span) {
    return span instanceof TokenSpan || span instanceof EdgeSpan || span instanceof ColoredPart ||
      span instanceof CodeBlockSpan || isBlockSpan(span);
  }

  public String getLanguage () {
    return languageOf(entitySpan);
  }

  public boolean isHeaderAt (float y) {
    // In coordinates of the text, as of the last frame
    return y >= top && y < headerBottom;
  }

  public void pressHeader (ViewProvider viewProvider, float x, float y) {
    // x and y in coordinates of the drawing of the field
    headerRipple.setViewProvider(viewProvider);
    headerRipple.setMainColor(getColor(ColorId.blockQuoteLine), .25f);
    headerRipple.press((int) x - headerRipple.bounds.left, (int) y - headerRipple.bounds.top);
  }

  public void releaseHeader (boolean isClick) {
    if (isClick) {
      headerRipple.performClick(null);
    } else {
      headerRipple.performCancelTouch();
    }
  }

  private static String languageOf (CustomTypefaceSpan span) {
    final TdApi.TextEntityType type = span.getTextEntityType();
    if (type != null && Td.isPreCode(type)) {
      final String language = ((TdApi.TextEntityTypePreCode) type).language;
      return language != null ? language : "";
    }
    return "";
  }

  public void setColorTheme (@Nullable ThemeDelegate theme) {
    this.colorTheme = theme;
  }

  private int getColor (int colorId) {
    return colorTheme != null ? colorTheme.getColor(colorId) : Theme.getColor(colorId);
  }

  private static int getMarginTop (int start) {
    return start > 0 ? Screen.dp(QuoteBackground.QUOTE_VERTICAL_MARGIN) : 0;
  }

  private static int getMarginBottom (int end, int length) {
    return end < length ? Screen.dp(QuoteBackground.QUOTE_VERTICAL_MARGIN) : 0;
  }

  private static int getHeaderHeight () {
    return Screen.dp(QuoteBackground.CODE_HEADER_HEIGHT);
  }

  private static int getDecorationEnd (Spanned text, int start, int end) {
    // Over the paragraph of an empty last line too, which starts after the block's own line break
    return end > start && end < text.length() && text.charAt(end - 1) == '\n' ? end + 1 : end;
  }

  // On a paragraph each, as DynamicLayout layouts a whole LineHeightSpan on each change in it
  private static final class EdgeSpan implements LineHeightSpan.WithDensity, UpdateLayout,
    NoCopySpan {
    final CodeBlockSpan block;
    final boolean isHeader;
    private int addition, addedAscent, addedTop;
    private @Nullable TextPaint linePaint;
    private @Nullable Paint.FontMetricsInt lineMetrics;

    EdgeSpan (CodeBlockSpan block, boolean isHeader) {
      this.block = block;
      this.isHeader = isHeader;
    }

    @Override
    public void chooseHeight (
      CharSequence text,
      int start,
      int end,
      int spanstartv,
      int lineHeight,
      Paint.FontMetricsInt fm
    ) {
      chooseHeight(text, start, end, spanstartv, lineHeight, fm, null);
    }

    @Override
    public void chooseHeight (
      CharSequence text,
      int start,
      int end,
      int spanstartv,
      int lineHeight,
      Paint.FontMetricsInt fm,
      @Nullable TextPaint paint
    ) {
      final Spanned spanned = (Spanned) text;
      final int padding = Screen.dp(QuoteBackground.QUOTE_VERTICAL_PADDING);
      if (isHeader) {
        final int blockStart = spanned.getSpanStart(block.entitySpan);
        if (start <= blockStart) {
          block.laidMarginTop = getMarginTop(blockStart);
          addition = block.laidMarginTop + getHeaderHeight() + padding;
          fm.ascent -= addition;
          fm.top -= addition;
          addedAscent = fm.ascent;
          addedTop = fm.top;
        } else {
          // StaticLayout gives the next lines of a span the metrics of the line before
          if (fm.ascent == addedAscent) {
            fm.ascent = getAscent(spanned, start, end, addedAscent + addition, paint);
          }
          if (fm.top == addedTop) {
            fm.top = Math.min(addedTop + addition, fm.ascent);
          }
        }
      } else if (end >= spanned.getSpanEnd(this) || end == text.length()) {
        // The empty last line of the text gets no LineHeightSpan, so then the line before it does
        final int blockEnd = spanned.getSpanEnd(block.entitySpan);
        block.laidMarginBottom = getMarginBottom(blockEnd, text.length());
        final int addition = block.laidMarginBottom + padding;
        fm.descent += addition;
        fm.bottom += addition;
      }
    }

    private int getAscent (
      Spanned text,
      int start,
      int end,
      int ascent,
      @Nullable TextPaint paint
    ) {
      // A line with emoji keeps the ascent of the line before, as they take the paint's metrics
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && paint != null &&
        text.getSpans(start, end, ReplacementSpan.class).length == 0) {
        if (linePaint == null || lineMetrics == null) {
          linePaint = new TextPaint();
          lineMetrics = new Paint.FontMetricsInt();
        }
        linePaint.set(paint);
        block.entitySpan.updateMeasureState(linePaint);
        final int length = end - start;
        linePaint.getFontMetricsInt(text, start, length, start, length, false, lineMetrics);
        return Math.min(ascent, lineMetrics.ascent);
      }
      return ascent;
    }
  }

  private void invalidateLayout (Spannable text) {
    text.setSpan(header, text.getSpanStart(header), text.getSpanEnd(header), SPAN_FLAGS);
    text.setSpan(footer, text.getSpanStart(footer), text.getSpanEnd(footer), SPAN_FLAGS);
  }

  private void setEdges (Spannable text, int start, int end, int decorationEnd) {
    final int lineEnd = TextUtils.indexOf(text, '\n', start, end);
    final int headerEnd = lineEnd != -1 ? lineEnd + 1 : end;
    final int footerStart =
      Math.max(TextUtils.lastIndexOf(text, '\n', decorationEnd - 2) + 1, start);
    if (text.getSpanStart(header) != start || text.getSpanEnd(header) != headerEnd) {
      text.setSpan(header, start, headerEnd, SPAN_FLAGS);
    }
    if (text.getSpanStart(footer) != footerStart || text.getSpanEnd(footer) != decorationEnd) {
      text.setSpan(footer, footerStart, decorationEnd, SPAN_FLAGS);
    }
  }

  private boolean needsLayout (Spanned text) {
    return laidMarginTop != getMarginTop(text.getSpanStart(entitySpan)) ||
      laidMarginBottom != getMarginBottom(text.getSpanEnd(entitySpan), text.length());
  }

  public void updateGeometry (Layout layout, Spanned text) {
    final int start = text.getSpanStart(entitySpan);
    final int end = text.getSpanEnd(entitySpan);
    if (start == -1) {
      return;
    }
    lineStart = layout.getLineForOffset(start);
    final int lineEnd = layout.getLineForOffset(end);
    top = layout.getLineTop(lineStart) + Math.max(laidMarginTop, 0);
    headerBottom = top + getHeaderHeight();
    bottom = layout.getLineBottom(lineEnd) - Math.max(laidMarginBottom, 0);
  }

  @SuppressWarnings("deprecation")
  public void clipOutHeader (Canvas c, Layout layout, int left, int offsetY, int right) {
    // The cursor and the selection of its first line, which is as high as the header too
    final int lineTop = offsetY + layout.getLineTop(lineStart);
    final int clipBottom = offsetY + headerBottom;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      c.clipOutRect(left, lineTop, right, clipBottom);
    } else {
      c.clipRect(left, lineTop, right, clipBottom, Region.Op.DIFFERENCE);
    }
  }

  public void draw (
    Canvas c,
    int left,
    int textLeft,
    int offsetY,
    int right,
    int visibleTop,
    int visibleBottom
  ) {
    final int blockTop = offsetY + top;
    // Only the visible part with its corners, as a path of thousands of lines costs each frame
    final int radius = Screen.dp(8f);
    final int backgroundTop = Math.max(blockTop, visibleTop - radius);
    final int backgroundBottom = Math.min(offsetY + bottom, visibleBottom + radius);
    if (backgroundTop >= backgroundBottom) {
      return;
    }
    if (boundsLeft != left || boundsTop != backgroundTop || boundsRight != right ||
      boundsBottom != backgroundBottom) {
      boundsLeft = left;
      boundsTop = backgroundTop;
      boundsRight = right;
      boundsBottom = backgroundBottom;
      background.setBounds(left, backgroundTop, right, backgroundBottom);
      background.setRadius(Screen.dp(1.5f), radius, radius, Screen.dp(1.5f));
      barRect.set(left, backgroundTop, left + Screen.dp(3f), backgroundBottom);
    }
    background.drawBackground(c, getColor(ColorId.codeBlockBackground));
    final int lineColor = getColor(ColorId.blockQuoteLine);
    final int headerBottomY = offsetY + headerBottom;
    final Rect headerBounds = headerRipple.bounds;
    if (headerBounds.left != left || headerBounds.top != blockTop ||
      headerBounds.right != right || headerBounds.bottom != headerBottomY) {
      headerRipple.setBounds(left, blockTop, right, headerBottomY);
      headerRipple.setRadius(Screen.dp(1.5f), radius, 0, 0);
    }
    if (headerBottomY > visibleTop && blockTop < visibleBottom) {
      final int saveCount = Views.save(c);
      c.clipRect(left, blockTop, right, headerBottomY);
      background.drawBackground(c, getColor(ColorId.codeBlockHeader));
      headerRipple.draw(c);
      final int titleRight = right - Screen.dp(QuoteBackground.CODE_RIGHT_PADDING);
      if (textLeft + QuoteBackground.getTitleWidth(title) > titleRight) {
        c.clipRect(textLeft, blockTop, titleRight, headerBottomY);
      }
      // After the width, which takes the same paint with another color
      final TextPaint paint = QuoteBackground.getHeaderPaint(lineColor);
      final Paint.FontMetricsInt fm = Paints.getFontMetricsInt(paint);
      final float baseline = blockTop + (getHeaderHeight() - fm.descent - fm.ascent) / 2f;
      QuoteBackground.drawCodeTitle(c, title, textLeft, baseline, paint);
      Views.restore(c, saveCount);
    }
    c.drawRoundRect(barRect, Screen.dp(1.5f), Screen.dp(1.5f), Paints.fillingPaint(lineColor));
  }

  private static final Comparator<Object[]> BY_START = (a, b) -> {
    final int byStart = Integer.compare((int) a[1], (int) b[1]);
    return byStart != 0 ? byStart : Integer.compare((int) b[2], (int) a[2]);
  };

  public static boolean updateBlocks (
    Editable text,
    ArrayList<CodeBlockSpan> blocks,
    boolean allowNew,
    int changedStart,
    int changedEnd
  ) {
    // New blocks change the text around them, so only once an edit is finished
    boolean hasNew = false;
    final CodeBlockSpan[] decorations = text.getSpans(0, text.length(), CodeBlockSpan.class);
    for (CodeBlockSpan decoration : decorations) {
      if (text.getSpanStart(decoration.entitySpan) == -1) {
        decoration.remove(text);
      }
    }
    final CustomTypefaceSpan[] typefaceSpans =
      text.getSpans(0, text.length(), CustomTypefaceSpan.class);
    final ArrayList<Object[]> entitySpans = new ArrayList<>();
    for (CustomTypefaceSpan span : typefaceSpans) {
      if (isBlockSpan(span)) {
        entitySpans.add(new Object[] {span, text.getSpanStart(span), text.getSpanEnd(span)});
      }
    }
    Collections.sort(entitySpans, BY_START);

    final ArrayList<CodeBlockSpan> oldBlocks = new ArrayList<>(blocks);
    blocks.clear();
    CodeBlockSpan previous = null;
    for (Object[] entry : entitySpans) {
      final CustomTypefaceSpan span = (CustomTypefaceSpan) entry[0];
      int start = text.getSpanStart(span);
      int end = text.getSpanEnd(span);
      if (start == -1) {
        continue;
      }
      CodeBlockSpan block = findDecoration(text, span);
      if (block == null && !allowNew) {
        hasNew = true;
        continue;
      }
      if (previous != null) {
        // Blocks whose lines joined become the first one, e.g. a block pasted into another
        final int previousEnd = text.getSpanEnd(previous.entitySpan);
        if (start <= previousEnd) {
          removeBlock(text, span, block);
          if (end > previousEnd) {
            previous.setRange(text, text.getSpanStart(previous.entitySpan), end);
          }
          continue;
        }
      }
      if (block == null) {
        // A new block gets lines of its own, the space beside it becoming the line break
        if (end > start && start > 0 && text.charAt(start - 1) != '\n') {
          if (text.charAt(start - 1) != ' ') {
            text.insert(start, "\n");
          } else if (start == 1 || text.charAt(start - 2) == '\n') {
            text.delete(start - 1, start);
          } else {
            text.replace(start - 1, start, "\n");
          }
          start = text.getSpanStart(span);
          end = text.getSpanEnd(span);
        }
        if (end > start && end < text.length() && text.charAt(end) != '\n') {
          if (text.charAt(end) != ' ') {
            text.insert(end, "\n");
          } else if (end + 1 == text.length() || text.charAt(end + 1) == '\n') {
            text.delete(end, end + 1);
          } else {
            text.replace(end, end + 1, "\n");
          }
          start = text.getSpanStart(span);
          end = text.getSpanEnd(span);
        }
      }
      // Text joined its first or last line, also where a filter refused line breaks
      if (start > 0 && text.charAt(start - 1) != '\n') {
        final int lineEnd = TextUtils.indexOf(text, '\n', start, end);
        start = lineEnd != -1 ? lineEnd + 1 : end;
      }
      if (end > start && end < text.length() && text.charAt(end) != '\n') {
        final int lineEnd = TextUtils.indexOf(text, '\n', end);
        end = lineEnd != -1 ? lineEnd : text.length();
      }
      if (end <= start) {
        removeBlock(text, span, block);
        continue;
      }
      if (block == null) {
        block = new CodeBlockSpan(span);
      }
      block.setRange(text, start, end);
      blocks.add(block);
      previous = block;
    }
    for (CodeBlockSpan oldBlock : oldBlocks) {
      if (!blocks.contains(oldBlock)) {
        oldBlock.destroy();
      }
    }
    for (CodeBlockSpan block : blocks) {
      block.text = text;
      block.title = QuoteBackground.getCodeTitle(languageOf(block.entitySpan));
      if (block.needsLayout(text)) {
        block.invalidateLayout(text);
      }
      if (block.code == null || block.isRangeChanged ||
        (text.getSpanStart(block.entitySpan) <= changedEnd &&
          text.getSpanEnd(block.entitySpan) >= changedStart)) {
        block.isRangeChanged = false;
        block.highlight();
      }
    }
    return hasNew;
  }

  @Nullable
  private static CodeBlockSpan findDecoration (Spanned text, CustomTypefaceSpan span) {
    final int start = text.getSpanStart(span);
    for (CodeBlockSpan decoration : text.getSpans(start, start, CodeBlockSpan.class)) {
      if (decoration.entitySpan == span) {
        return decoration;
      }
    }
    return null;
  }

  private void setRange (Spannable text, int start, int end) {
    final int oldStart = text.getSpanStart(this);
    final int oldEnd = text.getSpanEnd(this);
    // Flags without the bits of an edit, as each setSpan of it layouts the whole block
    final boolean isMoved =
      text.getSpanStart(entitySpan) != start || text.getSpanEnd(entitySpan) != end;
    if (isMoved || (text.getSpanFlags(entitySpan) & Spanned.SPAN_POINT_MARK_MASK) != SPAN_FLAGS) {
      text.setSpan(entitySpan, start, end, SPAN_FLAGS);
    }
    // Its code changed also where an edit outside it moved its edges
    isRangeChanged |= isMoved;
    final int decorationEnd = getDecorationEnd(text, start, end);
    if (oldStart != start || oldEnd != decorationEnd) {
      text.setSpan(this, start, decorationEnd, SPAN_FLAGS);
    }
    setEdges(text, start, end, decorationEnd);
    if (oldStart != -1) {
      // Colors of lines that left the block
      removeTokens(text, oldStart, start);
      removeTokens(text, end, oldEnd);
      removeSpellCheckMarks(text, start, oldStart);
      removeSpellCheckMarks(text, oldEnd, decorationEnd);
    } else {
      removeSpellCheckMarks(text, start, end);
    }
  }

  private static void removeSpellCheckMarks (Spannable text, int start, int end) {
    // Of text that became code, which gets no new ones
    if (start >= end) {
      return;
    }
    for (SuggestionSpan span : text.getSpans(start, end, SuggestionSpan.class)) {
      if (CodeBlockEditable.isSpellCheckMark(span)) {
        text.removeSpan(span);
      }
    }
  }

  private void removeTokens (Spannable text, int start, int end) {
    if (start >= end) {
      return;
    }
    for (TokenSpan span : text.getSpans(start, end, TokenSpan.class)) {
      if (span.block == this) {
        text.removeSpan(span);
      }
    }
  }

  @Nullable
  public static CodeBlockSpan findIntersecting (
    Spanned text,
    ArrayList<CodeBlockSpan> blocks,
    int start,
    int end
  ) {
    for (int i = 0; i < blocks.size(); i++) {
      final CodeBlockSpan block = blocks.get(i);
      if (text.getSpanStart(block.entitySpan) < end && text.getSpanEnd(block.entitySpan) > start) {
        return block;
      }
    }
    return null;
  }

  public static boolean hasBlockSpan (Spanned text, int start, int end) {
    for (CustomTypefaceSpan span : text.getSpans(start, end, CustomTypefaceSpan.class)) {
      if (isBlockSpan(span)) {
        return true;
      }
    }
    return false;
  }

  @Nullable
  public static CodeBlockSpan findAt (Spanned text, ArrayList<CodeBlockSpan> blocks, int start) {
    for (int i = 0; i < blocks.size(); i++) {
      final CodeBlockSpan block = blocks.get(i);
      if (text.getSpanStart(block.entitySpan) == start) {
        return block;
      }
    }
    return null;
  }

  public static void removeBlock (Spannable text, CodeBlockSpan block) {
    removeBlock(text, block.entitySpan, block);
  }

  private static void removeBlock (
    Spannable text,
    CustomTypefaceSpan span,
    @Nullable CodeBlockSpan block
  ) {
    text.removeSpan(span);
    if (block != null) {
      block.remove(text);
    }
  }

  public static boolean leaveOnNewLine (Editable text, ArrayList<CodeBlockSpan> blocks, int at) {
    // A line break typed on the empty last line of a block ends the block instead
    if (at <= 0 || at + 1 > text.length() || text.charAt(at) != '\n' ||
      text.charAt(at - 1) != '\n') {
      return false;
    }
    for (int i = 0; i < blocks.size(); i++) {
      final CodeBlockSpan block = blocks.get(i);
      final int start = text.getSpanStart(block.entitySpan);
      if (start != -1 && start < at && text.getSpanEnd(block.entitySpan) == at + 1) {
        text.delete(at, at + 1);
        if (at - 1 > start) {
          block.setRange(text, start, at - 1);
        } else {
          removeBlock(text, block);
        }
        return true;
      }
    }
    return false;
  }

  public static boolean leaveBeforeOnNewLine (
    Editable text,
    ArrayList<CodeBlockSpan> blocks,
    int at
  ) {
    // A line break typed at the very start of a block goes before it
    if (at + 1 >= text.length() || text.charAt(at) != '\n') {
      return false;
    }
    for (int i = 0; i < blocks.size(); i++) {
      final CodeBlockSpan block = blocks.get(i);
      final int end = text.getSpanEnd(block.entitySpan);
      if (text.getSpanStart(block.entitySpan) == at && end > at + 1) {
        block.setRange(text, at + 1, end);
        return true;
      }
    }
    return false;
  }

  private void remove (Spannable text) {
    final int start = text.getSpanStart(this);
    if (start != -1) {
      removeTokens(text, start, text.getSpanEnd(this));
      text.removeSpan(this);
    }
    text.removeSpan(header);
    text.removeSpan(footer);
    text.removeSpan(coloredPart);
    destroy();
  }

  public void destroy () {
    isDestroyed = true;
    cancelHighlight();
    UI.cancel(colorVisiblePart);
  }

  private static final class ColoredPart implements NoCopySpan { }

  private static final class TokenSpan extends CharacterStyle implements UpdateAppearance,
    NoCopySpan {
    final CodeBlockSpan block;
    final int colorId;

    TokenSpan (CodeBlockSpan block, int colorId) {
      this.block = block;
      this.colorId = colorId;
    }

    @Override
    public void updateDrawState (TextPaint tp) {
      tp.setColor(block.getColor(colorId));
    }
  }

  private boolean isSameCode (Spanned text, int start, int end) {
    return code != null && code.length() == end - start &&
      TextUtils.regionMatches(text, start, code, 0, code.length());
  }

  private void cancelHighlight () {
    UI.cancel(delayedHighlight);
    if (highlightTask != null) {
      CodeHighlighter.cancel(highlightTask);
      highlightTask = null;
    }
  }

  private void highlight () {
    final String language = languageOf(entitySpan);
    final int start = text.getSpanStart(entitySpan);
    final int end = text.getSpanEnd(entitySpan);
    if (language.equals(this.language) && isSameCode(text, start, end)) {
      return;
    }
    this.language = language;
    version++;
    cancelHighlight();
    // Until long code stops changing, without a copy of it for each key
    if (highlightMs >= FAST_HIGHLIGHT_MS) {
      UI.post(delayedHighlight, HIGHLIGHT_DELAY_MS);
    } else {
      requestTokens();
    }
  }

  private void requestTokens () {
    final Spannable text = this.text;
    if (isDestroyed || text == null) {
      return;
    }
    final String code = TextUtils.substring(
      text,
      text.getSpanStart(entitySpan),
      text.getSpanEnd(entitySpan)
    );
    final String language = this.language;
    final int version = this.version;
    this.code = code;
    final int[] tokens = CodeHighlighter.getTokens(code, language);
    if (tokens != null) {
      setTokens(tokens);
      return;
    }
    highlightTask = CodeHighlighter.findInputTokens(code, language, (foundTokens, elapsedMs) -> {
      highlightMs = elapsedMs;
      if (isDestroyed || version != this.version) {
        return;
      }
      highlightTask = null;
      // Only the last version, so that versions between don't push out the colors of messages
      if (cachedCode != null && !(cachedCode.equals(code) && cachedLanguage.equals(language))) {
        CodeHighlighter.removeTokens(cachedCode, cachedLanguage);
      }
      CodeHighlighter.putTokens(code, language, foundTokens);
      cachedCode = code;
      cachedLanguage = language;
      setTokens(foundTokens);
    });
  }

  private void setTokens (int[] tokens) {
    this.tokens = tokens;
    this.tokensVersion = version;
    colorPart();
  }

  public void setVisibleRange (
    int nearStart,
    int nearEnd,
    int aroundStart,
    int aroundEnd,
    boolean isDrawing
  ) {
    // Colored again once the visible lines are within half a screen of an edge, so none shows plain
    this.aroundStart = aroundStart;
    this.aroundEnd = aroundEnd;
    final Spannable text = this.text;
    if (text == null || tokensVersion != version || isColoringPosted) {
      return;
    }
    final int start = Math.max(nearStart, text.getSpanStart(entitySpan));
    final int end = Math.min(nearEnd, text.getSpanEnd(entitySpan));
    final int partStart = text.getSpanStart(coloredPart);
    if (start < end &&
      (partStart == -1 || start < partStart || end > text.getSpanEnd(coloredPart))) {
      if (isDrawing) {
        // Not while the field draws
        isColoringPosted = true;
        UI.post(colorVisiblePart);
      } else {
        colorPart();
      }
    }
  }

  private void colorPart () {
    final Spannable text = this.text;
    final int[] tokens = this.tokens;
    if (isDestroyed || text == null || tokens == null || tokensVersion != version) {
      return;
    }
    final int start = text.getSpanStart(entitySpan);
    final int end = text.getSpanEnd(entitySpan);
    final int partStart = Math.max(Math.min(aroundStart, end), start);
    final int partEnd = Math.max(Math.min(aroundEnd, end), partStart);
    final int oldStart = text.getSpanStart(coloredPart);
    final int oldEnd = text.getSpanEnd(coloredPart);
    if (partStart < partEnd) {
      text.setSpan(coloredPart, partStart, partEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    } else {
      // The text keeps no empty span of these flags
      text.removeSpan(coloredPart);
    }
    // Spans of tokens that stay where they are are kept, so that a change touches only its own
    final TokenSpan[] existing = text.getSpans(
      oldStart != -1 ? Math.min(oldStart, partStart) : partStart,
      oldStart != -1 ? Math.max(oldEnd, partEnd) : partEnd,
      TokenSpan.class
    );
    // By start, then by the index in existing
    final long[] order = new long[existing.length];
    int count = 0;
    for (int i = 0; i < existing.length; i++) {
      if (existing[i].block == this) {
        order[count++] = ((long) text.getSpanStart(existing[i]) << 32) | i;
      }
    }
    Arrays.sort(order, 0, count);
    int next = 0;
    for (int i = 0; partStart < partEnd && i + 2 < tokens.length; i += 3) {
      final int tokenStart = start + tokens[i];
      final int tokenEnd = start + tokens[i + 1];
      if (tokenStart >= partEnd) {
        break;
      }
      final int colorId = CodeHighlighter.getColorId(tokens[i + 2]);
      if (colorId == 0 || tokenEnd <= partStart || tokenStart >= tokenEnd || tokenEnd > end) {
        continue;
      }
      boolean isKept = false;
      while (next < count) {
        final TokenSpan span = existing[(int) order[next]];
        final int spanStart = (int) (order[next] >>> 32);
        if (spanStart > tokenStart) {
          break;
        }
        next++;
        if (spanStart == tokenStart && text.getSpanEnd(span) == tokenEnd &&
          span.colorId == colorId) {
          isKept = true;
          break;
        }
        text.removeSpan(span);
      }
      if (!isKept) {
        text.setSpan(
          new TokenSpan(this, colorId),
          tokenStart,
          tokenEnd,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
      }
    }
    for (; next < count; next++) {
      text.removeSpan(existing[(int) order[next]]);
    }
  }
}
