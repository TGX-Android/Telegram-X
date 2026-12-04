package org.thunderdog.challegram.data;

import android.os.Build;
import android.util.SparseIntArray;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.ArrayUtils;
import me.vkryl.core.CurrencyUtils;
import me.vkryl.core.StringUtils;
import tgx.td.ChatId;
import tgx.td.MediaType;
import tgx.td.Td;

public class ContentPreview {
  public static final Emoji
    EMOJI_PHOTO = new Emoji("\uD83D\uDDBC", R.drawable.baseline_camera_alt_16); // "\uD83D\uDCF7"
  public static final Emoji EMOJI_VIDEO = new Emoji("\uD83C\uDFA5", R.drawable.baseline_videocam_16); // "\uD83D\uDCF9"
  public static final Emoji EMOJI_ROUND_VIDEO = new Emoji("\uD83D\uDCF9", R.drawable.deproko_baseline_msg_video_16);
  public static final Emoji EMOJI_SECRET_PHOTO = new Emoji("\uD83D\uDD25", R.drawable.deproko_baseline_whatshot_16);
  public static final Emoji EMOJI_SECRET_VIDEO = new Emoji("\uD83D\uDD25", R.drawable.deproko_baseline_whatshot_16);
  public static final Emoji EMOJI_SECRET_VOICE_NOTE = new Emoji("\uD83D\uDD25", R.drawable.deproko_baseline_whatshot_16);
  public static final Emoji EMOJI_SECRET_VIDEO_NOTE = new Emoji("\uD83D\uDD25", R.drawable.deproko_baseline_whatshot_16);
  public static final Emoji EMOJI_LINK = new Emoji("\uD83D\uDD17", R.drawable.baseline_link_16);
  public static final Emoji EMOJI_GAME = new Emoji("\uD83C\uDFAE", R.drawable.baseline_videogame_asset_16);
  public static final Emoji EMOJI_GROUP = new Emoji("\uD83D\uDC65", R.drawable.baseline_group_16);
  public static final Emoji EMOJI_VIDEO_CHAT = new Emoji("\uD83D\uDC65", R.drawable.baseline_group_add_16);
  public static final Emoji EMOJI_LIVE_STREAM = new Emoji("\uD83D\uDCE2", R.drawable.baseline_mic_16);
  public static final Emoji EMOJI_GIFT = new Emoji("\uD83C\uDF81", R.drawable.baseline_redeem_16);
  public static final Emoji EMOJI_STARS = new Emoji("\u2B50", R.drawable.baseline_premium_star_16);
  public static final Emoji EMOJI_BOOST = new Emoji("\u26A1", R.drawable.baseline_bolt_16);
  public static final Emoji EMOJI_THEME = new Emoji("\uD83C\uDFA8", R.drawable.baseline_palette_16);
  public static final Emoji EMOJI_GROUP_INVITE = new Emoji("\uD83D\uDC65", R.drawable.baseline_group_add_16);
  public static final Emoji EMOJI_CHANNEL = new Emoji("\uD83D\uDCE2", R.drawable.baseline_bullhorn_16); // "\uD83D\uDCE3"
  public static final Emoji EMOJI_FILE = new Emoji("\uD83D\uDCCE", R.drawable.baseline_insert_drive_file_16);
  public static final Emoji EMOJI_AUDIO = new Emoji("\uD83C\uDFB5", R.drawable.baseline_music_note_16);
  public static final Emoji EMOJI_CONTACT = new Emoji("\uD83D\uDC64", R.drawable.baseline_person_16);
  public static final Emoji EMOJI_POLL = new Emoji("\uD83D\uDCCA", R.drawable.baseline_poll_16);
  public static final Emoji EMOJI_WIDGET =
    new Emoji(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? "\uD83E\uDDE9" : "\uD83D\uDD0C",
      R.drawable.baseline_extension_16);
  public static final Emoji EMOJI_POLL_OPTION = new Emoji("\uD83D\uDCCA", R.drawable.baseline_ballot_16);
  public static final Emoji EMOJI_QUIZ = new Emoji("\u2753", R.drawable.baseline_help_16);
  public static final Emoji EMOJI_PAID_PHOTO = new Emoji("\u2B50", R.drawable.baseline_premium_star_16); // ⭐
  public static final Emoji EMOJI_PAID_VIDEO = new Emoji("\u2B50", R.drawable.baseline_premium_star_16);
  public static final Emoji EMOJI_PAID_MEDIA = new Emoji("\u2B50", R.drawable.baseline_premium_star_16);
  public static final Emoji EMOJI_DIRECT_MESSAGES = new Emoji("\uD83D\uDCAC", R.drawable.baseline_chat_bubble_16);
  public static final Emoji EMOJI_PAID_DIRECT_MESSAGES = new Emoji("\uD83D\uDCB8", R.drawable.baseline_premium_star_16);
  public static final Emoji EMOJI_VOICE = new Emoji("\uD83C\uDFA4", R.drawable.baseline_mic_16);
  public static final Emoji EMOJI_GIF = new Emoji("\uD83D\uDC7E", R.drawable.deproko_baseline_gif_filled_16);
  public static final Emoji EMOJI_LOCATION = new Emoji("\uD83D\uDCCC", R.drawable.baseline_gps_fixed_16);
  public static final Emoji EMOJI_INVOICE = new Emoji("\uD83D\uDCB8", R.drawable.baseline_receipt_16);
  public static final Emoji EMOJI_USER_JOINED = new Emoji("\uD83C\uDF89", R.drawable.baseline_party_popper_16);
  public static final Emoji EMOJI_SCREENSHOT = new Emoji("\uD83D\uDCF8", R.drawable.round_warning_16);
  public static final Emoji EMOJI_PIN = new Emoji("\uD83D\uDCCC", R.drawable.deproko_baseline_pin_16);
  public static final Emoji EMOJI_ALBUM_MEDIA = new Emoji("\uD83D\uDDBC", R.drawable.baseline_collections_16);
  public static final Emoji EMOJI_ALBUM_PHOTOS = new Emoji("\uD83D\uDDBC", R.drawable.baseline_collections_16);
  public static final Emoji EMOJI_ALBUM_AUDIO = new Emoji("\uD83C\uDFB5", R.drawable.ivanliana_baseline_audio_collections_16);
  public static final Emoji EMOJI_ALBUM_FILES = new Emoji("\uD83D\uDCCE", R.drawable.ivanliana_baseline_file_collections_16);
  public static final Emoji EMOJI_ALBUM_VIDEOS = new Emoji("\uD83C\uDFA5", R.drawable.ivanliana_baseline_video_collections_16);
  public static final Emoji EMOJI_FORWARD = new Emoji("\u21A9", R.drawable.baseline_share_arrow_16);
  public static final Emoji EMOJI_ABACUS = new Emoji("\uD83E\uDDEE", R.drawable.baseline_bar_chart_24);
  public static final Emoji EMOJI_DART = new Emoji("\uD83C\uDFAF", R.drawable.baseline_gps_fixed_16);
  public static final Emoji EMOJI_DICE = new Emoji("\uD83C\uDFB2", R.drawable.baseline_casino_16);
  public static final Emoji EMOJI_DICE_1 = new Emoji("\uD83C\uDFB2", R.drawable.belledeboheme_baseline_dice_1_16);
  public static final Emoji EMOJI_DICE_2 = new Emoji("\uD83C\uDFB2", R.drawable.belledeboheme_baseline_dice_2_16);
  public static final Emoji EMOJI_DICE_3 = new Emoji("\uD83C\uDFB2", R.drawable.belledeboheme_baseline_dice_3_16);
  public static final Emoji EMOJI_DICE_4 = new Emoji("\uD83C\uDFB2", R.drawable.belledeboheme_baseline_dice_4_16);
  public static final Emoji EMOJI_DICE_5 = new Emoji("\uD83C\uDFB2", R.drawable.belledeboheme_baseline_dice_5_16);
  public static final Emoji EMOJI_DICE_6 = new Emoji("\uD83C\uDFB2", R.drawable.belledeboheme_baseline_dice_6_16);
  public static final Emoji EMOJI_CALL = new Emoji("\uD83D\uDCDE", R.drawable.baseline_call_16);
  public static final Emoji EMOJI_TIMER = new Emoji("\u23F2", R.drawable.baseline_timer_16);
  public static final Emoji EMOJI_TIMER_OFF = new Emoji("\u23F2", R.drawable.baseline_timer_off_16);
  public static final Emoji EMOJI_CALL_END = new Emoji("\uD83D\uDCDE", R.drawable.baseline_call_end_16);
  public static final Emoji EMOJI_CALL_MISSED = new Emoji("\u260E", R.drawable.baseline_call_missed_18);
  public static final Emoji EMOJI_CALL_DECLINED = new Emoji("\u260E", R.drawable.baseline_call_received_18);
  public static final Emoji EMOJI_WARN = new Emoji("\u26A0", R.drawable.baseline_warning_18);
  public static final Emoji EMOJI_INFO = new Emoji("\u2139", R.drawable.baseline_info_18);
  public static final Emoji EMOJI_ERROR = new Emoji("\u2139", R.drawable.baseline_error_18);
  public static final Emoji EMOJI_LOCK = new Emoji("\uD83D\uDD12", R.drawable.baseline_lock_16)
;
  private static final int ARG_NONE = 0;
  private static final int ARG_TRUE = 1;
  private static final int ARG_POLL_QUIZ = 1;
  private static final int ARG_CALL_DECLINED = -1;
  private static final int ARG_CALL_MISSED = -2;
  private static final int ARG_RECURRING_PAYMENT = -3;
  private static final long ADDITIONAL_MESSAGE_UI_LOAD_TIMEOUT_MS = -1; // Always async
  private static final long ADDITIONAL_MESSAGE_LOAD_TIMEOUT_MS = 0;
  public final @Nullable Emoji emoji, parentEmoji;
  public final @StringRes int placeholderText;
  public final @Nullable TdApi.FormattedText formattedText;
  public final boolean isTranslatable;
  public final boolean hideAuthor;
  public @Nullable TdApi.Message relatedMessage;
  private @Nullable MessageContentBuilder relatedMessageBuilder;
  private @Nullable ContentPreview originalPreview;

  public ContentPreview (ContentPreview copy, TdApi.FormattedText editedFormattedText) {
    this.emoji = copy.emoji;
    this.parentEmoji = copy.parentEmoji;
    this.placeholderText = copy.placeholderText;
    this.formattedText = editedFormattedText != null ? editedFormattedText : copy.formattedText;
    this.isTranslatable = copy.isTranslatable;
    this.hideAuthor = copy.hideAuthor;
    this.relatedMessage = copy.relatedMessage;
    this.relatedMessageBuilder = copy.relatedMessageBuilder;
    this.originalPreview = copy.originalPreview;
    this.refresher = copy.refresher;
    this.isMediaGroup = copy.isMediaGroup;
    this.album = copy.album;
  }

  public ContentPreview (@Nullable Emoji emoji, @StringRes int placeholderTextRes) {
    this(emoji, placeholderTextRes, (TdApi.FormattedText) null);
  }

  public ContentPreview (@Nullable Emoji emoji, @StringRes int placeholderTextRes, @Nullable String text) {
    this(emoji, placeholderTextRes, StringUtils.isEmpty(text) ? null : new TdApi.FormattedText(text, null), false);
  }

  public ContentPreview (@Nullable Emoji emoji, @StringRes int placeholderTextRes, @Nullable TdApi.FormattedText text) {
    this(emoji, placeholderTextRes, text, false);
  }

  public ContentPreview (@Nullable String text, boolean textTranslatable) {
    this(null, 0, text, textTranslatable);
  }

  public ContentPreview (@Nullable TdApi.FormattedText text, boolean textTranslatable) {
    this(null, 0, text, textTranslatable);
  }

  public ContentPreview (@Nullable Emoji emoji, @StringRes int placeholderTextRes, @Nullable TdApi.FormattedText text, boolean textTranslatable) {
    this(emoji, placeholderTextRes, text, textTranslatable, false, null);
  }

  public ContentPreview (@Nullable Emoji emoji, @StringRes int placeholderTextRes, @Nullable String text, boolean textTranslatable) {
    this(emoji, placeholderTextRes, StringUtils.isEmpty(text) ? null : new TdApi.FormattedText(text, null), textTranslatable, false, null);
  }

  public ContentPreview (@Nullable Emoji emoji, ContentPreview copy) {
    this(copy.emoji, copy.placeholderText, copy.formattedText, copy.isTranslatable, copy.hideAuthor, emoji);
  }

  public ContentPreview (@Nullable TdApi.FormattedText text, ContentPreview copy) {
    this(copy.emoji, copy.placeholderText, text != null ? text : copy.formattedText, copy.isTranslatable, copy.hideAuthor, copy.parentEmoji);
  }

  public ContentPreview (@Nullable Emoji emoji, int placeholderText, @Nullable TdApi.FormattedText formattedText, boolean isTranslatable, boolean hideAuthor, @Nullable Emoji parentEmoji) {
    this.emoji = emoji;
    this.placeholderText = placeholderText;
    this.formattedText = formattedText;
    this.isTranslatable = isTranslatable;
    this.hideAuthor = hideAuthor;
    this.parentEmoji = parentEmoji;
  }

  private interface MessageContentBuilder {
    ContentPreview runBuilder (TdApi.Message message);
  }

