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
package org.thunderdog.challegram.mediaview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.annotation.MadeByLLM;

/**
 * Compact playback speed picker anchored inside MediaViewController so it does not steal
 * window focus from the media viewer popup.
 */
@MadeByLLM(value = "gemini", id = "video-player-controls")
public class VideoSpeedMenuView extends FrameLayoutFix implements FactorAnimator.Target {
  public interface Listener {
    void onSpeedSelected (float speed);
  }

  private static final float[] SPEED_OPTIONS = {2f, 1.5f, 1.25f, 1f, 0.75f, 0.5f};

  private final LinearLayout cardLayout;
  private final SpeedOptionView[] optionViews;
  private final BoolAnimator visibilityAnimator = new BoolAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 160L);

  public VideoSpeedMenuView (@NonNull Context context, @NonNull Listener listener) {
    super(context);
    setVisibility(View.GONE);
    setClickable(false);

    cardLayout = new LinearLayout(context) {
      private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      private final RectF cardRect = new RectF();

      {
        setWillNotDraw(false);
        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(0xeb1c1c1e);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Screen.dp(1f));
        borderPaint.setColor(0x28ffffff);
      }

      @Override
      protected void onDraw (Canvas c) {
        float r = Screen.dp(12f);
        cardRect.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
        c.drawRoundRect(cardRect, r, r, bgPaint);
        c.drawRoundRect(cardRect, r, r, borderPaint);
      }
    };
    cardLayout.setOrientation(LinearLayout.VERTICAL);
    int padV = Screen.dp(4f);
    cardLayout.setPadding(0, padV, 0, padV);

    optionViews = new SpeedOptionView[SPEED_OPTIONS.length];
    for (int i = 0; i < SPEED_OPTIONS.length; i++) {
      final float speed = SPEED_OPTIONS[i];
      SpeedOptionView itemView = new SpeedOptionView(context, speed);
      itemView.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(108f), Screen.dp(40f)));
      itemView.setOnClickListener(v -> {
        setSelectedSpeed(speed);
        listener.onSpeedSelected(speed);
        hide(true);
      });
      optionViews[i] = itemView;
      cardLayout.addView(itemView);
    }

    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(
      FrameLayoutFix.LayoutParams.WRAP_CONTENT,
      FrameLayoutFix.LayoutParams.WRAP_CONTENT,
      Gravity.RIGHT | Gravity.BOTTOM
    );
    params.rightMargin = Screen.dp(10f);
    params.bottomMargin = Screen.dp(62f);
    cardLayout.setAlpha(0f);
    cardLayout.setLayoutParams(params);
    addView(cardLayout);
  }

  public void setSelectedSpeed (float speed) {
    for (SpeedOptionView item : optionViews) {
      item.setSelectedOption(Math.abs(item.speed - speed) < 0.01f);
    }
  }

  public boolean isMenuShown () {
    return visibilityAnimator.getValue();
  }

  public void show (float currentSpeed, int bottomOffset) {
    setSelectedSpeed(currentSpeed);
    FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) cardLayout.getLayoutParams();
    int targetBottom = bottomOffset + Screen.dp(6f);
    if (params.bottomMargin != targetBottom) {
      params.bottomMargin = targetBottom;
      cardLayout.setLayoutParams(params);
    }
    setVisibility(View.VISIBLE);
    visibilityAnimator.setValue(true, true);
  }

  public void hide (boolean animated) {
    if (!animated) {
      visibilityAnimator.setValue(false, false);
      setVisibility(View.GONE);
    } else if (visibilityAnimator.getValue()) {
      visibilityAnimator.setValue(false, true);
    }
  }

  public void toggle (float currentSpeed, int bottomOffset) {
    if (isMenuShown()) {
      hide(true);
    } else {
      show(currentSpeed, bottomOffset);
    }
  }

  @Override
  public boolean onTouchEvent (MotionEvent event) {
    if (!isMenuShown()) {
      return false;
    }
    if (event.getAction() == MotionEvent.ACTION_DOWN) {
      // Dismiss on outside tap and consume the event so it does not toggle playback or controls.
      float x = event.getX();
      float y = event.getY();
      if (x < cardLayout.getLeft() || x > cardLayout.getRight() || y < cardLayout.getTop() || y > cardLayout.getBottom()) {
        hide(true);
        return true;
      }
    }
    return true;
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    cardLayout.setAlpha(factor);
    float scale = 0.88f + 0.12f * factor;
    cardLayout.setPivotX(cardLayout.getMeasuredWidth());
    cardLayout.setPivotY(cardLayout.getMeasuredHeight());
    cardLayout.setScaleX(scale);
    cardLayout.setScaleY(scale);
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    if (finalFactor == 0f) {
      setVisibility(View.GONE);
    }
  }

  private static class SpeedOptionView extends View {
    final float speed;
    private final String label;
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path checkPath = new Path();
    private final RectF highlightRect = new RectF();
    private boolean isSelectedOption;

    SpeedOptionView (Context context, float speed) {
      super(context);
      this.speed = speed;
      this.label = VideoControlView.formatSpeed(speed);
      setClickable(true);

      textPaint.setTextSize(Screen.dp(14f));
      textPaint.setTypeface(Fonts.getRobotoRegular());
      textPaint.setColor(0xe6ffffff);

      highlightPaint.setStyle(Paint.Style.FILL);
      highlightPaint.setColor(0x24ffffff);

      checkPaint.setStyle(Paint.Style.STROKE);
      checkPaint.setStrokeWidth(Screen.dp(1.8f));
      checkPaint.setStrokeCap(Paint.Cap.ROUND);
      checkPaint.setStrokeJoin(Paint.Join.ROUND);
      checkPaint.setColor(Color.WHITE);
    }

    void setSelectedOption (boolean selected) {
      if (this.isSelectedOption != selected) {
        this.isSelectedOption = selected;
        textPaint.setTypeface(selected ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
        textPaint.setColor(selected ? Color.WHITE : 0xd9ffffff);
        invalidate();
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      int w = getMeasuredWidth();
      int h = getMeasuredHeight();
      if (isSelectedOption) {
        float padH = Screen.dp(6f);
        float padV = Screen.dp(3f);
        highlightRect.set(padH, padV, w - padH, h - padV);
        c.drawRoundRect(highlightRect, Screen.dp(8f), Screen.dp(8f), highlightPaint);
      }

      Paint.FontMetrics fm = textPaint.getFontMetrics();
      float baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f;
      c.drawText(label, Screen.dp(16f), baseline, textPaint);

      if (isSelectedOption) {
        float cx = w - Screen.dp(22f);
        float cy = h * 0.5f;
        checkPath.reset();
        checkPath.moveTo(cx - Screen.dp(5f), cy);
        checkPath.lineTo(cx - Screen.dp(1.5f), cy + Screen.dp(3.5f));
        checkPath.lineTo(cx + Screen.dp(5.5f), cy - Screen.dp(3.5f));
        c.drawPath(checkPath, checkPaint);
      }
    }
  }
}
