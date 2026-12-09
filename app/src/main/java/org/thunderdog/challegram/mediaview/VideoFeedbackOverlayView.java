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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.TextPaint;
import android.view.View;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.annotation.MadeByLLM;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.CancellableRunnable;

/**
 * Non-interactive overlay above mediaView for video gesture feedback and seek preview:
 * 1. Top speed pill with pulsing arrows while long-pressing for temporary fast-forward.
 * 2. Side arc scrim, ripple, arrows and accumulated delta for double-tap seek.
 * 3. Seek bar thumbnail card with timestamp above the slider thumb while scrubbing.
 */
@MadeByLLM(value = "gemini", id = "video-player-controls")
public class VideoFeedbackOverlayView extends View implements FactorAnimator.Target {
  private static final int ANIMATOR_SPEED_VISIBLE = 0;
  private static final int ANIMATOR_SEEK_VISIBLE = 1;
  private static final int ANIMATOR_SEEK_RIPPLE = 2;
  private static final int ANIMATOR_PREVIEW_VISIBLE = 3;

  private static final long SEEK_HIDE_DELAY_MS = 850L;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final TextPaint speedTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final TextPaint seekTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final TextPaint previewTimePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final RectF pillRect = new RectF();
  private final RectF previewRect = new RectF();
  private final Rect bitmapSrcRect = new Rect();
  private final Path clipPath = new Path();
  private final Path previewClipPath = new Path();
  private final Path arrowPath = new Path();

