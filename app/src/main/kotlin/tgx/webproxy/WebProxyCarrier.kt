package tgx.webproxy

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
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
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.HttpsURLConnection

/** A hidden web view of a web proxy on the main thread; any failure is reported once */
class WebProxyCarrier(
  context: Context,
  private val address: CarrierAddress,
  private val bridgeName: String,
  private val host: Host,
  profile: String,
  /** A carrier used the profile before: its HTTP cache is cleared too */
  isReused: Boolean,
  /** When the carrier was asked for, before its profile was cleared */
  private val startTime: Long = SystemClock.uptimeMillis()
) {
  interface Host {
    fun onText(text: String)

    fun onBinary(data: ByteArray)

    fun onFailed(error: TdApi.WebProxyCarrierError)
  }

  private val webView = WebView(context.applicationContext)
  private val hasProfile = tgx.flavor.setWebProxyProfile(webView, profile)
  private val userAgent = webView.settings.userAgentString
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

  init {
    if (hasProfile && isReused) {
      webView.clearCache(true)
    }
    configure(webView.settings)
    webView.webViewClient = Client()
    webView.webChromeClient = Chrome()
    webView.setDownloadListener { _, _, _, _, _ -> }
    val script = context.assets.open("webproxy/hardening.js").bufferedReader().use { it.readText() }
      .replace("__BRIDGE__", bridgeName)
      .replace("__POLICY__", JSONObject.quote(policy(address.host)))
    val listener = object : CarrierBridge.Listener {
      override fun onMessage(text: String?, data: ByteArray?, isMainFrame: Boolean, document: Any) {
        onPageMessage(text, data, isMainFrame, document)
      }
    }
    if (!Config.ENABLE_TEST_HOOKS || !testOldWebView) {
      bridge = tgx.flavor.installWebProxyBridge(webView, address.origin, bridgeName,
        script.replace("__INJECTED__", bridgeName).replace("__TOKEN__", "")
          .replace("__RECEIVER__", ""), listener)
    }
    if (bridge == null && WebProxyCarriers.isSupported()) {
      // Old WebView, without scripts of the document start or the web message listener, see
      // "Old WebView" in design.md
      val injected = "_" + randomName()
      val token = randomName()
      val receiver = "_" + randomName()
      documentScript = script.replace("__INJECTED__", injected)
        .replace("__ENCODING__", "base64")
        .replace("__TOKEN__", token)
        .replace("__RECEIVER__", receiver)
      bridge = JavascriptBridge(webView, injected, token, receiver, listener)
    }
    if (bridge == null) {
      fail(TdApi.WebProxyCarrierErrorUnsupported())
    } else {
      webView.loadUrl(address.url)
    }
  }

  fun deliver(data: ByteArray) {
    // Data of TDLib to the page, in order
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
    // By updateWebProxyCarrierClosed: the page may end its session first, if it passed anything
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
          binary = decodeBase64(message.substring(1)) ?: return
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
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun configure(settings: WebSettings) {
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

  private fun intercept(url: String, isMainFrame: Boolean?): WebResourceResponse? {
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
    return if (address.isAllowedRequest(url)) null else forbidden()
  }

  private fun fetchDocument(url: String, script: String): WebResourceResponse {
    // Old WebView runs no script before the page's own: the CSP and the hardening go at its start
    val html = try {
      readDocument(url)
    } catch (e: IOException) {
      null
    }
    if (html == null) {
      UI.post { fail(TdApi.WebProxyCarrierErrorLoadFailed("document")) }
      return forbidden()
    }
    val policy = policy(address.host)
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
    // The document of the bridge by HTTPS of the platform, without cookies, cache or redirects
    val connection = URL(url).openConnection() as? HttpsURLConnection ?: return null
    try {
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

  private inner class Client : WebViewClient() {
    @TargetApi(Build.VERSION_CODES.N)
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
      // Loads by loadUrl don't come here: every navigation of the page and every redirect does
      if (request.isForMainFrame) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed(
          if (request.isRedirect) "redirect" else "navigation"
        ))
      }
      return true
    }

    @Deprecated("Deprecated in Java")
    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
      fail(TdApi.WebProxyCarrierErrorLoadFailed("navigation by url"))
      return true
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    override fun shouldInterceptRequest(
      view: WebView,
      request: WebResourceRequest
    ): WebResourceResponse? = intercept(request.url.toString(), request.isForMainFrame)

    @Deprecated("Deprecated in Java")
    override fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? =
      intercept(url, null)

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
      // The canonical URL loads once: a reload or another document fails the carrier
      pagesStarted++
      if (pagesStarted > 1 || url == null || !address.isCanonical(url)) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed("page"))
      }
    }

    @TargetApi(Build.VERSION_CODES.M)
    override fun onReceivedError(
      view: WebView,
      request: WebResourceRequest,
      error: WebResourceError
    ) {
      // By its code only: descriptions of WebView may contain the URL
      if (request.isForMainFrame) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed("error " + error.errorCode))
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

    @TargetApi(Build.VERSION_CODES.M)
    override fun onReceivedHttpError(
      view: WebView,
      request: WebResourceRequest,
      errorResponse: WebResourceResponse
    ) {
      if (request.isForMainFrame) {
        fail(TdApi.WebProxyCarrierErrorLoadFailed("HTTP " + errorResponse.statusCode))
      }
    }

    @SuppressLint("WebViewClientOnReceivedSslError")
    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
      handler.cancel()
      fail(TdApi.WebProxyCarrierErrorLoadFailed("certificate " + error.primaryError))
    }

    @TargetApi(Build.VERSION_CODES.O_MR1)
    override fun onSafeBrowsingHit(
      view: WebView,
      request: WebResourceRequest,
      threatType: Int,
      callback: SafeBrowsingResponse
    ) {
      callback.backToSafety(false)
      fail(TdApi.WebProxyCarrierErrorLoadFailed("safe browsing $threatType"))
    }

    @TargetApi(Build.VERSION_CODES.O)
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
      fail(TdApi.WebProxyCarrierErrorTerminated())
      return true
    }
  }

  private inner class Chrome : WebChromeClient() {
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    override fun onPermissionRequest(request: PermissionRequest) = request.deny()

    override fun onGeolocationPermissionsShowPrompt(
      origin: String?,
      callback: GeolocationPermissions.Callback
    ) = callback.invoke(origin, false, false)

    override fun onShowFileChooser(
      webView: WebView,
      filePathCallback: ValueCallback<Array<android.net.Uri>>,
      fileChooserParams: FileChooserParams
    ): Boolean {
      filePathCallback.onReceiveValue(null)
      return true
    }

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
    const val MAX_QUEUED_MESSAGES = 4096
    const val MAX_QUEUED_BYTES = 8L * 1024 * 1024
    private const val CLOSE_MESSAGE = "{\"t\":\"close\"}"
    private const val CLOSE_DELAY_MS = 200L
    private const val MAX_DOCUMENT_BYTES = 1024 * 1024
    private const val DOCUMENT_TIMEOUT_MS = 15_000
    private val DOCTYPE = Regex("^\\uFEFF?\\s*<!doctype[^>]*>", RegexOption.IGNORE_CASE)
    private val CHARSET = Regex("charset=([^;]+)", RegexOption.IGNORE_CASE)

    private fun policy(host: String): String =
      // The CSP of a carrier: connections only to its host, nothing else loads
      "default-src 'none'; base-uri 'none'; child-src 'none'; " +
        "connect-src https://$host wss://$host; font-src 'none'; form-action 'none'; " +
        "frame-src 'none'; img-src 'none'; manifest-src 'none'; media-src 'none'; " +
        "object-src 'none'; script-src 'unsafe-inline'; style-src 'none'; worker-src 'none'"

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
