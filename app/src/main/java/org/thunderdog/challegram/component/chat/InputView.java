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
 * File created on 28/02/2016 at 13:30
 */
package org.thunderdog.challegram.component.chat;

import android.content.ClipDescription;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Layout;
import android.text.NoCopySpan;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.StyleSpan;
import android.text.style.URLSpan;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.annotation.StringRes;
import androidx.core.view.inputmethod.InputConnectionCompat;
import androidx.core.view.inputmethod.InputContentInfoCompat;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.popups.CodeLanguageController;
import org.thunderdog.challegram.component.popups.ModernActionedLayout;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ComplexMediaHolder;
import org.thunderdog.challegram.data.ComplexMediaItem;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.InlineResultCommand;
import org.thunderdog.challegram.data.InlineResultEmojiSuggestion;
import org.thunderdog.challegram.data.InlineResultHashtag;
import org.thunderdog.challegram.data.InlineResultMention;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.emoji.CustomEmojiSurfaceProvider;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.emoji.EmojiFilter;
import org.thunderdog.challegram.emoji.EmojiInfo;
import org.thunderdog.challegram.emoji.EmojiSpan;
import org.thunderdog.challegram.emoji.EmojiUpdater;
import org.thunderdog.challegram.emoji.PreserveCustomEmojiFilter;
import org.thunderdog.challegram.filegen.GifGenerationInfo;
import org.thunderdog.challegram.filegen.PhotoGenerationInfo;
import org.thunderdog.challegram.helper.FoundUrls;
import org.thunderdog.challegram.helper.InlineSearchContext;
import org.thunderdog.challegram.helper.editable.EditableHelper;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.navigation.LocaleChanger;
import org.thunderdog.challegram.navigation.NavigationStack;
import org.thunderdog.challegram.navigation.RtlCheckListener;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.receiver.RefreshRateLimiter;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibSendQueue;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.CharacterStyleFilter;
import org.thunderdog.challegram.util.ExternalEmojiFilter;
import org.thunderdog.challegram.util.FinalNewLineFilter;
import org.thunderdog.challegram.util.TextSelection;
import org.thunderdog.challegram.util.text.CodeLanguageDetector;
import org.thunderdog.challegram.util.text.RippleDrawable;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextEntityMessage;
import org.thunderdog.challegram.util.text.quotes.CodeBlockEditable;
import org.thunderdog.challegram.util.text.quotes.CodeBlockSpan;
import org.thunderdog.challegram.util.text.quotes.QuoteBackground;
import org.thunderdog.challegram.util.text.quotes.QuoteSpan;
import org.thunderdog.challegram.widget.InputWrapperWrapper;
import org.thunderdog.challegram.widget.NoClipEditText;
import org.thunderdog.challegram.widget.PopupLayout;

import java.io.File;
import java.io.InputStream;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.ListAnimator;
import me.vkryl.android.animator.ReplaceAnimator;
import me.vkryl.android.text.CodePointCountFilter;
import me.vkryl.android.util.SingleViewProvider;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.FileUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.ChatId;
import tgx.td.Td;

public class InputView extends NoClipEditText implements InlineSearchContext.Callback, InlineResultsWrap.PickListener, RtlCheckListener, FinalNewLineFilter.Callback, CustomEmojiSurfaceProvider, Destroyable {
  public static final boolean USE_ANDROID_SELECTION_FIX = true;
  private final TextPaint paint;

  private Text placeholderTitle;
  private Text placeholderSubTitle;
  private Drawable placeholderIcon;

  private CharSequence placeholderTitleText;
  private CharSequence placeholderSubtitleText;

