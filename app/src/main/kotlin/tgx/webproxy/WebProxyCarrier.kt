package tgx.webproxy

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import org.drinkless.tdlib.TdApi
import org.json.JSONObject
import org.thunderdog.challegram.config.Config
import org.thunderdog.challegram.tool.UI
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.HttpsURLConnection

/** A hidden web view of a web proxy on the main thread; any failure is reported once */
class WebProxyCarrier(
  context: Context,
  private val address: CarrierAddress,
  private val bridgeName: String,
  private val host: Host,
  val profile: String,
  /** A carrier used the profile before: its HTTP cache is cleared too */
  isReused: Boolean,
  private val startTime: Long = SystemClock.uptimeMillis()
) {
  interface Host {
    fun onText(text: String)

    fun onBinary(data: ByteArray)

    fun onFailed(error: TdApi.WebProxyCarrierError)
  }

  private val webView = WebView(context.applicationContext)
  private val hasProfile = tgx.flavor.setWebProxyProfile(webView, profile)
  private val userAgent = genericUserAgent(webView.settings.userAgentString)
  /** Old WebView: the hardening that the app puts at the start of the document of the bridge */
  @Volatile private var documentScript: String? = null
  private val isDocumentRequested = AtomicBoolean()
  private var bridge: CarrierBridge? = null
  private var document: Any? = null
  private val toPage = ArrayDeque<ByteArray>()
  private var toPageBytes = 0L
  private var pagesStarted = 0
  private var hasPassed = false
  private var isDone = false
  private var isCounted = false

  init {
    if (hasProfile && isReused) {
      webView.clearCache(true)
    }
    configure(webView.settings)
    // region @MadeByLLM("gpt-6.3-astra", id = "webproxy-client-legacy")
    webView.webViewClient = when {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 -> ClientApi27()
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> ClientApi26()
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.N -> ClientApi24()
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> ClientApi23()
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP -> ClientApi21()
      else -> Client()
    }
    // endregion
    // region @MadeByLLM("gpt-6.3-astra", id = "webproxy-legacy-compat")
    webView.webChromeClient = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      ChromeApi21()
    } else {
      Chrome()
    }
    // endregion
    webView.setDownloadListener { _, _, _, _, _ -> }
    val script = context.assets.open("webproxy/hardening.js").bufferedReader().use { it.readText() }
    val policy = policy(address)
    fun fill(injected: String, encoding: String, token: String, receiver: String): String {
      // In one pass, so that a value put in, e.g. a path of the proxy, is never searched again
      val values = mapOf("__BRIDGE__" to bridgeName, "__POLICY__" to policy,
        "__INJECTED__" to injected, "__ENCODING__" to encoding, "__TOKEN__" to token,
        "__RECEIVER__" to receiver)
      return PLACEHOLDER.replace(script) { JSONObject.quote(values.getValue(it.value)) }
    }
    val listener = object : CarrierBridge.Listener {
      override fun onMessage(text: String?, data: ByteArray?, isMainFrame: Boolean, document: Any) {
        onPageMessage(text, data, isMainFrame, document)
      }

      override fun onFlood() = fail(TdApi.WebProxyCarrierErrorTerminated())
    }
    if (!Config.ENABLE_TEST_HOOKS || !testOldWebView) {
      bridge = tgx.flavor.installWebProxyBridge(webView, address.origin, bridgeName,
        { encoding -> fill(bridgeName, encoding, "", "") }, listener)
    }
    if (bridge == null && WebProxyCarriers.isSupported()) {
      val injected = "_" + randomName()
      val token = randomName()
      val receiver = "_" + randomName()
      documentScript = fill(injected, "base64", token, receiver)
      bridge = JavascriptBridge(webView, injected, token, receiver, listener)
    }
    WebProxyCarriers.onViewMade(profile)
    isCounted = true
    if (bridge == null) {
      fail(TdApi.WebProxyCarrierErrorUnsupported())
    } else {
      webView.loadUrl(address.url)
    }
  }

  fun deliver(data: ByteArray) {
    if (isDone) {
      return
    }
    if (data.size > MAX_MESSAGE_BYTES || toPage.size >= MAX_QUEUED_MESSAGES ||
      toPageBytes + data.size > MAX_QUEUED_BYTES
    ) {
      fail(TdApi.WebProxyCarrierErrorTerminated())
      return
    }
    toPage.addLast(data)
    toPageBytes += data.size
    flush()
  }

  fun close() {
    if (isDone) {
      return
    }
    isDone = true
    val bridge = bridge
    val document = document
    if (hasPassed && bridge != null && document != null) {
      bridge.postText(document, encodeText(bridge, CLOSE_MESSAGE))
      UI.post({ destroy() }, CLOSE_DELAY_MS)
    } else {
      destroy()
    }
  }

  private fun onPageMessage(text: String?, data: ByteArray?, isMainFrame: Boolean, document: Any) {
    // Frames can't exist by the CSP; a reload or a navigation fails the carrier before it talks
    if (isDone || !isMainFrame || (this.document != null && document !== this.document)) {
      return
    }
    val bridge = bridge ?: return
    var message = text
    var binary = data
    if (!bridge.isBinary && message != null) {
      when {
        message.startsWith("b") -> {
          if (message.length - 1 > MAX_BASE64_CHARS) {
            fail(TdApi.WebProxyCarrierErrorTerminated())
            return
          }
          binary = decodeBase64(message.substring(1))
          if (binary == null) {
            fail(TdApi.WebProxyCarrierErrorTerminated())
            return
          }
          message = null
        }
        message.startsWith("t") -> message = message.substring(1)
        else -> return
      }
    }
    if ((message?.length ?: 0) > MAX_MESSAGE_BYTES || (binary?.size ?: 0) > MAX_MESSAGE_BYTES) {
      fail(TdApi.WebProxyCarrierErrorTerminated())
      return
    }
    this.document = document
    if (!hasPassed && Config.ENABLE_TEST_HOOKS) {
      testFirstMessageListener?.invoke(SystemClock.uptimeMillis() - startTime)
    }
    hasPassed = true
    if (message != null) {
      host.onText(message)
    } else if (binary != null) {
      host.onBinary(binary)
    }
    flush()
  }

  private fun flush() {
    val bridge = bridge ?: return
    val document = document ?: return
    while (!isDone && toPage.isNotEmpty()) {
      val data = toPage.removeFirst()
      toPageBytes -= data.size
      if (bridge.isBinary) {
        bridge.postBinary(document, data)
      } else {
        bridge.postText(document, "b" + Base64.encodeToString(data, Base64.NO_WRAP))
      }
    }
  }

  private fun fail(error: TdApi.WebProxyCarrierError) {
    if (isDone) {
      return
    }
    isDone = true
    host.onFailed(error)
    // Not inside a callback of WebView, which may still use the view
    UI.post { destroy() }
  }

  private fun destroy() {
    toPage.clear()
    bridge?.remove()
    bridge = null
    webView.stopLoading()
    webView.destroy()
    if (!hasProfile) {
      forgetOrigin()
    }
    if (isCounted) {
      isCounted = false
      WebProxyCarriers.onViewDestroyed(profile)
    }
  }

  private fun forgetOrigin() {
    // Without a profile of its own the carrier shares the default one: what its origin left there
    // goes, as far as WebView lets an app delete it, without telling when
    WebStorage.getInstance().deleteOrigin(address.origin)
    val cookies = CookieManager.getInstance()
    val url = address.origin + address.pathPrefix
    val names = cookies.getCookie(url).orEmpty().split(';')
      .map { it.substringBefore('=').trim() }.filter { it.isNotEmpty() }
    // A cookie goes only by its own path and domain, which WebView doesn't tell
    val segments = address.pathPrefix.split('/').filter { it.isNotEmpty() }
    val paths = listOf("/") + segments.indices.flatMap { index ->
      val path = segments.take(index + 1).joinToString("/", prefix = "/")
      listOf(path, "$path/")
    }
    val labels = address.host.split('.')
    val domains = (0..labels.size - 2).map { labels.drop(it).joinToString(".") }
    for (name in names) {
      for (path in paths) {
        cookies.setCookie(url, "$name=; Max-Age=0; Path=$path; Secure")
        for (domain in domains) {
          cookies.setCookie(url, "$name=; Max-Age=0; Path=$path; Domain=$domain; Secure")
        }
      }
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun configure(settings: WebSettings) {
    settings.userAgentString = userAgent
    tgx.flavor.hideWebProxyMarkers(settings)
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = false
    @Suppress("DEPRECATION")
    settings.databaseEnabled = false
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setGeolocationEnabled(false)
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.setSupportMultipleWindows(false)
    settings.setSupportZoom(false)
    settings.loadsImagesAutomatically = false
    settings.blockNetworkImage = true
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      settings.mediaPlaybackRequiresUserGesture = true
    }
    settings.cacheMode = WebSettings.LOAD_NO_CACHE
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
      if (!hasProfile) {
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
      }
    }
    @Suppress("DEPRECATION")
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      settings.saveFormData = false
    }
    @Suppress("DEPRECATION")
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
      settings.allowFileAccessFromFileURLs = false
      settings.allowUniversalAccessFromFileURLs = false
    }
  }

  private fun intercept(
    url: String,
    isMainFrame: Boolean?,
    method: String? = null,
    headers: Map<String, String>? = null
  ): WebResourceResponse? {
    // Old WebView: only the first document, with the hardening; isMainFrame is null before 5.0
    val documentScript = documentScript
    val requestUrl = url.substringBefore('#')
    if (documentScript != null &&
      (isMainFrame == true || requestUrl == address.requestUrl || !isDocumentRequested.get())
    ) {
      if (requestUrl != address.requestUrl || !isDocumentRequested.compareAndSet(false, true)) {
        isDocumentRequested.set(true)
        UI.post { fail(TdApi.WebProxyCarrierErrorLoadFailed("document")) }
        return forbidden()
      }
      return fetchDocument(requestUrl, documentScript)
    }
    // New WebView: one document, so neither a reload nor a prerender gets another
    if (isMainFrame == true && !isDocumentRequested.compareAndSet(false, true)) {
      return forbidden()
    }
    if (method != null && isMainFrame != true && !isRelayRequest(method, headers.orEmpty())) {
      return forbidden()
    }
    return if (address.isAllowedRequest(url)) null else forbidden()
  }

  private fun fetchDocument(url: String, script: String): WebResourceResponse {
    // Old WebView runs no script before the page's own: the CSP and the hardening go at its start
    val html = try {
      readDocument(url)
    } catch (e: IOException) {
      null
    }
    // Declarative shadow roots hide frames from the hardening, and old WebView runs no script in
    // frames of another origin
    if (html == null || html.contains("shadowroot", ignoreCase = true)) {
      UI.post { fail(TdApi.WebProxyCarrierErrorLoadFailed("document")) }
      return forbidden()
    }
    val policy = policy(address)
    val start = DOCTYPE.find(html)?.range?.last?.plus(1) ?: 0
    val document = html.substring(0, start) +
      "<meta http-equiv=\"Content-Security-Policy\" content=\"$policy\"><script>$script</script>" +
      html.substring(start)
    val body = ByteArrayInputStream(document.toByteArray(Charsets.UTF_8))
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      val headers = mapOf(
        "Content-Security-Policy" to policy,
        "X-DNS-Prefetch-Control" to "off",
        "Cache-Control" to "no-store"
      )
      WebResourceResponse("text/html", "utf-8", 200, "OK", headers, body)
    } else {
      WebResourceResponse("text/html", "utf-8", body)
    }
  }

  private fun readDocument(url: String): String? {
    val connection = URL(url).openConnection() as? HttpsURLConnection ?: return null
    try {
      tgx.flavor.prepareWebProxyDocument(connection)
      connection.instanceFollowRedirects = false
      connection.useCaches = false
      connection.connectTimeout = DOCUMENT_TIMEOUT_MS
      connection.readTimeout = DOCUMENT_TIMEOUT_MS
      connection.setRequestProperty("User-Agent", userAgent)
      connection.setRequestProperty("Accept", "text/html")
      val type = connection.contentType
      if (connection.responseCode != HttpURLConnection.HTTP_OK || type == null ||
        !type.startsWith("text/html")
      ) {
        return null
      }
      val charset = CHARSET.find(type)?.groupValues?.get(1)?.trim()?.let {
        try {
          Charset.forName(it)
        } catch (e: IllegalArgumentException) {
          null
        }
      } ?: Charsets.UTF_8
      val bytes = connection.inputStream.use { readAtMost(it, MAX_DOCUMENT_BYTES) } ?: return null
      return String(bytes, charset)
    } finally {
      connection.disconnect()
    }
  }

  // region @MadeByLLM("gpt-6.3-astra", id = "webproxy-client-legacy")
  private open inner class Client : WebViewClient() {
    @Deprecated("Deprecated in Java")
    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
      fail(TdApi.WebProxyCarrierErrorLoadFailed("navigation by url"))
      return true
    }

    @Deprecated("Deprecated in Java")
    override fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? =
      intercept(url, null)

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
      pagesStarted++
      if (pagesStarted > 1 || url == null || !address.isCanonical(url)) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed("page"))
      }
    }

    @Deprecated("Deprecated in Java")
    override fun onReceivedError(
      view: WebView,
      errorCode: Int,
      description: String?,
      failingUrl: String?
    ) {
      fail(TdApi.WebProxyCarrierErrorLoadFailed("error $errorCode"))
    }

    @SuppressLint("WebViewClientOnReceivedSslError")
    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
      handler.cancel()
      fail(TdApi.WebProxyCarrierErrorLoadFailed("certificate " + error.primaryError))
    }
  }

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private open inner class ClientApi21 : Client() {
    override fun shouldInterceptRequest(
      view: WebView,
      request: android.webkit.WebResourceRequest
    ): WebResourceResponse? =
      intercept(
        request.url.toString(),
        request.isForMainFrame,
        request.method,
        request.requestHeaders
      )
  }

  @RequiresApi(Build.VERSION_CODES.M)
  private open inner class ClientApi23 : ClientApi21() {
    override fun onReceivedError(
      view: WebView,
      request: android.webkit.WebResourceRequest,
      error: android.webkit.WebResourceError
    ) {
      // By its code only: descriptions of WebView may contain the URL
      if (request.isForMainFrame) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed("error " + error.errorCode))
      }
    }

    override fun onReceivedHttpError(
      view: WebView,
      request: android.webkit.WebResourceRequest,
      errorResponse: WebResourceResponse
    ) {
      if (request.isForMainFrame) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed("HTTP " + errorResponse.statusCode))
      }
    }
  }

  @RequiresApi(Build.VERSION_CODES.N)
  private open inner class ClientApi24 : ClientApi23() {
    override fun shouldOverrideUrlLoading(
      view: WebView,
      request: android.webkit.WebResourceRequest
    ): Boolean {
      // Loads by loadUrl don't come here: every navigation of the page and every redirect does
      if (request.isForMainFrame) {
        fail(
          TdApi.WebProxyCarrierErrorLoadFailed(
            if (request.isRedirect) "redirect" else "navigation"
          )
        )
      }
      return true
    }
  }

  @RequiresApi(Build.VERSION_CODES.O)
  private open inner class ClientApi26 : ClientApi24() {
    override fun onRenderProcessGone(
      view: WebView,
      detail: android.webkit.RenderProcessGoneDetail
    ): Boolean {
      fail(TdApi.WebProxyCarrierErrorTerminated())
      return true
    }
  }

  @RequiresApi(Build.VERSION_CODES.O_MR1)
  private inner class ClientApi27 : ClientApi26() {
    override fun onSafeBrowsingHit(
      view: WebView,
      request: android.webkit.WebResourceRequest,
      threatType: Int,
      callback: android.webkit.SafeBrowsingResponse
    ) {
      callback.backToSafety(false)
      fail(TdApi.WebProxyCarrierErrorLoadFailed("safe browsing $threatType"))
    }
  }
  // endregion

  // region @MadeByLLM("gpt-6.3-astra", id = "webproxy-legacy-compat")
  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private class ChromeApi21 : Chrome() {
    override fun onPermissionRequest(request: android.webkit.PermissionRequest) = request.deny()

    override fun onShowFileChooser(
      webView: WebView,
      filePathCallback: ValueCallback<Array<android.net.Uri>>,
      fileChooserParams: android.webkit.WebChromeClient.FileChooserParams
    ): Boolean {
      filePathCallback.onReceiveValue(null)
      return true
    }
  }
  // endregion

  private open class Chrome : WebChromeClient() { // @MadeByLLM("gpt-6.3-astra")
    // region @MadeByLLM("gpt-6.3-astra", id = "webproxy-legacy-compat")
    override fun onGeolocationPermissionsShowPrompt(
      origin: String?,
      callback: GeolocationPermissions.Callback
    ) =
      callback.invoke(origin, false, false)
    // endregion

    override fun onCreateWindow(
      view: WebView,
      isDialog: Boolean,
      isUserGesture: Boolean,
      resultMsg: android.os.Message
    ): Boolean = false

    override fun onJsAlert(
      view: WebView,
      url: String?,
      message: String?,
      result: JsResult
    ): Boolean {
      result.cancel()
      return true
    }

    override fun onJsConfirm(
      view: WebView,
      url: String?,
      message: String?,
      result: JsResult
    ): Boolean {
      result.cancel()
      return true
    }

    override fun onJsPrompt(
      view: WebView,
      url: String?,
      message: String?,
      defaultValue: String?,
      result: JsPromptResult
    ): Boolean {
      result.cancel()
      return true
    }

    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
      // Messages of the console may hold the capability: only test builds pass them on
      if (Config.ENABLE_TEST_HOOKS) {
        testConsoleListener?.invoke(consoleMessage.message() + " @" + consoleMessage.lineNumber())
      }
      return true
    }
  }

  companion object {
    /** Test hook: the milliseconds from the start of a carrier to the first message of its page */
    @JvmStatic
    var testFirstMessageListener: ((Long) -> Unit)? = null

    /** Test hook: messages of the console of pages of carriers, with their lines */
    @JvmStatic
    var testConsoleListener: ((String) -> Unit)? = null

    /** Test hook: the way of old WebView also where WebView has everything */
    @JvmStatic
    var testOldWebView = false

    /** The largest message either way, above the 1 MiB frames of tproxy-server */
    const val MAX_MESSAGE_BYTES = 2 * 1024 * 1024
    const val MAX_BASE64_CHARS = (MAX_MESSAGE_BYTES + 2) / 3 * 4
    const val MAX_QUEUED_MESSAGES = 4096
    const val MAX_QUEUED_BYTES = 8L * 1024 * 1024
    private const val CLOSE_MESSAGE = "{\"t\":\"close\"}"
    private const val CLOSE_DELAY_MS = 200L
    private const val MAX_DOCUMENT_BYTES = 1024 * 1024
    private const val DOCUMENT_TIMEOUT_MS = 15_000
    private val PLACEHOLDER = Regex("__[A-Z]+__")
    private val DOCTYPE = Regex("^\\uFEFF?\\s*<!doctype[^>]*>", RegexOption.IGNORE_CASE)
    private val CHARSET = Regex("charset=([^;]+)", RegexOption.IGNORE_CASE)
    private val PLATFORM = Regex("\\(.*?\\)(?= AppleWebKit/)")
    private val CHROME_VERSION = Regex("Chrome/(\\d+)[.\\d]*")

    private val RELAY_METHODS = setOf("POST", "DELETE")
    private val REPORT_TYPES = listOf("application/csp-report", "application/reports+json")
    private val DEVICE_HINTS = setOf("dpr", "sec-ch-dpr", "viewport-width", "sec-ch-viewport-width",
      "sec-ch-viewport-height", "width", "sec-ch-width", "device-memory", "sec-ch-device-memory",
      "rtt", "downlink", "ect", "save-data", "sec-ch-prefers-color-scheme",
      "sec-ch-prefers-reduced-motion", "sec-ch-prefers-reduced-transparency")

    private fun isRelayRequest(method: String, headers: Map<String, String>): Boolean {
      // What the standard page of tproxy-server sends after its document: only POST and DELETE,
      // so that the server never sees a GET that the page's markup makes by a media query or the
      // density of the screen (a preload by media, an image of srcset), reports of its own CSP,
      // which name such a choice, or client hints of the device that it asked for
      return method.uppercase(Locale.ROOT) in RELAY_METHODS && headers.none { (name, value) ->
        val key = name.lowercase(Locale.ROOT)
        key in DEVICE_HINTS || key == "content-type" &&
          REPORT_TYPES.any { value.trim().lowercase(Locale.ROOT).startsWith(it) }
      }
    }

    private fun genericUserAgent(original: String): String {
      // As Chrome's reduced one, the same on every phone: no model, build or minor versions
      val platform = if ("; wv)" in original) "Linux; Android 10; K; wv" else "Linux; Android 10; K"
      return original.replaceFirst(PLATFORM, "($platform)")
        .replace(CHROME_VERSION) { "Chrome/${it.groupValues[1]}.0.0.0" }
    }

    private fun policy(address: CarrierAddress): String {
      // Also for WebSockets; a path matches as a prefix only with a slash at its end
      val prefix = address.host + address.pathPrefix
      val paths = if (prefix.endsWith("/")) listOf(prefix) else listOf(prefix, "$prefix/")
      val connect = paths.joinToString(" ") { "https://$it wss://$it" }
      return "default-src 'none'; base-uri 'none'; child-src 'none'; " +
        "connect-src $connect; font-src 'none'; form-action 'none'; " +
        "frame-src 'none'; img-src 'none'; manifest-src 'none'; media-src 'none'; " +
        "object-src 'none'; script-src 'unsafe-inline'; script-src-attr 'none'; " +
        "style-src 'none'; worker-src 'none'; require-trusted-types-for 'script'"
    }

    private fun readAtMost(input: InputStream, limit: Int): ByteArray? {
      // Null when there's more
      val output = ByteArrayOutputStream()
      val buffer = ByteArray(8192)
      while (true) {
        val count = input.read(buffer)
        if (count < 0) {
          return output.toByteArray()
        }
        output.write(buffer, 0, count)
        if (output.size() > limit) {
          return null
        }
      }
    }

    private fun randomName(): String {
      val bytes = ByteArray(16)
      SecureRandom().nextBytes(bytes)
      return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun encodeText(bridge: CarrierBridge, text: String): String =
      if (bridge.isBinary) text else "t$text"

    private fun forbidden(): WebResourceResponse =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        WebResourceResponse("text/plain", "utf-8", 403, "Forbidden", emptyMap(),
          ByteArrayInputStream(ByteArray(0)))
      } else {
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
      }

    private fun decodeBase64(text: String): ByteArray? =
      try {
        Base64.decode(text, Base64.NO_WRAP)
      } catch (e: IllegalArgumentException) {
        null
      }
  }
}
