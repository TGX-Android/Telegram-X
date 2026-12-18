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
 * File created on 18/12/2026 at 03:13
 */
package org.thunderdog.challegram.telegram;

import androidx.annotation.Nullable;
import androidx.annotation.UiThread;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.tool.UI;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import me.vkryl.core.ArrayUtils;
import me.vkryl.core.reference.ReferenceLongMap;

public final class TdlibSendQueue {
  private static final long MAX_SENT_WAIT_MS = TimeUnit.SECONDS.toMillis(5);

  public interface PreparingListener {
    @UiThread
    void onPreparingChanged (long chatId, boolean isPreparing);
  }

  public interface Send {
    void send (Runnable onSent);
  }

  public static final class Slot {
    private final long chatId;
    private final boolean isPreparing;
    private boolean isReady;
    private @Nullable Send send;

    private Slot (long chatId, boolean isPreparing, boolean isReady, @Nullable Send send) {
      this.chatId = chatId;
      this.isPreparing = isPreparing;
      this.isReady = isReady;
      this.send = send;
    }
  }

  private static final class ChatQueue {
    final ArrayDeque<Slot> slots = new ArrayDeque<>();
    int preparingCount;
    boolean isSending;
  }

  private final Tdlib tdlib;
  private final Map<Long, ChatQueue> queues = new HashMap<>();
  private final ReferenceLongMap<PreparingListener> listeners = new ReferenceLongMap<>(true);
  // Listeners of TDLib are weak references
  private final Set<SentWaiter> sentWaiters = Collections.synchronizedSet(new HashSet<>());

  TdlibSendQueue (Tdlib tdlib) {
    this.tdlib = tdlib;
  }

  public Slot reserve (long chatId, boolean isPreparing) {
    Slot slot = new Slot(chatId, isPreparing, false, null);
    boolean isFirst;
    synchronized (queues) {
      ChatQueue queue = queues.get(chatId);
      if (queue == null) {
        queue = new ChatQueue();
        queues.put(chatId, queue);
      }
      queue.slots.add(slot);
      isFirst = isPreparing && ++queue.preparingCount == 1;
    }
    if (isFirst) {
      notifyPreparing(chatId, true);
    }
    return slot;
  }

  public void send (long chatId, Runnable send) {
    send(chatId, onSent -> {
      send.run();
      onSent.run();
    });
  }

  public void send (long chatId, Send send) {
    boolean isQueued;
    synchronized (queues) {
      ChatQueue queue = queues.get(chatId);
      isQueued = queue != null;
      if (isQueued) {
        queue.slots.add(new Slot(chatId, false, true, send));
      }
    }
    if (isQueued) {
      sendReady(chatId);
    } else {
      send.send(() -> { });
    }
  }

  public void send (TdApi.Function<?> function, Client.ResultHandler handler) {
    long chatId = chatIdOf(function);
    if (chatId != 0) {
      send(chatId, () -> tdlib.client().send(function, handler));
    } else {
      tdlib.client().send(function, handler);
    }
  }

  private static long chatIdOf (TdApi.Function<?> function) {
    if (function instanceof TdApi.SendMessage) {
      return ((TdApi.SendMessage) function).chatId;
    } else if (function instanceof TdApi.SendMessageAlbum) {
      return ((TdApi.SendMessageAlbum) function).chatId;
    } else if (function instanceof TdApi.ForwardMessages) {
      return ((TdApi.ForwardMessages) function).chatId;
    } else if (function instanceof TdApi.SendInlineQueryResultMessage) {
      return ((TdApi.SendInlineQueryResultMessage) function).chatId;
    }
    return 0;
  }

  public boolean isWaiting (long chatId) {
    synchronized (queues) {
      return queues.containsKey(chatId);
    }
  }

  public void cancel (Slot slot) {
    complete(slot, null);
  }

  public void complete (Slot slot, @Nullable Send send) {
    boolean isLast;
    synchronized (queues) {
      if (slot.isReady) {
        return;
      }
      slot.isReady = true;
      slot.send = send;
      ChatQueue queue = queues.get(slot.chatId);
      isLast = slot.isPreparing && queue != null && --queue.preparingCount == 0;
    }
    if (isLast) {
      notifyPreparing(slot.chatId, false);
    }
    sendReady(slot.chatId);
  }

  private void sendReady (long chatId) {
    // One send at a time, so that sends that come meanwhile keep their order
    Slot slot;
    synchronized (queues) {
      ChatQueue queue = queues.get(chatId);
      if (queue == null || queue.isSending) {
        return;
      }
      slot = queue.slots.peek();
      if (slot == null) {
        queues.remove(chatId);
        return;
      }
      if (!slot.isReady) {
        return;
      }
      queue.slots.poll();
      queue.isSending = true;
    }
    AtomicBoolean isSent = new AtomicBoolean();
    Runnable onSent = () -> {
      if (isSent.getAndSet(true)) {
        return;
      }
      synchronized (queues) {
        ChatQueue queue = queues.get(chatId);
        if (queue != null) {
          queue.isSending = false;
        }
      }
      sendReady(chatId);
    };
    if (slot.send == null) {
      onSent.run();
      return;
    }
    try {
      slot.send.send(onSent);
    } catch (Throwable t) {
      onSent.run();
      throw t;
    }
  }

  void waitUntilSent (TdApi.Message message, Runnable onSent) {
    // Telegram places a file's message when its upload ends, so what follows waits, briefly
    SentWaiter waiter = new SentWaiter(message, onSent);
    sentWaiters.add(waiter);
    tdlib.listeners().subscribeToMessageUpdates(message.chatId, waiter);
    UI.post(waiter::sent, MAX_SENT_WAIT_MS);
  }

  private final class SentWaiter implements MessageListener {
    private final TdApi.Message message;
    private final Runnable onSent;

    SentWaiter (TdApi.Message message, Runnable onSent) {
      this.message = message;
      this.onSent = onSent;
    }

    void sent () {
      if (sentWaiters.remove(this)) {
        tdlib.listeners().unsubscribeFromMessageUpdates(message.chatId, this);
        onSent.run();
      }
    }

    @Override
    public void onMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
      if (oldMessageId == this.message.id) {
        sent();
      }
    }

    @Override
    public void onMessageSendFailed (TdApi.Message message, long oldMessageId, TdApi.Error error) {
      if (oldMessageId == this.message.id) {
        sent();
      }
    }

    @Override
    public void onMessagesDeleted (long chatId, long[] messageIds) {
      if (ArrayUtils.contains(messageIds, message.id)) {
        sent();
      }
    }
  }

  public boolean isPreparing (long chatId) {
    synchronized (queues) {
      ChatQueue queue = queues.get(chatId);
      return queue != null && queue.preparingCount > 0;
    }
  }

  public void addPreparingListener (long chatId, PreparingListener listener) {
    listeners.add(chatId, listener);
  }

  public void removePreparingListener (long chatId, PreparingListener listener) {
    listeners.remove(chatId, listener);
  }

  private void notifyPreparing (long chatId, boolean isPreparing) {
    UI.post(() -> listeners.iterate(chatId, listener ->
      listener.onPreparingChanged(chatId, isPreparing)
    ));
  }
}