  public boolean belongsToRelatedMessage (long chatId, long[] messageIds) {
    return relatedMessage != null && relatedMessage.chatId == chatId && ArrayUtils.contains(messageIds, relatedMessage.id);
  }

  private ContentPreview setRelatedMessage (
    @NonNull TdApi.Message message,
    @NonNull MessageContentBuilder refresher,
    @NonNull ContentPreview originalPreview
  ) {
    this.relatedMessage = message;
    this.relatedMessageBuilder = refresher;
    this.originalPreview = originalPreview;
    return this;
  }

  public boolean updateRelatedMessage (long chatId, long messageId, TdApi.MessageContent content, RefreshCallback callback) {
    if (relatedMessage != null && relatedMessage.chatId == chatId && relatedMessage.id == messageId) {
      relatedMessage.content = content;
      if (callback != null) {
        ContentPreview newPreview;
        if (relatedMessageBuilder != null) {
          newPreview = relatedMessageBuilder.runBuilder(relatedMessage);
        } else {
          newPreview = null;
        }
        if (newPreview == null) {
          newPreview = originalPreview;
        }
        if (newPreview != null) {
          callback.onContentPreviewChanged(chatId, messageId, newPreview, this);
        } else {
          callback.onContentPreviewNotChanged(chatId, messageId, this);
        }
      }
      return true;
    }
    return false;
  }

  @NonNull
  public static ContentPreview getChatListPreview (Tdlib tdlib, long chatId, TdApi.Message message, boolean checkChatRestrictions) {
    return getContentPreview(tdlib, chatId, message, true, true, checkChatRestrictions);
  }

  @NonNull
  public static ContentPreview getNotificationPreview (Tdlib tdlib, long chatId, TdApi.Message message, boolean allowContent) {
    return getContentPreview(tdlib, chatId, message, allowContent, false, true);
  }

  private static long additionalMessageLoadTimeoutMs () {
    if (UI.inUiThread()) {
      return ADDITIONAL_MESSAGE_UI_LOAD_TIMEOUT_MS;
    } else {
      return ADDITIONAL_MESSAGE_LOAD_TIMEOUT_MS;
    }
  }

