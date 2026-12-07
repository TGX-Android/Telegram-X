package tgx.webproxy

import android.os.Build
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.telegram.Tdlib
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.unsorted.AppContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The one owner of all carriers of web proxies of the process, of every account: TDLib makes a
 * WebProxyManager for each Td, so each account opens carriers of its own. Updates come on the
 * thread of each client of TDLib, carriers live on the main thread.
 */
object WebProxyCarriers {
  private class Key(val accountId: Int, val carrierId: Int) {
    override fun equals(other: Any?): Boolean =
      other is Key && other.accountId == accountId && other.carrierId == carrierId

    override fun hashCode(): Int = accountId * 31 + carrierId
  }

  /** Data of TDLib on its way to the main thread, drained by one runnable while it isn't empty */
  private class Inbox {
    val data = ConcurrentLinkedQueue<ByteArray>()
    val isScheduled = AtomicBoolean()
    @Volatile var isClosed = false
  }

  private val inboxes = ConcurrentHashMap<Key, Inbox>()
  // Main thread only
  private val carriers = HashMap<Key, WebProxyCarrier>()
  private var temporary: Key? = null

  private val ignored = Client.ResultHandler { }

  @JvmStatic
  fun isSupported(): Boolean {
    // A bridge that pages can't reach by reflection: addJavascriptInterface from Android 4.2
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1
  }

  @JvmStatic
  fun open(tdlib: Tdlib, carrier: TdApi.WebProxyCarrier) {
    val key = Key(tdlib.id(), carrier.id)
    inboxes[key] = Inbox()
    UI.post { openOnMain(tdlib, key, carrier) }
  }

  @JvmStatic
  fun deliver(tdlib: Tdlib, carrierId: Int, data: ByteArray) {
    val key = Key(tdlib.id(), carrierId)
    val inbox = inboxes[key] ?: return
    inbox.data.add(data)
    if (inbox.isScheduled.compareAndSet(false, true)) {
      UI.post { drain(key, inbox) }
    }
  }

  @JvmStatic
  fun close(tdlib: Tdlib, carrierId: Int) {
    val key = Key(tdlib.id(), carrierId)
    // Messages of the carrier after the update are ignored: nothing more is delivered either
    inboxes.remove(key)?.isClosed = true
    UI.post {
      carriers.remove(key)?.close()
      if (temporary == key) {
        temporary = null
      }
    }
  }

  private fun openOnMain(tdlib: Tdlib, key: Key, carrier: TdApi.WebProxyCarrier) {
    val inbox = inboxes[key]
    if (inbox == null || inbox.isClosed) {
      return
    }
    val address = CarrierAddress.of(carrier.url, carrier.origin, carrier.pathPrefix)
    if (address == null) {
      report(tdlib, key, TdApi.WebProxyCarrierErrorUnsupported())
      return
    }
    if (carrier.isTemporary) {
      // Temporary carriers only test a proxy: one web view for them at a time
      if (temporary != null) {
        report(tdlib, key, TdApi.WebProxyCarrierErrorRefused())
        return
      }
      temporary = key
    }
    val opened = WebProxyCarrier(AppContext.get(), address, carrier.bridgeObjectName,
      object : WebProxyCarrier.Host {
        override fun onText(text: String) {
          send(tdlib, key, TdApi.WebProxyCarrierMessageText(text))
        }

        override fun onBinary(data: ByteArray) {
          send(tdlib, key, TdApi.WebProxyCarrierMessageBinary(data))
        }

        override fun onFailed(error: TdApi.WebProxyCarrierError) {
          report(tdlib, key, error)
        }
      })
    // A carrier that failed while it was made, e.g. on a phone that can't, is already reported
    if (inboxes[key] === inbox) {
      carriers[key] = opened
      drain(key, inbox)
    }
  }

  private fun drain(key: Key, inbox: Inbox) {
    inbox.isScheduled.set(false)
    // Before the carrier is made, data waits in the queue
    val carrier = carriers[key] ?: return
    while (!inbox.isClosed) {
      carrier.deliver(inbox.data.poll() ?: break)
    }
  }

  private fun send(tdlib: Tdlib, key: Key, message: TdApi.WebProxyCarrierMessage) {
    if (inboxes[key]?.isClosed == false) {
      tdlib.sendOptional(TdApi.ProcessWebProxyCarrierMessage(key.carrierId, message), ignored)
    }
  }

  private fun report(tdlib: Tdlib, key: Key, error: TdApi.WebProxyCarrierError) {
    carriers.remove(key)
    if (temporary == key) {
      temporary = null
    }
    if (inboxes.remove(key)?.isClosed == false) {
      tdlib.sendOptional(TdApi.ReportWebProxyCarrierError(key.carrierId, error), ignored)
    }
  }
}
