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
 * File created on 12/12/2016
 */
package org.thunderdog.challegram.mediaview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.VideoTimelineView;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.annotation.MadeByLLM;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;

public class VideoControlView extends FrameLayoutFix implements FactorAnimator.Target, Destroyable {
  private final TextView nowView;
  private final TextView totalView;
  @MadeByLLM(value = "gemini", id = "video-player-controls")
  private final TextView speedButton;
  private final SliderView sliderView;
  private final PlayPauseButton playPauseButton;
  @MadeByLLM("gemini")
  private final RectF speedPillRect = new RectF();
  @MadeByLLM("gemini")
  private boolean showSpeedButton;
  @MadeByLLM("gemini")
  private float playbackSpeed = 1f;

  public VideoControlView (Context context) {
    super(context);

    setWillNotDraw(false);

    FrameLayoutFix.LayoutParams params;
    params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f), Gravity.BOTTOM);

    sliderView = new SliderView(context);
    sliderView.setAnchorMode(SliderView.ANCHOR_MODE_START);
    sliderView.setForceBackgroundColorId(ColorId.videoSliderInactive);
    sliderView.setForceSecondaryColorId(ColorId.videoSliderInactive);
    sliderView.setSlideEnabled(true, false);
    sliderView.setAllowTapAnywhere(true); // @MadeByLLM("gemini")
    sliderView.setColorId(ColorId.videoSliderActive, false);
    sliderView.setPadding(Screen.dp(56f), 0, Screen.dp(56f), 0);
    sliderView.setLayoutParams(params);
    addView(sliderView);

    params = FrameLayoutFix.newParams(Screen.dp(56f), Screen.dp(56f), Gravity.LEFT | Gravity.BOTTOM);
    // params.leftMargin = Screen.dp(2f);

    this.nowView = new NoScrollTextView(context);
    styleText(nowView);
    this.nowView.setLayoutParams(params);
    addView(nowView);

    params = FrameLayoutFix.newParams(Screen.dp(56f), Screen.dp(56f), Gravity.RIGHT | Gravity.BOTTOM);
    // params.rightMargin = Screen.dp(2f);

    this.totalView = new NoScrollTextView(context);
    styleText(totalView);
    this.totalView.setLayoutParams(params);
    addView(totalView);

    // region @MadeByLLM("gemini", id = "video-player-controls")
    params = FrameLayoutFix.newParams(Screen.dp(46f), Screen.dp(56f), Gravity.RIGHT | Gravity.BOTTOM);
    this.speedButton = new NoScrollTextView(context);
    styleText(speedButton);
    this.speedButton.setTypeface(Fonts.getRobotoMedium());
    this.speedButton.setText(formatSpeed(1f));
    this.speedButton.setVisibility(View.GONE);
    this.speedButton.setLayoutParams(params);
    Views.setClickable(this.speedButton);
    addView(speedButton);
    // endregion

    playPauseButton = new PlayPauseButton(context);
    playPauseButton.setTranslationX(-Screen.dp(44f));
    playPauseButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(44f), Screen.dp(56f), Gravity.LEFT | Gravity.BOTTOM));
    addView(playPauseButton);
  }

  private @Nullable VideoTimelineView timelineView;

  public void addTrim (VideoTimelineView.TimelineDelegate delegate, ThemeDelegate forcedTheme) {
    setShowPlayPause(true, false);
    setShowSpeedButton(false); // @MadeByLLM("gemini")

    FrameLayoutFix.LayoutParams params;
    params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f), Gravity.BOTTOM);

    timelineView = new VideoTimelineView(getContext());
    timelineView.setShowSlider(true, false);
    timelineView.setColors(ColorId.white, ColorId.black, ColorId.transparentEditor);
    timelineView.setPadding(Screen.dp(54f) + Screen.dp(32f), Screen.dp(6f), Screen.dp(54f), Screen.dp(6f));
    timelineView.setLayoutParams(params);
    timelineView.setDelegate(delegate);
    timelineView.setForcedTheme(forcedTheme);
    addView(timelineView, 0);
    timelineView.setVisibility(View.GONE);
  }

  private boolean timelineVisible;

  private void setTimelineVisible (boolean isVisible) {
    if (this.timelineVisible != isVisible && timelineView != null) {
      this.timelineVisible = isVisible;
      timelineView.setVisibility(isVisible ? View.VISIBLE : View.GONE);
      sliderView.setVisibility(isVisible ? View.GONE : View.VISIBLE);
    }
  }

  @Override
  public void performDestroy () {
    setFile(null);
  }

  @Override
  public boolean onInterceptTouchEvent (MotionEvent ev) {
    return !Views.onTouchEvent(this, ev) || super.onInterceptTouchEvent(ev);
  }

  private BoolAnimator showPlayPause = new BoolAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  public void setShowPlayPause (boolean show, boolean animated) {
    if (timelineView == null) {
      showPlayPause.setValue(show || timelineVisible, animated);
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    int dx = (int) ((float) Screen.dp(32f) * factor);
    nowView.setTranslationX(dx);
    sliderView.setAddPaddingLeft(dx);
    playPauseButton.setTranslationX(-Screen.dp(44f) * (1f - factor));
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  public void setIsPlaying (boolean isPlaying, boolean animated) {
    playPauseButton.setIsPlaying(isPlaying, animated && showPlayPause.getFloatValue() > 0f);
  }

  public void setOnPlayPauseClick (View.OnClickListener onClickListener) {
    playPauseButton.setOnClickListener(onClickListener);
  }

  @MadeByLLM("gemini")
  public void setOnSpeedClick (@Nullable View.OnClickListener onClickListener) {
    speedButton.setOnClickListener(onClickListener);
  }

  @MadeByLLM("gemini")
  public void setOnSpeedLongClick (@Nullable View.OnLongClickListener onLongClickListener) {
    speedButton.setOnLongClickListener(onLongClickListener);
  }

  @MadeByLLM("gemini")
  public void setShowSpeedButton (boolean show) {
    boolean effectiveShow = show && timelineView == null;
    if (this.showSpeedButton != effectiveShow) {
      this.showSpeedButton = effectiveShow;
      speedButton.setVisibility(effectiveShow ? View.VISIBLE : View.GONE);
      int rightAdd = effectiveShow ? Screen.dp(44f) : 0;
      sliderView.setAddPaddingRight(rightAdd);
      FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) totalView.getLayoutParams();
      if (params.rightMargin != rightAdd) {
        params.rightMargin = rightAdd;
        totalView.setLayoutParams(params);
      }
      invalidate();
    }
  }

  @MadeByLLM("gemini")
  public void setPlaybackSpeed (float speed) {
    if (speed <= 0f) {
      speed = 1f;
    }
    this.playbackSpeed = speed;
    speedButton.setText(formatSpeed(speed));
    invalidate();
  }

  @MadeByLLM("gemini")
  public static String formatSpeed (float speed) {
    if (Math.abs(speed - 0.5f) < 0.01f) {
      return "0.5x";
    } else if (Math.abs(speed - 0.75f) < 0.01f) {
      return "0.75x";
    } else if (Math.abs(speed - 1f) < 0.01f) {
      return "1x";
    } else if (Math.abs(speed - 1.25f) < 0.01f) {
      return "1.25x";
    } else if (Math.abs(speed - 1.5f) < 0.01f) {
      return "1.5x";
    } else if (Math.abs(speed - 2f) < 0.01f) {
      return "2x";
    } else if (Math.abs(speed - 2.5f) < 0.01f) {
      return "2.5x";
    }
    int rounded = Math.round(speed * 100f);
    if (rounded % 100 == 0) {
      return (rounded / 100) + "x";
    } else if (rounded % 10 == 0) {
      return (rounded / 100) + "." + ((rounded / 10) % 10) + "x";
    }
    return (rounded / 100) + "." + (rounded % 100 < 10 ? "0" : "") + (rounded % 100) + "x";
  }

  public void setSliderListener (SliderView.Listener listener) {
    sliderView.setListener(listener);
  }

  public void setInnerAlpha (float alpha) {
    sliderView.setAlpha(alpha);
    if (timelineView != null) {
      timelineView.setAlpha(alpha);
    }
    nowView.setAlpha(alpha);
    totalView.setAlpha(alpha);
    speedButton.setAlpha(alpha); // @MadeByLLM("gemini")
    invalidate(); // @MadeByLLM("gemini")
  }

  public float getInnerAlpha () {
    return sliderView.getAlpha();
  }

  private static void styleText (TextView textView) {
    textView.setTextColor(0xffffffff);
    textView.setPadding(Screen.dp(2f), 0, Screen.dp(2f), 0);
    textView.setGravity(Gravity.CENTER);
    textView.setSingleLine(true);
    textView.setTypeface(Fonts.getRobotoRegular());
    textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
    textView.setText(Strings.buildDuration(0));
  }

  private long totalDurationMs;

  @MadeByLLM("gemini")
  public long getTotalDurationMs () {
    return totalDurationMs;
  }

  @MadeByLLM("gemini")
  public float getSliderThumbCenterX () {
    return sliderView.getLeft() + sliderView.getThumbCenterX();
  }

  public void resetDuration (long totalDurationMs, long nowDurationMs, boolean canSeek, boolean animated) {
    boolean hasSlider = canSeek && totalDurationMs > 0;
    sliderView.setSlideEnabled(hasSlider, animated);
    if (timelineView != null) {
      timelineView.setCanSlide(hasSlider, animated);
      timelineView.setSliderProgress(totalDurationMs > 0 ? (float) ((double) nowDurationMs / (double) totalDurationMs) : 0f);
      timelineView.invalidate();
    }
    setNow(nowDurationMs, animated);
    setTotalMs(totalDurationMs);
  }

  public void setFile (ImageGalleryFile file) {
    if (timelineView != null) {
      String path = file != null ? file.getFilePath() : null;
      boolean visible = !StringUtils.isEmpty(path);
      double startTime, endTime;
      double duration;
      float newStart, newEnd;
      if (file != null && file.hasTrim()) {
        long durationUs = file.getTotalDurationUs();
        long startUs = file.getStartTimeUs();
        long endUs = file.getEndTimeUs();
        duration = (double) durationUs / 1_000_000.0;
        newStart = (float) ((double) startUs / (double) durationUs);
        startTime = (double) startUs / 1_000_000.0;
        if (endUs == -1) {
          newEnd = 1.0f;
          endTime = duration;
        } else {
          newEnd = (float) ((double) endUs / (double) durationUs);
          endTime = (double) endUs / 1_000_000.0;
        }
      } else {
        newStart = 0f;
        newEnd = 1f;
        startTime = endTime = -1;
        duration = 0;
      }
      timelineView.setVideoPath(path, newStart, newEnd, startTime, endTime, duration, timelineVisible && visible);
      timelineView.setSliderProgress(0f);
      setTimelineVisible(visible);
    }
  }

  private long nowDurationMs;

  public void setNow (long nowMs, boolean animated) {
    setNowMs(nowMs);
    updateSlider(animated);
  }

  private boolean slideEnabled;

  public void setSlideEnabled (boolean isEnabled) {
    if (this.slideEnabled != isEnabled) {
      this.slideEnabled = isEnabled;
      updateSliderAvailability();
    }
  }

  private void updateSliderAvailability () {
    boolean hasSlider = slideEnabled && totalDurationMs > 0;
    sliderView.setSlideEnabled(hasSlider, true);
    if (timelineView != null) {
      timelineView.setCanSlide(hasSlider, true);
    }
  }

  private void updateSlider (boolean animated) {
    float progress = MathUtils.clamp(totalDurationMs > 0 ? (float) ((double) nowDurationMs / (double) totalDurationMs) : 0f);
    sliderView.setValue(progress);
    if (timelineView != null) {
      timelineView.setSliderProgress(progress);
    }
  }

  private void setNowMs (long ms) {
    if (this.nowDurationMs != ms) {
      this.nowDurationMs = ms;
      nowView.setText(Strings.buildDuration(Math.round(ms / 1000.0)));
    }
  }

  private void setTotalMs (long ms) {
    if (this.totalDurationMs != ms) {
      boolean changedState = (ms == 0 || totalDurationMs == 0);
      this.totalDurationMs = ms;
      totalView.setText(Strings.buildDuration(Math.round(ms / 1000.0)));
      if (changedState) {
        updateSliderAvailability();
      }
    }
  }

  public void updateSeek (long nowDurationMs, long durationMs, float progress) {
    setNowMs(nowDurationMs);
    setTotalMs(durationMs);
    progress = MathUtils.clamp(progress);
    if (sliderView != null) {
      sliderView.setValue(progress);
    }
    if (timelineView != null) {
      timelineView.setSliderProgress(progress);
    }
  }

  public void updateSecondarySeek (float offset, float progress) {
    if (sliderView != null) {
      sliderView.setSecondaryValue(offset, progress);
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    int width = getMeasuredWidth();
    int height = getMeasuredHeight();
    c.drawRect(0, height - Screen.dp(56f), width, height, Paints.fillingPaint(Theme.getColor(ColorId.transparentEditor)));
    // region @MadeByLLM("gemini", id = "video-player-controls")
    if (showSpeedButton && speedButton.getVisibility() == View.VISIBLE) {
      float alpha = speedButton.getAlpha();
      if (alpha > 0f) {
        boolean isCustomSpeed = Math.abs(playbackSpeed - 1f) > 0.01f;
        int pillColor = isCustomSpeed ? 0x4dffffff : 0x22ffffff;
        float cx = speedButton.getLeft() + speedButton.getMeasuredWidth() * 0.5f;
        float cy = height - Screen.dp(28f);
        float halfW = Screen.dp(19f);
        float halfH = Screen.dp(11f);
        speedPillRect.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
        c.drawRoundRect(speedPillRect, Screen.dp(11f), Screen.dp(11f), Paints.fillingPaint(ColorUtils.alphaColor(alpha, pillColor)));
      }
    }
    // endregion
  }
}
