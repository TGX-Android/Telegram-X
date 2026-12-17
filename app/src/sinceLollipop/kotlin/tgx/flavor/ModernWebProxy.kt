@file:JvmName("Flavor")
@file:JvmMultifileClass

package tgx.flavor

import android.content.Context
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ProfileStore
import androidx.webkit.ScriptHandler
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebStorageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import tgx.webproxy.CarrierBridge
import tgx.webproxy.WebViewCapabilities
import javax.net.ssl.HttpsURLConnection

fun webViewCapabilities(context: Context): WebViewCapabilities {
  val webView = WebViewCompat.getCurrentWebViewPackage(context)
  fun has(feature: String): Boolean {
    // Without WebView androidx.webkit fails to load it, also by errors of its class loading
    return webView != null && try {
      WebViewFeature.isFeatureSupported(feature)
    } catch (e: RuntimeException) {
      false
    }
  }
  return WebViewCapabilities(
    packageName = webView?.packageName,
    // By its own information, which needs no visibility of the package
    name = webView?.applicationInfo?.loadLabel(context.packageManager)?.toString(),
    version = webView?.versionName,
    isRendererApart = has(WebViewFeature.MULTI_PROCESS) && WebViewCompat.isMultiProcessEnabled(),
    hasProfiles = has(WebViewFeature.MULTI_PROFILE),
    hasDocumentStartScript = has(WebViewFeature.DOCUMENT_START_SCRIPT),
    hasWebMessageListener = has(WebViewFeature.WEB_MESSAGE_LISTENER),
    hasArrayBuffer = has(WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER)
  )
}

fun hasWebProxyProfiles(): Boolean =
  WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

fun setWebProxyProfile(webView: WebView, name: String): Boolean {
  // Right after the web view is made, before anything else uses it
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
    return false
  }
  // Cookies of the profile only, by responses and scripts alike; the default profile keeps them
  val cookies = ProfileStore.getInstance().getOrCreateProfile(name).cookieManager
  cookies.setAcceptCookie(false)
  WebViewCompat.setProfile(webView, name)
  cookies.setAcceptThirdPartyCookies(webView, false)
  return true
}

fun hideWebProxyMarkers(settings: WebSettings) {
  if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
    WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
  }
  if (WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) {
    val metadata = WebSettingsCompat.getUserAgentMetadata(settings)
    val brands = metadata.brandVersionList.map {
      UserAgentMetadata.BrandVersion.Builder(it).setFullVersion(it.majorVersion + ".0.0.0").build()
    }
    val generic = UserAgentMetadata.Builder(metadata)
      .setBrandVersionList(brands)
      .setPlatformVersion("10.0.0")
      .setModel("")
    metadata.fullVersion?.let { generic.setFullVersion(it.substringBefore('.') + ".0.0.0") }
    WebSettingsCompat.setUserAgentMetadata(settings, generic.build())
  }
}

fun webProxyProfileNames(prefix: String): List<String> {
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

fun clearWebProxyProfile(name: String, done: (isCleared: Boolean) -> Unit) {
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
    done(false)
    return
  }
  val profile = ProfileStore.getInstance().getOrCreateProfile(name)
  if (WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA)) {
    WebStorageCompat.deleteBrowsingData(profile.webStorage) { done(true) }
  } else {
    profile.webStorage.deleteAllData()
    profile.cookieManager.removeAllCookies(null)
    done(false)
  }
}

fun installWebProxyBridge(
  webView: WebView,
  origin: String,
  name: String,
  script: (encoding: String) -> String,
  listener: CarrierBridge.Listener
): CarrierBridge? {
  if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
    !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
  ) {
    return null
  }
  val isBinary = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER)
  val rules = setOf(origin)
  // Also into frames of another origin, e.g. sandboxed with scripts
  val handler: ScriptHandler = WebViewCompat.addDocumentStartJavaScript(
    webView,
    script(if (isBinary) "binary" else "base64"),
    setOf("*")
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

fun prepareWebProxyDocument(@Suppress("UNUSED_PARAMETER") connection: HttpsURLConnection) = Unit

fun hasWebView(context: Context): Boolean =
  WebViewCompat.getCurrentWebViewPackage(context) != null
