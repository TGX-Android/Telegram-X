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
 * File created on 02/10/2015 at 22:12
 */
package org.thunderdog.challegram.core;

import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.os.CancellationSignal;
import androidx.fragment.app.FragmentManager;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.AppContext;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import tgx.flavor.FrameworkFingerprint;

public class BiometricAuthentication {
  public static final boolean ONLY_FINGERPRINT = Build.VERSION.SDK_INT < Build.VERSION_CODES.R;

  public interface Callback {
    void onAuthenticated (boolean strong);
    void onAuthenticationError (CharSequence message, boolean isFatal);
  }

  public interface Authenticator {
    void authenticate ();
    void cancel ();
  }

  private static @Nullable BiometricManager getManager () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      return BiometricManager.from(AppContext.get());
    } else {
      return null;
    }
  }

  @Retention(RetentionPolicy.SOURCE)
  @IntDef(value = {
    Availability.UNAVAILABLE,
    Availability.STRONG,
    Availability.WEAK
  }, flag = true)
  public @interface Availability {
    int
      UNAVAILABLE = 0,
      STRONG = 1,
      WEAK = 1 << 1;

    @Availability int MASK = STRONG | WEAK;
  }

  private static boolean isAvailable (int availability, boolean onlyEnrolled) {
    switch (FrameworkFingerprint.canAuthenticate(availability)) {
      case BiometricManager.BIOMETRIC_SUCCESS:
        return true;
      case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
        return !onlyEnrolled;
    }
    return false;
  }

  public static boolean isStrongAvailable (boolean onlyEnrolled) {
    BiometricManager biometricManager = getManager();
    return biometricManager != null &&
      isAvailable(biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG), onlyEnrolled);
  }

  @Availability
  public static int getAvailability (boolean onlyEnrolled) {
    BiometricManager biometricManager = getManager();
    if (biometricManager != null) {
      boolean strongAvailability = isAvailable(biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG), onlyEnrolled);
      boolean weakAvailability = isAvailable(biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK), onlyEnrolled);
      return
        BitwiseUtils.optional(Availability.STRONG, strongAvailability) |
        BitwiseUtils.optional(Availability.WEAK, weakAvailability);
    }
    return Availability.UNAVAILABLE;
  }

  public static boolean isAvailable () {
    return BitwiseUtils.hasFlag(getAvailability(false), Availability.MASK);
  }

  public static boolean isMissingEnrolledData (boolean strong) {
    @Availability int availability = getAvailability(true);
    return !BitwiseUtils.hasFlag(availability, strong ? Availability.STRONG : Availability.MASK);
  }

  private static class BiometricsCallback extends BiometricPrompt.AuthenticationCallback {
    private final Callback callback;
    private final boolean strong;
    private final CancellationSignal signal;
    private final Runnable onComplete;

    public BiometricsCallback (
      Callback callback,
      boolean strong,
      CancellationSignal signal,
      Runnable onComplete
    ) {
      this.callback = callback;
      this.strong = strong;
      this.signal = signal;
      this.onComplete = onComplete;
    }

    @Override
    public final void onAuthenticationError (int errorCode, @NonNull CharSequence errString) {
      if (!signal.isCanceled()) {
        CharSequence message = StringUtils.isEmpty(errString) ? "Error " + errorCode : errString;
        callback.onAuthenticationError(message, true);
      }
      onComplete.run();
    }

    @Override
    public final void onAuthenticationSucceeded (@NonNull BiometricPrompt.AuthenticationResult result) {
      if (signal.isCanceled()) {
        onComplete.run();
        return;
      }
      int authenticationType = result.getAuthenticationType();
      switch (authenticationType) {
        case BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL:
        case BiometricPrompt.AUTHENTICATION_RESULT_TYPE_UNKNOWN:
          callback.onAuthenticationError("Use biometrics instead of lock screen credentials.", true);
          break;
        case BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC:
          callback.onAuthenticated(strong);
          break;
        default:
          throw new UnsupportedOperationException(Integer.toString(authenticationType));
      }
      onComplete.run();
    }

    @Override
    public final void onAuthenticationFailed () {
      if (!signal.isCanceled()) {
        callback.onAuthenticationError("Try again.", false);
      }
    }
  }

  private static Authenticator newPromptAuthenticator (
    BaseActivity context,
    CharSequence title,
    CharSequence negativeButtonText,
    boolean strong,
    Callback callback,
    CancellationSignal signal,
    Runnable onComplete
  ) {
    BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
      .setConfirmationRequired(false)
      .setAllowedAuthenticators(strong ?
        BiometricManager.Authenticators.BIOMETRIC_STRONG :
        BiometricManager.Authenticators.BIOMETRIC_WEAK
      )
      .setTitle(title)
      .setNegativeButtonText(negativeButtonText)
      .build();
    return new Authenticator() {
      private @Nullable BiometricPrompt prompt;

      @Override
      public void authenticate () {
        prompt = new BiometricPrompt(
          context,
          new BiometricsCallback(callback, strong, signal, onComplete)
        );
        try {
          prompt.authenticate(info);
        } catch (IllegalStateException ignored) {
          // androidx.biometric 1.4.0: the new fragment closed itself on an earlier prompt's event
        }
      }

      @Override
      public void cancel () {
        if (prompt != null) {
          prompt.cancelAuthentication();
        }
      }
    };
  }

  private static CancellationSignal pendingSignal;
  // androidx.biometric gives an answer to whichever prompt of the activity is there when it comes
  private static @Nullable Object unansweredPrompt;
  private static @Nullable CancellableRunnable afterAnswer;
  private static long lastTimestamp;

  private static long delayAfterPrevious () {
    if (lastTimestamp == 0) {
      return 0;
    }
    return Math.max(0L, 600L - (SystemClock.uptimeMillis() - lastTimestamp));
  }

  private static void startAfterAnswer () {
    unansweredPrompt = null;
    CancellableRunnable act = afterAnswer;
    afterAnswer = null;
    if (act != null) {
      UI.post(act, delayAfterPrevious());
    }
  }

  public static CancellationSignal authenticate (
    BaseActivity context,
    CharSequence title,
    CharSequence negativeButtonText,
    boolean strong,
    Callback callback
  ) {
    // A delayed start of the previous prompt, e.g. of another activity, would run after it's gone
    if (pendingSignal != null) {
      pendingSignal.cancel();
    }
    CancellationSignal signal = new CancellationSignal();
    Object token = new Object();
    Runnable onComplete = () -> {
      lastTimestamp = SystemClock.uptimeMillis();
      if (pendingSignal == signal) {
        pendingSignal = null;
      }
      if (unansweredPrompt == token) {
        startAfterAnswer();
      }
    };
    Authenticator fingerprintAuthenticator =
      FrameworkFingerprint.authenticator(strong, callback, onComplete);
    Authenticator authenticator = fingerprintAuthenticator != null ?
      fingerprintAuthenticator :
      newPromptAuthenticator(
        context, title, negativeButtonText, strong, callback, signal, onComplete
      );
    pendingSignal = signal;
    CancellableRunnable act = new CancellableRunnable() {
      @Override
      public void act () {
        FragmentManager fragmentManager = context.getSupportFragmentManager();
        boolean isPromptOfActivity = fingerprintAuthenticator == null;
        // androidx.biometric starts no prompt after onSaveInstanceState, so no answer would come
        boolean isStateSaved = isPromptOfActivity && fragmentManager.isStateSaved();
        if (context.isFinishing() || fragmentManager.isDestroyed() || isStateSaved) {
          if (pendingSignal == signal) {
            pendingSignal = null;
          }
          return;
        }
        if (isPromptOfActivity && unansweredPrompt != null) {
          afterAnswer = this;
          // The answer may never come, e.g. when the activity of that prompt is gone
          UI.post(() -> {
            if (afterAnswer == this) {
              startAfterAnswer();
            }
          }, 1000L);
          return;
        }
        long delay = delayAfterPrevious();
        if (delay > 0) {
          UI.post(this, delay);
          return;
        }
        if (isPromptOfActivity) {
          unansweredPrompt = token;
        }
        lastTimestamp = SystemClock.uptimeMillis();
        authenticator.authenticate();
      }
    };
    signal.setOnCancelListener(() -> {
      // The framework's fingerprint lets go of its callback on cancel, so it ends the prompt here
      lastTimestamp = SystemClock.uptimeMillis();
      authenticator.cancel();
      act.cancel();
      if (afterAnswer == act) {
        afterAnswer = null;
      }
      if (pendingSignal == signal) {
        pendingSignal = null;
      }
    });

    // Never in onResume, before the fragment transactions pending from onStart run
    UI.post(act, delayAfterPrevious());
    return signal;
  }
}
