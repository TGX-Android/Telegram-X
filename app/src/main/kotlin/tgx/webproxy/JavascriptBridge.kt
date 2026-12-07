package tgx.webproxy

import android.annotation.SuppressLint
import android.os.Build
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONObject
import org.thunderdog.challegram.tool.UI

/**
 * The bridge of a carrier on WebView without the web message listener of androidx.webkit, by
 * addJavascriptInterface from Android 4.2, which exposes only the methods marked by
 * [JavascriptInterface]: strings only, and the object is in every frame, so the hardening of the
 * top document signs each message by [token] and the others are dropped. Replies go by a script
 * in the top document, to the function [receiver] that the hardening defines there.
 */
@SuppressLint("JavascriptInterface", "AddJavascriptInterface")
class JavascriptBridge(
  private val webView: WebView,
  private val name: String,
  private val token: String,
  private val receiver: String,
  listener: CarrierBridge.Listener
) : CarrierBridge {
  override val isBinary = false

  /** The one document of the bridge: a carrier fails on any other */
  private val document = Any()

  private val javascriptObject = object {
    @JavascriptInterface
    fun postMessage(message: String?) {
      // On the thread of the bridge of WebView, from any frame
      if (message != null && message.startsWith(token)) {
        val text = message.substring(token.length)
        UI.post { listener.onMessage(text, null, true, document) }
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
}