  @NonNull
  private static ContentPreview getContentPreview (Tdlib tdlib, long chatId, @Nullable TdApi.Message message, boolean allowContent, boolean isChatList, boolean checkChatRestrictions) {
    if (message == null) {
      return new ContentPreview(EMOJI_ERROR, 0, Lang.getString(R.string.DeletedMessage), false);
    }
    if (Settings.instance().needRestrictContent()) {
      String restrictionText = Lang.getRestrictionText(message.restrictionInfo);
      if (!StringUtils.isEmpty(restrictionText)) {
        return new ContentPreview(EMOJI_ERROR, 0, restrictionText, false);
      }
      if (checkChatRestrictions && chatId != 0) { // Otherwise lookup is handled by the caller
        // A restart of TDLib clears the chats while notifications are built on their own thread
        TdApi.Chat chat = isChatList ? tdlib.chatStrict(chatId) : tdlib.chat(chatId);
        restrictionText = Lang.getRestrictionText(tdlib.chatRestriction(chat));
        if (!StringUtils.isEmpty(restrictionText)) {
          return new ContentPreview(EMOJI_ERROR, 0, restrictionText, false);
        }
      }
    }
    @TdApi.MessageContent.Constructors int type = message.content.getConstructor();
    TdApi.FormattedText formattedText;
    if (allowContent) {
      formattedText = Td.textOrCaption(message.content);
      if (message.isOutgoing) {
        TdApi.FormattedText pendingText = tdlib.getPendingFormattedText(message.chatId, message.id);
        if (pendingText != null) {
          formattedText = pendingText;
        }
      }
    } else {
      formattedText = null;
    }
    String alternativeText = null;
    boolean alternativeTextTranslatable = false;
    long arg1 = ARG_NONE;
    long arg2 = ARG_NONE;
    switch (type) {
      case TdApi.MessageText.CONSTRUCTOR: {
        TdApi.MessageText messageText = (TdApi.MessageText) message.content;
        if (!Td.isEmpty(messageText.text) && messageText.text.entities != null) {
          boolean isUrl = false;
          for (TdApi.TextEntity entity : messageText.text.entities) {
            //noinspection SwitchIntDef
            switch (entity.type.getConstructor()) {
              case TdApi.TextEntityTypeTextUrl.CONSTRUCTOR:
              case TdApi.TextEntityTypeUrl.CONSTRUCTOR: {
                if (entity.offset == 0 && (
                  entity.length == messageText.text.text.length() ||
                  !Td.isTextUrl(entity.type) ||
                  !StringUtils.isEmptyOrInvisible(Td.substring(messageText.text.text, entity
                  )))
                ) {
                  isUrl = true;
                  break;
                }
                break;
              }
            }
          }
          if (isUrl) {
            arg1 = ARG_TRUE;
          }
        }
        break;
      }
      case TdApi.MessageRichMessage.CONSTRUCTOR: {
        TdApi.MessageRichMessage richMessage = (TdApi.MessageRichMessage) message.content;
        // TODO rich message text representation
        break;
      }
      case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
        TdApi.MessageAnimatedEmoji animatedEmoji = (TdApi.MessageAnimatedEmoji) message.content;
        alternativeText = animatedEmoji.emoji;
        break;
      }
      case TdApi.MessageDocument.CONSTRUCTOR:
        alternativeText = ((TdApi.MessageDocument) message.content).document.fileName;
        break;
      case TdApi.MessageAudio.CONSTRUCTOR:
        TdApi.Audio audio = ((TdApi.MessageAudio) message.content).audio;
        alternativeText = Lang.getString(R.string.ChatContentSong, TD.getTitle(audio), TD.getSubtitle(audio));
        alternativeTextTranslatable = !TD.hasTitle(audio) || !TD.hasSubtitle(audio);
        break;
      case TdApi.MessageContact.CONSTRUCTOR: {
        TdApi.Contact contact = ((TdApi.MessageContact) message.content).contact;
        String name = TD.getUserName(contact.firstName, contact.lastName);
        if (!StringUtils.isEmpty(name))
          alternativeText = name;
        break;
      }
      case TdApi.MessagePoll.CONSTRUCTOR: {
        if (allowContent) {
          formattedText = ((TdApi.MessagePoll) message.content).poll.question;
        }
        arg1 = ((TdApi.MessagePoll) message.content).poll.type.getConstructor() == TdApi.PollTypeRegular.CONSTRUCTOR ? ARG_NONE : ARG_POLL_QUIZ;
        break;
      }
      case TdApi.MessageDice.CONSTRUCTOR:
        alternativeText = ((TdApi.MessageDice) message.content).emoji;
        arg1 = ((TdApi.MessageDice) message.content).value;
        break;
      case TdApi.MessageCall.CONSTRUCTOR: {
        switch (((TdApi.MessageCall) message.content).discardReason.getConstructor()) {
          case TdApi.CallDiscardReasonDeclined.CONSTRUCTOR:
            arg1 = ARG_CALL_DECLINED;
            break;
          case TdApi.CallDiscardReasonMissed.CONSTRUCTOR:
            arg1 = ARG_CALL_MISSED;
            break;
          default:
            arg1 = ((TdApi.MessageCall) message.content).duration;
            break;
        }
        break;
      }
      case TdApi.MessageGame.CONSTRUCTOR:
        alternativeText = ((TdApi.MessageGame) message.content).game.title;
        break;
      case TdApi.MessageSticker.CONSTRUCTOR:
        TdApi.Sticker sticker = ((TdApi.MessageSticker) message.content).sticker;
        alternativeText = Td.isAnimated(sticker.format) ? "animated" + sticker.emoji : sticker.emoji;
        break;
      case TdApi.MessageInvoice.CONSTRUCTOR: {
        TdApi.MessageInvoice invoice = (TdApi.MessageInvoice) message.content;
        alternativeText = CurrencyUtils.buildAmount(invoice.currency, invoice.totalAmount);
        break;
      }
      case TdApi.MessagePhoto.CONSTRUCTOR:
        if (((TdApi.MessagePhoto) message.content).isSecret)
          return new ContentPreview(EMOJI_SECRET_PHOTO, R.string.SelfDestructPhoto, formattedText);
        break;
      case TdApi.MessageVideo.CONSTRUCTOR:
        if (((TdApi.MessageVideo) message.content).isSecret)
          return new ContentPreview(EMOJI_SECRET_VIDEO, R.string.SelfDestructVideo, formattedText);
        break;
      case TdApi.MessageVoiceNote.CONSTRUCTOR: {
        if (Td.selfDestructsImmediately(message.selfDestructType)) {
          return new ContentPreview(EMOJI_SECRET_VOICE_NOTE, R.string.SelfDestructVoiceNote, formattedText);
        }
        TdApi.MessageVoiceNote voiceNote = (TdApi.MessageVoiceNote) message.content;
        int duration = voiceNote.voiceNote.duration;
        if (duration > 0) {
          alternativeText = Lang.getString(R.string.ChatContentVoiceDuration, Lang.getString(R.string.ChatContentVoice), Strings.buildDuration(duration));
          alternativeTextTranslatable = true;
        }
        break;
      }
      case TdApi.MessageVideoNote.CONSTRUCTOR: {
        TdApi.MessageVideoNote videoNote = (TdApi.MessageVideoNote) message.content;
        if (videoNote.isSecret) {
          return new ContentPreview(EMOJI_SECRET_VIDEO_NOTE, R.string.SelfDestructVideoNote, formattedText);
        }
        int duration = videoNote.videoNote.duration;
        if (duration > 0) {
          alternativeText = Lang.getString(R.string.ChatContentVoiceDuration, Lang.getString(R.string.ChatContentRoundVideo), Strings.buildDuration(duration));
          alternativeTextTranslatable = true;
        }
        break;
      }
      case TdApi.MessageAnimation.CONSTRUCTOR:
        // alternativeText = ((TdApi.MessageAnimation) message.content).animation.fileName;
        break;
      case TdApi.MessageStory.CONSTRUCTOR: {
        TdApi.MessageStory story = (TdApi.MessageStory) message.content;
        arg1 = story.viaMention ? ARG_TRUE : ARG_NONE;
        break;
      }
      case TdApi.MessagePinMessage.CONSTRUCTOR: {
        long pinnedMessageId = ((TdApi.MessagePinMessage) message.content).messageId;
        TdApi.Message pinnedMessage;
        long loadTimeoutMs = additionalMessageLoadTimeoutMs();
        if (pinnedMessageId != 0 && loadTimeoutMs >= 0) {
          pinnedMessage = tdlib.getMessageLocally(
            message.chatId, pinnedMessageId, loadTimeoutMs
          );
        } else {
          pinnedMessage = null;
        }
        if (pinnedMessage != null) {
          return new ContentPreview(EMOJI_PIN, getContentPreview(tdlib, chatId, pinnedMessage, allowContent, isChatList, checkChatRestrictions));
        } else {
          return new ContentPreview(EMOJI_PIN, R.string.ChatContentPinned)
            .setRefresher((oldPreview, callback) -> tdlib.getMessage(chatId, pinnedMessageId, remotePinnedMessage -> {
            if (remotePinnedMessage != null) {
              MessageContentBuilder builder = new MessageContentBuilder() {
                @Override
                public ContentPreview runBuilder (TdApi.Message message) {
                  return new ContentPreview(EMOJI_PIN, getContentPreview(tdlib, chatId, message, allowContent, isChatList, checkChatRestrictions))
                    .setRelatedMessage(message, this, oldPreview);
                }
              };
              ContentPreview newPreview = builder.runBuilder(remotePinnedMessage);
              callback.onContentPreviewChanged(chatId, message.id, newPreview, oldPreview);
            } else {
              callback.onContentPreviewNotChanged(chatId, message.id, oldPreview);
            }
          }), false);
        }
      }
      case TdApi.MessageGameScore.CONSTRUCTOR: {
        TdApi.MessageGameScore score = (TdApi.MessageGameScore) message.content;
        long timeoutMs = additionalMessageLoadTimeoutMs();
        TdApi.Message gameMessage = timeoutMs >= 0 ?
          tdlib.getMessageLocally(
            message.chatId, score.gameMessageId,
            timeoutMs
          ) : null;
        String gameTitle = gameMessage != null && Td.isGame(gameMessage.content) ? TD.getGameName(((TdApi.MessageGame) gameMessage.content).game, false) : null;
        if (!StringUtils.isEmpty(gameTitle)) {
          return new ContentPreview(EMOJI_GAME, 0, Lang.plural(message.isOutgoing ? R.string.game_ActionYouScoredInGame : R.string.game_ActionScoredInGame, score.score, gameTitle), true);
        } else {
          return new ContentPreview(EMOJI_GAME, 0, Lang.plural(message.isOutgoing ? R.string.game_ActionYouScored : R.string.game_ActionScored, score.score), true)
            .setRefresher(gameMessage != null ? null :
              (oldPreview, callback) -> tdlib.getMessage(message.chatId, score.gameMessageId, remoteGameMessage -> {
              if (remoteGameMessage != null && Td.isGame(remoteGameMessage.content)) {
                String newGameTitle = TD.getGameName(((TdApi.MessageGame) remoteGameMessage.content).game, false);
                if (!StringUtils.isEmpty(newGameTitle)) {
                  MessageContentBuilder builder = new MessageContentBuilder() {
                    @Override
                    public ContentPreview runBuilder (TdApi.Message updatedMessage) {
                      if (!Td.isGame(updatedMessage.content)) {
                        return null;
                      }
                      String newGameTitle = TD.getGameName(((TdApi.MessageGame) updatedMessage.content).game, false);
                      return new ContentPreview(EMOJI_GAME, 0, Lang.plural(message.isOutgoing ? R.string.game_ActionYouScoredInGame : R.string.game_ActionScoredInGame, score.score, newGameTitle), true)
                        .setRelatedMessage(updatedMessage, this, oldPreview);
                    }
                  };
                  ContentPreview newContent = builder.runBuilder(remoteGameMessage);
                  callback.onContentPreviewChanged(message.chatId, message.id, newContent, oldPreview);
                  return;
                }
              }
              callback.onContentPreviewNotChanged(message.chatId, message.id, oldPreview);
          }), false);
        }
      }
      case TdApi.MessageProximityAlertTriggered.CONSTRUCTOR: {
        TdApi.MessageProximityAlertTriggered alert = (TdApi.MessageProximityAlertTriggered) message.content;
        if (tdlib.isSelfSender(alert.travelerId)) {
          return new ContentPreview(EMOJI_LOCATION, 0, Lang.plural(alert.distance >= 1000 ? R.string.ChatContentProximityYouKm : R.string.ChatContentProximityYouM, alert.distance >= 1000 ? alert.distance / 1000 : alert.distance, tdlib.senderName(alert.watcherId, true)), true);
        } else if (tdlib.isSelfSender(alert.watcherId)) {
          return new ContentPreview(EMOJI_LOCATION, 0, Lang.plural(alert.distance >= 1000 ? R.string.ChatContentProximityFromYouKm : R.string.ChatContentProximityFromYouM, alert.distance >= 1000 ? alert.distance / 1000 : alert.distance, tdlib.senderName(alert.travelerId, true)), true);
        } else {
          return new ContentPreview(EMOJI_LOCATION, 0, Lang.plural(alert.distance >= 1000 ? R.string.ChatContentProximityKm : R.string.ChatContentProximityM, alert.distance >= 1000 ? alert.distance / 1000 : alert.distance, tdlib.senderName(alert.travelerId, true), tdlib.senderName(alert.watcherId, true)), true);
        }
      }
      case TdApi.MessageVideoChatEnded.CONSTRUCTOR: {
        TdApi.MessageVideoChatEnded videoChatOrLiveStream = (TdApi.MessageVideoChatEnded) message.content;
        arg1 = videoChatOrLiveStream.duration;
        break;
      }
      case TdApi.MessageVideoChatScheduled.CONSTRUCTOR: {
        TdApi.MessageVideoChatScheduled event = (TdApi.MessageVideoChatScheduled) message.content;
        return new ContentPreview(EMOJI_CALL, 0, Lang.getString(message.isChannelPost ? R.string.LiveStreamScheduledOn : R.string.VideoChatScheduledFor, Lang.getMessageTimestamp(event.startDate, TimeUnit.SECONDS)), true);
      }
      case TdApi.MessageInviteVideoChatParticipants.CONSTRUCTOR: {
        TdApi.MessageInviteVideoChatParticipants info = (TdApi.MessageInviteVideoChatParticipants) message.content;
        if (message.isChannelPost) {
          if (info.userIds.length == 1) {
            long userId = info.userIds[0];
            if (tdlib.isSelfUserId(userId)) {
              return new ContentPreview(EMOJI_GROUP_INVITE, R.string.ChatContentLiveStreamInviteYou);
            } else {
              return new ContentPreview(EMOJI_GROUP_INVITE, 0, Lang.getString(message.isOutgoing ? R.string.ChatContentLiveStreamInvite_outgoing : R.string.ChatContentLiveStreamInvite, tdlib.cache().userName(userId)), true);
            }
          } else {
            return new ContentPreview(EMOJI_GROUP_INVITE, 0, Lang.plural(message.isOutgoing ? R.string.ChatContentLiveStreamInviteMulti_outgoing : R.string.ChatContentLiveStreamInviteMulti, info.userIds.length), true);
          }
        } else {
          if (info.userIds.length == 1) {
            long userId = info.userIds[0];
            if (tdlib.isSelfUserId(userId)) {
              return new ContentPreview(EMOJI_GROUP_INVITE, R.string.ChatContentVoiceChatInviteYou);
            } else {
              return new ContentPreview(EMOJI_GROUP_INVITE, 0, Lang.getString(message.isOutgoing ? R.string.ChatContentVoiceChatInvite_outgoing : R.string.ChatContentVoiceChatInvite, tdlib.cache().userName(userId)), true);
            }
          } else {
            return new ContentPreview(EMOJI_GROUP_INVITE, 0, Lang.plural(message.isOutgoing ? R.string.ChatContentVoiceChatInviteMulti_outgoing : R.string.ChatContentVoiceChatInviteMulti, info.userIds.length), true);
          }
        }
      }
      case TdApi.MessageChatAddMembers.CONSTRUCTOR: {
        TdApi.MessageChatAddMembers info = (TdApi.MessageChatAddMembers) message.content;
        if (info.memberUserIds.length == 1) {
          long userId = info.memberUserIds[0];
          if (userId == Td.getSenderUserId(message)) {
            if (ChatId.isSupergroup(message.chatId)) {
              return new ContentPreview(EMOJI_GROUP, message.isOutgoing ? R.string.ChatContentGroupJoinPublic_outgoing : R.string.ChatContentGroupJoinPublic);
            } else { // isReturned
              return new ContentPreview(EMOJI_GROUP, message.isOutgoing ? R.string.ChatContentGroupReturn_outgoing : R.string.ChatContentGroupReturn);
            }
          } else if (tdlib.isSelfUserId(userId)) {
            return new ContentPreview(EMOJI_GROUP, R.string.ChatContentGroupAddYou);
          } else {
            return new ContentPreview(EMOJI_GROUP, 0, Lang.getString(message.isOutgoing ? R.string.ChatContentGroupAdd_outgoing : R.string.ChatContentGroupAdd, tdlib.cache().userName(userId)), true);
          }
        } else {
          return new ContentPreview(EMOJI_GROUP, 0, Lang.plural(message.isOutgoing ? R.string.ChatContentGroupAddMembers_outgoing : R.string.ChatContentGroupAddMembers, info.memberUserIds.length), true);
        }
      }
      case TdApi.MessageChatDeleteMember.CONSTRUCTOR: {
        long userId = ((TdApi.MessageChatDeleteMember) message.content).userId;
        if (userId == Td.getSenderUserId(message)) {
          return new ContentPreview(EMOJI_GROUP, message.isOutgoing ? R.string.ChatContentGroupLeft_outgoing : R.string.ChatContentGroupLeft);
        } else if (tdlib.isSelfUserId(userId)) {
          return new ContentPreview(EMOJI_GROUP, R.string.ChatContentGroupKickYou);
        } else {
          return new ContentPreview(EMOJI_GROUP, 0, Lang.getString(message.isOutgoing ? R.string.ChatContentGroupKick_outgoing : R.string.ChatContentGroupKick, tdlib.cache().userFirstName(userId)), true);
        }
      }
      case TdApi.MessageChatChangeTitle.CONSTRUCTOR:
        alternativeText = ((TdApi.MessageChatChangeTitle) message.content).title;
        break;
      case TdApi.MessageChatSetMessageAutoDeleteTime.CONSTRUCTOR:
        arg1 = ((TdApi.MessageChatSetMessageAutoDeleteTime) message.content).messageAutoDeleteTime;
        break;
      case TdApi.MessageChatSetTheme.CONSTRUCTOR:
        alternativeText = Td.themeName(((TdApi.MessageChatSetTheme) message.content).theme);
        break;
      case TdApi.MessageGiftedPremium.CONSTRUCTOR: {
        // TODO: R.string.ChatContent*
        TdApi.MessageGiftedPremium giftedPremium = (TdApi.MessageGiftedPremium) message.content;
        CharSequence text;
        String amount = CurrencyUtils.buildAmount(giftedPremium.currency, giftedPremium.amount);
        boolean months = giftedPremium.monthCount != 0;
        int monthsOrDays = months ? giftedPremium.monthCount : giftedPremium.dayCount;
        if (giftedPremium.receiverUserId != 0) {
          if (message.chatId == ChatId.fromUserId(giftedPremium.receiverUserId)) {
            text = Lang.pluralBold(
              months ?
                R.string.YouGiftedPremium :
                R.string.YouGiftedPremiumDays,
              monthsOrDays,
              amount
            );
          } else {
            text = Lang.pluralBold(
              months ?
                R.string.YouGiftedPremiumTo :
                R.string.YouGiftedPremiumDaysTo,
              monthsOrDays,
              amount,
              tdlib.senderName(new TdApi.MessageSenderUser(giftedPremium.receiverUserId))
            );
          }
        } else if (giftedPremium.gifterUserId != 0) {
          text = Lang.pluralBold(
            months ?
              R.string.GiftedPremium :
              R.string.GiftedPremiumDays,
            monthsOrDays,
            tdlib.senderName(new TdApi.MessageSenderUser(giftedPremium.gifterUserId), true), amount
          );
        } else {
          text = Lang.pluralBold(
            months ?
              R.string.AnonymousGiftedPremium :
              R.string.AnonymousGiftedPremiumDays,
            monthsOrDays,
            amount
          );
        }
        TdApi.FormattedText formatted = TD.toFormattedText(text, false);
        return new ContentPreview(EMOJI_GIFT, 0, formatted, true);
      }
      case TdApi.MessagePremiumGiftCode.CONSTRUCTOR: {
        // TODO: R.string.ChatContent*
        TdApi.MessagePremiumGiftCode giftedPremium = (TdApi.MessagePremiumGiftCode) message.content;
        boolean months = giftedPremium.monthCount != 0;
        int monthsOrDays = months ? giftedPremium.monthCount : giftedPremium.dayCount;
        CharSequence text;
        if (message.isOutgoing) {
          text = Lang.pluralBold(months ? R.string.YouGiftedPremiumCode : R.string.YouGiftedPremiumCodeDays, monthsOrDays);
        } else if (giftedPremium.creatorId != null) {
          text = Lang.pluralBold(months ? R.string.GiftedPremiumCodeDays : R.string.GiftedPremiumCode, monthsOrDays, tdlib.senderName(giftedPremium.creatorId, true));
        } else {
          text = Lang.pluralBold(months ? R.string.AnonymousGiftedPremiumCodeDays : R.string.AnonymousGiftedPremiumCode, monthsOrDays);
        }
        TdApi.FormattedText formatted = TD.toFormattedText(text, false);
        return new ContentPreview(EMOJI_GIFT, 0, formatted, true);
      }
      case TdApi.MessageGiftedStars.CONSTRUCTOR: {
        // TODO: R.string.ChatContent*
        TdApi.MessageGiftedStars giftedStars = (TdApi.MessageGiftedStars) message.content;
        String amount = CurrencyUtils.buildAmount(giftedStars.currency, giftedStars.amount);
        CharSequence text;
        if (giftedStars.receiverUserId == 0 || tdlib.isSelfUserId(giftedStars.receiverUserId)) {
          text = Lang.pluralBold(
            R.string.YouReceivedXStars,
            giftedStars.starCount,
            amount
          );
        } else {
          text = Lang.pluralBold(
            R.string.ReceivedXStars,
            giftedStars.starCount,
            amount,
            tdlib.senderName(new TdApi.MessageSenderUser(giftedStars.receiverUserId))
          );
        }
        TdApi.FormattedText formatted = TD.toFormattedText(text, false);
        return new ContentPreview(EMOJI_STARS, 0, formatted, true);
      }
      case TdApi.MessageGiveaway.CONSTRUCTOR: {
        TdApi.MessageGiveaway giveaway = (TdApi.MessageGiveaway) message.content;
        String text;
        if (giveaway.winnerCount > 0) {
          text = Lang.getString(R.string.format_giveawayInfo,
            Lang.getString(R.string.Giveaway),
            Lang.plural(R.string.xFutureWinnersOn, giveaway.winnerCount, Lang.getDate(giveaway.parameters.winnersSelectionDate, TimeUnit.SECONDS))
          );
        } else {
          text = Lang.getString(R.string.Giveaway);
        }
        return new ContentPreview(EMOJI_GIFT, 0, text, true);
      }
      case TdApi.MessageGiveawayWinners.CONSTRUCTOR: {
        TdApi.MessageGiveawayWinners giveaway = (TdApi.MessageGiveawayWinners) message.content;
        String text;
        if (giveaway.winnerCount > 0) {
          text = Lang.getString(R.string.format_giveawayInfo,
            Lang.getString(R.string.Giveaway),
            Lang.plural(R.string.xPastWinnersOn, giveaway.winnerCount, Lang.getDate(giveaway.actualWinnersSelectionDate, TimeUnit.SECONDS))
          );
        } else {
          text = Lang.getString(R.string.Giveaway);
        }
        return new ContentPreview(EMOJI_GIFT, 0, text, true);
      }
      case TdApi.MessageGiveawayPrizeStars.CONSTRUCTOR: {
        TdApi.MessageGiveawayPrizeStars giveaway = (TdApi.MessageGiveawayPrizeStars) message.content;
        String text = Lang.plural(R.string.WonXStars, giveaway.starCount);
        return new ContentPreview(EMOJI_STARS, 0, text, true);
      }
      case TdApi.MessageGiveawayCompleted.CONSTRUCTOR: {
        TdApi.MessageGiveawayCompleted giveawayCompleted = (TdApi.MessageGiveawayCompleted) message.content;
        arg1 = giveawayCompleted.winnerCount;
        arg2 = giveawayCompleted.unclaimedPrizeCount;
        break;
      }
      case TdApi.MessageChatBoost.CONSTRUCTOR: {
        TdApi.MessageChatBoost chatBoost = (TdApi.MessageChatBoost) message.content;
        arg1 = chatBoost.boostCount;
        break;
      }

      case TdApi.MessagePaidMedia.CONSTRUCTOR: {
        TdApi.MessagePaidMedia paidMedia = (TdApi.MessagePaidMedia) message.content;
        arg1 = MediaType.valueOf(paidMedia).ordinal();
        arg2 = paidMedia.media.length;
        break;
      }

      case TdApi.MessageDirectMessagePriceChanged.CONSTRUCTOR: {
        TdApi.MessageDirectMessagePriceChanged directMessagePriceChanged = (TdApi.MessageDirectMessagePriceChanged) message.content;
        arg1 = directMessagePriceChanged.isEnabled ? ARG_TRUE : ARG_NONE;
        arg2 = directMessagePriceChanged.paidMessageStarCount;
        break;
      }

      case TdApi.MessageCustomServiceAction.CONSTRUCTOR: {
        TdApi.MessageCustomServiceAction serviceAction = (TdApi.MessageCustomServiceAction) message.content;
        return new ContentPreview(EMOJI_INFO, 0, serviceAction.text);
      }
      case TdApi.MessageBotWriteAccessAllowed.CONSTRUCTOR: {
        TdApi.MessageBotWriteAccessAllowed writeAccessAllowed = (TdApi.MessageBotWriteAccessAllowed) message.content;
        TdApi.BotWriteAccessAllowReason reason = writeAccessAllowed.reason;
        CharSequence text;
        switch (reason.getConstructor()) {
          case TdApi.BotWriteAccessAllowReasonConnectedWebsite.CONSTRUCTOR: {
            TdApi.BotWriteAccessAllowReasonConnectedWebsite connectedWebsite = (TdApi.BotWriteAccessAllowReasonConnectedWebsite) reason;
            text = Lang.getStringBold(R.string.BotWebappAllowed, connectedWebsite.domainName);
            break;
          }
          case TdApi.BotWriteAccessAllowReasonAddedToAttachmentMenu.CONSTRUCTOR: {
            text = Lang.getString(R.string.BotAttachAllowed);
            break;
          }
          case TdApi.BotWriteAccessAllowReasonLaunchedWebApp.CONSTRUCTOR: {
            TdApi.BotWriteAccessAllowReasonLaunchedWebApp launchedWebApp = (TdApi.BotWriteAccessAllowReasonLaunchedWebApp) reason;
            text = Lang.getStringBold(R.string.BotWebappAllowed, launchedWebApp.webApp.title);
            break;
          }
          case TdApi.BotWriteAccessAllowReasonAcceptedRequest.CONSTRUCTOR: {
            text = Lang.getString(R.string.BotAppAllowed);
            break;
          }
          default: {
            Td.assertBotWriteAccessAllowReason_d7597302();
            throw Td.unsupported(reason);
          }
        }
        formattedText = TD.toFormattedText(text, false);
        return new ContentPreview(EMOJI_INFO, 0, formattedText, true);
      }
      case TdApi.MessageWebAppDataSent.CONSTRUCTOR: {
        TdApi.MessageWebAppDataSent webAppDataSent = (TdApi.MessageWebAppDataSent) message.content;
        return new ContentPreview(EMOJI_INFO, 0, Lang.getString(R.string.BotDataSent, webAppDataSent.buttonText), true);
      }
      case TdApi.MessagePaymentSuccessful.CONSTRUCTOR: {
        TdApi.MessagePaymentSuccessful successful = (TdApi.MessagePaymentSuccessful) message.content;
        // TODO: recurring payment strings
        return new ContentPreview(EMOJI_INVOICE, 0, Lang.getString(R.string.PaymentSuccessfullyPaidNoItem, CurrencyUtils.buildAmount(successful.currency, successful.totalAmount), tdlib.chatTitle(message.chatId)), true);
      }
      case TdApi.MessagePaymentRefunded.CONSTRUCTOR: {
        TdApi.MessagePaymentRefunded refunded = (TdApi.MessagePaymentRefunded) message.content;
        String amount = CurrencyUtils.buildAmount(refunded.currency, refunded.totalAmount);
        return new ContentPreview(EMOJI_INVOICE, 0, Lang.getString(R.string.PaymentRefunded, tdlib.senderName(refunded.ownerId), amount), true);
      }

      // Handled by getSimpleContentPreview
      case TdApi.MessageWidget.CONSTRUCTOR:
      case TdApi.MessageLocation.CONSTRUCTOR:
      case TdApi.MessageLiveLocation.CONSTRUCTOR:
      case TdApi.MessageVenue.CONSTRUCTOR:
      case TdApi.MessageScreenshotTaken.CONSTRUCTOR:
      case TdApi.MessageExpiredPhoto.CONSTRUCTOR:
      case TdApi.MessageExpiredVideo.CONSTRUCTOR:
      case TdApi.MessageExpiredVoiceNote.CONSTRUCTOR:
      case TdApi.MessageExpiredVideoNote.CONSTRUCTOR:
      case TdApi.MessageContactRegistered.CONSTRUCTOR:

      case TdApi.MessageChatUpgradeFrom.CONSTRUCTOR:
      case TdApi.MessageChatUpgradeTo.CONSTRUCTOR:
      case TdApi.MessageBasicGroupChatCreate.CONSTRUCTOR:
      case TdApi.MessageSupergroupChatCreate.CONSTRUCTOR:
      case TdApi.MessageChatJoinByRequest.CONSTRUCTOR:
      case TdApi.MessageChatJoinByLink.CONSTRUCTOR:
      case TdApi.MessageChatJoinFromCommunity.CONSTRUCTOR:
      case TdApi.MessageChatChangePhoto.CONSTRUCTOR:
      case TdApi.MessageChatDeletePhoto.CONSTRUCTOR:
      case TdApi.MessageGiveawayCreated.CONSTRUCTOR:
      case TdApi.MessageGift.CONSTRUCTOR:
      case TdApi.MessageUpgradedGift.CONSTRUCTOR:
      case TdApi.MessageUpgradedGiftPurchaseOffer.CONSTRUCTOR:
      case TdApi.MessageUpgradedGiftPurchaseOfferRejected.CONSTRUCTOR:
      case TdApi.MessageUpgradedGiftOnChainPurchaseOffer.CONSTRUCTOR:
      case TdApi.MessageRefundedUpgradedGift.CONSTRUCTOR:
      case TdApi.MessageStakeDice.CONSTRUCTOR:
      case TdApi.MessageVideoChatStarted.CONSTRUCTOR:
      case TdApi.MessageGroupCall.CONSTRUCTOR:
      case TdApi.MessagePaidMessagesRefunded.CONSTRUCTOR:
      case TdApi.MessagePaidMessagePriceChanged.CONSTRUCTOR:

      // Handled by getSimpleContentPreview, but unsupported
      case TdApi.MessageUnsupported.CONSTRUCTOR:
      case TdApi.MessageUsersShared.CONSTRUCTOR:
      case TdApi.MessageChatShared.CONSTRUCTOR:
      case TdApi.MessageSuggestProfilePhoto.CONSTRUCTOR:
      case TdApi.MessageSuggestBirthdate.CONSTRUCTOR:
      case TdApi.MessageForumTopicCreated.CONSTRUCTOR:
      case TdApi.MessageForumTopicEdited.CONSTRUCTOR:
      case TdApi.MessageForumTopicIsClosedToggled.CONSTRUCTOR:
      case TdApi.MessageForumTopicIsHiddenToggled.CONSTRUCTOR:
      case TdApi.MessagePassportDataSent.CONSTRUCTOR:
      case TdApi.MessageChatSetBackground.CONSTRUCTOR:
      case TdApi.MessageChecklist.CONSTRUCTOR:
      case TdApi.MessageChecklistTasksDone.CONSTRUCTOR:
      case TdApi.MessageChecklistTasksAdded.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostApprovalFailed.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostApproved.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostDeclined.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostPaid.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostRefunded.CONSTRUCTOR:
      case TdApi.MessageGiftedGrams.CONSTRUCTOR:
      case TdApi.MessagePaymentSuccessfulBot.CONSTRUCTOR:
      case TdApi.MessageChatHasProtectedContentDisableRequested.CONSTRUCTOR:
      case TdApi.MessageChatHasProtectedContentToggled.CONSTRUCTOR:
      case TdApi.MessageChatOwnerChanged.CONSTRUCTOR:
      case TdApi.MessageChatOwnerLeft.CONSTRUCTOR:
      case TdApi.MessageManagedBotCreated.CONSTRUCTOR:
      case TdApi.MessageBotInvite.CONSTRUCTOR:
      case TdApi.MessagePollOptionAdded.CONSTRUCTOR:
      case TdApi.MessagePollOptionDeleted.CONSTRUCTOR:
      case TdApi.MessageChatAddedToCommunity.CONSTRUCTOR:
      case TdApi.MessageChatRemovedFromCommunity.CONSTRUCTOR:
      case TdApi.MessageTonConnectRequest.CONSTRUCTOR:
      case TdApi.MessageTonWalletTransfer.CONSTRUCTOR:
      case TdApi.MessageUnpaidMessagesAllowedByLink.CONSTRUCTOR:
        break;

      // Bots only. Unused
      case TdApi.MessagePassportDataReceived.CONSTRUCTOR:
      case TdApi.MessageWebAppDataReceived.CONSTRUCTOR:
      default:
        Td.assertMessageContent_e4738066();
        throw Td.unsupported(message.content);
    }
    Refresher refresher = null;
    if (message.mediaAlbumId != 0 && TD.getCombineMode(message) != TD.COMBINE_MODE_NONE) {
      refresher = (oldContent, callback) -> tdlib.getAlbum(message, true, null, localAlbum -> {
        if (localAlbum.messages.size() == 1 && !localAlbum.mayHaveMoreItems()) {
          callback.onContentPreviewNotChanged(message.chatId, message.id, oldContent);
        } else {
          ContentPreview newPreview = getAlbumPreview(tdlib, message, localAlbum, allowContent);
          if (localAlbum.messages.size() == 1) {
            if (newPreview.hasRefresher()) {
              newPreview.refresher.runRefresher(oldContent, callback);
            } else {
              callback.onContentPreviewNotChanged(message.chatId, message.id, oldContent);
            }
          } else {
            callback.onContentPreviewChanged(message.chatId, message.id, newPreview, oldContent);
          }
        }
      });
    }
    TdApi.FormattedText argument;
    boolean argumentTranslatable;
    if (Td.isEmpty(formattedText)) {
      argument = new TdApi.FormattedText(alternativeText, null);
      argumentTranslatable = alternativeTextTranslatable;
    } else {
      argument = formattedText;
      argumentTranslatable = false;
    }
    ContentPreview preview = getSimpleContentPreview(message.content.getConstructor(), tdlib, chatId, message.senderId, null, !message.isChannelPost && message.isOutgoing, isChatList, argument, argumentTranslatable, arg1, arg2);
    if (refresher != null) {
      preview.setRefresher(refresher, true);
    }
    return preview;
  }

  public static ContentPreview getAlbumPreview (Tdlib tdlib, TdApi.Message message, Tdlib.Album album, boolean allowContent) {
    SparseIntArray counters = new SparseIntArray();
    for (TdApi.Message m : album.messages) {
      ArrayUtils.increment(counters, m.content.getConstructor());
    }
    int textRes;
    Emoji emoji;
    switch (counters.size() == 1 ? counters.keyAt(0) : 0) {
      case TdApi.MessagePhoto.CONSTRUCTOR:
        textRes = R.string.xPhotos;
        emoji = EMOJI_ALBUM_PHOTOS;
        break;
      case TdApi.MessageVideo.CONSTRUCTOR:
        textRes = R.string.xVideos;
        emoji = EMOJI_ALBUM_VIDEOS;
        break;
      case TdApi.MessageDocument.CONSTRUCTOR:
        textRes = R.string.xFiles;
        emoji = EMOJI_ALBUM_FILES;
        break;
      case TdApi.MessageAudio.CONSTRUCTOR:
        textRes = R.string.xAudios;
        emoji = EMOJI_ALBUM_AUDIO;
        break;
      default:
        textRes = R.string.xMedia;
        emoji = EMOJI_ALBUM_MEDIA;
        break;
    }
    TdApi.Message captionMessage = allowContent ? getAlbumCaptionMessage(tdlib, album.messages) : null;
    TdApi.FormattedText formattedCaption = captionMessage != null ? Td.textOrCaption(captionMessage.content) : null;
    ContentPreview preview = new ContentPreview(emoji, 0, Td.isEmpty(formattedCaption) ? new TdApi.FormattedText(Lang.plural(textRes, album.messages.size()), null) : formattedCaption, Td.isEmpty(formattedCaption));
    preview.album = album;
    if (album.mayHaveMoreItems()) {
      preview.setRefresher((oldPreview, callback) ->
        tdlib.getAlbum(message, false, album, remoteAlbum -> {
          if (remoteAlbum.messages.size() > album.messages.size()) {
            callback.onContentPreviewChanged(message.chatId, message.id, getAlbumPreview(tdlib, message, remoteAlbum, allowContent), oldPreview);
          } else {
            callback.onContentPreviewNotChanged(message.chatId, message.id, oldPreview);
          }
        }), true
      );
    }
    return preview;
  }

  public static TdApi.Message getAlbumCaptionMessage (Tdlib tdlib, List<TdApi.Message> messages) {
    TdApi.Message captionMessage = null;
    for (TdApi.Message message : messages) {
      TdApi.FormattedText currentCaption = tdlib.getFormattedText(message);
      if (!Td.isEmpty(currentCaption)) {
        if (captionMessage != null) {
          captionMessage = null;
          break;
        } else {
          captionMessage = message;
        }
      }
    }
    return captionMessage;
  }

  private static ContentPreview getNotificationPinned(int res, int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument) {
    return getNotificationPinned(res, type, tdlib, chatId, sender, senderName, argument,
      false, 0, 0);
  }

  private static ContentPreview getNotificationPinned(int res, int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument, boolean argumentTranslatable) {
    return getNotificationPinned(res, type, tdlib, chatId, sender, senderName, argument,
      argumentTranslatable, 0, 0);
  }

  private static ContentPreview getNotificationPinned(int res, int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument, long arg1, long arg2) {
    return getNotificationPinned(res, type, tdlib, chatId, sender, senderName, argument,
      false, arg1, arg2);
  }

  private static ContentPreview getNotificationPinned (int res, int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument, boolean argumentTranslatable, long arg1, long arg2) {
    String text;
    if (StringUtils.isEmpty(argument)) {
      try {
        text = Lang.formatString(Strings.replaceBoldTokens(Lang.getString(res)).toString(), null, getSenderName(tdlib, sender, senderName)).toString();
      } catch (Throwable t) {
        text = Lang.getString(res);
      }
    } else {
      ContentPreview contentPreview = getNotificationPreview(type, tdlib, chatId, sender, senderName, argument, argumentTranslatable, arg1, arg2);
      String preview = contentPreview != null ? contentPreview.toString() : null;
      if (StringUtils.isEmpty(preview)) {
        preview = argument;
      }
      try {
        text = Lang.formatString(Strings.replaceBoldTokens(Lang.getString(R.string.ActionPinnedText)).toString(), null, getSenderName(tdlib, sender, senderName), preview).toString();
      } catch (Throwable t) {
        text = Lang.getString(R.string.ActionPinnedText);
      }
    }
    // TODO icon?
    return new ContentPreview(null, 0, new TdApi.FormattedText(text, null), true, true, EMOJI_PIN);
  }

  public static @NonNull ContentPreview getNotificationPreview (Tdlib tdlib, long chatId, TdApi.NotificationTypeNewPushMessage push, boolean allowContent) {
    switch (push.content.getConstructor()) {
      case TdApi.PushMessageContentHidden.CONSTRUCTOR:
        if (((TdApi.PushMessageContentHidden) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedNoText, TdApi.MessageText.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        else
          return new ContentPreview(Lang.plural(R.string.xNewMessages, 1), true);

      case TdApi.PushMessageContentText.CONSTRUCTOR:
        if (((TdApi.PushMessageContentText) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedNoText, TdApi.MessageText.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentText) push.content).text);
        else
          return getNotificationPreview(TdApi.MessageText.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentText) push.content).text);

      case TdApi.PushMessageContentMessageForwards.CONSTRUCTOR:
        return new ContentPreview(Lang.plural(R.string.xForwards, ((TdApi.PushMessageContentMessageForwards) push.content).totalCount), true);

      case TdApi.PushMessageContentPhoto.CONSTRUCTOR: {
        String caption = ((TdApi.PushMessageContentPhoto) push.content).caption;
        if (((TdApi.PushMessageContentPhoto) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedPhoto, TdApi.MessagePhoto.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
        else if (((TdApi.PushMessageContentPhoto) push.content).isSecret)
          return new ContentPreview(EMOJI_SECRET_PHOTO, R.string.SelfDestructPhoto, caption, false);
        else
          return getNotificationPreview(TdApi.MessagePhoto.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
      }

      case TdApi.PushMessageContentVideo.CONSTRUCTOR: {
        String caption = ((TdApi.PushMessageContentVideo) push.content).caption;
        if (((TdApi.PushMessageContentVideo) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedVideo, TdApi.MessageVideo.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
        else if (((TdApi.PushMessageContentVideo) push.content).isSecret)
          return new ContentPreview(EMOJI_SECRET_VIDEO, R.string.SelfDestructVideo, caption);
        else
          return getNotificationPreview(TdApi.MessageVideo.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
      }

      case TdApi.PushMessageContentVoiceNote.CONSTRUCTOR: {
        // FIXME server isSecret
        String argument = null; // FIXME server ((TdApi.PushMessageContentVoiceNote) push.content).caption;
        boolean argumentTranslatable = false;
        if (StringUtils.isEmpty(argument)) {
          TdApi.VoiceNote voiceNote = ((TdApi.PushMessageContentVoiceNote) push.content).voiceNote;
          if (voiceNote != null && voiceNote.duration > 0) {
            argument = Lang.getString(R.string.ChatContentVoiceDuration, Lang.getString(R.string.ChatContentVoice), Strings.buildDuration(voiceNote.duration));
            argumentTranslatable = true;
          }
        }
        if (((TdApi.PushMessageContentVoiceNote) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedVoice, TdApi.MessageVoiceNote.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, argument, argumentTranslatable);
        else
          return getNotificationPreview(TdApi.MessageVoiceNote.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, argument, argumentTranslatable);
      }

      case TdApi.PushMessageContentVideoNote.CONSTRUCTOR: {
        // FIXME server isSecret
        String argument = null;
        boolean argumentTranslatable = false;
        TdApi.PushMessageContentVideoNote pushVideoNote = (TdApi.PushMessageContentVideoNote) push.content;
        TdApi.VideoNote videoNote = pushVideoNote.videoNote;
        if (videoNote != null && videoNote.duration > 0) {
          argument = Lang.getString(R.string.ChatContentVoiceDuration, Lang.getString(R.string.ChatContentRoundVideo), Strings.buildDuration(videoNote.duration));
          argumentTranslatable = true;
        }
        if (((TdApi.PushMessageContentVideoNote) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedRound, TdApi.MessageVideoNote.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, argument, argumentTranslatable);
        else
          return getNotificationPreview(TdApi.MessageVideoNote.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, argument, argumentTranslatable);
      }

      case TdApi.PushMessageContentAnimation.CONSTRUCTOR: {
        String caption = ((TdApi.PushMessageContentAnimation) push.content).caption;
        if (((TdApi.PushMessageContentAnimation) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedGif, TdApi.MessageAnimation.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
        else
          return getNotificationPreview(TdApi.MessageAnimation.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
      }

      case TdApi.PushMessageContentDocument.CONSTRUCTOR: {
        TdApi.Document media = ((TdApi.PushMessageContentDocument) push.content).document;
        String caption = null; // FIXME server ((TdApi.PushMessageContentDocument) push.content).caption;
        if (StringUtils.isEmpty(caption) && media != null) {
          caption = media.fileName;
        }
        if (((TdApi.PushMessageContentDocument) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedFile, TdApi.MessageDocument.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
        else
          return getNotificationPreview(TdApi.MessageDocument.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption);
      }

      case TdApi.PushMessageContentSticker.CONSTRUCTOR:
        if (((TdApi.PushMessageContentSticker) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedSticker, TdApi.MessageSticker.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentSticker) push.content).emoji);
        else if (((TdApi.PushMessageContentSticker) push.content).sticker != null && Td.isAnimated(((TdApi.PushMessageContentSticker) push.content).sticker.format))
          return getNotificationPreview(TdApi.MessageSticker.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, "animated" + ((TdApi.PushMessageContentSticker) push.content).emoji);
        else
          return getNotificationPreview(TdApi.MessageSticker.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentSticker) push.content).emoji);

      case TdApi.PushMessageContentLocation.CONSTRUCTOR:
        if (((TdApi.PushMessageContentLocation) push.content).isLive) {
          if (((TdApi.PushMessageContentLocation) push.content).isPinned)
            return getNotificationPinned(R.string.ActionPinnedGeoLive, TdApi.MessageLocation.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
          else
            return getNotificationPreview(TdApi.MessageLiveLocation.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        } else {
          if (((TdApi.PushMessageContentLocation) push.content).isPinned)
            return getNotificationPinned(R.string.ActionPinnedGeo, TdApi.MessageLocation.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
          else
            return getNotificationPreview(TdApi.MessageLocation.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        }

      case TdApi.PushMessageContentPoll.CONSTRUCTOR:
        if (((TdApi.PushMessageContentPoll) push.content).isPinned)
          return getNotificationPinned(((TdApi.PushMessageContentPoll) push.content).isRegular ? R.string.ActionPinnedPoll : R.string.ActionPinnedQuiz, TdApi.MessagePoll.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentPoll) push.content).question, ((TdApi.PushMessageContentPoll) push.content).isRegular ? ARG_NONE : ARG_POLL_QUIZ, 0);
        else
          return getNotificationPreview(TdApi.MessagePoll.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentPoll) push.content).question, ((TdApi.PushMessageContentPoll) push.content).isRegular ? ARG_NONE : ARG_POLL_QUIZ, 0);

      case TdApi.PushMessageContentAudio.CONSTRUCTOR: {
        TdApi.Audio audio = ((TdApi.PushMessageContentAudio) push.content).audio;
        String caption = null; // FIXME server ((TdApi.PushMessageContentAudio) push.content).caption;
        boolean translatable = false;
        if (StringUtils.isEmpty(caption) && audio != null) {
          caption = Lang.getString(R.string.ChatContentSong, TD.getTitle(audio), TD.getSubtitle(audio));
          translatable = !TD.hasTitle(audio) || !TD.hasSubtitle(audio);
        }
        if (((TdApi.PushMessageContentAudio) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedMusic, TdApi.MessageAudio.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption, translatable);
        else
          return getNotificationPreview(TdApi.MessageAudio.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, caption, translatable);
      }

      case TdApi.PushMessageContentStory.CONSTRUCTOR: {
        if (((TdApi.PushMessageContentStory) push.content).isPinned) {
          return getNotificationPinned(R.string.ActionPinnedStory, TdApi.MessageStory.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        } else {
          return getNotificationPreview(TdApi.MessageStory.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        }
      }

      case TdApi.PushMessageContentGame.CONSTRUCTOR:
        if (((TdApi.PushMessageContentGame) push.content).isPinned) {
          String gameTitle = ((TdApi.PushMessageContentGame) push.content).title;
          return getNotificationPinned(StringUtils.isEmpty(gameTitle) ? R.string.ActionPinnedGameNoName : R.string.ActionPinnedGame, TdApi.MessageGame.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, StringUtils.isEmpty(gameTitle) ? null : gameTitle);
        } else
          return getNotificationPreview(TdApi.MessageGame.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentGame) push.content).title);

      case TdApi.PushMessageContentContact.CONSTRUCTOR:
        if (((TdApi.PushMessageContentContact) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedContact, TdApi.MessageContact.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentContact) push.content).name);
        else
          return getNotificationPreview(TdApi.MessageContact.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentContact) push.content).name);

      case TdApi.PushMessageContentInvoice.CONSTRUCTOR:
        if (((TdApi.PushMessageContentInvoice) push.content).isPinned)
          return getNotificationPinned(R.string.ActionPinnedNoText, TdApi.MessageInvoice.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null); // TODO
        else
          return getNotificationPreview(TdApi.MessageInvoice.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentInvoice) push.content).price);

      case TdApi.PushMessageContentScreenshotTaken.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageScreenshotTaken.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);

      case TdApi.PushMessageContentGameScore.CONSTRUCTOR: {
        TdApi.PushMessageContentGameScore score = (TdApi.PushMessageContentGameScore) push.content;
        if (score.isPinned) {
          return getNotificationPinned(R.string.ActionPinnedGameNoName,
            TdApi.MessageGameScore.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName,
            null);
        } else {
          String gameTitle = score.title;
          if (!StringUtils.isEmpty(gameTitle))
            return new ContentPreview(EMOJI_GAME, 0, Lang.plural(R.string.game_ActionScoredInGame, score.score, gameTitle), true);
          else
            return new ContentPreview(EMOJI_GAME, 0, Lang.plural(R.string.game_ActionScored, score.score), true);
        }
      }

      case TdApi.PushMessageContentContactRegistered.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageContactRegistered.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);

      case TdApi.PushMessageContentMediaAlbum.CONSTRUCTOR: {
        TdApi.PushMessageContentMediaAlbum album = ((TdApi.PushMessageContentMediaAlbum) push.content);
        int mediaTypeCount = 0;
        if (album.hasPhotos)
          mediaTypeCount++;
        if (album.hasVideos)
          mediaTypeCount++;
        if (album.hasAudios)
          mediaTypeCount++;
        if (album.hasDocuments)
          mediaTypeCount++;
        if (mediaTypeCount > 1 || mediaTypeCount == 0) {
          return new ContentPreview(EMOJI_ALBUM_MEDIA, 0, Lang.plural(R.string.xMedia, album.totalCount), true);
        } else if (album.hasDocuments) {
          return new ContentPreview(EMOJI_ALBUM_FILES, 0, Lang.plural(R.string.xFiles, album.totalCount), true);
        } else if (album.hasAudios) {
          return new ContentPreview(EMOJI_ALBUM_AUDIO, 0, Lang.plural(R.string.xAudios, album.totalCount), true);
        } else if (album.hasVideos) {
          return new ContentPreview(EMOJI_ALBUM_VIDEOS, 0, Lang.plural(R.string.xVideos, album.totalCount), true);
        } else {
          return new ContentPreview(EMOJI_ALBUM_PHOTOS, 0, Lang.plural(R.string.xPhotos, album.totalCount), true);
        }
      }

      case TdApi.PushMessageContentBasicGroupChatCreate.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageBasicGroupChatCreate.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);

      case TdApi.PushMessageContentChatAddMembers.CONSTRUCTOR: {
        TdApi.PushMessageContentChatAddMembers info = (TdApi.PushMessageContentChatAddMembers) push.content;
        if (info.isReturned) {
          return new ContentPreview(EMOJI_GROUP, R.string.ChatContentGroupReturn);
        } else if (info.isCurrentUser) {
          return new ContentPreview(EMOJI_GROUP, R.string.ChatContentGroupAddYou);
        } else {
          return new ContentPreview(EMOJI_GROUP, 0, Lang.getString(R.string.ChatContentGroupAdd, info.memberName), true);
        }
      }

      case TdApi.PushMessageContentChatDeleteMember.CONSTRUCTOR: {
        TdApi.PushMessageContentChatDeleteMember info = (TdApi.PushMessageContentChatDeleteMember) push.content;
        if (info.isLeft) {
          return new ContentPreview(EMOJI_GROUP, R.string.ChatContentGroupLeft);
        } else if (info.isCurrentUser) {
          return new ContentPreview(EMOJI_GROUP, R.string.ChatContentGroupKickYou);
        } else {
          return new ContentPreview(EMOJI_GROUP, 0, Lang.getString(R.string.ChatContentGroupKick, info.memberName), true);
        }
      }

      case TdApi.PushMessageContentChatJoinByLink.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageChatJoinByLink.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        // TODO(server/TDLib): PushMessageContentChatJoinFromCommunity
      case TdApi.PushMessageContentChatJoinByRequest.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageChatJoinByRequest.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
      case TdApi.PushMessageContentRecurringPayment.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageInvoice.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentRecurringPayment) push.content).amount, ARG_RECURRING_PAYMENT, 0);

      case TdApi.PushMessageContentChatChangePhoto.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageChatChangePhoto.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null); // FIXME Server: Missing isRemoved

      case TdApi.PushMessageContentChatChangeTitle.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageChatChangeTitle.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentChatChangeTitle) push.content).title);

      case TdApi.PushMessageContentChatSetTheme.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageChatSetTheme.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, ((TdApi.PushMessageContentChatSetTheme) push.content).name);
      case TdApi.PushMessageContentChatSetBackground.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageChatSetBackground.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, ((TdApi.PushMessageContentChatSetBackground) push.content).isSame ? ARG_TRUE : ARG_NONE, 0);
      case TdApi.PushMessageContentSuggestProfilePhoto.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageSuggestProfilePhoto.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
      case TdApi.PushMessageContentSuggestBirthdate.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessageSuggestBirthdate.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);

      case TdApi.PushMessageContentPremiumGiftCode.CONSTRUCTOR:
        return getNotificationPreview(TdApi.MessagePremiumGiftCode.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, ((TdApi.PushMessageContentPremiumGiftCode) push.content).monthCount, 0);
      case TdApi.PushMessageContentGift.CONSTRUCTOR: {
        TdApi.PushMessageContentGift gift = (TdApi.PushMessageContentGift) push.content;
        return getNotificationPreview(TdApi.MessageGift.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, gift.starCount, 0);
      }
      case TdApi.PushMessageContentUpgradedGift.CONSTRUCTOR: {
        TdApi.PushMessageContentUpgradedGift upgradedGift = (TdApi.PushMessageContentUpgradedGift) push.content;
        return getNotificationPreview(TdApi.MessageUpgradedGift.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, upgradedGift.isUpgrade ? ARG_TRUE : ARG_NONE, 0);
      }
      case TdApi.PushMessageContentGiveaway.CONSTRUCTOR: {
        TdApi.PushMessageContentGiveaway giveaway = (TdApi.PushMessageContentGiveaway) push.content;
        if (giveaway.prize == null) {
          if (giveaway.isPinned) {
            return getNotificationPinned(R.string.ActionPinnedGiveaway, TdApi.MessageGiveaway.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, giveaway.winnerCount, 0);
          } else {
            return getNotificationPreview(TdApi.MessageGiveaway.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, giveaway.winnerCount, 0);
          }
        }
        switch (giveaway.prize.getConstructor()) {
          case TdApi.GiveawayPrizePremium.CONSTRUCTOR: {
            TdApi.GiveawayPrizePremium premium = (TdApi.GiveawayPrizePremium) giveaway.prize;
            if (giveaway.isPinned) {
              return getNotificationPinned(R.string.ActionPinnedGiveaway, TdApi.MessageGiveaway.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, giveaway.winnerCount, premium.monthCount);
            } else {
              return getNotificationPreview(TdApi.MessageGiveaway.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, giveaway.winnerCount, premium.monthCount);
            }
          }
          case TdApi.GiveawayPrizeStars.CONSTRUCTOR: {
            TdApi.GiveawayPrizeStars stars = (TdApi.GiveawayPrizeStars) giveaway.prize;
            if (giveaway.isPinned) {
              return getNotificationPinned(R.string.ActionPinnedGiveaway, TdApi.MessageGiveaway.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, giveaway.winnerCount, -stars.starCount);
            } else {
              return getNotificationPreview(TdApi.MessageGiveaway.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, giveaway.winnerCount, -stars.starCount);
            }
          }
          default: {
            Td.assertGiveawayPrize_28ff2954();
            throw Td.unsupported(giveaway.prize);
          }
        }
      }
      case TdApi.PushMessageContentPaidMedia.CONSTRUCTOR: {
        TdApi.PushMessageContentPaidMedia paidMedia = (TdApi.PushMessageContentPaidMedia) push.content;
        // TODO(server & TDLib): caption, media type
        if (paidMedia.isPinned) {
          @StringRes int resId = tdlib.isChannel(chatId) ? R.string.ActionPinnedPaidPost : R.string.ActionPinnedPaidContent;
          return getNotificationPinned(resId, TdApi.MessagePaidMedia.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        } else {
          return getNotificationPreview(TdApi.MessagePaidMedia.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
        }
      }
      case TdApi.PushMessageContentProximityAlertTriggered.CONSTRUCTOR: {
        TdApi.PushMessageContentProximityAlertTriggered proximityAlertTriggered = (TdApi.PushMessageContentProximityAlertTriggered) push.content;
        return getNotificationPreview(TdApi.MessageProximityAlertTriggered.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null, proximityAlertTriggered.distance, 0);
      }
      case TdApi.PushMessageContentVideoChatStarted.CONSTRUCTOR: {
        return getNotificationPreview(TdApi.MessageVideoChatStarted.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
      }
      case TdApi.PushMessageContentVideoChatEnded.CONSTRUCTOR: {
        return getNotificationPreview(TdApi.MessageVideoChatEnded.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
      }
      case TdApi.PushMessageContentInviteVideoChatParticipants.CONSTRUCTOR: {
        TdApi.PushMessageContentInviteVideoChatParticipants inviteVideoChatParticipants = (TdApi.PushMessageContentInviteVideoChatParticipants) push.content;
        boolean isChannel = tdlib.isChannel(chatId);
        if (inviteVideoChatParticipants.isCurrentUser) {
          return new ContentPreview(isChannel ? EMOJI_LIVE_STREAM : EMOJI_VIDEO_CHAT, isChannel ? R.string.ChatContentLiveStreamAddYou : R.string.ChatContentVideoChatAddYou);
        } else {
          return new ContentPreview(isChannel ? EMOJI_LIVE_STREAM : EMOJI_VIDEO_CHAT, isChannel ? R.string.ChatContentLiveStreamAddSomeone : R.string.ChatContentVideoChatAddSomeone);
        }
      }
      case TdApi.PushMessageContentPollOptionAdded.CONSTRUCTOR:
      case TdApi.PushMessageContentChecklist.CONSTRUCTOR:
      case TdApi.PushMessageContentChecklistTasksAdded.CONSTRUCTOR:
      case TdApi.PushMessageContentChecklistTasksDone.CONSTRUCTOR:
      case TdApi.PushMessageContentTonConnectRequest.CONSTRUCTOR:
      case TdApi.PushMessageContentTonWalletTransfer.CONSTRUCTOR: {
        return getNotificationPreview(TdApi.MessageUnsupported.CONSTRUCTOR, tdlib, chatId, push.senderId, push.senderName, null);
      }
      default:
        Td.assertPushMessageContent_497d2f0c();
        throw Td.unsupported(push.content);
    }
  }

  private static ContentPreview getNotificationPreview (@TdApi.MessageContent.Constructors int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument, boolean argumentTranslatable, long arg1, long arg2) {
    return getSimpleContentPreview(type, tdlib, chatId, sender, senderName, tdlib.isSelfSender(sender), false, new TdApi.FormattedText(argument, null), argumentTranslatable, arg1, arg2);
  }

  private static ContentPreview getNotificationPreview (@TdApi.MessageContent.Constructors int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument, boolean argumentTranslatable) {
    return getSimpleContentPreview(type, tdlib, chatId, sender, senderName, tdlib.isSelfSender(sender), false, new TdApi.FormattedText(argument, null), argumentTranslatable, 0, 0);
  }

  private static ContentPreview getNotificationPreview (@TdApi.MessageContent.Constructors int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument) {
    return getSimpleContentPreview(type, tdlib, chatId, sender, senderName, tdlib.isSelfSender(sender), false, new TdApi.FormattedText(argument, null), false, 0, 0);
  }

  private static ContentPreview getNotificationPreview (@TdApi.MessageContent.Constructors int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, String argument, long arg1, long arg2) {
    return getSimpleContentPreview(type, tdlib, chatId, sender, senderName, tdlib.isSelfSender(sender), false, new TdApi.FormattedText(argument, null), false, arg1, arg2);
  }

  private static String getSenderName (Tdlib tdlib, TdApi.MessageSender sender, String senderName) {
    return StringUtils.isEmpty(senderName) ? tdlib.senderName(sender, true) : senderName;
  }

  private static @NonNull ContentPreview getSimpleContentPreview (@TdApi.MessageContent.Constructors int type, Tdlib tdlib, long chatId, TdApi.MessageSender sender, String senderName, boolean isOutgoing, boolean isChatsList, TdApi.FormattedText formattedArgument, boolean argumentTranslatable, long arg1, long arg2) {
    switch (type) {
      case TdApi.MessageText.CONSTRUCTOR:
        return new ContentPreview(arg1 == ARG_TRUE ? EMOJI_LINK : null, R.string.YouHaveNewMessage, formattedArgument, argumentTranslatable);
      case TdApi.MessageAnimatedEmoji.CONSTRUCTOR:
        return new ContentPreview(null, R.string.YouHaveNewMessage, formattedArgument, argumentTranslatable);
      case TdApi.MessagePhoto.CONSTRUCTOR:
        return new ContentPreview(EMOJI_PHOTO, R.string.ChatContentPhoto, formattedArgument, argumentTranslatable);
      case TdApi.MessageVideo.CONSTRUCTOR:
        return new ContentPreview(EMOJI_VIDEO, R.string.ChatContentVideo, formattedArgument, argumentTranslatable);
      case TdApi.MessageDocument.CONSTRUCTOR:
        return new ContentPreview(EMOJI_FILE, R.string.ChatContentFile, formattedArgument, argumentTranslatable);
      case TdApi.MessageWidget.CONSTRUCTOR:
        return new ContentPreview(EMOJI_WIDGET, R.string.ChatContentWidget, formattedArgument,
          argumentTranslatable);
      case TdApi.MessageAudio.CONSTRUCTOR:
        return new ContentPreview(EMOJI_AUDIO, 0, formattedArgument, argumentTranslatable); // FIXME: does it need a placeholder or argument is always non-null?
      case TdApi.MessageContact.CONSTRUCTOR:
        return new ContentPreview(EMOJI_CONTACT, R.string.AttachContact, formattedArgument, argumentTranslatable);
      case TdApi.MessagePoll.CONSTRUCTOR:
        if (arg1 == ARG_POLL_QUIZ)
          return new ContentPreview(EMOJI_QUIZ, R.string.Quiz, formattedArgument, argumentTranslatable);
        else
          return new ContentPreview(EMOJI_POLL, R.string.Poll, formattedArgument, argumentTranslatable);
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
        return new ContentPreview(EMOJI_VOICE, R.string.ChatContentVoice, formattedArgument, argumentTranslatable);
      case TdApi.MessageVideoNote.CONSTRUCTOR:
        return new ContentPreview(EMOJI_ROUND_VIDEO, R.string.ChatContentRoundVideo, formattedArgument, argumentTranslatable);
      case TdApi.MessageAnimation.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GIF, R.string.ChatContentAnimation, formattedArgument, argumentTranslatable);
      case TdApi.MessageLocation.CONSTRUCTOR:
        return new ContentPreview(EMOJI_LOCATION, R.string.Location);
      case TdApi.MessageLiveLocation.CONSTRUCTOR:
        return new ContentPreview(EMOJI_LOCATION, R.string.AttachLiveLocation);
      case TdApi.MessageVenue.CONSTRUCTOR:
        return new ContentPreview(EMOJI_LOCATION, R.string.Location);
      case TdApi.MessageSticker.CONSTRUCTOR: {
        String emoji = Td.getText(formattedArgument);
        boolean isAnimated = false;
        if (emoji != null && emoji.startsWith("animated")) {
          emoji = emoji.substring("animated".length());
          isAnimated = true;
        }
        return new ContentPreview(StringUtils.isEmpty(emoji) ? null : new Emoji(emoji, 0), isAnimated && !isChatsList ? R.string.AnimatedSticker : R.string.Sticker);
      }
      case TdApi.MessageScreenshotTaken.CONSTRUCTOR:
        if (isOutgoing)
          return new ContentPreview(EMOJI_SCREENSHOT, R.string.YouTookAScreenshot);
        else if (isChatsList)
          return new ContentPreview(EMOJI_SCREENSHOT, R.string.ChatContentScreenshot);
        else
          return new ContentPreview(EMOJI_SCREENSHOT, 0, Lang.getString(R.string.XTookAScreenshot, getSenderName(tdlib, sender, senderName)), true);
      case TdApi.MessageGame.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GAME, 0, Lang.getString(ChatId.isMultiChat(chatId) ? (isOutgoing ? R.string.NotificationGame_group_outgoing : R.string.NotificationGame_group) : (isOutgoing ? R.string.NotificationGame_outgoing : R.string.NotificationGame), Td.getText(formattedArgument)), true);
      case TdApi.MessageInvoice.CONSTRUCTOR:
        if (arg1 == ARG_RECURRING_PAYMENT) {
          return new ContentPreview(EMOJI_INVOICE, R.string.RecurringPayment, Td.isEmpty(formattedArgument) ? null : Lang.getString(R.string.PaidX, Td.getText(formattedArgument)), true);
        } else {
          return new ContentPreview(EMOJI_INVOICE, R.string.Invoice, Td.isEmpty(formattedArgument) ? null : Lang.getString(R.string.InvoiceFor, Td.getText(formattedArgument)), true);
        }
      case TdApi.MessageContactRegistered.CONSTRUCTOR:
        return new ContentPreview(EMOJI_USER_JOINED, 0, Lang.getString(R.string.NotificationContactJoined, getSenderName(tdlib, sender, senderName)), true);
      case TdApi.MessageSupergroupChatCreate.CONSTRUCTOR:
        if (tdlib.isChannel(chatId))
          return new ContentPreview(EMOJI_CHANNEL, R.string.ActionCreateChannel);
        else
          return new ContentPreview(EMOJI_GROUP, isOutgoing ? R.string.ChatContentGroupCreate_outgoing : R.string.ChatContentGroupCreate);
      case TdApi.MessageBasicGroupChatCreate.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GROUP, isOutgoing ? R.string.ChatContentGroupCreate_outgoing : R.string.ChatContentGroupCreate);
      case TdApi.MessageChatJoinByLink.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GROUP, isOutgoing ? R.string.ChatContentGroupJoin_outgoing : R.string.ChatContentGroupJoin);
      case TdApi.MessageChatJoinFromCommunity.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GROUP, isOutgoing ? R.string.ChatContentGroupJoinCommunity_outgoing : R.string.ChatContentGroupJoinCommunity);
      case TdApi.MessageChatJoinByRequest.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GROUP, isOutgoing ? R.string.ChatContentGroupAccept_outgoing : R.string.ChatContentGroupAccept);
      case TdApi.MessageChatChangePhoto.CONSTRUCTOR:
        if (tdlib.isChannel(chatId))
          return new ContentPreview(EMOJI_PHOTO, R.string.ActionChannelChangedPhoto);
        else
          return new ContentPreview(EMOJI_PHOTO, isOutgoing ? R.string.ChatContentGroupPhoto_outgoing : R.string.ChatContentGroupPhoto);
      case TdApi.MessageChatDeletePhoto.CONSTRUCTOR:
        if (tdlib.isChannel(chatId))
          return new ContentPreview(EMOJI_CHANNEL, R.string.ActionChannelRemovedPhoto);
        else
          return new ContentPreview(EMOJI_GROUP, isOutgoing ? R.string.ChatContentGroupPhotoRemove_outgoing : R.string.ChatContentGroupPhotoRemove);
      case TdApi.MessageChatChangeTitle.CONSTRUCTOR:
        if (tdlib.isChannel(chatId))
          return new ContentPreview(EMOJI_CHANNEL, 0, Lang.getString(R.string.ActionChannelChangedTitleTo, Td.getText(formattedArgument)), true);
        else
          return new ContentPreview(EMOJI_GROUP, 0, Lang.getString(isOutgoing ? R.string.ChatContentGroupName_outgoing : R.string.ChatContentGroupName, Td.getText(formattedArgument)), true);
      case TdApi.MessageChatSetTheme.CONSTRUCTOR:
        if (StringUtils.isEmpty(formattedArgument.text)) {
          if (isOutgoing)
            return new ContentPreview(EMOJI_THEME, R.string.ChatContentThemeDisabled_outgoing);
          else
            return new ContentPreview(EMOJI_THEME, R.string.ChatContentThemeDisabled);
        } else {
          if (isOutgoing)
            return new ContentPreview(EMOJI_THEME, 0, TD.toFormattedText(Lang.getStringBold(R.string.ChatContentThemeSet_outgoing, formattedArgument.text), true));
          else
            return new ContentPreview(EMOJI_THEME, 0, TD.toFormattedText(Lang.getStringBold(R.string.ChatContentThemeSet, formattedArgument.text), true));
        }
      case TdApi.MessageChatSetMessageAutoDeleteTime.CONSTRUCTOR: {
        if (arg1 > 0) {
          final int secondsRes, minutesRes, hoursRes, daysRes, weeksRes, monthsRes;
          if (ChatId.isUserChat(chatId)) {
            secondsRes = R.string.ChatContentTtlSeconds;
            minutesRes = R.string.ChatContentTtlMinutes;
            hoursRes = R.string.ChatContentTtlHours;
            daysRes = R.string.ChatContentTtlDays;
            weeksRes = R.string.ChatContentTtlWeeks;
            monthsRes = R.string.ChatContentTtlMonths;
          } else if (tdlib.isChannel(chatId)) {
            secondsRes = R.string.ChatContentChannelTtlSeconds;
            minutesRes = R.string.ChatContentChannelTtlMinutes;
            hoursRes = R.string.ChatContentChannelTtlHours;
            daysRes = R.string.ChatContentChannelTtlDays;
            weeksRes = R.string.ChatContentChannelTtlWeeks;
            monthsRes = R.string.ChatContentChannelTtlMonths;
          } else {
            secondsRes = R.string.ChatContentGroupTtlSeconds;
            minutesRes = R.string.ChatContentGroupTtlMinutes;
            hoursRes = R.string.ChatContentGroupTtlHours;
            daysRes = R.string.ChatContentGroupTtlDays;
            weeksRes = R.string.ChatContentGroupTtlWeeks;
            monthsRes = R.string.ChatContentGroupTtlMonths;
          }
          final CharSequence text = Lang.pluralDuration(arg1, TimeUnit.SECONDS, secondsRes, minutesRes, hoursRes, daysRes, weeksRes, monthsRes);
          return new ContentPreview(EMOJI_TIMER, 0, TD.toFormattedText(text, false), true);
        } else {
          final int stringRes;
          if (ChatId.isUserChat(chatId)) {
            stringRes = R.string.ChatContentTtlOff;
          } else if (tdlib.isChannel(chatId)) {
            stringRes = R.string.ChatContentChannelTtlOff;
          } else {
            stringRes = R.string.ChatContentGroupTtlOff;
          }
          return new ContentPreview(EMOJI_TIMER_OFF, stringRes);
        }
      }
      case TdApi.MessageDice.CONSTRUCTOR: {
        String diceEmoji = !Td.isEmpty(formattedArgument) && tdlib.isDiceEmoji(formattedArgument.text) ? formattedArgument.text : EMOJI_DICE.textRepresentation;
        int value = (int) arg1;
        if (EMOJI_DART.textRepresentation.equals(diceEmoji)) {
          return new ContentPreview(EMOJI_DART, getDartRes(value));
        }
        if (EMOJI_DICE.textRepresentation.equals(diceEmoji)) {
          if (value >= 1 && value <= 6) {
            switch (value) {
              case 1:
                return new ContentPreview(EMOJI_DICE_1, 0, Lang.plural(R.string.ChatContentDiceRolled, value), true);
              case 2:
                return new ContentPreview(EMOJI_DICE_2, 0, Lang.plural(R.string.ChatContentDiceRolled, value), true);
              case 3:
                return new ContentPreview(EMOJI_DICE_3, 0, Lang.plural(R.string.ChatContentDiceRolled, value), true);
              case 4:
                return new ContentPreview(EMOJI_DICE_4, 0, Lang.plural(R.string.ChatContentDiceRolled, value), true);
              case 5:
                return new ContentPreview(EMOJI_DICE_5, 0, Lang.plural(R.string.ChatContentDiceRolled, value), true);
              case 6:
                return new ContentPreview(EMOJI_DICE_6, 0, Lang.plural(R.string.ChatContentDiceRolled, value), true);
            }
          }
          return new ContentPreview(EMOJI_DICE, R.string.ChatContentDice);
        }
        return new ContentPreview(new Emoji(diceEmoji, 0), 0);
      }
      case TdApi.MessageExpiredPhoto.CONSTRUCTOR:
        return new ContentPreview(EMOJI_SECRET_PHOTO, R.string.AttachPhotoExpired);
      case TdApi.MessageExpiredVideo.CONSTRUCTOR:
        return new ContentPreview(EMOJI_SECRET_VIDEO, R.string.AttachVideoExpired);
      case TdApi.MessageExpiredVoiceNote.CONSTRUCTOR:
        return new ContentPreview(EMOJI_SECRET_VOICE_NOTE, R.string.AttachVoiceNoteExpired);
      case TdApi.MessageExpiredVideoNote.CONSTRUCTOR:
        return new ContentPreview(EMOJI_SECRET_VIDEO_NOTE, R.string.AttachVideoNoteExpired);
      case TdApi.MessagePaidMedia.CONSTRUCTOR: {
        if (arg1 /*mediaType.ordinal()*/ == 0) {
          return new ContentPreview(EMOJI_PAID_MEDIA, R.string.PaidMedia, formattedArgument);
        } else {
          MediaType mediaType = MediaType.valueOf((int) arg1);
          if (arg2 /*count*/ == 1 || !Td.isEmpty(formattedArgument)) {
            switch (mediaType) {
              case PHOTOS: return new ContentPreview(EMOJI_PAID_PHOTO, R.string.Photo, formattedArgument);
              case VIDEOS: return new ContentPreview(EMOJI_PAID_VIDEO, R.string.Video, formattedArgument);
              case MIXED: default: return new ContentPreview(EMOJI_PAID_MEDIA, R.string.PaidMedia, formattedArgument);
            }
          } else {
            switch (mediaType) {
              case PHOTOS: return new ContentPreview(EMOJI_PAID_PHOTO, 0, Lang.plural(R.string.xPhotos, arg2), true);
              case VIDEOS: return new ContentPreview(EMOJI_PAID_VIDEO, 0, Lang.plural(R.string.xVideos, arg2), true);
              case MIXED: default: return new ContentPreview(EMOJI_PAID_MEDIA, 0, Lang.plural(R.string.xMedia, arg2), true);
            }
          }
        }
      }
      case TdApi.MessageDirectMessagePriceChanged.CONSTRUCTOR: {
        boolean isEnabled = arg1 == ARG_TRUE;
        long starsCount = arg2;
        if (!isEnabled) {
          return new ContentPreview(EMOJI_DIRECT_MESSAGES, R.string.ChatContentDmDisabled);
        } else if (starsCount == 0) {
          return new ContentPreview(EMOJI_DIRECT_MESSAGES, R.string.ChatContentDmEnabled);
        } else {
          return new ContentPreview(EMOJI_PAID_DIRECT_MESSAGES, 0, Lang.plural(R.string.ChatContentDmEnabledPaid, starsCount), true);
        }
      }
      case TdApi.MessageCall.CONSTRUCTOR:
        switch ((int) arg1) {
          case ARG_CALL_DECLINED:
            return new ContentPreview(EMOJI_CALL_DECLINED, isOutgoing ? R.string.OutgoingCall : R.string.CallMessageIncomingDeclined);
          case ARG_CALL_MISSED:
            return new ContentPreview(EMOJI_CALL_MISSED, isOutgoing ? R.string.CallMessageOutgoingMissed : R.string.MissedCall);
          default:
            if (arg1 > 0) {
              return new ContentPreview(EMOJI_CALL, 0, Lang.getString(R.string.ChatContentCallWithDuration, Lang.getString(isOutgoing ? R.string.OutgoingCall : R.string.IncomingCall), Lang.getDurationFull((int) arg1)), true);
            } else {
              return new ContentPreview(EMOJI_CALL, isOutgoing ? R.string.OutgoingCall : R.string.IncomingCall);
            }
        }
      case TdApi.MessageChatUpgradeFrom.CONSTRUCTOR:
      case TdApi.MessageChatUpgradeTo.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GROUP, R.string.GroupUpgraded);

      case TdApi.MessageGiveawayCreated.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GIFT, R.string.BoostingGiveawayJustStarted);
      case TdApi.MessageGiveawayCompleted.CONSTRUCTOR:
        return new ContentPreview(EMOJI_GIFT, 0, Lang.plural(R.string.BoostingGiveawayServiceWinnersSelected, arg1), true);
      case TdApi.MessageChatBoost.CONSTRUCTOR: {
        int boostCount = (int) arg1;
        if (boostCount > 1) {
          return new ContentPreview(EMOJI_BOOST, 0, Lang.plural(
            isOutgoing ? R.string.ChatContentBoostedXTimes_outgoing : R.string.ChatContentBoostedXTimes, arg1
          ), true);
        } else {
          return new ContentPreview(EMOJI_BOOST, 0, Lang.getString(
            isOutgoing ? R.string.ChatContentBoosted_outgoing : R.string.ChatContentBoosted, arg1
          ), true);
        }
      }

      case TdApi.MessageGiveaway.CONSTRUCTOR: {
        int winnerCount = (int) arg1;
        // int monthCount = arg2;
        String text;
        if (winnerCount > 0) {
          text = Lang.getString(R.string.format_giveawayInfo,
            Lang.getString(R.string.Giveaway),
            Lang.plural(R.string.xFutureWinners, winnerCount)
          );
        } else {
          text = Lang.getString(R.string.Giveaway);
        }
        return new ContentPreview(EMOJI_GIFT, 0, text, true);
      }
      case TdApi.MessageGiveawayWinners.CONSTRUCTOR: {
        int winnerCount = (int) arg1;
        // int monthCount = arg2;
        String text;
        if (winnerCount > 0) {
          text = Lang.getString(R.string.format_giveawayInfo,
            Lang.getString(R.string.Giveaway),
            Lang.plural(R.string.xPastWinners, winnerCount)
          );
        } else {
          text = Lang.getString(R.string.Giveaway);
        }
        return new ContentPreview(EMOJI_GIFT, 0, text, true);
      }

      case TdApi.MessageProximityAlertTriggered.CONSTRUCTOR: {
        int distance = (int) arg1;
        return new ContentPreview(EMOJI_LOCATION, 0, Lang.plural(distance >= 1000 ? R.string.ChatContentProximityFromYouKm : R.string.ChatContentProximityFromYouM, distance >= 1000 ? distance / 1000 : distance, tdlib.senderName(sender, true)), true);
      }

      case TdApi.MessageVideoChatStarted.CONSTRUCTOR: {
        if (tdlib.isChannel(chatId)) {
          return new ContentPreview(EMOJI_CALL, isOutgoing ? R.string.ChatContentLiveStreamStarted_outgoing : R.string.ChatContentLiveStreamStarted);
        } else {
          return new ContentPreview(EMOJI_CALL, isOutgoing ? R.string.ChatContentVoiceChatStarted_outgoing : R.string.ChatContentVoiceChatStarted);
        }
      }
      case TdApi.MessageVideoChatEnded.CONSTRUCTOR: {
        int duration = (int) arg1;
        if (duration > 0) {
          if (tdlib.isChannel(chatId)) {
            return new ContentPreview(EMOJI_CALL_END, 0, Lang.getString(isOutgoing ? R.string.ChatContentLiveStreamFinished_outgoing : R.string.ChatContentLiveStreamFinished, Lang.getCallDuration(duration)), true);
          } else {
            return new ContentPreview(EMOJI_CALL_END, 0, Lang.getString(isOutgoing ? R.string.ChatContentVoiceChatFinished_outgoing : R.string.ChatContentVoiceChatFinished, Lang.getCallDuration(duration)), true);
          }
        } else {
          if (tdlib.isChannel(chatId)) {
            return new ContentPreview(EMOJI_CALL_END, 0, Lang.getString(isOutgoing ? R.string.ChatContentLiveStreamFinishedNoTime_outgoing : R.string.ChatContentLiveStreamFinishedNoTime, Lang.getCallDuration(duration)), true);
          } else {
            return new ContentPreview(EMOJI_CALL_END, 0, Lang.getString(isOutgoing ? R.string.ChatContentVoiceChatFinishedNoTime_outgoing : R.string.ChatContentVoiceChatFinishedNoTime, Lang.getCallDuration(duration)), true);
          }
        }
      }

      // Must be supported by the caller and never passed to this method.
      case TdApi.MessageGiftedPremium.CONSTRUCTOR:
      case TdApi.MessageGiftedStars.CONSTRUCTOR:
      case TdApi.MessageGameScore.CONSTRUCTOR:
      case TdApi.MessageChatAddMembers.CONSTRUCTOR:
      case TdApi.MessageChatDeleteMember.CONSTRUCTOR:
      case TdApi.MessageCustomServiceAction.CONSTRUCTOR:
      case TdApi.MessageBotWriteAccessAllowed.CONSTRUCTOR:
      case TdApi.MessageWebAppDataSent.CONSTRUCTOR:
      case TdApi.MessageInviteVideoChatParticipants.CONSTRUCTOR:
      case TdApi.MessageVideoChatScheduled.CONSTRUCTOR:
      case TdApi.MessagePinMessage.CONSTRUCTOR:
      case TdApi.MessagePaymentSuccessful.CONSTRUCTOR:
      case TdApi.MessagePaymentRefunded.CONSTRUCTOR:
        throw new IllegalArgumentException(Integer.toString(type));
        
      case TdApi.MessageStory.CONSTRUCTOR:
      case TdApi.MessageUsersShared.CONSTRUCTOR:
      case TdApi.MessageChatShared.CONSTRUCTOR:
      case TdApi.MessageSuggestProfilePhoto.CONSTRUCTOR:
      case TdApi.MessageSuggestBirthdate.CONSTRUCTOR:
      case TdApi.MessageForumTopicCreated.CONSTRUCTOR:
      case TdApi.MessageForumTopicEdited.CONSTRUCTOR:
      case TdApi.MessageForumTopicIsClosedToggled.CONSTRUCTOR:
      case TdApi.MessageForumTopicIsHiddenToggled.CONSTRUCTOR:
      case TdApi.MessagePassportDataSent.CONSTRUCTOR:
      case TdApi.MessageChatSetBackground.CONSTRUCTOR:
      case TdApi.MessagePremiumGiftCode.CONSTRUCTOR:
      case TdApi.MessageGiveawayPrizeStars.CONSTRUCTOR:
      case TdApi.MessageGift.CONSTRUCTOR:
      case TdApi.MessageUpgradedGift.CONSTRUCTOR:
      case TdApi.MessageUpgradedGiftPurchaseOffer.CONSTRUCTOR:
      case TdApi.MessageUpgradedGiftPurchaseOfferRejected.CONSTRUCTOR:
      case TdApi.MessageUpgradedGiftOnChainPurchaseOffer.CONSTRUCTOR:
      case TdApi.MessageRefundedUpgradedGift.CONSTRUCTOR:
      case TdApi.MessageStakeDice.CONSTRUCTOR:
      case TdApi.MessageChecklist.CONSTRUCTOR:
      case TdApi.MessageChecklistTasksDone.CONSTRUCTOR:
      case TdApi.MessageChecklistTasksAdded.CONSTRUCTOR:
      case TdApi.MessageGroupCall.CONSTRUCTOR:
      case TdApi.MessagePaidMessagesRefunded.CONSTRUCTOR:
      case TdApi.MessagePaidMessagePriceChanged.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostApprovalFailed.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostApproved.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostDeclined.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostPaid.CONSTRUCTOR:
      case TdApi.MessageSuggestedPostRefunded.CONSTRUCTOR:
      case TdApi.MessageGiftedGrams.CONSTRUCTOR:
      case TdApi.MessagePaymentSuccessfulBot.CONSTRUCTOR:
      case TdApi.MessageChatHasProtectedContentDisableRequested.CONSTRUCTOR:
      case TdApi.MessageChatHasProtectedContentToggled.CONSTRUCTOR:
      case TdApi.MessageChatOwnerChanged.CONSTRUCTOR:
      case TdApi.MessageChatOwnerLeft.CONSTRUCTOR:
      case TdApi.MessageManagedBotCreated.CONSTRUCTOR:
      case TdApi.MessageBotInvite.CONSTRUCTOR:
      case TdApi.MessagePollOptionAdded.CONSTRUCTOR:
      case TdApi.MessagePollOptionDeleted.CONSTRUCTOR:
      case TdApi.MessageRichMessage.CONSTRUCTOR:
      case TdApi.MessageChatAddedToCommunity.CONSTRUCTOR:
      case TdApi.MessageChatRemovedFromCommunity.CONSTRUCTOR:
      case TdApi.MessageTonConnectRequest.CONSTRUCTOR:
      case TdApi.MessageTonWalletTransfer.CONSTRUCTOR:
      case TdApi.MessageUnpaidMessagesAllowedByLink.CONSTRUCTOR:
        // TODO support these previews
        return new ContentPreview(EMOJI_QUIZ, R.string.UnsupportedMessage);
        
      case TdApi.MessageUnsupported.CONSTRUCTOR:
        return new ContentPreview(EMOJI_QUIZ, R.string.UnsupportedMessageType);

      // Bots only. Unused
      case TdApi.MessagePassportDataReceived.CONSTRUCTOR:
      case TdApi.MessageWebAppDataReceived.CONSTRUCTOR:
      default:
        Td.assertMessageContent_e4738066();
        throw new UnsupportedOperationException(Integer.toString(type));
    }
  }

  static int getDartRes (int value) {
    switch (value) {
      case 0:
        return R.string.ChatContentDart;
      case 1:
        return R.string.ChatContentDart1;
      case 2:
        return R.string.ChatContentDart2;
      case 3:
        return R.string.ChatContentDart3;
      case 4:
        return R.string.ChatContentDart4;
      case 6:
        return R.string.ChatContentDart6;
      case 5:
      default:
        return R.string.ChatContentDart5;
    }
  }

  @NonNull
  public String buildText (boolean allowIcon) {
    if (emoji == null || (allowIcon && emoji.iconRepresentation != 0)) {
      return Td.isEmpty(formattedText) ? (placeholderText != 0 ? Lang.getString(placeholderText) : "") : formattedText.text;
    } else if (Td.isEmpty(formattedText)) {
      return placeholderText != 0 ? emoji.textRepresentation + " " + Lang.getString(placeholderText) : emoji.textRepresentation;
    } else if (formattedText.text.startsWith(emoji.textRepresentation)) {
      return formattedText.text;
    } else {
      return emoji.textRepresentation + " " + formattedText.text;
    }
  }

  public TdApi.FormattedText buildFormattedText (boolean allowIcon) {
    if (emoji == null || (allowIcon && emoji.iconRepresentation != 0)) {
      return Td.isEmpty(formattedText) ? new TdApi.FormattedText(placeholderText != 0 ? Lang.getString(placeholderText) : "", null) : formattedText;
    } else if (Td.isEmpty(formattedText)) {
      return new TdApi.FormattedText(placeholderText != 0 ? emoji.textRepresentation + " " + Lang.getString(placeholderText) : emoji.textRepresentation, null);
    } else if (formattedText.text.startsWith(emoji.textRepresentation)) {
      return formattedText;
    } else {
      return TD.withPrefix(emoji.textRepresentation + " ", formattedText);
    }
  }

  @Override
  @NonNull
  public String toString () {
    return buildText(false);
  }

  private Refresher refresher;
  private boolean isMediaGroup;

  public ContentPreview setRefresher (Refresher refresher, boolean isMediaGroup) {
    this.refresher = refresher;
    this.isMediaGroup = isMediaGroup;
    return this;
  }

  public boolean hasRefresher () {
    return refresher != null;
  }

  public boolean isMediaGroup () {
    return isMediaGroup;
  }

  public void refreshContent (@NonNull RefreshCallback callback) {
    if (refresher != null) {
      refresher.runRefresher(this, callback);
    }
  }

  private Tdlib.Album album;

  @Nullable
  public Tdlib.Album getAlbum () {
    return album;
  }

  public interface Refresher {
    void runRefresher (ContentPreview oldPreview, RefreshCallback callback);
  }

  public interface RefreshCallback {
    void onContentPreviewChanged (long chatId, long messageId, ContentPreview newPreview, ContentPreview oldPreview);

    default void onContentPreviewNotChanged (long chatId, long messageId, ContentPreview oldContent) {}
  }

  public static final class Emoji {
    public final @NonNull String textRepresentation;
    public final @DrawableRes int iconRepresentation;

    public Emoji (@NonNull String textRepresentation, @DrawableRes int iconRepresentation) {
      this.textRepresentation = textRepresentation;
      this.iconRepresentation = iconRepresentation;
    }

    @NonNull
    @Override
    public String toString () {
      return textRepresentation;
    }

    public Emoji toNewEmoji (String newEmoji) {
      return StringUtils.equalsOrBothEmpty(this.textRepresentation, newEmoji) ? this : new Emoji(newEmoji, iconRepresentation);
    }
  }
}
