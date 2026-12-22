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
 * File created on 16/01/2023
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

public class ChatFolderIconSelector {

  private final Context context;
  private final Delegate delegate;
  private final View popupView;
  private final GridLayoutManager layoutManager;
  private final @Nullable String selectedIconName;
  private final @Nullable View colorSelector;

  private PopupLayout popupLayout;

  public ChatFolderIconSelector (ViewController<?> owner, @Nullable String selectedIconName, int selectedColorId, boolean canSelectColor, boolean isDefault, Delegate delegate) {
    this.context = owner.context();
    this.delegate = delegate;
    this.selectedIconName = selectedIconName;

    List<ListItem> items = new ArrayList<>(TD.ICON_NAMES.length);
    for (String iconName : TD.ICON_NAMES) {
      items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE, 0, TD.iconByName(iconName, 0), 0).setStringValue(iconName));
    }
    SettingsAdapter popupAdapter = new SettingsAdapter(owner, null, owner) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        ImageView imageView = new ImageView(parent.getContext()) {
          @Override
          protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
            int size = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(size, size);
          }

          @Override
          protected void onDraw (Canvas canvas) {
            ListItem item = (ListItem) getTag();
            String iconName = item.getStringValue();
            if (isSelectedIcon(iconName)) {
              canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, Screen.dp(24f), Paints.fillingPaint(Theme.fillingColor()));
            }
            super.onDraw(canvas);
          }
        };
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        Views.setClickable(imageView);
        imageView.setOnClickListener(v -> {
          ListItem item = (ListItem) imageView.getTag();
          String iconName = item.getStringValue();
          TdApi.ChatFolderIcon icon = !StringUtils.isEmpty(iconName) ? new TdApi.ChatFolderIcon(iconName) : null;
          delegate.onIconClick(icon);
          hide(/* animated */ true);
        });
        RippleSupport.setTransparentSelector(imageView);
        return new SettingHolder(imageView);
      }

      @Override
      protected void setCustom (ListItem item, SettingHolder holder, int position) {
        ImageView imageView = (ImageView) holder.itemView;
        int iconResource = item.getIconResource();
        if (iconResource != 0) {
          imageView.setImageDrawable(Drawables.get(imageView.getResources(), iconResource));
          String iconName = item.getStringValue();
          boolean isSelected = !isDefault && isSelectedIcon(iconName);
          int iconColorId = isSelected ? ColorId.iconActive : ColorId.icon;
          imageView.setColorFilter(Theme.getColor(iconColorId));
          owner.removeThemeListenerByTarget(imageView);
          owner.addThemeFilterListener(imageView, iconColorId);
        } else {
          imageView.setImageDrawable(null);
        }
      }
    };

    layoutManager = new GridLayoutManager(context, computeSpanCount(Screen.currentWidth()));
    popupAdapter.setItems(items, false);
    RecyclerView recyclerView = new RecyclerView(context);
    recyclerView.setLayoutManager(layoutManager);
    recyclerView.setAdapter(popupAdapter);
    ViewSupport.setThemedBackground(recyclerView, ColorId.background);

    ShadowView shadowView = new ShadowView(context);
    shadowView.setSimpleTopShadow(true);
    owner.addThemeInvalidateListener(shadowView);

    if (canSelectColor) {
      ColorSelectorView colorSelector = new ColorSelectorView(context, selectedColorId, colorId -> {
        delegate.onColorSelected(colorId);
        hide(/* animated */ true);
      });
      owner.addThemeInvalidateListener(colorSelector);
      this.colorSelector = colorSelector;
    } else {
      this.colorSelector = null;
    }

    LinearLayout content = new LinearLayout(context);
    content.setOrientation(LinearLayout.VERTICAL);
    ViewSupport.setThemedBackground(content, ColorId.background); // @MadeByLLM("gpt-6", id = "folder-color-picker-surface")
    content.addView(recyclerView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    if (this.colorSelector != null) {
      content.addView(this.colorSelector, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));
    }

    FrameLayoutFix popupView = new FrameLayoutFix(context);
    popupView.addView(shadowView, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(7f), Gravity.TOP));
    popupView.addView(content, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP, 0, Screen.dp(7f), 0, 0));
    popupView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    this.popupView = popupView;
  }

  public void show () {
    int itemCount = layoutManager.getItemCount();
    int spanCount = layoutManager.getSpanCount();
    int rowCount = (itemCount + spanCount - 1) / spanCount;
    int popupHeight = rowCount * (Screen.currentWidth() / spanCount) + Screen.dp(7f) + (colorSelector != null ? Screen.dp(56f) : 0);

    popupLayout = new PopupLayout(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        int popupWidth = getDefaultSize(Screen.currentWidth(), widthMeasureSpec);
        layoutManager.setSpanCount(computeSpanCount(popupWidth));
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      }
    };
    popupLayout.init(colorSelector == null); // @MadeByLLM("gpt-6", id = "folder-color-picker-surface")
    popupLayout.setShowListener(popup -> delegate.onShow());
    popupLayout.setDismissListener(popup -> delegate.onDismiss());
    popupLayout.setHideKeyboard();
    popupLayout.setNeedRootInsets();
    popupLayout.showSimplePopupView(popupView, popupHeight);
  }

  public void hide (boolean animated) {
    if (popupLayout != null) {
      popupLayout.hideWindow(animated);
      popupLayout = null;
    }
  }

  private int computeSpanCount (int width) {
    int itemSize = Screen.dp(56f);
    return Math.max(width / itemSize, 3);
  }

  private boolean isSelectedIcon (@Nullable String iconName) {
    return isSameIcon(selectedIconName, iconName);
  }

  private static boolean isSameIcon (@Nullable String a, @Nullable String b) {
    return StringUtils.equalsOrBothEmpty(a, b) || (isFolderIcon(a) && isFolderIcon(b));
  }

  private static boolean isFolderIcon (@Nullable String iconName) {
    return StringUtils.isEmpty(iconName) || "Custom".equals(iconName);
  }

  public interface Delegate {
    void onIconClick (@Nullable TdApi.ChatFolderIcon icon);

    /**
     * @param colorId New chat folder icon color; from -1 (no color) to 6.
     */
    default void onColorSelected (int colorId) {}

    default void onShow () {}

    default void onDismiss () {}
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, TdApi.ChatFolder chatFolder, Delegate delegate) {
    TdApi.ChatFolderIcon icon = chatFolder.icon;
    boolean isDefault = false;
    if (Td.isEmpty(icon)) {
      icon = owner.tdlib().chatFolderIcon(chatFolder);
      isDefault = true;
    }
    boolean canSelectColor = owner.tdlib().hasPremium();
    return show(owner, icon, canSelectColor ? chatFolder.colorId : -1, canSelectColor, isDefault, delegate);
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, @Nullable TdApi.ChatFolderIcon selectedIcon, boolean isDefault, Delegate delegate) {
    return show(owner, selectedIcon, -1, false, isDefault, delegate);
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, @Nullable TdApi.ChatFolderIcon selectedIcon, int selectedColorId, boolean canSelectColor, boolean isDefault, Delegate delegate) {
    String iconName = selectedIcon != null && !StringUtils.isEmpty(selectedIcon.name) ? selectedIcon.name : null;
    ChatFolderIconSelector selector = new ChatFolderIconSelector(owner, iconName, selectedColorId, canSelectColor, isDefault || StringUtils.isEmpty(iconName), delegate);
    selector.show();
    return selector;
  }

  private static final class ColorSelectorView extends View {
    private interface OnColorSelected {
      void onColorSelected (int colorId);
    }

    private static final int CELL_COUNT = TdlibAccentColor.BUILT_IN_COLOR_COUNT + 1;

    private final OnColorSelected listener;
    private final int selectedColorId;

    ColorSelectorView (Context context, int selectedColorId, OnColorSelected listener) {
      super(context);
      this.selectedColorId = selectedColorId;
      this.listener = listener;
      Views.setClickable(this);
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      setMeasuredDimension(getMeasuredWidth(), Screen.dp(56f));
    }

    @Override
    protected void onDraw (Canvas canvas) {
      float cellWidth = getWidth() / (float) CELL_COUNT;
      float centerY = getHeight() / 2f;
      for (int i = 0; i < CELL_COUNT; i++) {
        int colorId = colorIdAt(i);
        float centerX = cellWidth * i + cellWidth / 2f;
        if (colorId == selectedColorId) {
          canvas.drawCircle(centerX, centerY, Screen.dp(20f), Paints.fillingPaint(Theme.fillingColor()));
        }
        canvas.drawCircle(centerX, centerY, Screen.dp(12f), Paints.fillingPaint(Theme.getColor(tintIdAt(colorId))));
      }
    }

    @Override
    public boolean onTouchEvent (MotionEvent event) {
      if (event.getAction() == MotionEvent.ACTION_UP) {
        int cellWidth = getWidth() / CELL_COUNT;
        int index = cellWidth > 0 ? (int) (event.getX() / cellWidth) : -1;
        if (index >= 0 && index < CELL_COUNT) {
          performClick();
          listener.onColorSelected(colorIdAt(index));
        }
        return true;
      }
      return super.onTouchEvent(event);
    }

    private static int colorIdAt (int index) {
      return index - 1;
    }

    private static @ColorId int tintIdAt (int colorId) {
      return colorId < 0 ? ColorId.icon : TdlibAccentColor.getBuiltInPrimaryColorId(colorId);
    }
  }
}