  private final BoolAnimator speedVisibleAnimator = new BoolAnimator(ANIMATOR_SPEED_VISIBLE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 160L);
  private final BoolAnimator seekVisibleAnimator = new BoolAnimator(ANIMATOR_SEEK_VISIBLE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
  private final FactorAnimator seekRippleAnimator = new FactorAnimator(ANIMATOR_SEEK_RIPPLE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 320L);
  private final BoolAnimator previewVisibleAnimator = new BoolAnimator(ANIMATOR_PREVIEW_VISIBLE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 140L);

  private int topInsetOffset;
  private String speedLabel = "2x";
  private long speedStartTime;

  private boolean seekForward;
  private String seekLabel = "+10s";
  private float seekTouchX, seekTouchY;
  private CancellableRunnable hideSeekRunnable;

  private float previewAnchorX;
  private int previewBottomOffset;
  private String previewTimeLabel = "0:00";
  private int previewVideoWidth, previewVideoHeight;
  private @Nullable Bitmap previewBitmap;

  public VideoFeedbackOverlayView (Context context) {
    super(context);
    setClickable(false);
    setFocusable(false);

    fillPaint.setStyle(Paint.Style.FILL);
    strokePaint.setStyle(Paint.Style.STROKE);
    strokePaint.setStrokeWidth(Screen.dp(1.5f));
    arrowPaint.setStyle(Paint.Style.FILL);
    arrowPaint.setColor(Color.WHITE);

    speedTextPaint.setColor(Color.WHITE);
    speedTextPaint.setTypeface(Fonts.getRobotoMedium());
    speedTextPaint.setTextSize(Screen.dp(13f));
    speedTextPaint.setTextAlign(Paint.Align.LEFT);

    seekTextPaint.setColor(Color.WHITE);
    seekTextPaint.setTypeface(Fonts.getRobotoBold());
    seekTextPaint.setTextSize(Screen.dp(16f));
    seekTextPaint.setTextAlign(Paint.Align.CENTER);
    seekTextPaint.setShadowLayer(Screen.dp(3f), 0f, Screen.dp(1f), 0x80000000);

    previewTimePaint.setColor(Color.WHITE);
    previewTimePaint.setTypeface(Fonts.getRobotoMedium());
    previewTimePaint.setTextSize(Screen.dp(12f));
    previewTimePaint.setTextAlign(Paint.Align.CENTER);
  }

  public void setTopInsetOffset (int topInsetOffset) {
    if (this.topInsetOffset != topInsetOffset) {
      this.topInsetOffset = topInsetOffset;
      if (speedVisibleAnimator.getFloatValue() > 0f) {
        invalidate();
      }
    }
  }

  public void setTemporarySpeedVisible (boolean visible, float speed) {
    if (visible) {
      this.speedLabel = VideoControlView.formatSpeed(speed);
      this.speedStartTime = SystemClock.uptimeMillis();
    }
    speedVisibleAnimator.setValue(visible, true);
    invalidate();
  }

  public void showSeekFeedback (boolean forward, int totalSeconds, float touchX, float touchY) {
    this.seekForward = forward;
    this.seekLabel = (totalSeconds >= 0 ? "+" : "") + totalSeconds + "s";
    this.seekTouchX = touchX;
    this.seekTouchY = touchY;

    if (hideSeekRunnable != null) {
      hideSeekRunnable.cancel();
    }
    UI.post(hideSeekRunnable = new CancellableRunnable() {
      @Override
      public void act () {
        hideSeekRunnable = null;
        seekVisibleAnimator.setValue(false, true);
      }
    }, SEEK_HIDE_DELAY_MS);

    seekVisibleAnimator.setValue(true, true);
    seekRippleAnimator.forceFactor(0f);
    seekRippleAnimator.animateTo(1f);
    invalidate();
  }

  public void showSeekPreview (float anchorX, int bottomOffset, long targetMs, long totalMs, int videoWidth, int videoHeight) {
    this.previewAnchorX = anchorX;
    this.previewBottomOffset = bottomOffset;
    this.previewVideoWidth = videoWidth;
    this.previewVideoHeight = videoHeight;
    String cur = Strings.buildDuration(Math.round(Math.max(0L, targetMs) / 1000.0));
    if (totalMs > 0) {
      this.previewTimeLabel = cur + " / " + Strings.buildDuration(Math.round(totalMs / 1000.0));
    } else {
      this.previewTimeLabel = cur;
    }
    previewVisibleAnimator.setValue(true, true);
    invalidate();
  }

  public void setSeekPreviewBitmap (@Nullable Bitmap bitmap) {
    if (this.previewBitmap != bitmap) {
      Bitmap old = this.previewBitmap;
      this.previewBitmap = bitmap;
      if (old != null && !old.isRecycled()) {
        old.recycle();
      }
      if (previewVisibleAnimator.getFloatValue() > 0f || previewVisibleAnimator.getValue()) {
        invalidate();
      }
    }
  }

  public void hideSeekPreview () {
    previewVisibleAnimator.setValue(false, true);
    invalidate();
  }

  public void reset () {
    if (hideSeekRunnable != null) {
      hideSeekRunnable.cancel();
      hideSeekRunnable = null;
    }
    speedVisibleAnimator.setValue(false, false);
    seekVisibleAnimator.setValue(false, false);
    seekRippleAnimator.forceFactor(0f);
    previewVisibleAnimator.setValue(false, false);
    setSeekPreviewBitmap(null);
    invalidate();
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    invalidate();
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    if (id == ANIMATOR_PREVIEW_VISIBLE && finalFactor == 0f) {
      setSeekPreviewBitmap(null);
    }
    invalidate();
  }

  @Override
  protected void onDraw (Canvas c) {
    final int width = getMeasuredWidth();
    final int height = getMeasuredHeight();
    if (width <= 0 || height <= 0) {
      return;
    }

    float seekAlpha = seekVisibleAnimator.getFloatValue();
    if (seekAlpha > 0f) {
      drawSeekOverlay(c, width, height, seekAlpha);
    }

    float previewAlpha = previewVisibleAnimator.getFloatValue();
    if (previewAlpha > 0f) {
      drawSeekPreview(c, width, height, previewAlpha);
    }

    float speedAlpha = speedVisibleAnimator.getFloatValue();
    if (speedAlpha > 0f) {
      drawSpeedPill(c, width, speedAlpha);
      if (speedVisibleAnimator.getValue()) {
        postInvalidateOnAnimation();
      }
    }
  }

  private void drawSeekPreview (Canvas c, int width, int height, float alpha) {
    boolean hasBitmap = previewBitmap != null && !previewBitmap.isRecycled() && previewBitmap.getWidth() > 0 && previewBitmap.getHeight() > 0;
    float marginH = Screen.dp(12f);
    float bottomY = height - previewBottomOffset - Screen.dp(12f);
    float scale = 0.92f + 0.08f * alpha;

    if (hasBitmap) {
      float ratio;
      if (previewVideoWidth > 0 && previewVideoHeight > 0) {
        ratio = (float) previewVideoWidth / (float) previewVideoHeight;
      } else {
        ratio = (float) previewBitmap.getWidth() / (float) previewBitmap.getHeight();
      }

      float cardW, cardH;
      if (ratio >= 1f) {
        cardW = Screen.dp(160f);
        cardH = Math.max(Screen.dp(84f), Math.min(Screen.dp(136f), cardW / ratio));
      } else {
        cardH = Screen.dp(152f);
        cardW = Math.max(Screen.dp(88f), Math.min(Screen.dp(136f), cardH * ratio));
      }

      float cx = Math.max(marginH + cardW * 0.5f, Math.min(width - marginH - cardW * 0.5f, previewAnchorX));
      float topY = Math.max(Screen.getStatusBarHeight() + Screen.dp(12f), bottomY - cardH);

      int saveCount = c.save();
      c.scale(scale, scale, cx, topY + cardH);

      previewRect.set(cx - cardW * 0.5f, topY, cx + cardW * 0.5f, topY + cardH);
      float radius = Screen.dp(10f);

      fillPaint.setColor(ColorUtils.alphaColor(alpha, 0xd8000000));
      c.drawRoundRect(previewRect, radius, radius, fillPaint);

      int clipSave = c.save();
      previewClipPath.reset();
      previewClipPath.addRoundRect(previewRect, radius, radius, Path.Direction.CW);
      c.clipPath(previewClipPath);

      int bw = previewBitmap.getWidth();
      int bh = previewBitmap.getHeight();
      float bmpRatio = (float) bw / (float) bh;
      float dstRatio = cardW / cardH;
      if (bmpRatio > dstRatio) {
        int cropW = Math.round(bh * dstRatio);
        int left = (bw - cropW) / 2;
        bitmapSrcRect.set(left, 0, left + cropW, bh);
      } else {
        int cropH = Math.round(bw / dstRatio);
        int top = (bh - cropH) / 2;
        bitmapSrcRect.set(0, top, bw, top + cropH);
      }
      bitmapPaint.setAlpha(Math.round(255f * alpha));
      c.drawBitmap(previewBitmap, bitmapSrcRect, previewRect, bitmapPaint);

      float labelBarH = Screen.dp(24f);
      fillPaint.setColor(ColorUtils.alphaColor(alpha, 0x99000000));
      c.drawRect(previewRect.left, previewRect.bottom - labelBarH, previewRect.right, previewRect.bottom, fillPaint);

      previewTimePaint.setColor(ColorUtils.alphaColor(alpha, Color.WHITE));
      Paint.FontMetrics fm = previewTimePaint.getFontMetrics();
      float textBaseline = previewRect.bottom - labelBarH * 0.5f - (fm.ascent + fm.descent) * 0.5f;
      c.drawText(previewTimeLabel, cx, textBaseline, previewTimePaint);

      c.restoreToCount(clipSave);

      strokePaint.setColor(ColorUtils.alphaColor(alpha, 0x55ffffff));
      c.drawRoundRect(previewRect, radius, radius, strokePaint);

      c.restoreToCount(saveCount);
    } else {
      // Fall back to a compact timestamp pill when no cached frame is available yet.
      float textW = previewTimePaint.measureText(previewTimeLabel);
      float pillW = textW + Screen.dp(22f);
      float pillH = Screen.dp(28f);
      float cx = Math.max(marginH + pillW * 0.5f, Math.min(width - marginH - pillW * 0.5f, previewAnchorX));
      float topY = bottomY - pillH;

      int saveCount = c.save();
      c.scale(scale, scale, cx, bottomY);

      previewRect.set(cx - pillW * 0.5f, topY, cx + pillW * 0.5f, bottomY);
      fillPaint.setColor(ColorUtils.alphaColor(alpha, 0xcc000000));
      c.drawRoundRect(previewRect, pillH * 0.5f, pillH * 0.5f, fillPaint);

      strokePaint.setColor(ColorUtils.alphaColor(alpha, 0x38ffffff));
      c.drawRoundRect(previewRect, pillH * 0.5f, pillH * 0.5f, strokePaint);

      previewTimePaint.setColor(ColorUtils.alphaColor(alpha, Color.WHITE));
      Paint.FontMetrics fm = previewTimePaint.getFontMetrics();
      float textBaseline = topY + pillH * 0.5f - (fm.ascent + fm.descent) * 0.5f;
      c.drawText(previewTimeLabel, cx, textBaseline, previewTimePaint);

      c.restoreToCount(saveCount);
    }
  }

  private void drawSpeedPill (Canvas c, int width, float alpha) {
    float textWidth = speedTextPaint.measureText(speedLabel);
    float arrowSize = Screen.dp(6.5f);
    float arrowGap = Screen.dp(1.5f);
    float arrowsWidth = arrowSize * 2f + arrowGap;
    float innerGap = Screen.dp(6f);
    float padH = Screen.dp(14f);
    float pillHeight = Screen.dp(32f);
    float pillWidth = padH * 2f + textWidth + innerGap + arrowsWidth;

    float cx = width * 0.5f;
    float top = Math.max(topInsetOffset, Screen.getStatusBarHeight()) + Screen.dp(14f);
    float cy = top + pillHeight * 0.5f;

    float scale = 0.92f + 0.08f * alpha;
    int saveCount = c.save();
    c.scale(scale, scale, cx, cy);

    pillRect.set(cx - pillWidth * 0.5f, top, cx + pillWidth * 0.5f, top + pillHeight);
    fillPaint.setColor(ColorUtils.alphaColor(alpha, 0xb8000000));
    c.drawRoundRect(pillRect, pillHeight * 0.5f, pillHeight * 0.5f, fillPaint);

    speedTextPaint.setColor(ColorUtils.alphaColor(alpha, Color.WHITE));
    Paint.FontMetrics fm = speedTextPaint.getFontMetrics();
    float textBaseline = cy - (fm.ascent + fm.descent) * 0.5f;
    float textLeft = pillRect.left + padH;
    c.drawText(speedLabel, textLeft, textBaseline, speedTextPaint);

    long elapsed = (SystemClock.uptimeMillis() - speedStartTime) % 900L;
    float phase = elapsed / 900f;
    float firstPulse = 0.45f + 0.55f * (float) Math.sin(phase * Math.PI);
    float secondPulse = 0.45f + 0.55f * (float) Math.sin(((phase + 0.35f) % 1f) * Math.PI);

    float arrowStartX = textLeft + textWidth + innerGap;
    drawTriangle(c, arrowStartX, cy, arrowSize, true, alpha * firstPulse);
    drawTriangle(c, arrowStartX + arrowSize + arrowGap, cy, arrowSize, true, alpha * secondPulse);

    c.restoreToCount(saveCount);
  }

  private void drawSeekOverlay (Canvas c, int width, int height, float alpha) {
    float sideWidth = width * 0.44f;
    float arcDepth = Math.min(width * 0.12f, Screen.dp(64f));

    clipPath.reset();
    if (seekForward) {
      float edgeX = width - sideWidth;
      clipPath.moveTo(width, 0);
      clipPath.lineTo(edgeX + arcDepth, 0);
      clipPath.quadTo(edgeX - arcDepth, height * 0.5f, edgeX + arcDepth, height);
      clipPath.lineTo(width, height);
      clipPath.close();
    } else {
      float edgeX = sideWidth;
      clipPath.moveTo(0, 0);
      clipPath.lineTo(edgeX - arcDepth, 0);
      clipPath.quadTo(edgeX + arcDepth, height * 0.5f, edgeX - arcDepth, height);
      clipPath.lineTo(0, height);
      clipPath.close();
    }

    int saveCount = c.save();
    c.clipPath(clipPath);

    fillPaint.setColor(ColorUtils.alphaColor(alpha, 0x42000000));
    c.drawRect(0, 0, width, height, fillPaint);

    float rippleProgress = seekRippleAnimator.getFactor();
    if (rippleProgress > 0f && rippleProgress < 1f) {
      float maxRadius = Math.max(sideWidth, height * 0.38f);
      float radius = Screen.dp(24f) + maxRadius * rippleProgress;
      float rippleAlpha = alpha * (1f - rippleProgress) * 0.30f;
      fillPaint.setColor(ColorUtils.alphaColor(rippleAlpha, Color.WHITE));
      c.drawCircle(seekTouchX, seekTouchY, radius, fillPaint);
    }

    float centerX = seekForward ? width - sideWidth * 0.52f : sideWidth * 0.52f;
    float centerY = height * 0.5f;

    float arrowSize = Screen.dp(10f);
    float arrowGap = Screen.dp(3f);
    float totalArrowsWidth = arrowSize * 3f + arrowGap * 2f;
    float startX = centerX - totalArrowsWidth * 0.5f;
    float arrowY = centerY - Screen.dp(12f);

    for (int i = 0; i < 3; i++) {
      int order = seekForward ? i : (2 - i);
      float local = Math.max(0f, Math.min(1f, rippleProgress * 1.6f - order * 0.22f));
      float pulse = 0.45f + 0.55f * (float) Math.sin(local * Math.PI);
      float ax = startX + i * (arrowSize + arrowGap);
      drawTriangle(c, ax, arrowY, arrowSize, seekForward, alpha * pulse);
    }

    float textBounce = 1f + 0.14f * (float) Math.sin(Math.min(1f, rippleProgress * 1.5f) * Math.PI);
    int textSave = c.save();
    c.scale(textBounce, textBounce, centerX, centerY + Screen.dp(20f));
    seekTextPaint.setColor(ColorUtils.alphaColor(alpha, Color.WHITE));
    Paint.FontMetrics fm = seekTextPaint.getFontMetrics();
    float textY = centerY + Screen.dp(20f) - (fm.ascent + fm.descent) * 0.5f;
    c.drawText(seekLabel, centerX, textY, seekTextPaint);
    c.restoreToCount(textSave);

    c.restoreToCount(saveCount);
  }

  private void drawTriangle (Canvas c, float leftX, float centerY, float size, boolean pointRight, float alpha) {
    float halfH = size * 0.58f;
    arrowPath.reset();
    if (pointRight) {
      arrowPath.moveTo(leftX, centerY - halfH);
      arrowPath.lineTo(leftX + size, centerY);
      arrowPath.lineTo(leftX, centerY + halfH);
    } else {
      arrowPath.moveTo(leftX + size, centerY - halfH);
      arrowPath.lineTo(leftX, centerY);
      arrowPath.lineTo(leftX + size, centerY + halfH);
    }
    arrowPath.close();
    arrowPaint.setColor(ColorUtils.alphaColor(alpha, Color.WHITE));
    c.drawPath(arrowPath, arrowPaint);
  }
}
