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

import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ChecksSdkIntAtLeast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.media3.common.C;
import androidx.media3.common.Effect;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.DecoderCounters;
import androidx.media3.exoplayer.DecoderReuseEvaluation;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer;
import androidx.media3.exoplayer.source.ClippingMediaSource;
import androidx.media3.exoplayer.source.MediaSource;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.mediaview.crop.CropEffectFactory;
import org.thunderdog.challegram.mediaview.crop.CropState;
import org.thunderdog.challegram.mediaview.crop.CroppedLayout;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.telegram.CallManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibDataSource;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import tgx.player.OriginalVideoFailures;
import tgx.player.SoftwareVideo;
import tgx.player.SoftwareVideos;
import tgx.player.SystemVideoFormatSupport;
import tgx.player.VideoDecoderChoice;
import tgx.player.VideoDecoderOption;
import tgx.player.VideoDecoderOptions;
import tgx.player.VideoDecoderSelector;
import tgx.player.VideoDecoders;
import tgx.player.VideoFailure;
import tgx.player.VideoFailureReason;
import tgx.player.VideoFrameMonitor;
import tgx.player.VideoFrameSample;
import tgx.td.data.HlsVideo;

public class VideoPlayerView implements Player.Listener, CallManager.CurrentCallListener, Runnable {
  private final Context context;
  private final Handler seekHandler;
  // private final TrackSelector selector;
  // private final LoadControl loadControl;
  private @Nullable ExoPlayer player;
  private String appliedEffectsId;
  private TextureView renderView;
  private CroppedLayout croppedLayout;
  private View targetView;

  private boolean noProgressUpdates;
  private boolean isLooping, forceLooping;

  private final ViewGroup parentView;
  private final int addIndex;
  private final boolean enableCropping;

  public interface ErrorHandler {
    void onError (@NonNull PlaybackException exception, @Nullable MediaItem item);
  }

  private final ErrorHandler errorHandler;

  private static final class Failure {
    private final PlaybackException error;
    private final @Nullable MediaItem item;
    private boolean isAwaited;

    private Failure (PlaybackException error, @Nullable MediaItem item) {
      this.error = error;
      this.item = item;
    }
  }

  // Shown again by its controls until another video is set
  private @Nullable Failure failure;

  public VideoPlayerView (Context context, ViewGroup parentView, int addIndex, boolean enableCropping, ErrorHandler onError) {
    this.context = context;
    this.parentView = parentView;
    this.addIndex = addIndex;
    this.seekHandler = new Handler(Looper.getMainLooper(), msg -> {
      updateTimes();
      return false;
    });
    this.enableCropping = !APPLY_CROP_EFFECTS && enableCropping;
    this.errorHandler = onError;
  }

