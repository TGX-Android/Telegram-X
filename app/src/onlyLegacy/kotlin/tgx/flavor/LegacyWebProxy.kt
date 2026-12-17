@file:JvmName("Flavor")
@file:JvmMultifileClass

package tgx.flavor

import android.content.Context
import android.os.Build
import android.webkit.WebSettings
import android.webkit.WebView
import tgx.webproxy.CarrierBridge
import tgx.webproxy.WebViewCapabilities
import java.net.InetAddress
import java.net.Socket
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

fun webViewCapabilities(context: Context): WebViewCapabilities {
  // WebView of Android 4.x isn't updatable; its version is only in its user agent, from 4.2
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
    hasArrayBuffer = false
  )
}

fun hasWebProxyProfiles(): Boolean = false

fun setWebProxyProfile(webView: WebView, name: String): Boolean = false

fun hideWebProxyMarkers(@Suppress("UNUSED_PARAMETER") settings: WebSettings) = Unit

fun webProxyProfileNames(prefix: String): List<String> = emptyList()

fun deleteWebProxyProfile(name: String) = Unit

fun clearWebProxyProfile(name: String, done: (isCleared: Boolean) -> Unit) = done(false)

fun installWebProxyBridge(
  webView: WebView,
  origin: String,
  name: String,
  script: (encoding: String) -> String,
  listener: CarrierBridge.Listener
): CarrierBridge? {
  // Android 4.x carries by addJavascriptInterface, which comes with the way of old WebView
  return null
}

fun prepareWebProxyDocument(connection: HttpsURLConnection) {
  // HTTPS of Android 4.1–4.4 offers TLS 1.1 and 1.2 only when asked, which relays may require
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT_WATCH) {
    connection.sslSocketFactory =
      ModernTlsSocketFactory(HttpsURLConnection.getDefaultSSLSocketFactory())
  }
}

private class ModernTlsSocketFactory(private val base: SSLSocketFactory) : SSLSocketFactory() {
  override fun getDefaultCipherSuites(): Array<String> = base.defaultCipherSuites

  override fun getSupportedCipherSuites(): Array<String> = base.supportedCipherSuites

  override fun createSocket(socket: Socket, host: String, port: Int, autoClose: Boolean): Socket =
    modern(base.createSocket(socket, host, port, autoClose))

  override fun createSocket(host: String, port: Int): Socket = modern(base.createSocket(host, port))

  override fun createSocket(host: String, port: Int, local: InetAddress, localPort: Int): Socket =
    modern(base.createSocket(host, port, local, localPort))

  override fun createSocket(host: InetAddress, port: Int): Socket =
    modern(base.createSocket(host, port))

  override fun createSocket(
    host: InetAddress,
    port: Int,
    local: InetAddress,
    localPort: Int
  ): Socket = modern(base.createSocket(host, port, local, localPort))

  private fun modern(socket: Socket): Socket {
    if (socket is SSLSocket) {
      val protocols = socket.supportedProtocols.filter { it == "TLSv1.2" || it == "TLSv1.1" }
      if (protocols.isNotEmpty()) {
        socket.enabledProtocols = protocols.toTypedArray()
      }
    }
    return socket
  }
}

fun hasWebView(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = true
