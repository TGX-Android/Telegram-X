@file:JvmName("Flavor")
@file:JvmMultifileClass

package tgx.flavor

import android.content.Context
import android.os.Build
import android.webkit.WebSettings
import android.webkit.WebView
import tgx.webproxy.CarrierBridge
import tgx.webproxy.WebViewCapabilities

fun webViewCapabilities(context: Context): WebViewCapabilities {
  // WebView of Android 4.x isn't updatable and has none of the features of androidx.webkit;
  // its engine and version are only in its user agent, from Android 4.2
  val agent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
    WebSettings.getDefaultUserAgent(context)
  } else {
    null
  }
  val engine = agent?.let { Regex("(Chrome|AppleWebKit)/([0-9.]+)").find(it) }
  return WebViewCapabilities(
    packageName = null,
    name = null,
    version = engine?.let { "${it.groupValues[1]} ${it.groupValues[2]}" },
    isRendererApart = false,
    hasProfiles = false,
    hasDocumentStartScript = false,
    hasWebMessageListener = false,
    hasArrayBuffer = false,
    hasStartUpOffMainThread = false
  )
}

fun hasWebProxyProfiles(): Boolean = false

fun setWebProxyProfile(webView: WebView, name: String): Boolean = false

fun webProxyProfileNames(prefix: String): List<String> = emptyList()

fun deleteWebProxyProfile(name: String) = Unit

fun clearWebProxyProfile(name: String, done: () -> Unit) = done()

fun installWebProxyBridge(
  webView: WebView,
  origin: String,
  name: String,
  script: String,
  listener: CarrierBridge.Listener
): CarrierBridge? {
  // Android 4.x carries by addJavascriptInterface, which comes with the way of old WebView
  return null
}