  private final BoolAnimator showPlaceholder = new BoolAnimator(0, (a, b, c, d) -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
  private final BoolAnimator hasSubPlaceholder = new BoolAnimator(0, (a, b, c, d) -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
  private final ReplaceAnimator<Text> subtitleReplaceAnimator = new ReplaceAnimator<>(a -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);

  // TODO: get rid of chat-related logic inside of InputView
  private @Nullable MessagesController controller;

  private String suffix = "", prefix = "", displaySuffix = "";
  private int prefixWidth, suffixWidth;

  private final Tdlib tdlib;
  private final InlineSearchContext inlineContext;

  public interface InputListener {
    boolean canSearchInline (InputView v);
    void onInputChanged (InputView v, String input);
    long provideInlineSearchChatId (InputView v);
    TdApi.Chat provideInlineSearchChat (InputView v);
    long provideInlineSearchChatUserId (InputView v);
    void showInlineResults (InputView v, ArrayList<InlineResult<?>> items, boolean isContent);
    void addInlineResults (InputView v, ArrayList<InlineResult<?>> items);
  }

  private InputListener inputListener;
  private final RefreshRateLimiter refreshRateLimiter;
  private final ViewController<?> boundController;

  public interface SelectionChangeListener {
    void onInputSelectionExistChanged (InputView v, boolean hasSelection);
    void onInputSelectionChanged (InputView v, int start, int end);
  }

  private SelectionChangeListener selectionChangeListener;
  private boolean actionModeVisibility = true;
  private ActionMode currentActionMode;
  private boolean hasSelection;

  public InputView (Context context, Tdlib tdlib, ViewController<?> boundController) {
    super(context);
    this.tdlib = tdlib;
    this.refreshRateLimiter = new RefreshRateLimiter(this, Config.MAX_ANIMATED_EMOJI_REFRESH_RATE);
    this.mediaHolder = new ComplexMediaHolder<>(this);
    this.mediaHolder.setUpdateListener((usages, displayMediaKey) ->
      refreshRateLimiter.invalidate()
    );
    this.inlineContext = new InlineSearchContext(UI.getContext(context), tdlib, this, boundController);
    this.boundController = boundController;
    this.paint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    this.paint.setColor(Theme.textPlaceholderColor());
    this.paint.setTypeface(Fonts.getRobotoRegular());
    this.paint.setTextSize(Screen.sp(18f));
    setGravity(Lang.gravity() | Gravity.TOP);
    setTypeface(Fonts.getRobotoRegular());
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
    final int verticalPadding = Screen.dp(12f);
    if (Lang.rtl()) {
      setPadding(Screen.dp(55f), verticalPadding, Screen.dp(60f), verticalPadding);
    } else {
      setPadding(Screen.dp(60f), verticalPadding, Screen.dp(55f), verticalPadding);
    }
    setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    setInputType(getInputType() | EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    setSingleLine(false);
    setMaxLines(8);
    setMinimumHeight(Screen.dp(49f));
    setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    Views.clearCursorDrawable(this);
    setMaxCodePointCount(0);
    setEditableFactory(CodeBlockEditable.FACTORY);
    addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) { }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) {
        if (!isUpdatingCodeBlocks) {
          if (before == 0 && count == 1 && s.charAt(start) == '\n') {
            newLineAt = start;
          }
          editStart = editStart == -1 ? start : Math.min(editStart, start);
          editEnd = Math.max(editEnd, start + count);
        }
        processTextChange(s, !isSettingText || settingByUserAction);
      }

      @Override
      public void afterTextChanged (Editable s) {
        if (!isSettingText) {
          updateCodeBlocks(false, true);
        }
      }
    });

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      setCustomInsertionActionModeCallback(new ActionMode.Callback() {
        @Override
        public boolean onCreateActionMode (ActionMode actionMode, Menu menu) {
          currentActionMode = actionMode;
          actionModeId++;
          return true;
        }

        @Override
        public boolean onPrepareActionMode (ActionMode actionMode, Menu menu) {
          updateMenuVisibility(menu);
          return true;
        }

        @Override
        public boolean onActionItemClicked (ActionMode actionMode, MenuItem menuItem) {
          return false;
        }

        @Override
        public void onDestroyActionMode (ActionMode actionMode) {
          if (currentActionMode == actionMode) {
            currentActionMode = null;
          }
        }
      });
    }

    setCustomSelectionActionModeCallback(new ActionMode.Callback() {
      @Override
      public boolean onCreateActionMode (ActionMode mode, Menu menu) {
        currentActionMode = mode;
        actionModeId++;
        isSelectionModePending = false;
        removeCallbacks(selectionModeTimeout);
        if (!Config.USE_CUSTOM_INPUT_STYLING) {
          return true;
        }

        MenuInflater inflater = mode.getMenuInflater();
        if (inflater == null) {
          return true;
        }
        inflater.inflate(R.menu.text, menu);
        try {
          for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            final int overrideResId;
            final TdApi.TextEntityType type;
            final int itemId = item.getItemId();
            if (itemId == R.id.btn_plain) {
              overrideResId = R.string.TextFormatClear;
              type = null;
            } else if (itemId == R.id.btn_bold) {
              overrideResId = R.string.TextFormatBold;
              type = new TdApi.TextEntityTypeBold();
            } else if (itemId == R.id.btn_italic) {
              overrideResId = R.string.TextFormatItalic;
              type = new TdApi.TextEntityTypeItalic();
            } else if (itemId == R.id.btn_spoiler) {
              overrideResId = R.string.TextFormatSpoiler;
              type = new TdApi.TextEntityTypeSpoiler();
            } else if (itemId == R.id.btn_underline) {
              overrideResId = R.string.TextFormatUnderline;
              type = new TdApi.TextEntityTypeUnderline();
            } else if (itemId == R.id.btn_strikethrough) {
              overrideResId = R.string.TextFormatStrikethrough;
              type = new TdApi.TextEntityTypeStrikethrough();
            } else if (itemId == R.id.btn_monospace) {
              overrideResId = R.string.TextFormatCode;
              type = new TdApi.TextEntityTypeCode();
            } else if (itemId == R.id.btn_link) {
              overrideResId = R.string.TextFormatLink;
              type = null;
            } else if (itemId == R.id.btn_quote) {
              overrideResId = R.string.TextFormatQuote;
              type = new TdApi.TextEntityTypeBlockQuote();
            } else {
              if (BuildConfig.DEBUG) {
                Log.i("Menu item: %s %s", UI.getResources().getResourceName(item.getItemId()), item.getTitle());
              }
              continue;
            }
            item.setTitle(type != null ? Lang.wrap(Lang.getString(overrideResId), Lang.entityCreator(type)) : Lang.getString(overrideResId));
          }
        } catch (Throwable ignored) { }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          menu.removeItem(android.R.id.shareText);
        }
        if (!canClearTextFormat()) {
          menu.removeItem(R.id.btn_plain);
        }
        return true;
      }

      @Override
      public boolean onPrepareActionMode (ActionMode mode, Menu menu) {
        updateMenuVisibility(menu);
        return true;
      }

      @Override
      public boolean onActionItemClicked (ActionMode mode, MenuItem item) {
        return setSpan(item.getItemId());
      }

      @Override
      public void onDestroyActionMode (ActionMode mode) {
        if (currentActionMode == mode) {
          currentActionMode = null;
        }
      }
    });
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
        ((BaseActivity) getContext()).updateEmojiSuggestionsPosition(false);
      });
    }

    showPlaceholder.setValue(true, false);
  }

  private void updateMenuVisibility (Menu menu) {
    final int menuSize = menu.size();
    for (int i = 0; i < menuSize; i++) {
      MenuItem item = menu.getItem(i);
      if (item != null) {
        item.setVisible(actionModeVisibility);
      }
    }
  }

  @Override
  public EmojiSpan onCreateNewSpan (CharSequence emojiCode, EmojiInfo info, long customEmojiId) {
    return Emoji.instance().newCustomSpan(emojiCode, info, this, tdlib, customEmojiId);
  }

  @Override
  public void onInvalidateSpan (EmojiSpan span, boolean requiresLayoutUpdate) {
    if (requiresLayoutUpdate) {
      EmojiUpdater.invalidateEmojiSpan(this, span);
    }
    invalidate();
  }

  private final ComplexMediaHolder<EmojiSpan> mediaHolder;

  @Override
  public ComplexReceiver provideComplexReceiverForSpan (EmojiSpan span) {
    return mediaHolder.receiver;
  }

  @Override
  public int getDuplicateMediaItemCount (EmojiSpan span, ComplexMediaItem mediaItem) {
    return mediaHolder.getMediaUsageCount(mediaItem);
  }

  @Override
  public long attachToReceivers (EmojiSpan span, ComplexMediaItem mediaItem) {
    return mediaHolder.attachMediaUsage(mediaItem, span);
  }

  @Override
  public void detachFromReceivers (EmojiSpan span, ComplexMediaItem mediaItem, long mediaKey) {
    mediaHolder.detachMediaUsage(mediaItem, span, mediaKey);
  }

  @Override
  public void performDestroy () {
    super.performDestroy();
    mediaHolder.performDestroy();
  }

  public boolean setSpan (@IdRes int id) {
    TextSelection selection = getTextSelection();
    if (selection == null || selection.isEmpty()) {
      return false;
    }
    TdApi.TextEntityType type;
    if (id == R.id.btn_plain) {
      clearSpans(selection.start, selection.end);
      return true;
    } else if (id == R.id.btn_quote) {
      type = Config.INPUT_QUOTE_COLLAPSED_BY_DEFAULT ?
        new TdApi.TextEntityTypeExpandableBlockQuote() :
        new TdApi.TextEntityTypeBlockQuote();
    } else if (id == R.id.btn_bold) {
      type = new TdApi.TextEntityTypeBold();
    } else if (id == R.id.btn_italic) {
      type = new TdApi.TextEntityTypeItalic();
    } else if (id == R.id.btn_spoiler) {
      type = new TdApi.TextEntityTypeSpoiler();
    } else if (id == R.id.btn_strikethrough) {
      type = new TdApi.TextEntityTypeStrikethrough();
    } else if (id == R.id.btn_underline) {
      type = new TdApi.TextEntityTypeUnderline();
    } else if (id == R.id.btn_monospace) {
      showCodeOptions(selection.start, selection.end);
      return true;
    } else if (id == R.id.btn_link) {
      URLSpan[] existingSpans = getText().getSpans(selection.start, selection.end, URLSpan.class);
      URLSpan existingSpan = existingSpans != null && existingSpans.length > 0 ? existingSpans[0] : null;
      createTextUrl(existingSpan, selection.start, selection.end);
      return true;
    } else {
      return false;
    }
    setSpan(selection.start, selection.end, type);
    return true;
  }

  public boolean setSpanLink (String link) {
    TextSelection selection = getTextSelection();
    if (selection == null || selection.isEmpty()) {
      return false;
    }

    URLSpan[] existingSpans = getText().getSpans(selection.start, selection.end, URLSpan.class);
    URLSpan existingSpan = existingSpans != null && existingSpans.length > 0 ? existingSpans[0] : null;
    createTextUrl(existingSpan, link, selection.start, selection.end);

    return true;
  }

  public void removeSpan (TdApi.TextEntityType type) {
    TextSelection selection = getTextSelection();
    if (selection != null && !selection.isEmpty()) {
      clearSpans(selection.start, selection.end, type);
    }
  }

  public boolean canClearTextFormat () {
    TextSelection selection = getTextSelection();
    if (selection != null && !selection.isEmpty()) {
      Editable editable = getText();
      Object[] spans = editable.getSpans(selection.start, selection.end, Object.class);
      if (spans != null) {
        for (Object span : spans) {
          if (span instanceof NoCopySpan || span instanceof EmojiSpan || isComposingSpan(editable, span) || !TD.canConvertToEntityType(span)) {
            continue;
          }
          return true;
        }
      }
    }
    return false;
  }

  private void clearSpans (int start, int end) {
    clearSpans(start, end, null);
  }

  private void clearSpans (int start, int end, @Nullable TdApi.TextEntityType typeForRemove) {
    Editable editable = getText();
    Object[] spans = editable.getSpans(start, end, Object.class);
    boolean updated = false;
    boolean updateQuotes = false;
    if (spans != null) {
      for (Object existingSpan : spans) {
        if (existingSpan instanceof NoCopySpan || existingSpan instanceof EmojiSpan || isComposingSpan(editable, existingSpan) || !TD.canConvertToEntityType(existingSpan)) {
          continue;
        }

        if (typeForRemove != null) {
          boolean needContinue = true;
          TdApi.TextEntityType[] textEntityTypes = TD.toEntityType(existingSpan);
          if (textEntityTypes != null) {
            for (TdApi.TextEntityType textEntityType : textEntityTypes) {
              // Removing monospace removes blocks of code too
              if (textEntityType.getConstructor() == typeForRemove.getConstructor() ||
                (Td.isMonospaceTextOrBlock(textEntityType) &&
                  Td.isMonospaceTextOrBlock(typeForRemove)) ||
                (TextEntityMessage.isQuote(textEntityType) &&
                  TextEntityMessage.isQuote(typeForRemove))) {
                needContinue = false;
                break;
              }
            }
          }
          if (needContinue) {
            continue;
          }
        }

        int existingSpanStart = editable.getSpanStart(existingSpan);
        int existingSpanEnd = editable.getSpanEnd(existingSpan);
        boolean reused = false;

        EditableHelper.removeSpan(editable, existingSpan);

        final boolean isQuoteSpan = QuoteSpan.isQuoteSpan(existingSpan);
        int keptBeforeEnd = start;
        int keptAfterStart = end;
        if (CodeBlockSpan.isBlockSpan(existingSpan)) {
          // A block of code keeps whole lines, without the line breaks between them and the rest
          keptBeforeEnd = TextUtils.lastIndexOf(editable, '\n', start - 1);
          final int lineEnd = TextUtils.indexOf(editable, '\n', Math.max(end - 1, start));
          keptAfterStart = lineEnd != -1 ? lineEnd + 1 : editable.length();
        }
        boolean keepSpanBeforeStart = !isQuoteSpan && keptBeforeEnd > existingSpanStart;
        boolean keepSpanAfterEnd = !isQuoteSpan && existingSpanEnd > keptAfterStart;

        final int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        if (keepSpanBeforeStart && keepSpanAfterEnd) {
          editable.setSpan(TD.cloneSpan(existingSpan), existingSpanStart, keptBeforeEnd, flags);
          editable.setSpan(TD.cloneSpan(existingSpan), keptAfterStart, existingSpanEnd, flags);
        } else if (keepSpanBeforeStart) {
          editable.setSpan(existingSpan, existingSpanStart, keptBeforeEnd, flags);
          reused = true;
        } else if (keepSpanAfterEnd) {
          editable.setSpan(existingSpan, keptAfterStart, existingSpanEnd, flags);
          reused = true;
        }

        if (existingSpan instanceof Destroyable && !reused) {
          ((Destroyable) existingSpan).performDestroy();
        }
        updated = true;
        updateQuotes |= isQuoteSpan;
      }
    }
    setSelection(start, end);
    if (updated) {
      updateCodeBlocks(true);
      if (updateQuotes) {
        invalidateQuotes(true);
      } else if (!quoteBlocks.isEmpty()) {
        // Other styles may wrap the lines of quotes otherwise
        rebuildQuoteBlocks();
      }
      inlineContext.forceCheck();
      if (spanChangeListener != null) {
        spanChangeListener.onSpansChanged(this);
      }
    }
  }

  private static boolean isComposingSpan (Spanned spanned, Object span) {
    return BitwiseUtils.hasFlag(spanned.getSpanFlags(span), Spanned.SPAN_COMPOSING);
  }

  private boolean setSpanImpl (int start, int end, TdApi.TextEntityType newType) {
    if (end - start <= 0 || !TD.canConvertToSpan(newType)) {
      return false;
    }
    if (!Td.isPre(newType) && !Td.isPreCode(newType)) {
      // A block of code contains no other entities and is in none
      final CodeBlockSpan block =
        CodeBlockSpan.findIntersecting(getText(), codeBlocks, start, end);
      if (block != null) {
        final int blockStart = getText().getSpanStart(block.entitySpan);
        final int blockEnd = getText().getSpanEnd(block.entitySpan);
        final boolean changed = setSpanImpl(start, blockStart, newType);
        return setSpanImpl(blockEnd, end, newType) || changed;
      }
    }
    final boolean isQuoteSpan = TextEntityMessage.isQuote(newType);
    Object newSpan = TD.toSpan(newType);
    Editable editable = getText();
    Object[] existingSpansArray = editable.getSpans(start, end, Object.class);
    List<Object> existingSpans = null;
    if (existingSpansArray != null && existingSpansArray.length > 0) {
      for (Object existingSpan : existingSpansArray) {
        if (existingSpan instanceof NoCopySpan || isComposingSpan(editable, existingSpan) || !TD.canConvertToEntityType(existingSpan)) {
          continue;
        }
        int existingSpanStart = editable.getSpanStart(existingSpan);
        int existingSpanEnd = editable.getSpanEnd(existingSpan);
        TdApi.TextEntityType[] existingTypes = TD.toEntityType(existingSpan);
        if (existingTypes == null || existingTypes.length == 0) {
          continue;
        }
        boolean matchingStyleSpans = false;
        if (newSpan instanceof StyleSpan && existingSpan instanceof StyleSpan) {
          StyleSpan existingStyleSpan = (StyleSpan) existingSpan;
          StyleSpan newStyleSpan = (StyleSpan) newSpan;
          if (newStyleSpan.getStyle() == existingStyleSpan.getStyle()) {
            matchingStyleSpans = true;
          }
        }
        boolean haveExactMatch = matchingStyleSpans;
        if (!haveExactMatch) {
          for (TdApi.TextEntityType existingType : existingTypes) {
            final boolean isBothQuotes = isQuoteSpan && TextEntityMessage.isQuote(existingType);
            if (Td.equalsTo(existingType, newType) || isBothQuotes) {
              haveExactMatch = true;
              break;
            }
          }
        }
        if (haveExactMatch) {
          if (existingTypes.length == 1 || matchingStyleSpans) {
            if (start < existingSpanStart || end > existingSpanEnd) {
              // Medium path: extend existing span indexes if needed
              EditableHelper.removeSpan(editable, existingSpan);
              editable.setSpan(
                existingSpan,
                Math.min(start, existingSpanStart),
                Math.max(end, existingSpanEnd),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
              );
              if (isQuoteSpan) {
                QuoteSpan.normalizeQuotes(editable);
                invalidateQuotes(true);
                resetFontMetricsCache();
              }
              return true;
            }
            // Easy path: do nothing, because entire selection already has the same entity
            return false;
          }
          if (start >= existingSpanStart && end <= existingSpanEnd) {
            // Easy path: do nothing, because entire selection already has the same entity
            return false;
          }
          // Medium path: apply entity only to areas that do not have the exactly matching entity
          boolean changed;
          changed = setSpanImpl(start, existingSpanStart, newType);
          changed = setSpanImpl(existingSpanEnd, end, newType) || changed;
          return changed;
        }
        if (existingSpans == null) {
          existingSpans = new ArrayList<>(existingSpansArray.length);
        }
        existingSpans.add(existingSpan);
      }
    }
    if (existingSpans == null || existingSpans.isEmpty()) {
      // Easy path: just set new span at start .. end
      editable.setSpan(newSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      if (isQuoteSpan) {
        QuoteSpan.normalizeQuotes(editable);
        invalidateQuotes(true);
        resetFontMetricsCache();
      }
      return true;
    }
    boolean canBeNested = Td.canBeNested(newType);
    for (Object existingSpan : existingSpans) {
      int existingSpanStart = editable.getSpanStart(existingSpan);
      int existingSpanEnd = editable.getSpanEnd(existingSpan);
      TdApi.TextEntityType[] existingTypes = TD.toEntityType(existingSpan);
      if (existingTypes == null || existingTypes.length == 0) {
        continue; // Unreachable
      }
      if (existingSpan instanceof EmojiSpan) {
        if (!((EmojiSpan) existingSpan).isCustomEmoji()) {
          throw new IllegalStateException(); // Unreachable
        }
        if (!canBeNested || Td.isTextUrl(newType)) {
          editable.removeSpan(existingSpan);
          if (existingSpan instanceof Destroyable) {
            ((Destroyable) existingSpan).performDestroy();
          }
          parseEmoji(editable, existingSpanStart, existingSpanEnd);
        }
        continue;
      }
      if (QuoteSpan.isQuoteSpan(existingSpan)) {
        continue;
      }
      boolean moveExistingEntity = !canBeNested;
      for (TdApi.TextEntityType existingType : existingTypes) {
        if (!Td.canBeNested(existingType) || (Td.isTextUrl(existingType) && Td.isTextUrl(newType))) {
          moveExistingEntity = true;
        }
      }
      if (moveExistingEntity) {
        if (existingSpanStart < start && existingSpanEnd > end) {
          // Existing entity range covers start .. end fully, so we need it on both edges
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, existingSpanStart, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          editable.setSpan(TD.cloneSpan(existingSpan), end, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (existingSpanStart < start) {
          // Existing entity starts before start, so we update its position to existingSpanStart .. start
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, existingSpanStart, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (existingSpanEnd > end) {
          // Existing entity ends after ens, so we update its position to end .. existingSpanEnd
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, end, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
          // Existing entity is fully inside start .. end, so we have to remove it
          editable.removeSpan(existingSpan);
          if (existingSpan instanceof Destroyable) {
            ((Destroyable) existingSpan).performDestroy();
          }
        }
      } else if (existingSpan instanceof StyleSpan) {
        // Simplify work for getOutputText() if StyleSpan is located at the edges
        if (existingSpanStart < start && existingSpanEnd < end) {
          editable.removeSpan(existingSpan);
          editable.setSpan(TD.cloneSpan(existingSpan), existingSpanStart, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          editable.setSpan(existingSpan, start, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (existingSpanEnd > end && existingSpanStart > start) {
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, existingSpanStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          editable.setSpan(TD.cloneSpan(existingSpan), end, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
      }
    }
    editable.setSpan(newSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    if (isQuoteSpan) {
      QuoteSpan.normalizeQuotes(editable);
      invalidateQuotes(true);
      resetFontMetricsCache();
    }
    return true;
  }

  public int getLength () {
    Editable text = getText();
    return text != null ? text.length() : 0;
  }

  private void setSpan (int start, int end, TdApi.TextEntityType newType) {
    if (!TD.canConvertToSpan(newType)) {
      return;
    }
    final int oldLength = getLength();
    isQuoteTutorialArmed = true;
    boolean spansChanged = setSpanImpl(start, end, newType);
    boolean lengthChanged = oldLength != getLength();

    boolean selectionUpdated = false;
    if (lengthChanged && TextEntityMessage.isQuote(newType)) {
      final Editable text = getText();
      if (text != null) {
        final Object[] spans = text.getSpans(start, end, QuoteSpan.class);
        if (spans != null && spans.length == 1) {
          int newStart = text.getSpanStart(spans[0]);
          int newEnd = text.getSpanEnd(spans[0]);
          setSelection(newStart, newEnd);
          selectionUpdated = true;
        }
      }
    }

    if (!selectionUpdated) {
      setSelection(start, end);
    }

    if (spansChanged) {
      updateCodeBlocks(true);
      // A new quote updates them itself
      if (!TextEntityMessage.isQuote(newType) && !quoteBlocks.isEmpty()) {
        rebuildQuoteBlocks();
      }
      inlineContext.forceCheck();
      if (spanChangeListener != null) {
        spanChangeListener.onSpansChanged(this);
      }
    }
  }

  private SpanChangeListener spanChangeListener;

  public void setSpanChangeListener (SpanChangeListener listener) {
    this.spanChangeListener = listener;
  }

  public interface SpanChangeListener {
    void onSpansChanged (InputView view);
  }

  public void createTextUrl (URLSpan existingSpan, int start, int end) {
    if (start < 0 || end < 0 || start > getText().length() || end > getText().length()) {
      return;
    }
    ViewController<?> c = controller;
    if (c == null && inputListener instanceof ViewController<?>) {
      c = (ViewController<?>) inputListener;
    }
    if (c != null) {
      String existingUrl = existingSpan != null ? existingSpan.getURL() : null;
      c.openInputAlert(Lang.getString(R.string.CreateLink), Lang.getString(R.string.URL), R.string.CreateLinkDone, R.string.CreateLinkCancel, existingUrl, (inputView, result) -> {
        if (StringUtils.isEmpty(result)) {
          if (existingSpan != null) {
            getText().removeSpan(existingSpan);
            inlineContext.forceCheck();
          }
          return true;
        } else if (Strings.isValidLink(result)) {
          clearSpans(start, end, new TdApi.TextEntityTypeTextUrl(result)); // todo: remove after fix setSpanImpl
          setSpan(start, end, new TdApi.TextEntityTypeTextUrl(result));
          return true;
        } else {
          return false;
        }
      }, false);
    }
  }

  public void createTextUrl (URLSpan existingSpan, String result, int start, int end) {
    if (start < 0 || end < 0 || start > getText().length() || end > getText().length()) {
      return;
    }
    ViewController<?> c = controller;
    if (c == null && inputListener instanceof ViewController<?>) {
      c = (ViewController<?>) inputListener;
    }
    if (c != null) {
      if (StringUtils.isEmpty(result)) {
        if (existingSpan != null) {
          getText().removeSpan(existingSpan);
          inlineContext.forceCheck();
        }
      } else if (Strings.isValidLink(result)) {
        clearSpans(start, end, new TdApi.TextEntityTypeTextUrl(result)); // todo: remove after fix setSpanImpl
        setSpan(start, end, new TdApi.TextEntityTypeTextUrl(result));
      }
    }
  }

  public void restartTextChange () {
    CharSequence cs = getText();
    String str = cs.toString();
    TextSelection selection = getTextSelection();
    inlineContext.onTextChanged(cs, str, selection != null && selection.isEmpty() ? selection.start : -1);
  }

  @Override
  protected void onSelectionChanged (int selStart, int selEnd) {
    super.onSelectionChanged(selStart, selEnd);
    if (selectionChangeListener != null) {
      selectionChangeListener.onInputSelectionChanged(this, selStart, selEnd);
    }
    if (inlineContext != null) {
      inlineContext.onCursorPositionChanged(selStart == selEnd ? selStart : -1);
    }
    boolean newHasSelection = selStart != selEnd;
    if (hasSelection != newHasSelection) {
      hasSelection = newHasSelection;
      if (selectionChangeListener != null) {
        selectionChangeListener.onInputSelectionExistChanged(this, hasSelection);
      }
    }
  }

  public void setSelectionChangeListener (SelectionChangeListener selectionChangeListener) {
    this.selectionChangeListener = selectionChangeListener;
  }

  public void setActionModeVisibility (boolean actionModeVisibility) {
    this.actionModeVisibility = actionModeVisibility;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      setShowSoftInputOnFocus(actionModeVisibility);
    }

    if (currentActionMode != null) {
      currentActionMode.invalidate();
    }
  }

  public void hideSelectionCursors () {
    TextSelection selection = getTextSelection();
    if (selection == null || selection.isEmpty()) return;
    final int start = selection.start;
    final int end = selection.end;

    clearFocus();
    requestFocus();
    setSelection(start, end);
  }

  public boolean canFormatText () {
    TextSelection selection = getTextSelection();
    return selection != null && !selection.isEmpty() && selection.end <= getText().length();
  }

  private boolean allowsAnyGravity;
  private void setAllowsAnyGravity (boolean allows) {
    if (this.allowsAnyGravity != allows) {
      this.allowsAnyGravity = allows;
      setGravity(allows ? Gravity.TOP : Lang.gravity() | Gravity.TOP);
    }
  }

  private void processTextChange (CharSequence s, boolean byUserAction) {
    String str = s.toString();

    if (byUserAction && blockedText == null) {
      setTextChangedSinceChatOpened(true);
    }
    if (byUserAction) {
      isQuoteTutorialArmed = true;
    }

    TextSelection selection = getTextSelection();
    if (controller != null) {
      inlineContext.onTextChanged(s, str, selection != null && selection.isEmpty() ? selection.start : -1);
      controller.onInputTextChange(s, byUserAction);
    } else if (inputListener != null) {
      if (inputListener.canSearchInline(InputView.this)) {
        inlineContext.onTextChanged(s, str, selection != null && selection.isEmpty() ? selection.start : -1);
      }
      inputListener.onInputChanged(InputView.this, str);
    }
    if (!isSettingText && blockedText != null && !blockedText.equals(str)) {
      setInput(blockedText, true, false);
    }

    final boolean hasText = s.length() > 0;
    setAllowsAnyGravity(hasText);
    showPlaceholder.setValue(!hasText, !hasText && needAnimateChanges());
  }

  @Override
  public void checkRtl () {
    if (!allowsAnyGravity) {
      setGravity(Lang.gravity() | Gravity.TOP);
    }
  }

  // ETc

  private int lastPlaceholderRes;
  private Object[] lastPlaceholderArgs;
  private CharSequence rawPlaceholder;
  private float rawPlaceholderWidth;
  private int lastPlaceholderAvailWidth;

  public void setInputPlaceholder (@StringRes int resId, Object... args) {
    String placeholder = Lang.getString(resId, args);
    this.lastPlaceholderRes = resId;
    this.lastPlaceholderArgs = args;
    if (StringUtils.equalsOrBothEmpty(placeholder, this.rawPlaceholder)) {
      return;
    }
    this.rawPlaceholder = placeholder;
    setInputPlaceholder(placeholder, null, 0);
    /*if (controller == null) {
      // setHint(placeholder);
    } else {
      this.rawPlaceholderWidth = U.measureText(rawPlaceholder, getPaint());
      this.lastPlaceholderAvailWidth = 0;
      checkPlaceholderWidth();
    }*/
  }

  public void setInputPlaceholder (CharSequence placeholder, CharSequence placeholderSubtitle, @DrawableRes int iconId) {
    this.placeholderTitleText = placeholder;
    this.placeholderSubtitleText = placeholderSubtitle;
    this.placeholderIcon = iconId != 0 ? Drawables.get(getResources(), iconId) : null;
    if (controller != null) {
      this.lastPlaceholderAvailWidth = 0;
      checkPlaceholderWidth();
    }
    invalidate();
  }

  private boolean needAnimateChanges () {
    return UI.inUiThread() && boundController.getParentOrSelf().needsTempUpdates() && boundController.getParentOrSelf().isFocused();
  }

  public void checkPlaceholderWidth () {
    if ((lastPlaceholderRes != 0 || !StringUtils.isEmpty(placeholderTitleText) || placeholderIcon != null) && controller != null) {
      int availWidth = Math.max(0, getMeasuredWidth() - controller.getHorizontalInputPadding() - getPaddingLeft() - Screen.dp(placeholderIcon != null ? 20 : 0));
      if (this.lastPlaceholderAvailWidth != availWidth) {
        this.lastPlaceholderAvailWidth = availWidth;

        placeholderTitle = !StringUtils.isEmpty(placeholderTitleText) ? new Text.Builder(tdlib, placeholderTitleText, null, availWidth, Paints.robotoStyleProvider(Screen.px(getTextSize())), TextColorSets.PLACEHOLDER, null)
          .singleLine().clipTextArea().build() : null;

        placeholderSubTitle = !StringUtils.isEmpty(placeholderSubtitleText) ? new Text.Builder(tdlib, placeholderSubtitleText, null, availWidth, Paints.robotoStyleProvider(Screen.px(getTextSize()) / 3f * 2f), TextColorSets.PLACEHOLDER, null)
          .singleLine().clipTextArea().build() : null;

        boolean needAnimateChanges = needAnimateChanges();

        subtitleReplaceAnimator.replace(placeholderSubTitle, needAnimateChanges);

        hasSubPlaceholder.setValue(placeholderSubTitle != null, needAnimateChanges);

        if (rawPlaceholderWidth <= availWidth) {
          //setHint(rawPlaceholder);
        } else {
          //setHint(TextUtils.ellipsize(rawPlaceholder, getPaint(), availWidth, TextUtils.TruncateAt.END));
        }
      }
    }
  }

  private boolean needSendByEnter () {
    return Settings.instance().needSendByEnter() && !isSettingText && controller != null && controller.inSimpleSendMode();
  }

  private void sendByEnter () {
    if (controller != null && needSendByEnter()) {
      controller.pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> controller.sendText(true, sendOptions));
    }
  }

  public void setInputListener (InputListener inputListener) {
    this.inputListener = inputListener;
  }

  public Paint getPlaceholderPaint () {
    return paint;
  }

  // Inline results

  public InlineSearchContext getInlineSearchContext () {
    return inlineContext;
  }

  @Override
  public long provideInlineSearchChatId () {
    return controller != null ? controller.getChatId() : inputListener != null && inputListener.canSearchInline(this) ? inputListener.provideInlineSearchChatId(this) : 0;
  }

  private boolean isCaptionEditing () {
    return controller == null || controller.isEditingCaption();
  }

  @Override
  public boolean enableLinkPreview () {
    return !isCaptionEditing() && tdlib.canAddWebPagePreviews(controller.getChat());
  }

  @Override
  public void showLinkPreview (@Nullable FoundUrls foundUrls) {
    if (controller != null) {
      controller.showLinkPreview(foundUrls);
    }
  }

  @Override
  public boolean needsInlineBots () {
    return !isCaptionEditing() && tdlib.canSendMessage(controller.getChat(), RightId.SEND_OTHER_MESSAGES) && !controller.hasAttachedFiles();
  }

  @Override
  public TdApi.Chat provideInlineSearchChat () {
    if (controller != null) {
      return controller.getChat();
    } else if (inputListener != null && inputListener.canSearchInline(this)) {
      return inputListener.provideInlineSearchChat(this);
    }
    return null;
  }

  @Override
  public long provideInlineSearchChatUserId () {
    return controller != null ? controller.getChatUserId() : inputListener != null && inputListener.canSearchInline(this) ? inputListener.provideInlineSearchChatUserId(this) : 0;
  }

  @Override
  public void showInlinePlaceholder (@NonNull String username, @NonNull String placeholder) {
    setSuffix(username.isEmpty() ? username : "@" + username + " ", placeholder);
  }

  @Override
  public void updateInlineMode (boolean isInInlineMode, boolean isInProgress) {
    if (controller != null) {
      controller.getSendButton().setInInlineMode(isInInlineMode, isInProgress);
    }
  }

  @Override
  public void showInlineStickers (ArrayList<TGStickerObj> stickers, String foundByEmoji, boolean isEmoji, boolean isMore) {
    if (controller != null) {
      if (!isEmoji) {
        controller.showStickerSuggestions(stickers, isMore);
      } else {
        controller.showEmojiSuggestions(stickers, foundByEmoji, isMore);
      }
    }
  }

  @Override
  public void showInlineResults (ArrayList<InlineResult<?>> items, boolean isContent) {
    if (inputListener != null && inputListener.canSearchInline(this)) {
      inputListener.showInlineResults(this, items, isContent);
    } else {
      ((BaseActivity) getContext()).showInlineResults(controller, tdlib, items, isContent, inlineContext);
    }
  }

  @Override
  public void addInlineResults (ArrayList<InlineResult<?>> items) {
    if (inputListener != null && inputListener.canSearchInline(this)) {
      inputListener.addInlineResults(this, items);
    } else {
      ((BaseActivity) getContext()).addInlineResults(controller, items, inlineContext);
    }
  }

  @Override
  public boolean isDisplayingItems () {
    return inputListener == null && ((BaseActivity) getContext()).areInlineResultsVisible();
  }

  @Override
  public void hideInlineResults () {
    if (controller != null) {
      controller.onHideEmojiAndStickerSuggestionsFinally();
    }
    if (inputListener != null && inputListener.canSearchInline(this)) {
      inputListener.showInlineResults(this, null, false);
    } else {
      ((BaseActivity) getContext()).showInlineResults(controller, tdlib, null, false, null);
    }
  }

  public void setIsInEditMessageMode (boolean isInEditMessageMode, String futureText) {
    this.inlineContext.setDisallowInlineResults(isInEditMessageMode, getText().toString().equals(futureText));
  }

  public void resetState () {
    inlineContext.setDisallowInlineResults(false, false);
  }

  public void setCommandListProvider (@Nullable InlineSearchContext.CommandListProvider provider) {
    this.inlineContext.setCommandListProvider(provider);
  }

  // Other

  private @Nullable String blockedText;

  public void setInputBlocked (boolean isBlocked) {
    this.blockedText = isBlocked ? getInput() : null;
  }

  public LocaleChanger setController (MessagesController controller) {
    this.controller = controller;
    return new LocaleChanger(this, new LocaleChanger.CustomCallback() {
      @Override
      public void onLocaleChange (int arg1) {
        if (lastPlaceholderRes != 0) {
          setInputPlaceholder(lastPlaceholderRes, lastPlaceholderArgs);
        }
      }

      @Override
      public int provideCurrentStringResource () {
        return lastPlaceholderRes;
      }
    });
  }

  public void onEmojiSelected (String emoji) {
    TextSelection selection = getTextSelection();
    if (selection == null || !isEnabled())
      return;
    int after = selection.start + emoji.length();
    SpannableString s = new SpannableString(emoji);
    final EmojiSpan span = Emoji.instance().newSpan(emoji, null);
    if (span != null) {
      s.setSpan(span, 0, s.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    if (selection.isEmpty()) {
      getText().insert(selection.start, s);
    } else {
      getText().replace(selection.start, selection.end, s);
    }
    setSelection(after);
  }

  public void onCustomEmojiSelected (TGStickerObj stickerObj) {
    onCustomEmojiSelected(stickerObj, false);
  }

  public void onCustomEmojiSelected (TdApi.Sticker sticker) {
    onCustomEmojiSelected(sticker, false);
  }

  public void onCustomEmojiSelected (TGStickerObj stickerObj, boolean needReplace) {
    onCustomEmojiSelected(stickerObj.getSticker(), needReplace);
  }

  public void onCustomEmojiSelected (TdApi.Sticker stickerObj, boolean needReplace) {
    TextSelection selection = getTextSelection();
    if (selection == null || !isEnabled())
      return;

    final String emoji = TD.stickerEmoji(stickerObj);
    final Editable editable = getText();
    final EmojiSpan oldEmojiSpan = needReplace ? Emoji.findPrecedingEmojiSpan(editable, selection.start) : null;

    final int start = oldEmojiSpan != null ? editable.getSpanStart(oldEmojiSpan) : selection.start;
    final int end = oldEmojiSpan != null ? editable.getSpanEnd(oldEmojiSpan) : selection.end;

    if (oldEmojiSpan != null) {
      editable.removeSpan(oldEmojiSpan);
      if (oldEmojiSpan instanceof Destroyable) {
        ((Destroyable) oldEmojiSpan).performDestroy();
      }
    }

    if (oldEmojiSpan != null && needReplace && Config.KEEP_ORIGINAL_EMOJI_WHEN_INPUT_CUSTOM_EMOJI) {
      editable.setSpan(Emoji.instance().newCustomSpan(emoji, null, this, tdlib, Td.customEmojiId(stickerObj)), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
      setSelection(start + emoji.length());
      if (inlineContext != null) {
        inlineContext.reset();
      }
      return;
    }

    SpannableString s = new SpannableString(emoji);
    s.setSpan(Emoji.instance().newCustomSpan(emoji, null, this, tdlib,
      Td.customEmojiId(stickerObj)), 0, s.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

    if (needReplace || start != end) {
      editable.replace(start, end, s);
    } else {
      editable.insert(start, s);
    }
    setSelection(start + s.length());
  }

  private boolean textChangedSinceChatOpened;

  public void setChat (TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.DraftMessageContent forceDraft, @Nullable String customInputField, boolean isSilent) {
    textChangedSinceChatOpened = false;
    isQuoteTutorialArmed = false;
    updateMessageHint(chat, messageThread, customInputField, isSilent);
    setDraft(forceDraft != null ? forceDraft : !tdlib.canSendBasicMessage(chat) ? null :
      messageThread != null ? messageThread.getDraftContent() :
      chat.draftMessage != null ? chat.draftMessage.content : null
    );
  }

  public boolean isEmpty () {
    return getInput().trim().isEmpty();
  }

  public boolean textChangedSinceChatOpened () {
    return textChangedSinceChatOpened;
  }

  public void setTextChangedSinceChatOpened (boolean force) {
    if (controller != null && !controller.isEditingMessage() && (!isEmpty() || force)) {
      textChangedSinceChatOpened = true;
    }
  }

  public void updateMessageHint (TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable String customInputField, boolean isSilent) {
    if (chat == null) {
      setInputPlaceholder(R.string.Message);
      return;
    }
    int resource;
    int icon = 0;
    CharSequence subplaceholder = null;
    Object[] args = null;
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);

    if (!tdlib.canSendBasicMessage(chat)) {
      resource = R.string.MessageInputTextDisabled;
      icon = R.drawable.baseline_block_18;
    } else if (tdlib.isChannel(chat.id)) {
      resource = isSilent ? R.string.ChannelSilentBroadcast : R.string.ChannelBroadcast;
    } /*else if (tdlib.isMultiChat(chat) && Td.isAnonymous(status)) {
      resource = messageThread != null ? (messageThread.areComments() ? R.string.CommentAnonymously : R.string.MessageReplyAnonymously) :  R.string.MessageAnonymously;
    } else if (chat.messageSenderId != null && !tdlib.isSelfSender(chat.messageSenderId)) {
      resource = messageThread != null ? (messageThread.areComments() ? R.string.CommentAsX : R.string.MessageReplyAsX) : R.string.MessageAsX;
      args = new Object[] { tdlib.senderName(chat.messageSenderId) };
    }*/ else {
      resource = messageThread != null ? (messageThread.areComments() ? R.string.Comment : R.string.MessageReply) : R.string.Message;
    }
    if (!tdlib.isChannel(chat.id) && tdlib.isMultiChat(chat) && Td.isAnonymous(status) && !tdlib.isChannel(chat.messageSenderId)) {
      subplaceholder = Lang.getStringBold(R.string.AnyAsX, Lang.getString(R.string.AnonymousAdmin)); // "as Anonymous Admin";
    } else if (!tdlib.isChannel(chat.id) && chat.messageSenderId != null && !tdlib.isSelfSender(chat.messageSenderId)) {
      subplaceholder = Lang.getStringBold(R.string.AnyAsX, tdlib.senderName(chat.messageSenderId));
    }
    String text;
    if (StringUtils.isEmpty(customInputField)) {
      text = Lang.getString(resource);
    } else {
      text = customInputField;
    }
    setInputPlaceholder(text, subplaceholder, icon);
  }

  public void setDraft (@Nullable TdApi.DraftMessageContent draftContent) {
    CharSequence draft;
    if (draftContent != null) {
      switch (draftContent.getConstructor()) {
        case TdApi.DraftMessageContentText.CONSTRUCTOR: {
          TdApi.DraftMessageContentText textDraft = (TdApi.DraftMessageContentText) draftContent;
          draft = TD.toCharSequence(textDraft.text);
          break;
        }
        case TdApi.DraftMessageContentInputRichMessage.CONSTRUCTOR: {
          TdApi.DraftMessageContentInputRichMessage richMessage = (TdApi.DraftMessageContentInputRichMessage) draftContent;
          // TODO
          draft = "";
          break;
        }
        case TdApi.DraftMessageContentRichMessage.CONSTRUCTOR: {
          TdApi.DraftMessageContentRichMessage richMessage = (TdApi.DraftMessageContentRichMessage) draftContent;
          // TODO
          draft = "";
          break;
        }
        case TdApi.DraftMessageContentVoiceNote.CONSTRUCTOR:
        case TdApi.DraftMessageContentVideoNote.CONSTRUCTOR: {
          draft = "";
          break;
        }
        default: {
          Td.assertDraftMessageContent_f690069b();
          throw Td.unsupported(draftContent);
        }
      }
    } else {
      draft = "";
    }
    String current = getInput().trim();
    controller.setInputVisible(true, current.length() > 0);
    if (!draft.equals(current)) {
      setInput(draft, draft.length() > 0, false);
      controller.updateSendButton(draft.toString(), false);
    }
  }

  // Suffix stuff

  private boolean isSettingText, settingByUserAction;

  public void setInput (CharSequence text, boolean moveCursor, boolean byUserAction) {
    this.isSettingText = true;
    this.settingByUserAction = byUserAction;
    setText(text);
    if (text instanceof Spanned spanned) {
      restoreSpans(spanned);
      if (byUserAction && spanChangeListener != null) {
        spanChangeListener.onSpansChanged(this);
      }
    }
    // After the spans are back, which EmojiFilter cuts
    updateCodeBlocks(true);
    if (moveCursor) {
      setSelection(getLength());
    }
    this.isSettingText = false;
  }

  private void restoreSpans (Spanned text) {
    // EmojiFilter cuts spans that go past an emoji, e.g. a quote, at its end
    final Editable editable = getText();
    if (editable == null || !TextUtils.equals(editable, text)) {
      return;
    }
    boolean restoredQuote = false;
    for (Object span : text.getSpans(0, text.length(), Object.class)) {
      final int start = editable.getSpanStart(span);
      final int end = editable.getSpanEnd(span);
      final int textStart = text.getSpanStart(span);
      final int textEnd = text.getSpanEnd(span);
      if (start != -1 && (start != textStart || end != textEnd)) {
        editable.setSpan(span, textStart, textEnd, text.getSpanFlags(span));
        restoredQuote |= QuoteSpan.isQuoteSpan(span);
      }
    }
    if (restoredQuote) {
      invalidateQuotes(true);
      resetFontMetricsCache();
    }
  }

  public String getInput () {
    String input = getText().toString();
    return suffix.length() == 0 || prefix.length() == 0 ? input : input.endsWith(suffix) ? input.substring(0, input.lastIndexOf(suffix)) : input;
  }

  private void checkPrefix (String text) {
    String actualPrefix = text.substring(0, prefix.length());
    if (!actualPrefix.equals(prefix)) {
      this.prefix = actualPrefix;
      this.prefixWidth = prefix.length() > 0 ? (int) U.measureText(this.prefix, paint) : 0;
      layoutSuffix();
    }
  }

  private void setSuffix (String prefix, String suffix) {
    if (!this.suffix.equals(suffix) || !this.prefix.equals(prefix)) {
      this.suffix = suffix;
      this.prefix = prefix;
      this.prefixWidth = prefix.length() > 0 ? (int) U.measureText(this.prefix, paint) : 0;
      this.suffixWidth = suffix.length() > 0 ? (int) U.measureText(this.suffix, paint) : 0;
      layoutSuffix();
      invalidate();
    }
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    checkPlaceholderWidth();
    layoutSuffix();
  }

  private void layoutSuffix () {
    displaySuffix = suffix;
    if (suffixWidth > 0) {
      int maxWidth = getMeasuredWidth() - prefixWidth - Screen.dp(110f);
      if (suffixWidth > maxWidth) {
        displaySuffix = (String) TextUtils.ellipsize(suffix, paint, maxWidth, TextUtils.TruncateAt.END);
      }
    }
  }

  private void drawEmojiOverlay (Canvas c) {
    Layout layout = getLayout();
    for (EmojiSpan span : mediaHolder.defaultLayerUsages()) {
      span.onOverlayDraw(c, this, layout);
    }
    for (EmojiSpan span : mediaHolder.topLayerUsages()) {
      span.onOverlayDraw(c, this, layout);
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    final int x = getPaddingLeft() + Screen.dp(placeholderIcon != null ? 20 : 0);
    final float alpha = showPlaceholder.getFloatValue();
    final int offset = (int) (hasSubPlaceholder.getFloatValue() * (getTextSize() / 18 * 8));
    final int baseline = getBaseline();

    if (alpha > 0f) {
      if (placeholderTitle != null) {
        final int titleHeight = placeholderTitle.getHeight();
        final int titleBaseline = (int)(titleHeight * 0.75f);
        final int y = baseline - titleBaseline - offset;
        placeholderTitle.draw(c, x, y, null, alpha);
      }
      for (ListAnimator.Entry<Text> entry : subtitleReplaceAnimator) {
        final int offset2 = (int) ((!entry.isAffectingList() ?
          ((entry.getVisibility() - 1f) * (getTextSize() / 18f * 14f)):
          ((1f - entry.getVisibility()) * (getTextSize() / 18f * 14f))));
        entry.item.draw(c, x, baseline - offset / 2 + offset2, null, Math.min(alpha, entry.getVisibility()));
      }
      if (placeholderIcon != null) {
        Drawables.draw(c, placeholderIcon, getPaddingLeft(), (getMeasuredHeight() - placeholderIcon.getMinimumHeight()) / 2f, PorterDuffPaint.get(ColorId.iconLight) /*Paints.getPorterDuffPaint(ColorId.textPlaceholder)*/);
      }
    }

    invalidateQuotes(false);
    if (!quoteBlocks.isEmpty()) {
      final boolean needSave = !noClippingWorks();
      final int scrollY = getScrollY();
      final int s;
      if (needSave) {
        s = Views.save(c);
        c.clipRect(0, scrollY + getPaddingTop(), getMeasuredWidth(), scrollY + getMeasuredHeight() - getPaddingBottom());
      } else {
        s = -1;
      }
      if (quoteButtonRipple != null) {
        final int saveCount = Views.save(c);
        c.translate(getPaddingLeft(), getPaddingTop());
        quoteButtonRipple.draw(c);
        Views.restore(c, saveCount);
      }
      for (int i = 0; i < quoteBlocks.size(); ++i) {
        quoteBlocks.get(i).draw(c, getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingLeft() - getPaddingRight());
      }
      if (needSave) {
        Views.restore(c, s);
      }
      checkQuoteTutorial();
    }

    final Layout layout = getLayout();
    final Editable editable = getText();
    int codeSaveCount = -1;
    if (!codeBlocks.isEmpty() && layout != null && editable != null) {
      final int left = Math.max(
        getPaddingLeft() - Screen.dp(QuoteBackground.QUOTE_LEFT_PADDING),
        0
      );
      final int right = Math.min(
        getWidth() - getPaddingRight() + Screen.dp(QuoteBackground.CODE_RIGHT_PADDING),
        getWidth()
      );
      final int visibleTop = getScrollY() + getPaddingTop();
      final int visibleBottom = getScrollY() + getHeight() - getPaddingBottom();
      setCodeBlocksVisibleRange(layout, true);
      final int saveCount = Views.save(c);
      c.clipRect(0, visibleTop, getWidth(), visibleBottom);
      for (int i = 0; i < codeBlocks.size(); i++) {
        final CodeBlockSpan block = codeBlocks.get(i);
        block.updateGeometry(layout, editable);
        block.draw(c, left, getPaddingLeft(), getPaddingTop(), right, visibleTop, visibleBottom);
      }
      Views.restore(c, saveCount);
      codeSaveCount = Views.save(c);
      for (int i = 0; i < codeBlocks.size(); i++) {
        codeBlocks.get(i).clipOutHeader(c, layout, left, getPaddingTop(), right);
      }
    }

    super.onDraw(c);
    if (codeSaveCount != -1) {
      Views.restore(c, codeSaveCount);
    }
    drawEmojiOverlay(c);
    if (this.displaySuffix.length() > 0 && this.prefix.length() > 0 && getLineCount() == 1) {
      String text = getText().toString();
      if (text.equalsIgnoreCase(prefix)) {
        checkPrefix(text);
        c.drawText(displaySuffix, x + prefixWidth, getBaseline(), paint);
      }
    }
  }

  // Inline query

  @Override
  public void onCommandPick (InlineResultCommand command, boolean isLongPress) {
    if (controller != null) {
      TdApi.Chat chat = controller.getChat();
      if (isLongPress) {
        String str = (chat != null && ChatId.isUserChat(ChatId.toUserId(chat.id))) || command.getUsername() == null ? command.getCommand() + ' ' : command.getCommand() + '@' + command.getUsername() + ' ';
        setInput(str, true, true);
      } else {
        controller.sendCommand(command);
      }
    }
  }

  @Override
  public void onHashtagPick (InlineResultHashtag hashtag) {
    String resultHashtag = hashtag.data();

    if (resultHashtag == null || !hashtag.hasTarget()) {
      return;
    }

    Editable editable = getText();
    SpannableStringBuilder b = new SpannableStringBuilder(editable);
    CharSequence within = resultHashtag + " ";
    try { editable.replace(hashtag.getTargetStart(), hashtag.getTargetEnd(), within); } catch (Throwable ignored) {  }
    try { setInput(hashtag.replaceInTarget(b, within), false, true); setSelection(hashtag.getTargetStart() + within.length()); } catch (Throwable ignored) { }
  }

  @Override
  public void onEmojiSuggestionPick (InlineResultEmojiSuggestion suggestion) {
    String resultEmoji = suggestion.getEmoji();
    if (resultEmoji == null || !suggestion.hasTarget()) {
      return;
    }

    Editable editable = getText();
    SpannableStringBuilder b = new SpannableStringBuilder(editable);
    CharSequence within = editable.length() == suggestion.getTargetEnd() && suggestion.getTargetStart() == 0 ? resultEmoji : resultEmoji + " ";
    try { editable.replace(suggestion.getTargetStart(), suggestion.getTargetEnd(), within); } catch (Throwable ignored) { }
    try { setInput(suggestion.replaceInTarget(b, within), false, true); setSelection(suggestion.getTargetStart() + within.length()); } catch (Throwable ignored) { }
  }

  @Override
  public void onMentionPick (InlineResultMention mention, @Nullable String usernamelessText) {
    boolean isUsernameless = !StringUtils.isEmpty(usernamelessText) || mention.isUsernameless();
    String resultMention = !StringUtils.isEmpty(usernamelessText) ? usernamelessText : mention.getMention(false);
    if (resultMention == null || mention.getTargetEnd() == -1 || mention.getTargetStart() == -1) {
      return;
    }

    Editable editable = getText();
    SpannableStringBuilder b = new SpannableStringBuilder(editable);
    CharSequence within;

    if (isUsernameless) {
      SpannableStringBuilder span = new SpannableStringBuilder(resultMention + " ");
      span.setSpan(TD.toSpan(new TdApi.TextEntityTypeMentionName(mention.getUser().id)), 0, resultMention.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      within = span;
    } else {
      within = resultMention + " ";
    }

    try { editable.replace(mention.getTargetStart(), Math.min(editable.length(), mention.getTargetEnd()), within); } catch (Throwable ignored) { }
    try { setInput(mention.replaceInTarget(b, within), false, true); setSelection(mention.getTargetStart() + within.length()); } catch (Throwable ignored) { }
  }

  @Override
  public void onInlineQueryResultPick (InlineResult<?> result) {
    if (controller != null) {
      controller.sendInlineQueryResult(result.getQueryId(), result.getId(), true, true, Td.newSendOptions());
    }
  }

  // Media processing

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    MediaType.WEBP,
    MediaType.PNG,
    MediaType.GIF,
    MediaType.JPEG
  })
  private @interface MediaType {
    int
      WEBP = 1,
      PNG = 2,
      GIF = 3,
      JPEG = 4;
  }

  @Override
  protected InputConnection createInputConnection (EditorInfo editorInfo) {
    InputConnection ic = super.createInputConnection(editorInfo);
    if (isCaptionEditing()) {
      return wrapCodeBlocks(ic);
    }
    String[] mimeTypes = new String[] {
      "image/webp",
      "image/png",
      "image/gif",
      "image/jpeg",
      "image/*"
    };
    InputWrapperWrapper.setContentMimeTypes(editorInfo, mimeTypes);
    if (ic == null)
      return null;
    final InputConnectionCompat.OnCommitContentListener callback =
      (inputContentInfo, flags, bundle) -> {
        if (controller == null)
          return false;

        final long chatId = controller.getChatId();
        final TdApi.Chat chat = tdlib.chat(chatId);
        if (chat == null) {
          return false;
        }

        ClipDescription description = inputContentInfo.getDescription();
        @MediaType int mediaType;
        if (description.hasMimeType("image/webp")) {
          mediaType = MediaType.WEBP;
        } else if (description.hasMimeType("image/png")) {
          mediaType = MediaType.PNG;
        } else if (description.hasMimeType("image/gif")) {
          mediaType = MediaType.GIF;
        } else if (description.hasMimeType("image/jpeg")) {
          mediaType = MediaType.JPEG;
        } else {
          return false;
        }
        Uri uri = Uri.parse(inputContentInfo.getContentUri().toString());
        if (U.isInternalUri(uri)) {
          return false;
        }

        // read and display inputContentInfo asynchronously
        boolean needPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && (flags &
          InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION) != 0;
        if (needPermission) {
          try {
            inputContentInfo.requestPermission();
          } catch (Throwable t) {
            return false; // return false if failed
          }
        }
        long timestamp = System.currentTimeMillis();
        MessagesController chatController = controller;
        MessagesController.ReplyInfo replyInfo = controller.obtainReplyTo();
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = controller.getMessageTopicId(replyInfo);
        TdApi.MessageTopic openTopicId = controller.getMessageTopicId();
        boolean silent = controller.obtainSilentMode();
        boolean needMenu = controller.areScheduledOnly();
        // No slot behind the menu of scheduling: dismissed, it would hold what is sent after
        TdlibSendQueue.Slot sendSlot = needMenu ? null :
          tdlib.sendQueue().reserve(chatId, mediaType == MediaType.GIF);
        // The permission lasts while inputContentInfo is referenced, at least until it's sent
        KeyboardInsertion insertion = new KeyboardInsertion(sendSlot,
          needPermission ? inputContentInfo : null);
        keyboardInsertions.add(insertion);
        Runnable cancelSend = insertion::cancelSend;

        Background.instance().post(() -> {
          if (insertion.isCancelled) {
            cancelSend.run();
            return;
          }
          File gifCopy = mediaType == MediaType.GIF && GifGenerationInfo.canEncode() ?
            GifGenerationInfo.copyKeyboardGif(uri, timestamp) : null;
          Uri readUri = gifCopy != null ? Uri.fromFile(gifCopy) : uri;
          Runnable cancel = () -> {
            if (gifCopy != null) {
              FileUtils.delete(gifCopy, false);
            }
            cancelSend.run();
          };
          int imageWidth, imageHeight;
          try (InputStream is = UI.getContext().getContentResolver().openInputStream(readUri)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is, null, opts);
            imageWidth = opts.outWidth;
            imageHeight = opts.outHeight;
          } catch (Throwable t) {
            Log.e("Unable to read image", t);
            cancel.run();
            return;
          }
          if (imageWidth == 0 || imageHeight == 0) {
            Log.e("Unknown image bounds, aborting");
            cancel.run();
            return;
          }
          String path = uri.toString();
          boolean isAnimatedGif = true;
          if (mediaType == MediaType.GIF) {
            try (InputStream is = UI.getContext().getContentResolver().openInputStream(readUri)) {
              isAnimatedGif = U.isAnimatedGIF(is);
            } catch (Throwable t) {
              Log.e("Unable to read GIF", t);
              isAnimatedGif = false;
            }
          }
          final boolean isSecretChat = ChatId.isSecret(chatId);
          final boolean isAnimation = mediaType == MediaType.GIF && isAnimatedGif;
          final GifGenerationInfo.KeyboardGif keyboardGif = isAnimation && gifCopy != null ?
            GifGenerationInfo.newKeyboardGif(uri, gifCopy, timestamp, isSecretChat) : null;
          insertion.gif = keyboardGif;
          if (keyboardGif == null && gifCopy != null) {
            FileUtils.delete(gifCopy, false);
          }
          final TdApi.InputMessageContent content, fallback;
          if (isAnimation) {
            TdApi.InputFileGenerated generated = TD.newGeneratedFile(null, path, 0, timestamp);
            TdApi.InputMessageContent animation = tdlib.filegen().createThumbnail(
              new TdApi.InputMessageAnimation(new TdApi.InputAnimation(generated, null, null, 0,
                imageWidth, imageHeight), null, false, false),
              isSecretChat
            );
            content = keyboardGif != null ? keyboardGif.getContent() : animation;
            fallback = animation;
          } else {
            boolean isSticker = mediaType != MediaType.JPEG && (mediaType == MediaType.WEBP ||
              path.contains("sticker") || Math.max(imageWidth, imageHeight) <= 512);
            boolean isTransparentSticker = !isSticker && mediaType != MediaType.JPEG &&
              isTransparentImage(uri, imageWidth, imageHeight);
            TdApi.InputMessageContent sticker = null, photo = null;
            if (isSticker || isTransparentSticker) {
              TdApi.InputFileGenerated generated = PhotoGenerationInfo.newFile(path, 0, timestamp,
                true, 512);
              sticker = tdlib.filegen().createThumbnail(new TdApi.InputMessageSticker(
                new TdApi.InputSticker(generated, null, imageWidth, imageHeight), null
              ), isSecretChat);
            }
            if (!isSticker) {
              TdApi.InputFileGenerated generated = PhotoGenerationInfo.newFile(path, 0, timestamp,
                false, 0);
              photo = tdlib.filegen().createThumbnail(new TdApi.InputMessagePhoto(
                new TdApi.InputPhoto(generated, null, null, null, imageWidth, imageHeight), null,
                false, null, false
              ), isSecretChat);
            }
            content = sticker != null ? sticker : photo;
            fallback = isTransparentSticker ? photo : null;
          }

          UI.post(() -> afterNavigation(chatController, () -> {
            if (insertion.isCancelled || !isChatOpen(chatController, chatId, openTopicId)) {
              cancel.run();
              return;
            }
            boolean isFallback = fallback != null &&
              tdlib.getRestrictionText(chat, content) != null;
            TdApi.InputMessageContent message = isFallback ? fallback : content;
            if (chatController.showRestriction(this, tdlib.getRestrictionText(chat, message))) {
              cancel.run();
              return;
            }
            RunnableData<TdApi.MessageSendOptions> send = sendOptions -> {
              if (isFallback || !isAnimation) {
                if (gifCopy != null) {
                  FileUtils.delete(gifCopy, false);
                }
                insertion.finish();
                tdlib.sendMessage(sendSlot, chatId, topicId, replyTo, sendOptions, message);
                return;
              }
              // A GIF that can't be encoded goes as it is, after the GIFs before it
              tdlib.filegen().generateBeforeSending(keyboardGif, isSecretChat,
                encoding -> UI.post(() -> afterNavigation(chatController, () -> {
                  if (insertion.isCancelled ||
                    !isChatOpen(chatController, chatId, openTopicId)) {
                    if (encoding != null) {
                      tdlib.filegen().discardGenerated(encoding.generated);
                    }
                    cancelSend.run();
                    return;
                  }
                  insertion.finish();
                  tdlib.sendMessage(sendSlot, chatId, topicId, replyTo, sendOptions,
                    encoding != null ? encoding.content : fallback);
                }))
              );
            };
            if (needMenu) {
              tdlib.ui().showScheduleOptions(chatController, chatId, false,
                (sendOptions, disableMarkdown) -> send.runWithData(Td.newSendOptions(
                  sendOptions,
                  chatController.getInputSuggestedPostInfo(replyInfo),
                  silent
                )),
                null, null);
            } else {
              send.runWithData(Td.newSendOptions(
                chatController.getInputSuggestedPostInfo(replyInfo),
                silent
              ));
            }
          }));
        });
        // read and display inputContentInfo asynchronously.
        // call inputContentInfo.releasePermission() as needed.

        return true;  // return true if succeeded
      };
    return wrapCodeBlocks(InputWrapperWrapper.createWrapper(ic, editorInfo, callback));
  }

  private final class KeyboardInsertion {
    private final @Nullable TdlibSendQueue.Slot slot;
    private final @Nullable InputContentInfoCompat permission;
    private volatile boolean isCancelled;
    private volatile @Nullable GifGenerationInfo.KeyboardGif gif;

    KeyboardInsertion (@Nullable TdlibSendQueue.Slot slot,
                       @Nullable InputContentInfoCompat permission) {
      this.slot = slot;
      this.permission = permission;
    }

    void finish () {
      keyboardInsertions.remove(this);
    }

    void cancelSend () {
      finish();
      if (permission != null) {
        permission.releasePermission();
      }
      if (slot != null) {
        tdlib.sendQueue().cancel(slot);
      }
    }
  }

  private final Set<KeyboardInsertion> keyboardInsertions =
    Collections.synchronizedSet(new HashSet<>());

  public void cancelKeyboardInsertions () {
    List<KeyboardInsertion> insertions;
    synchronized (keyboardInsertions) {
      insertions = new ArrayList<>(keyboardInsertions);
    }
    List<GifGenerationInfo.KeyboardGif> gifs = new ArrayList<>();
    for (KeyboardInsertion insertion : insertions) {
      insertion.isCancelled = true;
      GifGenerationInfo.KeyboardGif keyboardGif = insertion.gif;
      if (keyboardGif != null) {
        gifs.add(keyboardGif);
      }
    }
    tdlib.filegen().cancelBeforeSending(gifs);
    for (KeyboardInsertion insertion : insertions) {
      insertion.cancelSend();
    }
  }

  private static final long NAVIGATION_CHECK_DELAY_MS = 50;

  private static void afterNavigation (MessagesController controller, Runnable after) {
    // A chat swiped back may close or stay, which is known once the navigation stops
    if (controller.context().navigation().isAnimating()) {
      UI.post(() -> afterNavigation(controller, after), NAVIGATION_CHECK_DELAY_MS);
    } else {
      after.run();
    }
  }

  private static boolean isChatOpen (MessagesController controller, long chatId,
                                     @Nullable TdApi.MessageTopic topicId) {
    // A closed chat keeps its controller for the next one: only the stack tells it's gone
    NavigationStack stack = controller.context().navigation().getStack();
    return !controller.isDestroyed() && stack.indexOf(controller) != -1 &&
      controller.compareChat(chatId, topicId);
  }

  private static boolean isTransparentImage (Uri uri, int width, int height) {
    BitmapFactory.Options options = new BitmapFactory.Options();
    options.inSampleSize = Math.max(1, Integer.highestOneBit(Math.max(width, height) / 256));
    Bitmap bitmap = null;
    try (InputStream is = UI.getContext().getContentResolver().openInputStream(uri)) {
      bitmap = BitmapFactory.decodeStream(is, null, options);
      return bitmap != null && U.hasTransparentPixels(bitmap);
    } catch (Throwable t) {
      Log.e("Unable to read image", t);
      return false;
    } finally {
      U.recycle(bitmap);
    }
  }

  // Send by enter

  @Override
  public boolean needRemoveFinalNewLine (FinalNewLineFilter filter) {
    return needSendByEnter();
  }

  @Override
  public void onFinalNewLineBeingRemoved (FinalNewLineFilter filter) {
    post(InputView.this::sendByEnter);
  }

  // == Rework ==

  // IME flags & view options

  public void setMaxCodePointCount (int maxCodePointCount) {
    if (maxCodePointCount > 0) {
      setFilters(new InputFilter[] {
        new PreserveCustomEmojiFilter(),
        new ExternalEmojiFilter(),
        new CodePointCountFilter(maxCodePointCount),
        new EmojiFilter(this),
        newStyleFilter(),
        new FinalNewLineFilter(this)
      });
    } else {
      setFilters(new InputFilter[] {
        new PreserveCustomEmojiFilter(),
        new ExternalEmojiFilter(),
        new EmojiFilter(this),
        newStyleFilter(),
        new FinalNewLineFilter(this)
      });
    }
  }

  private InputFilter newStyleFilter () {
    return new CharacterStyleFilter(true) {
      @Override
      protected boolean shouldRemoveSpan (Spanned spanned, Object span) {
        // A message or a draft keeps its own links, the guard is for pastes
        return super.shouldRemoveSpan(spanned, span) &&
          !(isSettingText && TD.canConvertToEntityType(span));
      }
    };
  }

  public final void setNoPersonalizedLearning (boolean noPersonalizedLearning) {
    final int secrecyFlag;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      secrecyFlag = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;
    } else {
      secrecyFlag = 0x1000000;
    }
    final int imeOptions = getImeOptions();
    final int newImeOptions = BitwiseUtils.setFlag(imeOptions, secrecyFlag, noPersonalizedLearning);
    if (imeOptions != newImeOptions) {
      setImeOptions(newImeOptions);
    }
  }

  // Android-related workarounds

  @Override
  public boolean dispatchTouchEvent (MotionEvent event) {
    // A selection by touch gets its handles and toolbar after the lift, see isCoveredBySelection
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        isFieldTouchDown = true;
        removeCallbacks(selectionModeTimeout);
        break;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        isFieldTouchDown = false;
        isSelectionModePending = hasSelection() && currentActionMode == null;
        if (isSelectionModePending) {
          // At most the timeout of text classification: a scroll may start no action mode
          postDelayed(selectionModeTimeout, 1000);
        }
        if (isQuoteTutorialArmed) {
          invalidate();
        }
        break;
    }
    // Before the listeners of touches of the field, e.g. the one that closes the formatting panel
    if (onQuoteButtonTouchEvent(event) || onCodeHeaderTouchEvent(event)) {
      return true;
    }
    return super.dispatchTouchEvent(event);
  }

  @Override
  public boolean onTouchEvent (MotionEvent event) {
    try {
      return super.onTouchEvent(event);
    } catch (Throwable t) {
      Log.e("System bug", t);
      return false;
    }
  }

  // Android bug https://code.google.com/p/android/issues/detail?id=208169R

  private boolean mEnabled;

  private void doBugfix () {
    if (!mEnabled) return;
    try {
      super.setEnabled(false);
    } catch (Throwable t) {
      Log.w(t);
    }
    try {
      super.setEnabled(mEnabled);
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    invalidateQuotes(false);
    doBugfix();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if (quoteHint != null) {
      quoteHint.hideNow();
    }
  }

  @Override
  protected void onFocusChanged (boolean focused, int direction, @Nullable Rect previousRect) {
    super.onFocusChanged(focused, direction, previousRect);
    if (!focused) {
      isQuoteTutorialArmed = false;
    }
  }

  @Override
  @RequiresApi(Build.VERSION_CODES.O)
  public int getAutofillType () {
    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
      return AUTOFILL_TYPE_NONE;
    }
    return super.getAutofillType();
  }

  @Override
  protected void onScrollChanged (int horiz, int vert, int oldHoriz, int oldVert) {
    super.onScrollChanged(horiz, vert, oldHoriz, oldVert);
    updateQuoteHint();
  }

  @Override
  protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
    invalidateQuotes(false);
  }

  @Override
  protected void onTextChanged (CharSequence text, int start, int lengthBefore, int lengthAfter) {
    super.onTextChanged(text, start, lengthBefore, lengthAfter);
    invalidateQuotes(true);
    invalidate();
  }

  @Override
  public void setEnabled(boolean enabled) {
    this.mEnabled = enabled;
    try {
      super.setEnabled(enabled);
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  @Override
  public void setVisibility (int visibility) {
    super.setVisibility(visibility);
    if (visibility == View.VISIBLE) {
      doBugfix();
    }
  }

  private final int[]
    cords1 = new int[2],
    cords2 = new int[2],
    cords3 = new int[2];

  public void getSymbolUnderCursorPosition (int[] coordinates) {
    TextSelection selection = getTextSelection();
    if (selection == null) {
      coordinates[0] = coordinates[1] = 0;
      return;
    }

    Views.getCharacterCoordinates(this, selection.start, cords1);
    cords2[0] = cords1[0];
    cords2[1] = cords1[1];
    int[] cords2 = this.cords2;

    for (int a = selection.start - 1; a >= 0; a--) {
      Views.getCharacterCoordinates(this, a, cords3);
      if (cords3[1] != cords1[1]) {
        cords2[0] /= 2;
        break;
      }
      if (cords3[0] == cords1[0]) continue;
      cords2 = cords3;
      break;
    }

    coordinates[0] = (cords1[0] + cords2[0]) / 2;
    coordinates[1] = cords1[1];
  }

  private ArrayList<QuoteSpan.Block> quoteBlocks = new ArrayList<>();
  private int lastText2Length;
  private int lastQuotesLayoutWidth;
  private int quoteUpdatesTries;
  private boolean[] quoteUpdateLayout;
  private @Nullable ThemeDelegate forcedTheme;

  public void setForcedTheme (@Nullable ThemeDelegate theme) {
    this.forcedTheme = theme;
    for (CodeBlockSpan block : codeBlocks) {
      block.setColorTheme(theme);
    }
    invalidateQuotes(true);
    invalidate();
  }

  private boolean isOverMedia;

  public void setOverMedia (boolean isOverMedia) {
    // Its quotes are white, readable on any photo
    if (this.isOverMedia == isOverMedia) {
      return;
    }
    this.isOverMedia = isOverMedia;
    invalidateQuotes(true);
    if (!quoteBlocks.isEmpty()) {
      // Text already drawn takes the new color of its spans only with a new layout
      resetFontMetricsCache();
    }
    invalidate();
  }

  public void invalidateQuotes(boolean force) {
    int newTextLength = (getLayout() == null || getLayout().getText() == null) ? 0 : getLayout().getText().length();
    int newLayoutWidth = getLayout() != null ? getLayout().getWidth() : 0;
    if (force || lastText2Length != newTextLength || lastQuotesLayoutWidth != newLayoutWidth) {
      quoteUpdatesTries = 2;
      lastText2Length = newTextLength;
      lastQuotesLayoutWidth = newLayoutWidth;
    }
    if (quoteUpdatesTries > 0) {
      updateQuoteBlocks();
      quoteUpdatesTries--;
    }
  }

  private boolean updateQuoteBlocks () {
    if (quoteUpdateLayout == null) {
      quoteUpdateLayout = new boolean[1];
    }
    quoteUpdateLayout[0] = false;
    quoteBlocks = QuoteSpan.updateQuoteBlocks(getLayout(), quoteBlocks, quoteUpdateLayout);
    // Null while the constructor of TextView sets the text
    final int blockCount = quoteBlocks != null ? quoteBlocks.size() : 0;
    for (int i = 0; i < blockCount; i++) {
      quoteBlocks.get(i).span.setColorTheme(forcedTheme, isOverMedia);
    }
    updateQuoteHint();
    if (quoteUpdateLayout[0]) {
      resetFontMetricsCache();
      return true;
    }
    return false;
  }

  private final ArrayList<CodeBlockSpan> codeBlocks = new ArrayList<>();
  private boolean isUpdatingCodeBlocks;
  private int newLineAt = -1;
  private int editStart = -1, editEnd = -1;
  private final Runnable updateNewCodeBlocks = () -> updateCodeBlocks(true);

  private void updateCodeBlocks (boolean allowNew) {
    updateCodeBlocks(allowNew, false);
  }

  private void updateCodeBlocks (boolean allowNew, boolean isEdit) {
    final Editable text = getText();
    if (isUpdatingCodeBlocks || text == null) {
      return;
    }
    // An edit highlights only the blocks it touches; without blocks, only its insert may make one
    final int changedStart = isEdit ? Math.max(editStart, 0) : 0;
    final int changedEnd = isEdit ? Math.min(editEnd, text.length()) : text.length();
    editStart = editEnd = -1;
    if (isEdit && codeBlocks.isEmpty() &&
      !CodeBlockSpan.hasBlockSpan(text, changedStart, changedEnd)) {
      newLineAt = -1;
      return;
    }
    isUpdatingCodeBlocks = true;
    try {
      final int newLineAt = this.newLineAt;
      this.newLineAt = -1;
      if (newLineAt != -1 && !CodeBlockSpan.leaveOnNewLine(text, codeBlocks, newLineAt) &&
        CodeBlockSpan.leaveBeforeOnNewLine(text, codeBlocks, newLineAt) &&
        isCursorAt(newLineAt + 1)) {
        setSelection(newLineAt);
      }
      if (CodeBlockSpan.updateBlocks(text, codeBlocks, allowNew, changedStart, changedEnd)) {
        removeCallbacks(updateNewCodeBlocks);
        post(updateNewCodeBlocks);
      }
      for (CodeBlockSpan block : codeBlocks) {
        block.setColorTheme(forcedTheme);
      }
      // Colors already found go on at once, not from the next frame
      final Layout layout = getLayout();
      if (layout != null && !codeBlocks.isEmpty()) {
        setCodeBlocksVisibleRange(layout, false);
      }
    } finally {
      isUpdatingCodeBlocks = false;
    }
    invalidate();
  }

  private void setCodeBlocksVisibleRange (Layout layout, boolean isDrawing) {
    final int firstLine = layout.getLineForVertical(getScrollY());
    final int lastLine =
      layout.getLineForVertical(getScrollY() + getHeight() - getPaddingTop() - getPaddingBottom());
    final int lineCount = lastLine - firstLine + 1;
    final int maxLine = layout.getLineCount() - 1;
    final int nearStart = layout.getLineStart(Math.max(firstLine - lineCount / 2, 0));
    final int nearEnd = layout.getLineEnd(Math.min(lastLine + lineCount / 2, maxLine));
    final int aroundStart = layout.getLineStart(Math.max(firstLine - lineCount, 0));
    final int aroundEnd = layout.getLineEnd(Math.min(lastLine + lineCount, maxLine));
    for (int i = 0; i < codeBlocks.size(); i++) {
      codeBlocks.get(i).setVisibleRange(nearStart, nearEnd, aroundStart, aroundEnd, isDrawing);
    }
  }

  private static final int CODE_NONE = 0, CODE_INLINE = 1, CODE_BLOCK = 2, CODE_HIGHLIGHTED = 3;

  private int getCodeKind (int start, int end) {
    final Editable text = getText();
    final CodeBlockSpan block = CodeBlockSpan.findIntersecting(text, codeBlocks, start, end);
    if (block != null) {
      // A part of a block is of none of the kinds, as each of them makes it code of its own
      return findBlockAroundPart(start, end) != null ? CODE_NONE :
        block.getLanguage().isEmpty() ? CODE_BLOCK : CODE_HIGHLIGHTED;
    }
    for (Object span : text.getSpans(start, end, Object.class)) {
      final TdApi.TextEntityType[] types = TD.toEntityType(span);
      if (types != null) {
        for (TdApi.TextEntityType type : types) {
          if (type.getConstructor() == TdApi.TextEntityTypeCode.CONSTRUCTOR) {
            return CODE_INLINE;
          }
        }
      }
    }
    return CODE_NONE;
  }

  private void showCodeOptions (int start, int end) {
    final int kind = getCodeKind(start, end);
    final int[] icons = {
      R.drawable.baseline_code_24,
      R.drawable.baseline_format_text_24,
      R.drawable.baseline_palette_24
    };
    final int[] colors = {
      ViewController.OptionColor.NORMAL,
      ViewController.OptionColor.NORMAL,
      ViewController.OptionColor.NORMAL
    };
    if (kind != CODE_NONE) {
      icons[kind - 1] = R.drawable.baseline_check_24;
      colors[kind - 1] = ViewController.OptionColor.BLUE;
    }
    boundController.showOptions(
      null,
      new int[] {R.id.btn_codeInline, R.id.btn_codeBlock, R.id.btn_codeHighlighted},
      new String[] {
        Lang.getString(R.string.TextFormatCodeInline),
        Lang.getString(R.string.TextFormatCodeBlock),
        Lang.getString(R.string.TextFormatCodeHighlighted)
      },
      colors,
      icons,
      (view, id) -> {
        // The selection of the moment of the tap, as the field stays editable under the options
        final TextSelection selection = getTextSelection();
        if (selection != null && !selection.isEmpty()) {
          final int newKind = id == R.id.btn_codeInline ? CODE_INLINE :
            id == R.id.btn_codeBlock ? CODE_BLOCK : CODE_HIGHLIGHTED;
          final boolean isCurrent = newKind == getCodeKind(selection.start, selection.end);
          setCode(selection.start, selection.end, isCurrent ? CODE_NONE : newKind);
        }
        return true;
      }
    );
  }

  private void setCode (int start, int end, int kind) {
    if (kind == CODE_HIGHLIGHTED) {
      final String code = TextUtils.substring(getText(), start, end);
      final String language = CodeLanguageDetector.detect(code);
      if (language != null) {
        replaceCode(start, end, new TdApi.TextEntityTypePreCode(language));
      } else {
        // The field can't change under the languages, which close the keyboard
        showCodeLanguages("", null, chosen -> replaceCode(start, end, codeBlockType(chosen)));
      }
    } else {
      replaceCode(start, end, kind == CODE_INLINE ? new TdApi.TextEntityTypeCode() :
        kind == CODE_BLOCK ? new TdApi.TextEntityTypePre() : null);
    }
  }

  private void replaceCode (int start, int end, @Nullable TdApi.TextEntityType type) {
    if (end > getLength()) {
      return;
    }
    final CodeBlockSpan block = type != null ? findBlockAroundPart(start, end) : null;
    if (block != null) {
      makeCodeOfPart(block, start, end, type);
      return;
    }
    clearSpans(start, end, new TdApi.TextEntityTypeCode());
    if (type != null) {
      setSpan(start, end, type);
    }
  }

  private static int trimLineBreaksEnd (Spanned text, int start, int end) {
    // A selection of whole lines also takes the line break after them
    while (end > start && text.charAt(end - 1) == '\n') {
      end--;
    }
    return end;
  }

  private static int trimLineBreaksStart (Spanned text, int start, int end) {
    while (start < end && text.charAt(start) == '\n') {
      start++;
    }
    return start;
  }

  @Nullable
  private CodeBlockSpan findBlockAroundPart (int start, int end) {
    final Editable text = getText();
    end = trimLineBreaksEnd(text, start, end);
    start = trimLineBreaksStart(text, start, end);
    final CodeBlockSpan block = CodeBlockSpan.findIntersecting(text, codeBlocks, start, end);
    if (block == null) {
      return null;
    }
    final int blockStart = text.getSpanStart(block.entitySpan);
    final int blockEnd = text.getSpanEnd(block.entitySpan);
    return start >= blockStart && end <= blockEnd && (start > blockStart || end < blockEnd) ?
      block : null;
  }

  private void makeCodeOfPart (
    CodeBlockSpan block,
    int start,
    int end,
    TdApi.TextEntityType type
  ) {
    // The rest of the block keeps its kind, on lines of its own before and after the part
    final Editable text = getText();
    end = trimLineBreaksEnd(text, start, end);
    start = trimLineBreaksStart(text, start, end);
    if (start == end) {
      return;
    }
    final Object span = block.entitySpan;
    final int blockStart = text.getSpanStart(span);
    final boolean breakBefore = start > blockStart && text.charAt(start - 1) != '\n';
    final boolean breakAfter = end < text.getSpanEnd(span) && text.charAt(end) != '\n';
    final int length = text.length();
    isUpdatingCodeBlocks = true;
    try {
      if (breakAfter) {
        text.insert(end, "\n");
      }
      if (breakBefore && text.length() == length + (breakAfter ? 1 : 0)) {
        text.insert(start, "\n");
      }
    } finally {
      isUpdatingCodeBlocks = false;
    }
    final int inserted = text.length() - length;
    if (inserted != (breakBefore ? 1 : 0) + (breakAfter ? 1 : 0)) {
      // A filter refused a line break, e.g. at the limit of a caption, so nothing changes
      if (inserted > 0) {
        text.delete(end, end + inserted);
      }
      return;
    }
    final int partStart = start + (breakBefore ? 1 : 0);
    final int partEnd = end + (breakBefore ? 1 : 0);
    final int blockEnd = text.getSpanEnd(span);
    text.removeSpan(span);
    final int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
    if (partStart > blockStart) {
      text.setSpan(span, blockStart, partStart - 1, flags);
    }
    if (partEnd < blockEnd) {
      final Object spanAfter = partStart > blockStart ? TD.cloneSpan(span) : span;
      text.setSpan(spanAfter, partEnd + 1, blockEnd, flags);
    }
    setSpan(partStart, partEnd, type);
  }

  private static TdApi.TextEntityType codeBlockType (String language) {
    return language.isEmpty() ?
      new TdApi.TextEntityTypePre() :
      new TdApi.TextEntityTypePreCode(language);
  }

  private void changeCodeLanguage (CodeBlockSpan block) {
    final Editable text = getText();
    final String code = TextUtils.substring(
      text,
      text.getSpanStart(block.entitySpan),
      text.getSpanEnd(block.entitySpan)
    );
    showCodeLanguages(block.getLanguage(), CodeLanguageDetector.detect(code), language -> {
      final int start = getText().getSpanStart(block.entitySpan);
      if (start == -1 || CodeLanguageController.isSameLanguage(language, block.getLanguage())) {
        return;
      }
      // Where it was, not on the code of the block
      final TextSelection selection = getTextSelection();
      final int selectionStart = selection != null ? selection.start : -1;
      final int selectionEnd = selection != null ? selection.end : -1;
      setSpan(start, getText().getSpanEnd(block.entitySpan), codeBlockType(language));
      if (selectionStart != -1) {
        setSelection(selectionStart, selectionEnd);
      }
    });
  }

  private void showCodeLanguages (
    String language,
    @Nullable String detectedLanguage,
    CodeLanguageController.Delegate delegate
  ) {
    // Above the popup of the field, e.g. the viewer of media, which may cover the status bar
    boolean overlayStatusBar = false;
    for (ViewParent parent = getParent(); parent != null; parent = parent.getParent()) {
      if (parent instanceof PopupLayout) {
        overlayStatusBar = ((PopupLayout) parent).shouldOverlayStatusBar();
        break;
      }
    }
    ModernActionedLayout.showCodeLanguages(
      boundController,
      overlayStatusBar,
      language,
      detectedLanguage,
      delegate
    );
  }

  private boolean isCodeHeaderTouch;
  private @Nullable CodeBlockSpan pressedCodeBlock;
  private @Nullable MotionEvent codeHeaderDown;
  private final ViewProvider codeHeaderViewProvider = new SingleViewProvider(this) {
    @Override
    public void invalidate (Rect dirty) {
      // The ripple is in coordinates of the text, not of the view
      invalidate();
    }
  };

  @Nullable
  private CodeBlockSpan findCodeHeader (float x, float y) {
    final int left = Math.max(getPaddingLeft() - Screen.dp(QuoteBackground.QUOTE_LEFT_PADDING), 0);
    final int right = Math.min(
      getWidth() - getPaddingRight() + Screen.dp(QuoteBackground.CODE_RIGHT_PADDING),
      getWidth()
    );
    // Where headers are drawn
    if (x < left || x > right || y < getPaddingTop() || y > getHeight() - getPaddingBottom()) {
      return null;
    }
    final float textY = y - getPaddingTop() + getScrollY();
    for (int i = 0; i < codeBlocks.size(); i++) {
      if (codeBlocks.get(i).isHeaderAt(textY)) {
        return codeBlocks.get(i);
      }
    }
    return null;
  }

  private boolean onCodeHeaderTouchEvent (MotionEvent e) {
    final int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      resetCodeHeaderTouch();
      final CodeBlockSpan block = isEnabled() ? findCodeHeader(e.getX(), e.getY()) : null;
      if (block == null) {
        return false;
      }
      isCodeHeaderTouch = true;
      pressedCodeBlock = block;
      codeHeaderDown = MotionEvent.obtain(e);
      block.pressHeader(codeHeaderViewProvider, e.getX() + getScrollX(), e.getY() + getScrollY());
      return true;
    }
    if (!isCodeHeaderTouch) {
      return false;
    }
    switch (action) {
      case MotionEvent.ACTION_POINTER_DOWN: {
        // Another finger ends the press: nothing opens and nothing scrolls until all are lifted
        cancelCodeHeaderPress();
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (pressedCodeBlock == null || codeHeaderDown == null) {
          break;
        }
        final float distance = Math.max(
          Math.abs(e.getX() - codeHeaderDown.getX()),
          Math.abs(e.getY() - codeHeaderDown.getY())
        );
        if (distance > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
          // A drag scrolls the field as it would from any other place
          final MotionEvent down = codeHeaderDown;
          codeHeaderDown = null;
          resetCodeHeaderTouch();
          super.dispatchTouchEvent(down);
          down.recycle();
          return false;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        final CodeBlockSpan block = pressedCodeBlock;
        final long downTime = codeHeaderDown != null ? codeHeaderDown.getEventTime() : 0;
        final boolean isClick = block != null &&
          e.getEventTime() - downTime < ViewConfiguration.getLongPressTimeout() &&
          findCodeHeader(e.getX(), e.getY()) == block;
        if (isClick) {
          pressedCodeBlock = null;
          block.releaseHeader(true);
          ViewUtils.onClick(this);
          changeCodeLanguage(block);
        }
        resetCodeHeaderTouch();
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        resetCodeHeaderTouch();
        break;
      }
    }
    return true;
  }

  private void cancelCodeHeaderPress () {
    if (pressedCodeBlock != null) {
      pressedCodeBlock.releaseHeader(false);
      pressedCodeBlock = null;
    }
  }

  private void resetCodeHeaderTouch () {
    cancelCodeHeaderPress();
    if (codeHeaderDown != null) {
      codeHeaderDown.recycle();
      codeHeaderDown = null;
    }
    isCodeHeaderTouch = false;
  }

  private boolean isCursorAt (int offset) {
    final TextSelection selection = getTextSelection();
    return selection != null && selection.isEmpty() && selection.start == offset;
  }

  private boolean deleteBeforeCodeBlock () {
    // A block never joins the line before it
    final Editable text = getText();
    final TextSelection selection = getTextSelection();
    if (text == null || selection == null || !selection.isEmpty() ||
      CodeBlockSpan.findAt(text, codeBlocks, selection.start) == null) {
      return false;
    }
    final int start = selection.start;
    if (start > 0 && text.charAt(start - 1) == '\n') {
      if (start == 1) {
        text.delete(0, 1);
      } else if (text.charAt(start - 2) == '\n') {
        // The first of the two line breaks, as the empty line may end the block before
        text.delete(start - 2, start - 1);
      } else {
        setSelection(start - 1);
      }
    }
    return true;
  }

  @Override
  public boolean onKeyDown (int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_DEL && deleteBeforeCodeBlock()) {
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  private InputConnection wrapCodeBlocks (@Nullable InputConnection ic) {
    if (ic == null) {
      return null;
    }
    return new InputConnectionWrapper(ic, false) {
      @Override
      public boolean deleteSurroundingText (int beforeLength, int afterLength) {
        return (beforeLength > 0 && afterLength == 0 && deleteBeforeCodeBlock()) ||
          super.deleteSurroundingText(beforeLength, afterLength);
      }

      @Override
      public boolean deleteSurroundingTextInCodePoints (int beforeLength, int afterLength) {
        return (beforeLength > 0 && afterLength == 0 && deleteBeforeCodeBlock()) ||
          super.deleteSurroundingTextInCodePoints(beforeLength, afterLength);
      }
    };
  }

  private void rebuildQuoteBlocks () {
    // Once now, and once more on the layout that new heights of lines of quotes request
    if (updateQuoteBlocks()) {
      quoteUpdatesTries = Math.max(quoteUpdatesTries, 1);
    }
  }

  private @Nullable RippleDrawable quoteButtonRipple;
  private boolean isQuoteButtonTouch;
  private @Nullable QuoteSpan pressedQuote;
  private @Nullable MotionEvent quoteButtonDown;

  private @Nullable QuoteSpan.Block findQuoteButton (float x, float y) {
    for (int i = 0; i < quoteBlocks.size(); i++) {
      final QuoteSpan.Block block = quoteBlocks.get(i);
      if (block.isButtonHit(x, y)) {
        return block;
      }
    }
    return null;
  }

  private boolean onQuoteButtonTouchEvent (MotionEvent e) {
    final int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      resetQuoteButtonTouch();
    } else if (!isQuoteButtonTouch) {
      return false;
    }
    final float x = e.getX() - getPaddingLeft() + getScrollX();
    final float y = e.getY() - getPaddingTop() + getScrollY();
    final QuoteSpan.Block block = findQuoteButton(x, y);
    switch (action) {
      case MotionEvent.ACTION_DOWN: {
        if (block == null || !isEnabled()) {
          return false;
        }
        isQuoteButtonTouch = true;
        pressedQuote = block.span;
        quoteButtonDown = MotionEvent.obtain(e);
        if (quoteButtonRipple == null) {
          quoteButtonRipple = new RippleDrawable();
          quoteButtonRipple.setViewProvider(new SingleViewProvider(this) {
            @Override
            public void invalidate (Rect dirty) {
              // The ripple is in coordinates of the text, not of the view
              invalidate();
            }
          });
        }
        block.setButtonRipple(quoteButtonRipple);
        final Rect bounds = quoteButtonRipple.bounds;
        quoteButtonRipple.press((int) x - bounds.left, (int) y - bounds.top);
        break;
      }
      case MotionEvent.ACTION_POINTER_DOWN: {
        // Another finger ends the press: no switch and no scroll until all are lifted
        if (quoteButtonRipple != null) {
          quoteButtonRipple.performCancelTouch();
        }
        pressedQuote = null;
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (pressedQuote == null) {
          break;
        }
        final float distance = Math.max(
          Math.abs(e.getX() - quoteButtonDown.getX()),
          Math.abs(e.getY() - quoteButtonDown.getY())
        );
        if (distance > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
          // A drag scrolls the field as it would from any other place
          final MotionEvent down = quoteButtonDown;
          quoteButtonDown = null;
          resetQuoteButtonTouch();
          super.dispatchTouchEvent(down);
          down.recycle();
          return false;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (block != null && block.span == pressedQuote) {
          ViewUtils.onClick(this);
          quoteButtonRipple.performClick(this);
          toggleQuote(block.span);
          // Found by the user before the tutorial
          if (Settings.instance().needTutorial(Settings.TUTORIAL_INPUT_QUOTE_BUTTON)) {
            Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_INPUT_QUOTE_BUTTON);
          }
          showQuoteHint(block.span, false);
        }
        resetQuoteButtonTouch();
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        resetQuoteButtonTouch();
        break;
      }
    }
    return true;
  }

  private void resetQuoteButtonTouch () {
    if (quoteButtonRipple != null) {
      quoteButtonRipple.performCancelTouch();
    }
    if (quoteButtonDown != null) {
      quoteButtonDown.recycle();
      quoteButtonDown = null;
    }
    pressedQuote = null;
    isQuoteButtonTouch = false;
  }

  private @Nullable TooltipOverlayView.TooltipInfo quoteHint;
  private @Nullable QuoteSpan quoteHintSpan;

  private void updateQuoteHint () {
    // Follows its chevron, and goes with it or when it's out of sight; not before a new layout
    if (quoteHint == null || !quoteHint.isVisible() || getLayout() == null) {
      return;
    }
    final int blockCount = quoteBlocks != null ? quoteBlocks.size() : 0;
    for (int i = 0; i < blockCount; i++) {
      final QuoteSpan.Block block = quoteBlocks.get(i);
      if (block.span == quoteHintSpan && block.hasButton()) {
        getQuoteButtonRect(block, quoteButtonRect);
        if (getQuoteVisibleRect(quoteVisibleRect) &&
          Rect.intersects(quoteVisibleRect, quoteButtonRect)) {
          quoteHint.reposition();
          return;
        }
        break;
      }
    }
    quoteHint.hide(true);
  }

  private final Rect quoteVisibleRect = new Rect(), quoteButtonRect = new Rect();

  private boolean getQuoteVisibleRect (Rect visible) {
    // In coordinates of the scrolled text, without the paddings
    if (!getLocalVisibleRect(visible)) {
      return false;
    }
    visible.top = Math.max(visible.top, getScrollY() + getPaddingTop());
    visible.bottom = Math.min(visible.bottom, getScrollY() + getHeight() - getPaddingBottom());
    return true;
  }

  private void getQuoteButtonRect (QuoteSpan.Block block, Rect rect) {
    block.getButtonBounds(rect);
    rect.offset(getPaddingLeft(), getPaddingTop());
  }

  private boolean isQuoteTutorialPosted;
  // Set by the user's edits until the field loses focus: a draft alone shows no tutorial
  private boolean isQuoteTutorialArmed;

  private void checkQuoteTutorial () {
    // Once, for the first chevron seen while the user edits
    if (isQuoteTutorialPosted || !isQuoteTutorialArmed ||
      !Settings.instance().needTutorial(Settings.TUTORIAL_INPUT_QUOTE_BUTTON) ||
      findSeenQuoteButton() == null) {
      return;
    }
    // Not while the field draws
    isQuoteTutorialPosted = true;
    post(() -> {
      isQuoteTutorialPosted = false;
      final QuoteSpan quote = findSeenQuoteButton();
      if (quote != null && isQuoteTutorialArmed &&
        Settings.instance().needTutorial(Settings.TUTORIAL_INPUT_QUOTE_BUTTON)) {
        Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_INPUT_QUOTE_BUTTON);
        showQuoteHint(quote, true);
      }
    });
  }

  private @Nullable QuoteSpan findSeenQuoteButton () {
    if (!isEnabled() || !isShown() || !isFocused() || !hasWindowFocus() ||
      !getQuoteVisibleRect(quoteVisibleRect)) {
      return null;
    }
    for (int i = 0; i < quoteBlocks.size(); i++) {
      final QuoteSpan.Block block = quoteBlocks.get(i);
      if (block.hasButton()) {
        getQuoteButtonRect(block, quoteButtonRect);
        if (quoteVisibleRect.contains(quoteButtonRect) &&
          !(hasSelection() && isCoveredBySelection(quoteButtonRect))) {
          return block.span;
        }
      }
    }
    return null;
  }

  private boolean isSelectionHandleSizeKnown;
  private int selectionHandleWidth, selectionHandleHeight;
  private final int[] quoteTutorialLocation = new int[2];
  private final Rect selectionCoverRect = new Rect(), visibleFrame = new Rect();
  // What the visible frame was read for
  private int visibleFrameModeId = -1, visibleFrameViewTop, visibleFrameRootWidth;
  private int visibleFrameRootHeight;
  private int actionModeId;
  private boolean isFieldTouchDown, isSelectionModePending;
  private final Runnable selectionModeTimeout = () -> {
    isSelectionModePending = false;
    if (isQuoteTutorialArmed) {
      invalidate();
    }
  };

  private boolean isCoveredBySelection (Rect button) {
    // Handles and the toolbar exist only with the action mode, which making a quote ends; a
    // selection by touch gets it only after the lift
    final Layout layout = getLayout();
    if (layout == null) {
      return true;
    }
    if (currentActionMode == null) {
      return isFieldTouchDown || isSelectionModePending;
    }
    final TextSelection selection = getTextSelection();
    if (selection == null) {
      return true;
    }
    final int selectionStart = selection.start;
    final int selectionEnd = selection.end;
    if (!isSelectionHandleSizeKnown) {
      final TypedArray handles = getContext().obtainStyledAttributes(new int[] {
        android.R.attr.textSelectHandleRight
      });
      final Drawable handle = handles.getDrawable(0);
      handles.recycle();
      final boolean hasSize = handle != null && handle.getIntrinsicWidth() > 0 &&
        handle.getIntrinsicHeight() > 0;
      selectionHandleWidth = hasSize ? handle.getIntrinsicWidth() : Screen.dp(24f);
      selectionHandleHeight = hasSize ? handle.getIntrinsicHeight() : Screen.dp(24f);
      isSelectionHandleSizeKnown = true;
    }
    // Below the lines of both ends, where Editor puts them, on either side of the point
    final Rect rect = selectionCoverRect;
    for (int i = 0; i < 2; i++) {
      final boolean isStart = i == 0;
      final int offset = isStart ? selectionStart : selectionEnd;
      final int line = layout.getLineForOffset(offset);
      final boolean isRtlChar = layout.isRtlCharAt(isStart ? offset : Math.max(offset - 1, 0));
      final boolean isRtlParagraph = layout.getParagraphDirection(line) == Layout.DIR_RIGHT_TO_LEFT;
      final float horizontal = isRtlChar == isRtlParagraph ?
        layout.getPrimaryHorizontal(offset) :
        layout.getSecondaryHorizontal(offset);
      final int x = getPaddingLeft() + Math.round(horizontal);
      final int y = getPaddingTop() + layout.getLineBottom(line);
      rect.set(x - selectionHandleWidth, y, x + selectionHandleWidth, y + selectionHandleHeight);
      if (Rect.intersects(rect, button)) {
        return true;
      }
    }
    // The floating toolbar, unless the formatting panel hides its items
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && actionModeVisibility &&
      currentActionMode.getType() == ActionMode.TYPE_FLOATING) {
      getLocationOnScreen(quoteTutorialLocation);
      final int viewTop = quoteTutorialLocation[1];
      final int textTop = viewTop + getPaddingTop() - getScrollY();
      final int contentBottom = textTop + selectionHandleHeight +
        layout.getLineBottom(layout.getLineForOffset(selectionEnd));
      int contentTop = textTop + layout.getLineTop(layout.getLineForOffset(selectionStart));
      if (contentBottom < viewTop || contentTop > viewTop + getHeight()) {
        // Hidden while the selection is out of the field
        return false;
      }
      // Clamped to the field, as FloatingActionMode does
      contentTop = Math.max(contentTop, viewTop);
      // A binder call before Android 12: again only for a new mode, field place or window size
      final View root = getRootView();
      if (visibleFrameModeId != actionModeId || visibleFrameViewTop != viewTop ||
        visibleFrameRootWidth != root.getWidth() || visibleFrameRootHeight != root.getHeight()) {
        getWindowVisibleDisplayFrame(visibleFrame);
        visibleFrameModeId = actionModeId;
        visibleFrameViewTop = viewTop;
        visibleFrameRootWidth = root.getWidth();
        visibleFrameRootHeight = root.getHeight();
      }
      // With an overflow, as on phones: above the selection if 184dp fit, or 64dp with 120dp below
      // its top; anywhere else it counts as covering
      final int toolbarHeight = Screen.dp(64f);
      final int above = contentTop - visibleFrame.top;
      final boolean isAbove = above >= Screen.dp(184f) ||
        (above >= toolbarHeight && visibleFrame.bottom - contentTop >= Screen.dp(120f));
      if (!isAbove) {
        return true;
      }
      final int buttonTop = textTop + button.top - getPaddingTop();
      final int buttonBottom = textTop + button.bottom - getPaddingTop();
      return buttonBottom > contentTop - toolbarHeight && buttonTop < contentTop;
    }
    return false;
  }

  private void showQuoteHint (QuoteSpan quote, boolean isTutorial) {
    quoteHintSpan = quote;
    final String text = Lang.getString(quote.isExpandable() ?
      (isTutorial ? R.string.InputQuoteCollapsedTutorial : R.string.InputQuoteCollapsedHint) :
      (isTutorial ? R.string.InputQuoteExpandedTutorial : R.string.InputQuoteExpandedHint)
    );
    if (quoteHint != null) {
      quoteHint.hide(true);
    }
    // Hidden with its screen, unless the screen has no focus, as popups, for which it would wait
    final ViewController<?> screen = boundController.getParentOrSelf();
    final TooltipOverlayView tooltips = UI.getContext(getContext()).tooltipManager();
    final TooltipOverlayView.TooltipInfo hint = tooltips
      .builder(this)
      .color(tooltips.overrideColorProvider(forcedTheme))
      .locate((targetView, rect) -> {
        for (int i = 0; i < quoteBlocks.size(); i++) {
          final QuoteSpan.Block block = quoteBlocks.get(i);
          if (block.span == quoteHintSpan) {
            block.getButtonBounds(rect);
            rect.offset(getPaddingLeft() - getScrollX(), getPaddingTop() - getScrollY());
            break;
          }
        }
      })
      .icon(R.drawable.baseline_info_24)
      .controller(screen.isFocused() ? screen : null)
      .show(tdlib, text);
    // The tutorial is longer to read
    quoteHint = isTutorial ? hint.hideDelayed(4, TimeUnit.SECONDS) : hint.hideDelayed();
  }

  private void toggleQuote (QuoteSpan quote) {
    quote.toggleExpandable(this);
    // At the tap: the layout is current, unlike right after a change of the text
    rebuildQuoteBlocks();
    invalidate();
    setTextChangedSinceChatOpened(true);
    if (spanChangeListener != null) {
      spanChangeListener.onSpansChanged(this);
    }
  }

  // really dirty workaround to reset fontmetrics cache (lineheightspan.chooseheight works only when text is inserted into the respected line)
  protected void resetFontMetricsCache() {
    float originalTextSize = getTextSize();
    setTextSize(TypedValue.COMPLEX_UNIT_PX, originalTextSize + 1);
    setTextSize(TypedValue.COMPLEX_UNIT_PX, originalTextSize);
  }
}
