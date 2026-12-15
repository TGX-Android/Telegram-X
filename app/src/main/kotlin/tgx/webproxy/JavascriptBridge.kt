package tgx.webproxy

import android.annotation.SuppressLint
import android.os.Build
import android.webkit.WebView
import org.json.JSONObject
import org.thunderdog.challegram.tool.UI
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** The object is in every frame, so the top document signs each message by [token] */
@SuppressLint("JavascriptInterface", "AddJavascriptInterface")
class JavascriptBridge(
  private val webView: WebView,
  private val name: String,
  private val token: String,
  private val receiver: String,
  listener: CarrierBridge.Listener
) : CarrierBridge {
  override val isBinary = false

  private val document = Any()
  private val queued = AtomicInteger()
  private val queuedChars = AtomicLong()
  private val isFlooded = AtomicBoolean()

  private val javascriptObject = object {
    @android.webkit.JavascriptInterface
    fun postMessage(message: String?) {
      // On the thread of the bridge of WebView, from any frame
      if (message == null || !message.startsWith(token) || isFlooded.get()) {
        return
      }
      val length = (message.length - token.length).toLong()
      if (length > MAX_MESSAGE_CHARS || queued.incrementAndGet() > MAX_QUEUED_MESSAGES ||
        queuedChars.addAndGet(length) > MAX_QUEUED_CHARS
      ) {
        if (isFlooded.compareAndSet(false, true)) {
          UI.post { listener.onFlood() }
        }
        return
      }
      val text = message.substring(token.length)
      UI.post {
        queued.decrementAndGet()
        queuedChars.addAndGet(-length)
        listener.onMessage(text, null, true, document)
      }
    }
  }

  init {
    webView.addJavascriptInterface(javascriptObject, name)
  }

  override fun postText(document: Any, text: String) {
    val script = receiver + "(" + JSONObject.quote(text) + ")"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      webView.evaluateJavascript(script, null)
    } else {
      webView.loadUrl("javascript:$script")
    }
  }

  override fun postBinary(document: Any, data: ByteArray) =
    throw UnsupportedOperationException("Strings only")

  override fun remove() {
    webView.removeJavascriptInterface(name)
  }

  private companion object {
    /** "b" and base64, as the page sends binary messages on old WebView */
    const val MAX_MESSAGE_CHARS = WebProxyCarrier.MAX_BASE64_CHARS + 1L
    const val MAX_QUEUED_MESSAGES = WebProxyCarrier.MAX_QUEUED_MESSAGES
    const val MAX_QUEUED_CHARS = WebProxyCarrier.MAX_QUEUED_BYTES / 3 * 4
  }
}
