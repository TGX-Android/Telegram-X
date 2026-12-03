/*
 * This file is a part of Telegram X, licensed under GPL-3.0-or-later.
 * See LICENSE for the full license text.
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.annotation.MadeByLLM;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.CallListController;
import org.thunderdog.challegram.ui.ChatsController;
import org.thunderdog.challegram.ui.MainController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.NewsController;
import org.thunderdog.challegram.ui.PeopleController;
import org.thunderdog.challegram.ui.ProfileController;
import org.thunderdog.challegram.ui.SettingsBottomNavigationController;
import org.thunderdog.challegram.ui.SettingsController;
import org.thunderdog.challegram.unsorted.BottomNavigationConfig;
import org.thunderdog.challegram.unsorted.BottomNavigationPreferences;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.AvatarView;

/** Root destinations share the real navigation stack and its Back handling. */
@MadeByLLM(value = "gpt-6", id = "configurable-home-navigation")
public final class HomeNavigationBar extends FrameLayoutFix
    implements NavigationStack.ChangeListener, ViewTreeObserver.OnPreDrawListener {
  public static final int HEIGHT_DP = 72;
  private final NavigationController navigation;
  private final View underlay;
  private final LinearLayout tabs;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final RectF bounds = new RectF();
  private final RectF snapshotBounds = new RectF();
  private final Path clip = new Path();
  private LinearGradient highlight;
  private final Map<ViewController<?>, Integer> roots = new IdentityHashMap<>();
  private final Runnable settingsListener;
  private MainController main;
  private int[] items = new int[0];
  private long avatarUserId;
  private int selected = -1, bottomInset, imeInset;
  private boolean destroyed, capturing, transformed;
  private long lastCapture;
  private Bitmap snapshot;
  private Canvas snapshotCanvas;
  private PopupWindow popup;

  private final class Tab extends FrameLayoutFix implements FactorAnimator.Target {
    private final Paint selector = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF selectorBounds = new RectF();
    private final BoolAnimator selection =
        new BoolAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 320);

    Tab (Context context) {
      super(context);
    }

    @Override
    public void setSelected (boolean selected) {
      super.setSelected(selected);
      if (selection != null) {
        selection.setValue(selected, isShown() && !Settings.instance().needReduceMotion());
      }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo (
        android.view.accessibility.AccessibilityNodeInfo info) {
      super.onInitializeAccessibilityNodeInfo(info);
      info.setClassName(android.widget.Button.class.getName());
    }

    @Override
    protected void dispatchDraw (Canvas canvas) {
      float factor = selection.getFloatValue();
      if (factor > 0) {
        selector.setColor(Theme.getColor(ColorId.textLink));
        selector.setAlpha(Math.round(23 * factor));
        float inset = (1f - factor) * getWidth() * .2f;
        selectorBounds.set(inset, 0, getWidth() - inset, getHeight());
        canvas.drawRoundRect(
            selectorBounds,
            getHeight() / 2f,
            getHeight() / 2f,
            selector);
      }
      super.dispatchDraw(canvas);
    }

    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator animator) {
      invalidate();
    }

    @Override
    public void onFactorChangeFinished (int id, float factor, FactorAnimator animator) {}
  }

  public HomeNavigationBar (Context context, NavigationController navigation, View underlay) {
    super(context);
    this.navigation = navigation;
    this.underlay = underlay;
    settingsListener = navigation::refreshHomeNavigation;
    setWillNotDraw(false);
    if (android.os.Build.VERSION.SDK_INT < 18) {
      // Hardware Canvas cannot clip rounded paths before API 18.
      setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }
    setClipChildren(false);
    setVisibility(GONE);
    tabs = new LinearLayout(context);
    tabs.setOrientation(LinearLayout.HORIZONTAL);
    tabs.setGravity(Gravity.CENTER);
    addView(
        tabs,
        FrameLayoutFix.newParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            Screen.dp(48),
            Gravity.TOP,
            Screen.dp(12),
            Screen.dp(12),
            Screen.dp(12),
            0));
    navigation.getStack().addChangeListener(this);
    BottomNavigationPreferences.addListener(settingsListener);
    ViewCompat.setElevation(this, Screen.dp(6));
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    getViewTreeObserver().addOnPreDrawListener(this);
  }

  @Override
  protected void onDetachedFromWindow () {
    getViewTreeObserver().removeOnPreDrawListener(this);
    dismissPopup();
    super.onDetachedFromWindow();
  }

  @Override
  public boolean onPreDraw () {
    ViewController<?> current = navigation.getCurrentStackItem();
    boolean nowTransformed = current != null && (current.inSearchMode() || current.inSelectMode());
    if (transformed != nowTransformed) {
      transformed = nowTransformed;
      post(navigation::refreshHomeNavigation);
    }
    if (getVisibility() == VISIBLE
        && BottomNavigationPreferences.glass()
        && !capturing
        && SystemClock.uptimeMillis() - lastCapture >= 80) {
      capture();
      invalidate();
    }
    return true;
  }

  private void capture () {
    if (getWidth() == 0 || getHeight() == 0 || !underlay.isShown()) {
      return;
    }
    int width = Math.max(1, getWidth() / 6), height = Math.max(1, getHeight() / 6);
    if (snapshot == null || snapshot.getWidth() != width || snapshot.getHeight() != height) {
      releaseSnapshot();
      snapshot = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      snapshotCanvas = new Canvas(snapshot);
    }
    capturing = true;
    try {
      snapshot.eraseColor(Theme.getColor(ColorId.filling));
      Canvas canvas = snapshotCanvas;
      int save = canvas.save();
      try {
        canvas.scale(width / (float) getWidth(), height / (float) getHeight());
        canvas.translate(underlay.getLeft() - getLeft(), underlay.getTop() - getTop());
        underlay.draw(canvas);
      } finally {
        canvas.restoreToCount(save);
      }
      U.blurBitmap(snapshot, 3, 1);
      lastCapture = SystemClock.uptimeMillis();
    } finally {
      capturing = false;
    }
  }

  private void releaseSnapshot () {
    if (snapshot != null) {
      snapshotCanvas.setBitmap(null);
      snapshotCanvas = null;
      snapshot.recycle();
      snapshot = null;
    }
  }

  @Override
  protected void onMeasure (int widthSpec, int heightSpec) {
    int maxWidth = Screen.dp(Math.max(344, items.length * 76 + 16));
    int available = Math.max(0, MeasureSpec.getSize(widthSpec) - Screen.dp(16));
    super.onMeasure(
        MeasureSpec.makeMeasureSpec(Math.min(maxWidth, available), MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(Screen.dp(HEIGHT_DP), MeasureSpec.EXACTLY));
  }

  @Override
  protected void onSizeChanged (int width, int height, int oldWidth, int oldHeight) {
    super.onSizeChanged(width, height, oldWidth, oldHeight);
    bounds.set(
        Screen.dp(0.5f), Screen.dp(8), width - Screen.dp(0.5f), height - Screen.dp(8));
    snapshotBounds.set(0, 0, width, height);
    clip.reset();
    clip.addRoundRect(bounds, Screen.dp(28), Screen.dp(28), Path.Direction.CW);
    highlight = new LinearGradient(
      0,
      bounds.top,
      0,
      bounds.bottom,
      new int[] {0x55ffffff, 0x04ffffff, 0x18000000},
      null,
      Shader.TileMode.CLAMP
    );
  }

  @Override
  protected void onDraw (Canvas canvas) {
    float radius = Screen.dp(28);
    canvas.save();
    canvas.clipPath(clip);
    if (BottomNavigationPreferences.glass() && snapshot != null) {
      paint.setColor(Color.WHITE);
      canvas.drawBitmap(snapshot, null, snapshotBounds, paint);
    }
    int filling = Theme.getColor(ColorId.filling);
    paint.setColor(filling);
    paint.setAlpha(BottomNavigationPreferences.glass() && snapshot != null ? 165 : 255);
    canvas.drawRoundRect(bounds, radius, radius, paint);
    paint.setAlpha(255);
    paint.setShader(highlight);
    canvas.drawRoundRect(bounds, radius, radius, paint);
    paint.setShader(null);
    canvas.restore();
    paint.setColor(0x40ffffff);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(Screen.dp(1));
    canvas.drawRoundRect(bounds, radius, radius, paint);
    paint.setStyle(Paint.Style.FILL);
  }

  public void setInsets (int imeInset, int bottomInset) {
    this.imeInset = imeInset;
    this.bottomInset = bottomInset;
    FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) getLayoutParams();
    if (params != null && params.bottomMargin != bottomInset) {
      params.bottomMargin = bottomInset;
      setLayoutParams(params);
    }
  }

  public int contentInset (ViewController<?> controller) {
    return getVisibility() == VISIBLE && isRoot(controller) ? Screen.dp(HEIGHT_DP) : 0;
  }

  private boolean isRoot (ViewController<?> controller) {
    return controller != null && (controller == main || roots.containsKey(controller));
  }

  public void refresh () {
    if (destroyed) {
      return;
    }
    ViewController<?> first = navigation.getStack().get(0);
    if (first != main) {
      roots.clear();
      main = first instanceof MainController ? (MainController) first : null;
      avatarUserId = 0;
    }
    Iterator<ViewController<?>> iterator = roots.keySet().iterator();
    while (iterator.hasNext()) {
      if (iterator.next().isDestroyed()) {
        iterator.remove();
      }
    }
    ViewController<?> current = navigation.getCurrentStackItem();
    boolean visible =
        main != null
            && main.tdlib().isAuthorized()
            && BottomNavigationPreferences.enabled()
            && isRoot(current)
            && !current.inSearchMode()
            && !current.inSelectMode()
            && imeInset <= bottomInset;
    setVisibility(visible ? VISIBLE : GONE);
    setEnabled(visible && !navigation.isAnimating());
    if (!visible) {
      dismissPopup();
      releaseSnapshot();
      return;
    }
    int previousSelected = selected;
    selected = current == main ? BottomNavigationConfig.CHATS : roots.get(current);
    int[] requested = BottomNavigationPreferences.items();
    if (!Arrays.equals(requested, items) || avatarUserId != main.tdlib().myUserId()) {
      items = requested;
      avatarUserId = main.tdlib().myUserId();
      rebuildTabs();
    }
    for (int i = 0; i < tabs.getChildCount(); i++) {
      tabs.getChildAt(i).setSelected(((Integer) tabs.getChildAt(i).getTag()) == selected);
      tabs.getChildAt(i).setEnabled(!navigation.isAnimating());
    }
    if (selected != previousSelected) {
      refreshColors();
    }
    invalidate();
  }

  public void refreshColors () {
    for (int i = 0; i < tabs.getChildCount(); i++) {
      ViewGroup tab = (ViewGroup) tabs.getChildAt(i);
      boolean active = Integer.valueOf(selected).equals(tab.getTag());
      for (int j = 0; j < tab.getChildCount(); j++) {
        View child = tab.getChildAt(j);
        if (child instanceof ImageView) {
          ((ImageView) child)
              .setColorFilter(Theme.getColor(active ? ColorId.textLink : ColorId.icon));
        } else if (child instanceof TextView) {
          ((TextView) child)
              .setTextColor(Theme.getColor(active ? ColorId.textLink : ColorId.textLight));
        }
      }
      tab.invalidate();
    }
    invalidate();
  }

  public void rebuild () {
    items = new int[0];
    refresh();
  }

  private void rebuildTabs () {
    destroyAvatars();
    tabs.removeAllViews();
    boolean rtl = Lang.rtl();
    boolean supportsLayoutDirection = android.os.Build.VERSION.SDK_INT >= 17;
    if (android.os.Build.VERSION.SDK_INT >= 17) {
      tabs.setLayoutDirection(rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
    }
    FrameLayout.LayoutParams tabParams = (FrameLayout.LayoutParams) tabs.getLayoutParams();
    tabParams.leftMargin = tabParams.rightMargin = Screen.dp(items.length == 6 ? 8 : 12);
    tabs.setLayoutParams(tabParams);
    for (int position = 0; position < items.length; position++) {
      int id = items[rtl && !supportsLayoutDirection ? items.length - 1 - position : position];
      FrameLayoutFix tab = new Tab(getContext());
      tab.setContentDescription(Lang.getString(title(id)));
      tab.setTag(id);
      tab.setFocusable(true);
      tab.setOnClickListener(v -> open(id));
      tab.setOnLongClickListener(v -> {
        showMenu(v, id);
        return true;
      });
      if (id == BottomNavigationConfig.PROFILE) {
        AvatarView avatar = new AvatarView(getContext());
        avatar.setUser(main.tdlib(), main.tdlib().myUserId(), false);
        avatar.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        tab.addView(
            avatar,
            FrameLayoutFix.newParams(
                Screen.dp(26),
                Screen.dp(26),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                0,
                Screen.dp(2),
                0,
                0));
      } else {
        ImageView icon = new ImageView(getContext());
        icon.setImageResource(icon(id));
        icon.setDuplicateParentStateEnabled(true);
        OfficialNavigationIcons.load(icon, id);
        icon.setColorFilter(Theme.getColor(id == selected ? ColorId.textLink : ColorId.icon));
        icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        tab.addView(
            icon,
            FrameLayoutFix.newParams(
                Screen.dp(26),
                Screen.dp(26),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                0,
                Screen.dp(2),
                0,
                0));
      }
      TextView label = new TextView(getContext());
      label.setText(Lang.getString(title(id)));
      label.setTextColor(Theme.getColor(id == selected ? ColorId.textLink : ColorId.textLight));
      label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
      label.setTypeface(Fonts.getRobotoMedium());
      label.setSingleLine();
      label.setEllipsize(android.text.TextUtils.TruncateAt.END);
      label.setGravity(Gravity.CENTER);
      label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      tab.addView(
          label,
          FrameLayoutFix.newParams(
              ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(20), Gravity.BOTTOM));
      tabs.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
    }
    requestLayout();
  }

  private void open (int id) {
    ViewController<?> current = navigation.getCurrentStackItem();
    if (destroyed
        || main == null
        || !isEnabled()
        || !isRoot(current)
        || navigation.isAnimating()
        || navigation.getStack().isLocked()) {
      return;
    }
    if (current.inSearchMode() || current.inSelectMode()) {
      return;
    }
    if (id == selected) {
      if (current instanceof ViewPagerController.ScrollToTopDelegate) {
        ((ViewPagerController.ScrollToTopDelegate) current).onScrollToTopRequested();
      }
      return;
    }
    if (id == BottomNavigationConfig.CHATS) {
      navigation.navigateBack();
      return;
    }
    Tdlib tdlib = main.tdlib();
    ViewController<?> destination;
    switch (id) {
      case BottomNavigationConfig.NEWS:
        destination = new NewsController(getContext(), tdlib);
        break;
      case BottomNavigationConfig.CONTACTS:
        {
          PeopleController people = new PeopleController(getContext(), tdlib);
          people.setNeedSearch();
          destination = people;
          break;
        }
      case BottomNavigationConfig.SETTINGS:
        destination = new SettingsController(getContext(), tdlib);
        break;
      case BottomNavigationConfig.CALLS:
        destination = new CallListController(getContext(), tdlib);
        break;
      case BottomNavigationConfig.ARCHIVE:
        {
          ChatsController archive = new ChatsController(getContext(), tdlib);
          archive.setArguments(
              new ChatsController.Arguments(new TdApi.ChatListArchive())
                  .setNeedMessagesSearch(true));
          destination = archive;
          break;
        }
      case BottomNavigationConfig.PROFILE:
      case BottomNavigationConfig.SAVED:
        {
          final MainController expectedMain = main;
          tdlib.send(
              new TdApi.CreatePrivateChat(tdlib.myUserId(), false),
              (chat, error) ->
                  UI.post(() -> {
                    if (destroyed
                        || main != expectedMain
                        || navigation.getCurrentStackItem() != current
                        || current.isDestroyed()
                        || BottomNavigationConfig.indexOf(BottomNavigationPreferences.items(), id)
                            == -1) {
                      return;
                    }
                    if (error != null) {
                      UI.showError(error);
                    } else if (id == BottomNavigationConfig.PROFILE) {
                      ProfileController profile = new ProfileController(getContext(), tdlib);
                      profile.setArguments(new ProfileController.Args(chat, null, false));
                      showDestination(current, profile, id);
                    } else {
                      MessagesController saved = new MessagesController(getContext(), tdlib);
                      saved.setArguments(
                          new MessagesController.Arguments(tdlib, null, chat, null, null, null));
                      showDestination(current, saved, id);
                    }
                  }));
          return;
        }
      default:
        return;
    }
    showDestination(current, destination, id);
  }

  private void showDestination (ViewController<?> current, ViewController<?> destination, int id) {
    roots.put(destination, id);
    boolean opened;
    if (current == main) {
      opened = navigation.navigateTo(destination);
    } else {
      navigation.setControllerAnimated(destination, true, true);
      opened = true;
    }
    if (!opened) {
      roots.remove(destination);
      destination.destroy();
    }
    navigation.refreshHomeNavigation();
  }

  private void showMenu (View anchor, int id) {
    dismissPopup();
    LinearLayout menu = new LinearLayout(getContext());
    if (android.os.Build.VERSION.SDK_INT < 18) {
      menu.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }
    menu.setOrientation(LinearLayout.VERTICAL);
    menu.setPadding(Screen.dp(8), Screen.dp(8), Screen.dp(8), Screen.dp(8));
    android.graphics.drawable.GradientDrawable background =
        new android.graphics.drawable.GradientDrawable();
    background.setCornerRadius(Screen.dp(28));
    int filling = Theme.getColor(ColorId.filling);
    background.setColor(
        (BottomNavigationPreferences.glass() ? 0xee000000 : 0xff000000) | (filling & 0xffffff));
    background.setStroke(Screen.dp(1), 0x55ffffff);
    menu.setBackground(background);
    addMenuItem(
        menu,
        R.string.TgxBottomNavigationCustomize,
        () -> {
          ViewController<?> current = navigation.getCurrentStackItem();
          if (current != null && !navigation.isAnimating()) {
            navigation.navigateTo(
                new SettingsBottomNavigationController(getContext(), current.tdlib()));
          }
        });
    if (id == BottomNavigationConfig.PROFILE) {
      addMenuItem(
          menu,
          R.string.TgxBottomNavigationAccounts,
          () -> {
            org.thunderdog.challegram.navigation.DrawerController drawer =
                ((BaseActivity) getContext()).getDrawer();
            if (drawer != null) {
              drawer.setShowAccounts(true);
              drawer.open();
            }
          });
    }
    popup = new PopupWindow(menu, Screen.dp(260), ViewGroup.LayoutParams.WRAP_CONTENT, true);
    popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
    popup.setOutsideTouchable(true);
    if (android.os.Build.VERSION.SDK_INT >= 21) {
      popup.setElevation(Screen.dp(12));
    }
    int[] location = new int[2];
    anchor.getLocationOnScreen(location);
    menu.measure(
        MeasureSpec.makeMeasureSpec(Screen.dp(260), MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    int popupX =
        Math.max(
            Screen.dp(8),
            Math.min(location[0], getResources().getDisplayMetrics().widthPixels - Screen.dp(268)));
    int popupY = Math.max(Screen.dp(8), location[1] - menu.getMeasuredHeight() - Screen.dp(8));
    if (BottomNavigationPreferences.glass()) {
      final Bitmap blurred =
          Bitmap.createBitmap(
              Math.max(1, Screen.dp(260) / 6),
              Math.max(1, menu.getMeasuredHeight() / 6),
              Bitmap.Config.ARGB_8888);
      int[] origin = new int[2];
      underlay.getLocationOnScreen(origin);
      Canvas sample = new Canvas(blurred);
      sample.drawColor(filling);
      sample.scale(
          blurred.getWidth() / (float) Screen.dp(260),
          blurred.getHeight() / (float) menu.getMeasuredHeight());
      sample.translate(origin[0] - popupX, origin[1] - popupY);
      underlay.draw(sample);
      U.blurBitmap(blurred, 3, 1);
      menu.setBackground(
          new android.graphics.drawable.Drawable() {
            private final Paint glassPaint =
                new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private final RectF rect = new RectF();
            private final Path shape = new Path();

            @Override
            protected void onBoundsChange (android.graphics.Rect bounds) {
              rect.set(bounds);
              shape.reset();
              shape.addRoundRect(rect, Screen.dp(28), Screen.dp(28), Path.Direction.CW);
            }

            @Override
            public void draw (Canvas canvas) {
              canvas.save();
              canvas.clipPath(shape);
              glassPaint.setColor(Color.WHITE);
              canvas.drawBitmap(blurred, null, rect, glassPaint);
              glassPaint.setColor((filling & 0xffffff) | 0xb0000000);
              canvas.drawRect(rect, glassPaint);
              canvas.restore();
              glassPaint.setColor(0x55ffffff);
              glassPaint.setStyle(Paint.Style.STROKE);
              glassPaint.setStrokeWidth(Screen.dp(1));
              canvas.drawRoundRect(rect, Screen.dp(28), Screen.dp(28), glassPaint);
              glassPaint.setStyle(Paint.Style.FILL);
            }

            @Override
            public void setAlpha (int alpha) {
              glassPaint.setAlpha(alpha);
            }

            @Override
            public void setColorFilter (android.graphics.ColorFilter filter) {
              glassPaint.setColorFilter(filter);
            }

            @Override
            public int getOpacity () {
              return android.graphics.PixelFormat.TRANSLUCENT;
            }
          });
    }
    PopupWindow shown = popup;
    shown.setOnDismissListener(() -> {
      if (popup == shown) {
        popup = null;
      }
    });
    popup.showAtLocation(this, Gravity.TOP | Gravity.LEFT, popupX, popupY);
  }

  private void addMenuItem (LinearLayout menu, int stringId, Runnable action) {
    TextView item = new TextView(getContext());
    item.setText(Lang.getString(stringId));
    item.setTextColor(Theme.getColor(ColorId.text));
    item.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
    item.setGravity(Gravity.CENTER_VERTICAL);
    item.setPadding(Screen.dp(16), 0, Screen.dp(16), 0);
    item.setOnClickListener(v -> {
      dismissPopup();
      action.run();
    });
    menu.addView(
        item, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48)));
  }

  private void dismissPopup () {
    if (popup != null) {
      popup.dismiss();
      popup = null;
    }
  }

  public static int title (int id) {
    switch (id) {
      case BottomNavigationConfig.CONTACTS:
        return R.string.Contacts;
      case BottomNavigationConfig.SETTINGS:
        return R.string.Settings;
      case BottomNavigationConfig.PROFILE:
        return R.string.TgxBottomNavigationProfile;
      case BottomNavigationConfig.CALLS:
        return R.string.Calls;
      case BottomNavigationConfig.SAVED:
        return R.string.SavedMessages;
      case BottomNavigationConfig.ARCHIVE:
        return R.string.Archive;
      case BottomNavigationConfig.NEWS:
        return R.string.TgxNews;
      default:
        return R.string.Chats;
    }
  }

  public static int icon (int id) {
    switch (id) {
      case BottomNavigationConfig.CONTACTS:
        return R.drawable.baseline_person_24;
      case BottomNavigationConfig.SETTINGS:
        return R.drawable.baseline_settings_24;
      case BottomNavigationConfig.PROFILE:
        return R.drawable.baseline_person_24;
      case BottomNavigationConfig.CALLS:
        return R.drawable.baseline_call_24;
      case BottomNavigationConfig.SAVED:
        return R.drawable.baseline_bookmark_24;
      case BottomNavigationConfig.ARCHIVE:
        return R.drawable.baseline_archive_24;
      case BottomNavigationConfig.NEWS:
        return R.drawable.baseline_public_24;
      default:
        return R.drawable.baseline_chat_bubble_24;
    }
  }

  @Override
  public void onStackChanged (NavigationStack stack) {
    dismissPopup();
    post(navigation::refreshHomeNavigation);
  }

  private void destroyAvatars () {
    for (int i = 0; i < tabs.getChildCount(); i++) {
      ViewGroup tab = (ViewGroup) tabs.getChildAt(i);
      for (int j = 0; j < tab.getChildCount(); j++) {
        if (tab.getChildAt(j) instanceof AvatarView) {
          ((AvatarView) tab.getChildAt(j)).performDestroy();
        }
      }
    }
  }

  public void destroy () {
    destroyed = true;
    navigation.getStack().removeChangeListener(this);
    BottomNavigationPreferences.removeListener(settingsListener);
    dismissPopup();
    destroyAvatars();
    releaseSnapshot();
    roots.clear();
  }
}
