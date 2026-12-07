@file:JvmName("WebProxySitePing")

package tgx.webproxy

import android.os.Build
import android.os.SystemClock
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.drinkless.tdlib.TdApi
import java.io.IOException
import java.net.Proxy
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

// Whether the site of a web proxy answers; only the test of TDLib tells that its relay works

private const val TIMEOUT_SECONDS = 10L

fun interface SitePingListener {
  /** [ms] of a page that answered 2xx, or -1 with the [status] it answered, 0 if none */
  fun onResult(ms: Long, status: Int)
}

class SitePing internal constructor() {
  @Volatile
  internal var call: Call? = null

  @Volatile
  internal var isCanceled = false

  fun cancel() {
    isCanceled = true
    call?.cancel()
  }
}

private val dispatcher by lazy { Dispatcher() }

fun isSitePingSupported(): Boolean {
  // OkHttp needs Android 5.0
  return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
}

private fun newClient(): OkHttpClient? {
  // A client for each ping: TLS sessions of earlier pings would tie the networks pinged from
  val trustManager = try {
    val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
    factory.init(null as KeyStore?)
    factory.trustManagers.firstOrNull { it is X509TrustManager } as? X509TrustManager
  } catch (e: GeneralSecurityException) {
    null
  } ?: return null
  val context = try {
    SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustManager), null) }
  } catch (e: GeneralSecurityException) {
    return null
  }
  return OkHttpClient.Builder()
    .dispatcher(dispatcher)
    .sslSocketFactory(context.socketFactory, trustManager)
    .proxy(Proxy.NO_PROXY)
    .connectionPool(ConnectionPool(0, 1, TimeUnit.SECONDS))
    .followRedirects(false)
    .followSslRedirects(false)
    .retryOnConnectionFailure(false)
    .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .build()
}

fun pingSite(proxy: TdApi.Proxy, listener: SitePingListener): SitePing? {
  // The listener gets the result on a thread of OkHttp, also after SitePing.cancel
  val type = proxy.type as? TdApi.ProxyTypeWeb ?: return null
  if (!isSitePingSupported()) {
    return null
  }
  // The page that a carrier loads, without its query and fragment, so nothing of the secret
  val path = if (type.path.isEmpty()) "/" else "/${type.path}/"
  val request = try {
    Request.Builder().url("https://${proxy.server}$path").build()
  } catch (e: IllegalArgumentException) {
    return null
  }
  val ping = SitePing()
  // The keys of the system are read off the main thread
  dispatcher.executorService.execute {
    val client = newClient()
    if (client == null || ping.isCanceled) {
      listener.onResult(-1, 0)
      return@execute
    }
    val call = client.newCall(request)
    ping.call = call
    if (ping.isCanceled) {
      call.cancel()
    }
    val startTime = SystemClock.elapsedRealtime()
    call.enqueue(object : Callback {
      override fun onFailure(call: Call, e: IOException) {
        listener.onResult(-1, 0)
      }

      override fun onResponse(call: Call, response: Response) {
        val ms = SystemClock.elapsedRealtime() - startTime
        val status = response.code
        response.close()
        listener.onResult(if (status in 200..299) ms else -1, status)
      }
    })
  }
  return ping
}