  public void prepareTextureView () {
    if (renderView == null) {
      this.renderView = new TextureView(context);
      this.renderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    if (enableCropping) {
      if (croppedLayout == null) {
        croppedLayout = new CroppedLayout(context);
        croppedLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        croppedLayout.addView(renderView);
        croppedLayout.setTag(this);
      }
      targetView = croppedLayout;
    } else {
      targetView = renderView;
    }
  }

  public View getTargetView () {
    return targetView;
  }

  public void forceLooping (boolean force) {
    this.forceLooping = force;
  }

  private void setLooping (boolean isLooping) {
    this.isLooping = isLooping;
  }

  public void setNoProgressUpdates (boolean noProgressUpdates) {
    this.noProgressUpdates = noProgressUpdates;
  }

  // ExoPlayer stuff

  private @Nullable MediaItem currentItem;

  private static final OriginalVideoFailures originalFailures = new OriginalVideoFailures();

  // HLS of the original that plays, while it may still give way to it
  private @Nullable HlsVideo alternativesOfOriginal;
  private boolean hasOriginalFailed;

  private final VideoDecoderSelector decoderSelector = new VideoDecoderSelector();
  private @Nullable MediaItem failedDecodersItem;
  private boolean hasFailedDecodersOfHls;

  private @Nullable String videoDecoderName;
  private @Nullable Format videoFormat;
  private boolean hasRenderedFrame;
  // Of software or of a failure, once per video
  private boolean hasWarned;
  private boolean awaitsDecoders;

  private static final long FRAMES_CHECK_MS = 1_000L;
  // With FRAMES_CHECK_MS less than the longest step of VideoFrameMonitor
  private static final long FRAMES_RETRY_MS = 1_000L;
  private final VideoFrameMonitor frameMonitor = new VideoFrameMonitor();
  private long framesCheckTimeMs;

  private @Nullable VideoDecoderOption chosenDecoder;
  private @Nullable String chosenMimeType;
  private @Nullable VideoFailure chosenDecoderFailure;

  public @Nullable String getVideoDecoderName () {
    return videoDecoderName;
  }

  public List<VideoDecoderOption> getVideoDecoders () {
    if (videoFormat == null) {
      return Collections.emptyList();
    }
    return VideoDecoderOptions.findVideoDecoders(
      videoFormat,
      decoderSelector,
      new SystemVideoFormatSupport(context),
      videoDecoderName
    );
  }

  public void chooseVideoDecoder (VideoDecoderOption decoder) {
    if (player != null && currentItem != null && videoFormat != null) {
      chosenDecoderFailure = null;
      setChosenDecoder(decoder);
      chosenMimeType = videoFormat.sampleMimeType;
      restartVideo();
    }
  }

  private void setChosenDecoder (@Nullable VideoDecoderOption decoder) {
    chosenDecoder = decoder;
    chosenMimeType = null;
    decoderSelector.setChosenDecoder(
      decoder != null && !decoder.isExtension ? decoder.name : null
    );
  }

  private int getVideoExtensionMode () {
    if (chosenDecoder == null) {
      return U.getExtensionMode(preferVideoExtensions);
    }
    return chosenDecoder.isExtension ?
      DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER :
      DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF;
  }

  private void restartVideo () {
    MediaItem mediaItem = currentItem;
    long positionMs = player.getCurrentPosition();
    // A new player, as the old one may still report its errors
    releasePlayer();
    currentItem = null;
    setVideo(mediaItem, hasOriginalFailed);
    if (player != null) {
      player.seekTo(positionMs);
    }
  }

  public void checkSoftwareVideo () {
    showChosenDecoderFailure();
    checkSoftwareVideo(player);
    if (player != null) {
      checkVideoTracks(player.getCurrentTracks());
    }
  }

  private boolean isChosenDecoder (@Nullable String decoderName) {
    return chosenDecoder != null && chosenDecoder.name.equals(decoderName);
  }

  private void checkSoftwareVideo (ExoPlayer decodingPlayer) {
    // A software decoder that fails too gives way to the alert of the failure
    if (decodingPlayer != player || callback == null || currentItem == null || awaitsDecoders ||
      hasWarned || !hasRenderedFrame || currentItem.isGifType() || videoDecoderName == null ||
      videoFormat == null || isChosenDecoder(videoDecoderName)) {
      return;
    }
    SoftwareVideo softwareVideo = SoftwareVideos.findSoftwareVideo(
      videoDecoderName,
      videoFormat,
      decoderSelector,
      new SystemVideoFormatSupport(context)
    );
    if (softwareVideo != null && callback.onSoftwareVideo(softwareVideo)) {
      hasWarned = true;
    }
  }

  @Override
  public void onTracksChanged (@NonNull Tracks tracks) {
    checkVideoTracks(tracks);
  }

  private void checkVideoTracks (Tracks tracks) {
    // ExoPlayer plays the sound alone, without an error
    if (callback == null || currentItem == null || currentItem.isGifType() || hasWarned ||
      !tracks.containsType(C.TRACK_TYPE_VIDEO) ||
      tracks.isTypeSupported(C.TRACK_TYPE_VIDEO, true) || replaceFailedOriginal(null)) {
      return;
    }
    for (Tracks.Group group : tracks.getGroups()) {
      if (group.getType() == C.TRACK_TYPE_VIDEO) {
        warnOfFailure(new VideoFailure(
          VideoFailureReason.NO_DECODER,
          group.getTrackFormat(0),
          null,
          null,
          Collections.emptyList(),
          null,
          null
        ));
        break;
      }
    }
  }

  private void warnOfFailure (VideoFailure failure) {
    if (callback.onVideoFailure(failure)) {
      hasWarned = true;
    }
  }

  private void showChosenDecoderFailure () {
    // Once the default decoder shows a frame, so that it isn't offered and the menu has closed
    VideoFailure failure = chosenDecoderFailure;
    if (failure == null || callback == null || !hasRenderedFrame || videoDecoderName == null) {
      return;
    }
    List<VideoDecoderOption> otherDecoders = new ArrayList<>();
    for (VideoDecoderOption decoder : VideoDecoderOptions.findVideoDecoders(
      failure.format,
      decoderSelector,
      new SystemVideoFormatSupport(context),
      videoDecoderName
    )) {
      if (!decoder.name.equals(videoDecoderName)) {
        otherDecoders.add(decoder);
      }
    }
    if (callback.onVideoFailure(new VideoFailure(
      failure.reason,
      failure.format,
      failure.decoderName,
      failure.decoder,
      otherDecoders,
      null,
      failure.error
    ))) {
      chosenDecoderFailure = null;
      hasWarned = true;
    }
  }

  private void checkVideoFrames () {
    long timeMs = SystemClock.elapsedRealtime();
    if (timeMs - framesCheckTimeMs < FRAMES_CHECK_MS) {
      return;
    }
    framesCheckTimeMs = timeMs;
    VideoFrameSample sample = createFrameSample(timeMs);
    if (sample == null) {
      frameMonitor.reset();
      return;
    }
    VideoFailureReason reason = frameMonitor.add(sample);
    if (reason != null) {
      checkFailedDecoder(reason, sample);
      if (!hasWarned) {
        // E.g. Picture-in-Picture, which hides the warning
        framesCheckTimeMs = timeMs + FRAMES_RETRY_MS;
      }
    }
  }

  private @Nullable VideoFrameSample createFrameSample (long timeMs) {
    boolean isShown = renderView.isAvailable() &&
      UI.getContext(context).getActivityState() == UI.State.RESUMED;
    if (!isShown || callback == null || currentItem == null || currentItem.isGifType() ||
      hasWarned || awaitsDecoders || videoDecoderName == null || videoFormat == null ||
      isChosenDecoder(videoDecoderName) ||
      decoderSelector.findDecoder(videoDecoderName, videoFormat) == null) {
      return null;
    }
    DecoderCounters counters = player.getVideoDecoderCounters();
    if (counters == null) {
      return null;
    }
    counters.ensureUpdated();
    long positionMs = player.getCurrentPosition();
    long bufferedPositionMs = player.getBufferedPosition();
    long durationMs = player.getDuration();
    return new VideoFrameSample(
      timeMs,
      positionMs,
      durationMs != C.TIME_UNSET ? durationMs : 0L,
      bufferedPositionMs - positionMs,
      durationMs != C.TIME_UNSET && bufferedPositionMs >= durationMs,
      player.isPlaying(),
      player.getPlaybackState() == Player.STATE_BUFFERING && player.getPlayWhenReady(),
      videoDecoderName,
      Math.max(videoFormat.frameRate, 0f),
      counters.queuedInputBufferCount,
      counters.renderedOutputBufferCount,
      counters.skippedOutputBufferCount,
      counters.droppedBufferCount,
      counters.droppedInputBufferCount
    );
  }

  private void checkFailedDecoder (VideoFailureReason reason, VideoFrameSample sample) {
    List<VideoDecoderOption> otherDecoders = new ArrayList<>();
    VideoDecoderOption current = null;
    for (VideoDecoderOption decoder : getVideoDecoders()) {
      if (decoder.name.equals(videoDecoderName)) {
        current = decoder;
      } else if (decoder.isExtension && decoder.claimsFormat) {
        // Ours, as another decoder of the system may fail too
        otherDecoders.add(0, decoder);
      } else {
        otherDecoders.add(decoder);
      }
    }
    // A decoder that says it's too slow for the video drops frames as it should
    boolean isExpected = reason == VideoFailureReason.DROPS_FRAMES &&
      current != null && !current.claimsFormat;
    if (!otherDecoders.isEmpty() && !isExpected) {
      warnOfFailure(new VideoFailure(
        reason,
        videoFormat,
        videoDecoderName,
        current,
        otherDecoders,
        "rendered " + sample.rendered + ", dropped " + sample.dropped +
          ", skipped " + sample.skipped + ", queued " + sample.queued,
        null
      ));
    }
  }

  private static boolean hasFailedInHardware (HlsVideo hlsVideo) {
    return originalFailures.isRemembered(hlsVideo.video.video.remote.uniqueId);
  }

  private static boolean canReplaceOriginal (MediaItem mediaItem, HlsVideo hlsVideo) {
    boolean isConnectedOrUpdating = mediaItem.tdlib().isConnectedOrUpdating();
    return VideoDecoders.areVideoDecodersQueried() &&
      hlsVideo.canReplaceOriginal(VideoDecoders.getVideoDecoderSupport(), isConnectedOrUpdating);
  }

  private boolean replaceFailedOriginal (@Nullable PlaybackException error) {
    MediaItem mediaItem = currentItem;
    HlsVideo hlsVideo = alternativesOfOriginal;
    if (player == null || mediaItem == null || hlsVideo == null) {
      return false;
    }
    alternativesOfOriginal = null;
    String uniqueId = hlsVideo.video.video.remote.uniqueId;
    if (!hasOriginalFailed) {
      hasOriginalFailed = true;
      if (error != null) {
        originalFailures.addDecoderError(uniqueId, error.errorCode);
      } else {
        originalFailures.addSoftwareDecoder(uniqueId);
      }
    }
    if (!canReplaceOriginal(mediaItem, hlsVideo)) {
      return false;
    }
    Log.w(
      Log.TAG_VIDEO,
      "Unable to play the original video in hardware, playing its alternatives, remembered: %b",
      error,
      originalFailures.isRemembered(uniqueId)
    );
    restartVideo();
    return true;
  }

  private void replaceOriginalIfSoftware (
    ExoPlayer decodingPlayer,
    HlsVideo hlsVideo,
    String decoderName
  ) {
    // Events of a released player may still come
    // ExoPlayer starts a software decoder when the hardware one fails to start or is missing
    if (decodingPlayer == player && hlsVideo == alternativesOfOriginal &&
      !isChosenDecoder(decoderName) && VideoDecoders.isSoftwareVideoDecoder(decoderName)) {
      replaceFailedOriginal(null);
    }
  }

  private void releasePlayer () {
    // It may report a failure to release its surface at once
    player.removeListener(this);
    player.setVideoTextureView(null);
    Views.removeFromParent(targetView);
    player.release();
    player = null;
    needPrepareOnSurface = false;
    awaitsDecoders = false;
    resetVideoDecoder();
  }

  private void resetVideoDecoder () {
    videoDecoderName = null;
    videoFormat = null;
    hasRenderedFrame = false;
    frameMonitor.reset();
  }

  public void setVideo (@Nullable MediaItem mediaItem) {
    failure = null;
    if (mediaItem != currentItem) {
      hasWarned = false;
      chosenDecoderFailure = null;
      setChosenDecoder(null);
      hasRetriedAudio = false;
      hasRetriedVideo = false;
      preferAudioExtensions = Config.PREFER_AUDIO_EXTENSIONS;
      preferVideoExtensions = Config.PREFER_VIDEO_EXTENSIONS;
    }
    setVideo(mediaItem, false);
  }

  private void setVideo (@Nullable MediaItem mediaItem, boolean hasOriginalFailed) {
    if (!Config.VIDEO_PLAYER_AVAILABLE) {
      if (mediaItem != null && mediaItem.isLoaded()) {
        U.openFile(UI.getContext(context).navigation().getCurrentStackItem(), mediaItem.getSourceVideo());
      }
      return;
    }
    prepareTextureView();
    setMuted(mediaItem != null && mediaItem.needMute());
    setLooping(forceLooping || (mediaItem != null && (mediaItem.isSecret() || mediaItem.isGifType())));
    setNoProgressUpdates(mediaItem != null && mediaItem.isSecret());
    if (mediaItem != null) {
      TdlibManager.instance().calls().addCurrentCallListener(this);
    } else {
      TdlibManager.instance().calls().removeCurrentCallListener(this);
    }
    if (this.currentItem == mediaItem) {
      return;
    }
    this.currentItem = mediaItem;
    this.alternativesOfOriginal = null;
    this.hasOriginalFailed = hasOriginalFailed;
    if (isDetached) {
      return;
    }
    if (mediaItem == null) {
      if (player != null) {
        releasePlayer();
      }
      setLongStreamingAlertHandler(false);
      setPlaying(false);
      return;
    }

    // String path;
    MediaSource source;
    boolean isHls = false;

    boolean forcePlay = false;

    switch (mediaItem.getType()) {
      case MediaItem.TYPE_VIDEO:
      case MediaItem.TYPE_GIF: {
        HlsVideo hlsVideo = mediaItem.getHslVideo();
        TdApi.File targetFile = mediaItem.getTargetFile();
        boolean allowsHls = hlsVideo != null && hlsVideo.hasSupportedCodecs() &&
          !Settings.instance().getNewSetting(Settings.SETTING_FLAG_FORCE_DISABLE_HLS_VIDEO);
        boolean isOriginalLocal =
          TD.isFileLoaded(targetFile) || targetFile.local.isDownloadingActive;
        if (allowsHls && (!isOriginalLocal ||
          ((hasOriginalFailed || hasFailedInHardware(hlsVideo)) &&
            canReplaceOriginal(mediaItem, hlsVideo)))) {
          source = U.newMediaSource(mediaItem.tdlib().id(), hlsVideo);
          isHls = true;
        } else {
          long durationMs = mediaItem.getVideoDuration(false, TimeUnit.MILLISECONDS);
          source = U.newMediaSource(mediaItem.tdlib().id(), targetFile, TdlibFilesManager.PRIORITY_STREAMING_VIDEO, TdlibDataSource.Flag.OPTIMIZE_CHUNKS, durationMs);
          alternativesOfOriginal = allowsHls ? hlsVideo : null;
        }
        forcePlay = mediaItem.getType() == MediaItem.TYPE_GIF;
        break;
      }
      case MediaItem.TYPE_GALLERY_VIDEO: {
        String path = mediaItem.getSourceGalleryFile().getFilePath();
        source = U.newMediaSource(new File(path));
        break;
      }
      default: {
        setVideo(null);
        return;
      }
    }

    if (failedDecodersItem != mediaItem || hasFailedDecodersOfHls != isHls) {
      failedDecodersItem = mediaItem;
      hasFailedDecodersOfHls = isHls;
      decoderSelector.clear();
    }

    if (player == null) {
      this.player = U.newExoPlayer(
        context,
        U.getExtensionMode(preferAudioExtensions),
        getVideoExtensionMode(),
        decoderSelector
      );
      this.player.addListener(this);
      checkMuted();
      this.player.setVideoTextureView(renderView);
      if (chosenMimeType != null) {
        // HLS may have the video in other codecs, whose hardware decoders would come first
        this.player.setTrackSelectionParameters(
          this.player.getTrackSelectionParameters()
            .buildUpon()
            .setPreferredVideoMimeType(chosenMimeType)
            .build()
        );
      }

      // FIXME: Must not be just a timeout alert.
      //        It should be shown once a significant part of file is downloaded and
      //        estimated remaining download time (when can be determined) is over 2 seconds.
      //        Uncomment line below once implemented properly.
      // setLongStreamingAlertHandler(true);
      ExoPlayer listenedPlayer = this.player;
      this.player.addAnalyticsListener(new AnalyticsListener() {
        @Override
        public void onRenderedFirstFrame (@NonNull EventTime eventTime, @NonNull Object output, long renderTimeMs) {
          setLongStreamingAlertHandler(false);
          if (listenedPlayer == player) {
            hasRenderedFrame = true;
            showChosenDecoderFailure();
            checkSoftwareVideo(listenedPlayer);
          }
        }

        @Override
        public void onVideoDecoderInitialized (
          @NonNull EventTime eventTime,
          @NonNull String decoderName,
          long initializedTimestampMs,
          long initializationDurationMs
        ) {
          if (listenedPlayer == player) {
            videoDecoderName = decoderName;
          }
          HlsVideo hlsVideo = alternativesOfOriginal;
          if (hlsVideo == null) {
            checkSoftwareVideo(listenedPlayer);
            return;
          }
          if (VideoDecoders.areVideoDecodersQueried()) {
            replaceOriginalIfSoftware(listenedPlayer, hlsVideo, decoderName);
            checkSoftwareVideo(listenedPlayer);
          } else {
            awaitsDecoders = listenedPlayer == player;
            VideoDecoders.whenVideoDecodersQueried(() -> UI.post(() -> {
              replaceOriginalIfSoftware(listenedPlayer, hlsVideo, decoderName);
              if (listenedPlayer == player) {
                awaitsDecoders = false;
              }
              checkSoftwareVideo(listenedPlayer);
            }));
          }
        }

        @Override
        public void onVideoInputFormatChanged (
          @NonNull EventTime eventTime,
          @NonNull Format format,
          @Nullable DecoderReuseEvaluation decoderReuseEvaluation
        ) {
          if (listenedPlayer == player) {
            videoFormat = VideoDecoderChoice.withVp9CodecsForSystem(format);
            checkSoftwareVideo(listenedPlayer);
          }
        }

        @Override
        public void onVideoCodecError (
          @NonNull EventTime eventTime,
          @NonNull Exception videoCodecError
        ) {
          if (listenedPlayer == player &&
            videoCodecError instanceof MediaCodecRenderer.DecoderInitializationException) {
            MediaCodecInfo decoder =
              ((MediaCodecRenderer.DecoderInitializationException) videoCodecError).codecInfo;
            if (decoder != null) {
              decoderSelector.addStartFailure(decoder, videoCodecError);
            }
          }
        }
      });

      this.player.setPlayWhenReady(isPlaying && !playNeeded);
      if (targetView.getParent() == null) {
        this.parentView.addView(targetView, addIndex);
      }
    }
    if (enableCropping) {
      croppedLayout.setCropState(mediaItem.getCropState());
    } else if (APPLY_CROP_EFFECTS) {
      CropState cropState = mediaItem.getCropState();
      applyEffects(player, cropState, false);
      this.appliedEffectsId = makeEffectsId(cropState);
    }
    this.originalSource = source;
    this.trimStartUs = this.trimEndUs = -1;
    if (mediaItem.needTrim()) {
      setTrim(mediaItem.getTrimStartUs(), mediaItem.getTrimEndUs());
    } else {
      setDataSource(source);
    }
    if (seekToSavedPosition) {
      seekToSavedPosition = false;
      player.seekTo(savedPosition);
    }
    if (forcePlay) {
      setPlaying(true);
    }
  }

  private final static int LONG_STREAMING_PRELOAD_DURATION = 5 * 1000;
  private CancellableRunnable longStreamingAlertRunnable;
  private AlertDialog pendingLsAlert;

  private void setLongStreamingAlertHandler (boolean state) {
    if (state) {
      if (longStreamingAlertRunnable == null) {
        longStreamingAlertRunnable = new CancellableRunnable() {
          @Override
          public void act () {
            if (UI.getContext(context).currentTdlib().isConnected()) { // we don't want to show this without internet connection
              showLongStreamingAlert();
            }
          }
        };

        UI.post(longStreamingAlertRunnable, LONG_STREAMING_PRELOAD_DURATION);
      }
    } else if (longStreamingAlertRunnable != null) {
      if (pendingLsAlert != null) {
        pendingLsAlert.dismiss();
      }

      longStreamingAlertRunnable.cancel();
      longStreamingAlertRunnable = null;
      pendingLsAlert = null;
    }
  }

  private void showLongStreamingAlert () {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.Warning));
    b.setMessage(Lang.getString(R.string.LongStreamingPreloadAlert));
    b.setPositiveButton(Lang.getString(R.string.LongStreamingPreloadAlertClose), (dialog, which) -> {
      pendingLsAlert = null;
      dialog.dismiss();
    });
    b.setOnCancelListener(dialog -> {
      pendingLsAlert = null;
    });
    pendingLsAlert = UI.getContext(context).showAlert(b);
  }

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private static String makeEffectsId (@Nullable CropState cropState) {
    if (cropState == null) {
      return null;
    }
    List<String> ids = new ArrayList<>();
    if (CropEffectFactory.needCropRegionEffect(cropState)) {
      ids.add("crop_" +
        cropState.getLeft() + ":" +
        cropState.getTop() + ":" +
        cropState.getRight() + ":" +
        cropState.getBottom() + ":"
      );
    }
    if (CropEffectFactory.needScaleAndRotateEffect(cropState, 0)) {
      ids.add("scaleRotate_" + cropState.getRotateBy() + "_" + cropState.getFlags());
    }
    if (ids.isEmpty()) {
      return null;
    }
    return TextUtils.join(",", ids);
  }

  // FIXME[exoplayer]: There are at least two render bugs in media3 that might go away with future versions.
  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.LOLLIPOP)
  public static final boolean APPLY_CROP_EFFECTS = false; // Config.MODERN_VIDEO_TRANSCODING_ENABLED

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private static void applyEffects (@NonNull ExoPlayer player, @Nullable CropState cropState, boolean needEmpty) {
    List<Effect> effects = new ArrayList<>();
    if (cropState != null) {
      if (CropEffectFactory.needCropRegionEffect(cropState)) {
        effects.add(CropEffectFactory.createCropRegionEffect(cropState, true));
      }
      if (CropEffectFactory.needScaleAndRotateEffect(cropState, 0)) {
        effects.add(CropEffectFactory.createScaleAndRotateEffect(cropState, 0));
      }
    }
    if (needEmpty || !effects.isEmpty()) {
      player.setVideoEffects(effects);
    }
  }

  public void checkCrop () {
    if (currentItem != null) {
      CropState cropState = currentItem.getCropState();
      if (enableCropping) {
        croppedLayout.setCropState(cropState);
      } else if (APPLY_CROP_EFFECTS && !isDetached) {
        String newId = makeEffectsId(cropState);
        if (player != null && !StringUtils.equalsOrBothEmpty(this.appliedEffectsId, newId)) {
          applyEffects(player, cropState, true);
          player.prepare();
          this.appliedEffectsId = newId;
          requestLayout();
        }
      }
    }
  }

  public boolean checkTrim () {
    if (currentItem != null && !isDetached) {
      if (currentItem.needTrim()) {
        return setTrim(currentItem.getTrimStartUs(), currentItem.getTrimEndUs());
      } else {
        return setTrim(-1, -1);
      }
    }
    return false;
  }

  private MediaSource originalSource;
  private long trimStartUs = -1, trimEndUs = -1;
  private MediaSource mediaSource;
  private boolean needPrepareOnSurface;

  public boolean setTrim (long trimStartUs, long trimEndUs) {
    if (this.trimStartUs != trimStartUs || this.trimEndUs != trimEndUs) {
      this.trimStartUs = trimStartUs;
      this.trimEndUs = trimEndUs;
      if (trimStartUs != -1 && trimEndUs != -1) {
        setDataSource(new ClippingMediaSource(originalSource, trimStartUs, trimEndUs));
      } else {
        setDataSource(originalSource);
      }
      return true;
    }
    return false;
  }

  private void setDataSource (MediaSource mediaSource) {
    if (player != null && this.mediaSource != mediaSource) {
      this.mediaSource = mediaSource;
      player.setMediaSource(mediaSource);
      player.setRepeatMode(isLooping ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
      prepareWithSurface();
    }
  }

  private void prepareWithSurface () {
    if (renderView.isAvailable()) {
      player.prepare();
    } else {
      needPrepareOnSurface = true;
    }
  }

  @Override
  public void onSurfaceSizeChanged (int width, int height) {
    if (needPrepareOnSurface && player != null && width > 0 && height > 0) {
      needPrepareOnSurface = false;
      player.prepare();
    }
  }

  @Override
  public void onVideoSizeChanged (@NonNull VideoSize videoSize) {
    if (player == null || currentItem == null || videoSize.width == 0 || videoSize.height == 0)
      return;
    if (enableCropping) {
      croppedLayout.setSourceDimensions(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees);
    }
    if (currentItem.setDimensions(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees)) {
      requestLayout();
    }
  }

  private void reset () {
    setPlaying(false);
    if (player != null) {
      player.seekTo(0);
    }
    updateTimes();
    // asdf
  }

  private boolean destroyed;

  public void destroy () {
    destroyed = true;
    setVideo(null);
  }

  // instance state

  private boolean isDetached;
  private MediaItem detachedItem;
  private boolean hasDetachedOriginalFailed;
  private long savedPosition;
  private boolean seekToSavedPosition;

  public void attach () {
    if (isDetached) {
      isDetached = false;
      seekToSavedPosition = detachedItem != null;
      setVideo(detachedItem, hasDetachedOriginalFailed);
      detachedItem = null;
    }
  }

  public void detach () {
    if (!isDetached) {
      detachedItem = currentItem;
      hasDetachedOriginalFailed = hasOriginalFailed;
      savedPosition = lastPosition;
      if (player != null) {
        player.setPlayWhenReady(false);
      }
      setPlaying(false);
      setVideo(null, false);
      isDetached = true;
    }
  }

  // ExoPlayer listener

  @Override
  public void onPlaybackStateChanged (@Player.State int playbackState) {
    if (callback != null) {
      if (playbackState == Player.STATE_READY) {
        callback.onPlayReady();
      }

      callback.onBufferingStateChanged(playbackState == Player.STATE_BUFFERING);
    }

    if (playbackState == Player.STATE_ENDED) {
      if (isLooping && player != null) {
        player.seekTo(0);
      } else {
        reset();
      }
    }
  }

  private boolean hasRetriedAudio, hasRetriedVideo;
  private boolean preferAudioExtensions = Config.PREFER_AUDIO_EXTENSIONS;
  private boolean preferVideoExtensions = Config.PREFER_VIDEO_EXTENSIONS;

  private boolean switchExtensions (PlaybackException error) {
    if (player == null || !U.isRenderError(error)) {
      return false;
    }
    int rendererIndex = ((ExoPlaybackException) error).rendererIndex;
    if (player.getRendererType(rendererIndex) == C.TRACK_TYPE_VIDEO) {
      if (hasRetriedVideo) {
        return false;
      }
      hasRetriedVideo = true;
      // E.g. a decoder taken by another app doesn't say that the next one is better
      if (isVideoDecoderError(error)) {
        preferVideoExtensions = !preferVideoExtensions;
      }
    } else {
      if (hasRetriedAudio) {
        return false;
      }
      hasRetriedAudio = true;
      preferAudioExtensions = !preferAudioExtensions;
    }
    return true;
  }

  private static boolean isVideoDecoderError (PlaybackException error) {
    if (!U.isRenderError(error)) {
      return false;
    }
    Format format = ((ExoPlaybackException) error).rendererFormat;
    return format != null && MimeTypes.isVideo(format.sampleMimeType) &&
      error.errorCode >= PlaybackException.ERROR_CODE_DECODER_INIT_FAILED &&
      error.errorCode <= PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED;
  }

  private boolean playByNextDecoder (PlaybackException error) {
    // ExoPlayer falls back only from decoders that fail to start
    MediaCodecInfo decoder = getFailedDecoder(error);
    if (player == null || decoder == null || !decoderSelector.leaveOut(decoder, error)) {
      return false;
    }
    Log.w(Log.TAG_VIDEO, "Video decoder %s failed, playing by the next one", error, decoder.name);
    resetVideoDecoder();
    player.prepare();
    return true;
  }

  private static @Nullable MediaCodecInfo getFailedDecoder (PlaybackException error) {
    return error.getCause() instanceof MediaCodecDecoderException ?
      ((MediaCodecDecoderException) error.getCause()).codecInfo : null;
  }

  @Override
  public void onPlayerError (@NonNull PlaybackException error) {
    if (chosenDecoder != null && player != null && currentItem != null &&
      isVideoDecoderError(error)) {
      Log.w(Log.TAG_VIDEO, "Chosen video decoder %s failed", error, chosenDecoder.name);
      VideoDecoderOption failed = chosenDecoder;
      Format format = VideoDecoderChoice.withVp9CodecsForSystem(
        ((ExoPlaybackException) error).rendererFormat
      );
      MediaCodecInfo decoder = getFailedDecoder(error);
      if (decoder != null) {
        decoderSelector.leaveOut(decoder, error);
      } else if (failed.isExtension) {
        decoderSelector.addDecodingFailure(failed.name, error);
      }
      setChosenDecoder(null);
      restartVideo();
      chosenDecoderFailure = new VideoFailure(
        VideoFailureReason.CHOSEN_FAILED,
        format,
        failed.name,
        failed,
        Collections.emptyList(),
        null,
        error
      );
      return;
    }
    if (alternativesOfOriginal != null && isVideoDecoderError(error) &&
      replaceFailedOriginal(error)) {
      return;
    }
    if (isVideoDecoderError(error) && playByNextDecoder(error)) {
      return;
    }
    if (switchExtensions(error)) {
      Log.w(
        Log.TAG_VIDEO,
        "Unable to play video, but trying to retry, preferExtensions audio:%b video:%b",
        error,
        preferAudioExtensions,
        preferVideoExtensions
      );
      restartVideo();
    } else {
      Log.e(Log.TAG_VIDEO, "Unable to play video", error);
      Failure failure = new Failure(error, currentItem);
      setVideo(null);
      this.failure = failure;
      showFailure(failure);
      if (callback != null) {
        callback.onPlayError();
      }
    }
  }

  private void showFailure (Failure failure) {
    if (VideoDecoders.areVideoDecodersQueried()) {
      errorHandler.onError(failure.error, failure.item);
    } else if (!failure.isAwaited) {
      failure.isAwaited = true;
      VideoDecoders.whenVideoDecodersQueried(() -> UI.post(() -> {
        failure.isAwaited = false;
        if (this.failure == failure) {
          errorHandler.onError(failure.error, failure.item);
        }
      }));
    }
  }

  public interface Callback {
    void onPlayReady ();
    void onPlayPause (boolean isPlaying);
    void onPlayProgress (long totalDuration, long now);
    default void onBufferingStateChanged (boolean isBuffering) {}
    default void onPlayError() {}
    default boolean onSoftwareVideo (SoftwareVideo softwareVideo) {
      return false;
    }
    default boolean onVideoFailure (VideoFailure failure) {
      return false;
    }
  }

  private Callback callback;

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  private static final int SEEK_UPDATE_MS = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? 24 : 42;
  private long lastPosition;

  private void updateTimes () {
    if (callback != null && player != null && player.getDuration() != C.TIME_UNSET) {
      lastPosition = player.getCurrentPosition();
      callback.onPlayProgress(player.getDuration(), lastPosition);
    }
    if (player != null) {
      showChosenDecoderFailure();
      checkVideoFrames();
    }
    if (isPlaying && !playNeeded && !noProgressUpdates) {
      seekHandler.sendMessageDelayed(Message.obtain(seekHandler, 0, this), SEEK_UPDATE_MS);
    }
  }

  private boolean isPlaying;

  @Override
  public void run () {

  }

  private void setPlaying (boolean isPlaying) {
    if (!isPlaying) {
      playNeeded = false;
    }
    if (this.isPlaying != isPlaying) {
      this.isPlaying = isPlaying;
      if (isPlaying) {
        updateTimes();
      } else {
        seekHandler.removeMessages(0);
      }
      if (player != null) {
        player.setPlayWhenReady(isPlaying);
      }
      if (callback != null) {
        callback.onPlayPause(isPlaying);
      }
      UI.getContext(context).setScreenFlagEnabled(BaseActivity.SCREEN_FLAG_PLAYING_REGULAR_VIDEO, isPlaying);
    }
  }

  public void requestLayout () {
    if (targetView != null) {
      targetView.requestLayout();
    }
  }

  public boolean isPlaying () {
    return isPlaying;
  }

  private boolean hasFailed () {
    return !isPlaying && currentItem == null && failure != null;
  }

  public boolean showFailureAgain () {
    if (!hasFailed()) {
      return false;
    }
    showFailure(failure);
    return true;
  }

  public void playPause () {
    // Nothing plays after a failure
    if (!hasFailed()) {
      setPlaying(!isPlaying);
    }
  }

  private boolean isMuted;

  public void setMuted (boolean isMuted) {
    if (this.isMuted != isMuted) {
      this.isMuted = isMuted;
      checkMuted();
    }
  }

  @Override
  public void onCurrentCallChanged (Tdlib tdlib, @Nullable final TdApi.Call call) {
    setForcelyMuted(call != null);
  }

  private boolean forcelyMuted;

  private void setForcelyMuted (boolean muted) {
    if (this.forcelyMuted != muted) {
      this.forcelyMuted = muted;
      checkMuted();
    }
  }

  private void checkMuted () {
    boolean muted = isMuted || forcelyMuted;
    if (player != null) {
      player.setVolume(muted ? 0f : 1f);
    }
  }

  private boolean playNeeded;

  public void pauseIfPlaying () {
    playNeeded = isPlaying && player != null;
    if (playNeeded) {
      player.setPlayWhenReady(false);
    }
  }

  public void setSeekProgress (float progress) {
    if (player != null) {
      player.seekTo((long) ((double) player.getDuration() * (double) progress));
      // player.setPlayWhenReady(false);
      updateTimes();
    }
  }

  public void resumeIfNeeded (float progress) {
    if (player != null) {
      player.seekTo((long) ((double) player.getDuration() * (double) progress));
      if (playNeeded) {
        playNeeded = false;
        player.setPlayWhenReady(true);
      }
      updateTimes();
    }
  }
}
