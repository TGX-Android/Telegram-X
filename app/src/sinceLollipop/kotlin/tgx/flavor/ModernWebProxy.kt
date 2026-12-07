@file:JvmName("Flavor")
@file:JvmMultifileClass

package tgx.flavor

import android.content.Context
import android.webkit.WebView
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ProfileStore
import androidx.webkit.ScriptHandler
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import tgx.webproxy.CarrierBridge
import tgx.webproxy.WebViewCapabilities

fun webViewCapabilities(context: Context): WebViewCapabilities {
  val webView = WebViewCompat.getCurrentWebViewPackage(context)
  return WebViewCapabilities(
    packageName = webView?.packageName,
    // By its own information, which needs no visibility of the package
    name = webView?.applicationInfo?.loadLabel(context.packageManager)?.toString(),
    version = webView?.versionName,
    isRendererApart = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROCESS) &&
      WebViewCompat.isMultiProcessEnabled(),
    hasProfiles = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE),
    hasDocumentStartScript =
      WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT),
    hasWebMessageListener =
      WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER),
    hasArrayBuffer = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER),
    // By its name: androidx.webkit of lollipop, 1.14.0, doesn't know the feature yet and says no
    hasStartUpOffMainThread = WebViewFeature.isStartupFeatureSupported(
      context,
      "STARTUP_FEATURE_SET_UI_THREAD_STARTUP_MODE"
    )
  )
}

fun hasWebProxyProfiles(): Boolean =
  WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

fun setWebProxyProfile(webView: WebView, name: String): Boolean {
  // Right after the web view is made, before anything else uses it
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
    return false
  }
  ProfileStore.getInstance().getOrCreateProfile(name)
  WebViewCompat.setProfile(webView, name)
  return true
}

fun webProxyProfileNames(prefix: String): List<String> {
  // Profiles of carriers that exist now, also those of a process that ended before deleting them
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
    return emptyList()
  }
  return ProfileStore.getInstance().allProfileNames.filter { it.startsWith(prefix) }
}

fun deleteWebProxyProfile(name: String) {
  // Only of a profile that no web view has loaded; WebView 124 throws for an unknown name
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
    return
  }
  val store = ProfileStore.getInstance()
  if (name !in store.allProfileNames) {
    return
  }
  try {
    store.deleteProfile(name)
  } catch (e: IllegalStateException) {
    // Still in use by a view that WebView hasn't let go of yet
  }
}

fun clearWebProxyProfile(name: String, done: () -> Unit) {
  // A profile loaded in the process, before a carrier takes it again: the storages of every
  // origin, with service workers and caches of scripts, then the cookies
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
    done()
    return
  }
  val profile = ProfileStore.getInstance().getOrCreateProfile(name)
  profile.webStorage.deleteAllData()
  profile.cookieManager.removeAllCookies { done() }
}

fun installWebProxyBridge(
  webView: WebView,
  origin: String,
  name: String,
  script: String,
  listener: CarrierBridge.Listener
): CarrierBridge? {
  // An origin-scoped listener and the script of hardening at the start of every document, null
  // when WebView has neither
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
    !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
  ) {
    return null
  }
  val isBinary = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER)
  val rules = setOf(origin)
  val handler: ScriptHandler = WebViewCompat.addDocumentStartJavaScript(
    webView,
    script.replace("__ENCODING__", if (isBinary) "binary" else "base64"),
    rules
  )
  WebViewCompat.addWebMessageListener(webView, name, rules) { _, message, _, isMainFrame, reply ->
    when (message.type) {
      WebMessageCompat.TYPE_STRING ->
        listener.onMessage(message.data, null, isMainFrame, reply)
      WebMessageCompat.TYPE_ARRAY_BUFFER ->
        if (isBinary) listener.onMessage(null, message.arrayBuffer, isMainFrame, reply)
    }
  }
  return object : CarrierBridge {
    override val isBinary = isBinary

    override fun postText(document: Any, text: String) =
      (document as JavaScriptReplyProxy).postMessage(text)

    override fun postBinary(document: Any, data: ByteArray) =
      (document as JavaScriptReplyProxy).postMessage(data)

    override fun remove() {
      handler.remove()
      WebViewCompat.removeWebMessageListener(webView, name)
    }
  }
}
