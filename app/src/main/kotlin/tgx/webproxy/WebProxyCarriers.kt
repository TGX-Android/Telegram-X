package tgx.webproxy

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.os.SystemClock
import android.telephony.TelephonyManager
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.config.Config
import org.thunderdog.challegram.telegram.Tdlib
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.unsorted.AppContext
import org.thunderdog.challegram.unsorted.Settings
import tgx.flavor.startUpWebView
import java.io.File
import java.net.IDN
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Carriers of every account: updates come on threads of TDLib, carriers live on the main thread */
object WebProxyCarriers {
  private class Key(val accountId: Int, val carrierId: Int) {
    override fun equals(other: Any?): Boolean =
      other is Key && other.accountId == accountId && other.carrierId == carrierId

    override fun hashCode(): Int = accountId * 31 + carrierId
  }

  /** One carrier of one instance of TDLib, which gives ids anew */
  private class Inbox(val temporaryKey: String?) {
    val data = ConcurrentLinkedQueue<ByteArray>()
    val isScheduled = AtomicBoolean()
    val toTdlib = AtomicInteger()
    val toTdlibBytes = AtomicLong()
    @Volatile var isClosed = false
  }

  private class Profile(val name: String, val accountId: Int) {
    var isUsed = false
    var lastUsedAt = 0L
  }

  const val PROFILE_PREFIX = "carrier-"
  private const val DEFAULT_PROFILE = "Default"
  private const val LEFT_PROFILES_DELAY_MS = 10_000L
  // WebView keeps every profile it has loaded until the process ends
  private const val MAX_FRESH_PROFILES = 32
  private val BRIDGE_NAME = Regex("[A-Za-z_\$][A-Za-z0-9_\$]*")

  // Far above a normal flow, as answers of TDLib may wait behind a sync of every account
  private const val MAX_TO_TDLIB_MESSAGES = 32_768
  private const val MAX_TO_TDLIB_BYTES = 32L * 1024 * 1024

  /** Test hook: the key of the network of the moment, instead of the network itself */
  @JvmStatic
  var testNetworkKey: String? = null

  private val inboxes = ConcurrentHashMap<Key, Inbox>()
  // Main thread only
  private val carriers = HashMap<Key, WebProxyCarrier>()
  private var temporary: Key? = null
  private val profiles = HashMap<Pair<Int, String>, Profile>()
  private val views = HashMap<String, Int>()
  private val waiting = HashMap<String, MutableList<() -> Unit>>()
  private var profileCount = 0
  private var freshProfileCount = 0
  private var hasDeletedLeftProfiles = false
  private var isLeftProfilesDeletionScheduled = false

  private val ignored = Client.ResultHandler { }

  @JvmStatic
  fun isSupported(): Boolean {
    // A bridge that pages can't reach by reflection: addJavascriptInterface from Android 4.2
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1
  }

  @JvmStatic
  fun open(tdlib: Tdlib, carrier: TdApi.WebProxyCarrier) {
    val key = Key(tdlib.id(), carrier.id)
    val temporaryKey = if (carrier.isTemporary) {
      temporaryKey(tdlib.id(), carrier.origin, carrier.pathPrefix)
    } else {
      null
    }
    if (temporaryKey != null) {
      temporaryErrors.remove(temporaryKey)
    }
    val inbox = Inbox(temporaryKey)
    inboxes[key] = inbox
    UI.post {
      // WebView missing, disabled or being updated
      try {
        if (!tgx.flavor.hasWebView(AppContext.get())) {
          report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorTerminated())
          return@post
        }
        startUpWebView(AppContext.get()) { openOnMain(tdlib, key, inbox, carrier) }
      } catch (e: RuntimeException) {
        report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorTerminated())
      }
    }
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
    inboxes.remove(key)?.isClosed = true
    UI.post {
      carriers.remove(key)?.close()
      if (temporary == key) {
        temporary = null
      }
    }
  }

  private fun openOnMain(tdlib: Tdlib, key: Key, inbox: Inbox, carrier: TdApi.WebProxyCarrier) {
    if (inboxes[key] !== inbox || inbox.isClosed) {
      return
    }
    val address = CarrierAddress.of(carrier.url, carrier.origin, carrier.pathPrefix)
    if (address == null || !BRIDGE_NAME.matches(carrier.bridgeObjectName)) {
      report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorUnsupported())
      return
    }
    if (carrier.isTemporary) {
      // Temporary carriers only test a proxy: one web view for them at a time
      if (temporary != null) {
        report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorRefused())
        return
      }
      temporary = key
    }
    val startTime = SystemClock.uptimeMillis()
    try {
      takeProfile(key.accountId) { profile, isReused ->
        if (inboxes[key] !== inbox || inbox.isClosed) {
          return@takeProfile
        }
        val opened = try {
          WebProxyCarrier(AppContext.get(), address, carrier.bridgeObjectName,
            object : WebProxyCarrier.Host {
              override fun onText(text: String) {
                send(tdlib, key, inbox, TdApi.WebProxyCarrierMessageText(text), text.length)
              }

              override fun onBinary(data: ByteArray) {
                send(tdlib, key, inbox, TdApi.WebProxyCarrierMessageBinary(data), data.size)
              }

              override fun onFailed(error: TdApi.WebProxyCarrierError) {
                report(tdlib, key, inbox, error)
              }
            }, profile, isReused, startTime)
        } catch (e: RuntimeException) {
          report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorTerminated())
          return@takeProfile
        }
        // A carrier that failed while it was made is already reported
        if (inboxes[key] === inbox) {
          carriers[key] = opened
          drain(key, inbox)
        } else {
          opened.close()
        }
      }
    } catch (e: RuntimeException) {
      report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorTerminated())
    }
  }

  @JvmStatic
  fun closeAll(tdlib: Tdlib, isLoggedOut: Boolean) {
    // An account that logged out may come back as another one, so its profiles are never reused
    val accountId = tdlib.id()
    for (key in inboxes.keys.filter { it.accountId == accountId }) {
      inboxes.remove(key)?.isClosed = true
    }
    UI.post {
      for (key in carriers.keys.filter { it.accountId == accountId }) {
        carriers.remove(key)?.close()
      }
      if (temporary?.accountId == accountId) {
        temporary = null
      }
      if (isLoggedOut) {
        // Their data now, the profiles themselves at the next start
        val names = profiles.entries.filter { it.key.first == accountId }.map { it.value.name }
        profiles.keys.removeAll { it.first == accountId }
        for (name in names.distinct()) {
          whenWithoutViews(name) { tgx.flavor.clearWebProxyProfile(name) { } }
        }
      }
    }
  }

  @JvmStatic
  fun takeProfile(accountId: Int, use: (String, Boolean) -> Unit) {
    // A new network gets a fresh profile, so that nothing of the browser links two networks
    deleteLeftProfiles(false)
    val key = accountId to networkKey()
    fun isOpen(profile: Profile) = carriers.values.any { it.profile == profile.name }
    val profile = profiles[key]
      ?: profiles.values.filter { it.accountId == accountId && !isOpen(it) }
        .takeIf { profiles.size >= Config.WEB_PROXY_MAX_PROFILES }
        ?.minByOrNull { it.lastUsedAt }
        ?.also { moved -> profiles.values.remove(moved) }
      ?: newProfile(accountId)
    profiles[key] = profile
    profile.lastUsedAt = SystemClock.uptimeMillis()
    if (!profile.isUsed) {
      profile.isUsed = true
      use(profile.name, false)
    } else if (isOpen(profile)) {
      // Shared with a carrier still open, e.g. a ping beside the connection, not cleared under it
      use(profile.name, false)
    } else {
      whenWithoutViews(profile.name) {
        tgx.flavor.clearWebProxyProfile(profile.name) { isCleared ->
          if (isCleared || freshProfileCount >= MAX_FRESH_PROFILES) {
            use(profile.name, true)
          } else {
            freshProfileCount++
            val fresh = newProfile(accountId)
            fresh.isUsed = true
            fresh.lastUsedAt = profile.lastUsedAt
            profiles.entries.filter { it.value === profile }.forEach { it.setValue(fresh) }
            use(fresh.name, false)
          }
        }
      }
    }
  }

  @JvmStatic
  fun onViewMade(profile: String) {
    views[profile] = (views[profile] ?: 0) + 1
  }

  @JvmStatic
  fun onViewDestroyed(profile: String) {
    val count = (views[profile] ?: 1) - 1
    if (count > 0) {
      views[profile] = count
      return
    }
    views.remove(profile)
    waiting.remove(profile)?.forEach { it() }
  }

  private fun whenWithoutViews(profile: String, action: () -> Unit) {
    if (views.containsKey(profile)) {
      waiting.getOrPut(profile) { mutableListOf() } += action
    } else {
      action()
    }
  }

  private fun newProfile(accountId: Int): Profile {
    val name = PROFILE_PREFIX + accountId + "-" + ++profileCount
    if (tgx.flavor.hasWebProxyProfiles()) {
      // Before a carrier loads it, so that the next start deletes it, also after a crash
      Settings.instance().addWebProxyProfile(name)
    }
    return Profile(name, accountId)
  }

  private fun networkKey(): String {
    // Without the permission of location, which the name of Wi-Fi needs; never logged
    testNetworkKey?.takeIf { Config.ENABLE_TEST_HOOKS }?.let { return it }
    val context = AppContext.get()
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    fun operator(): String =
      (context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager)
        ?.networkOperator.orEmpty()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      val network = connectivity.activeNetwork ?: return "none"
      // region @MadeByLLM("gpt-6.3-astra", id = "webproxy-legacy-compat")
      // Kotlin adds captured NetworkCapabilities to the signature of a local function.
      val transport = connectivity.getNetworkCapabilities(network)?.run {
        when {
          hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) -> "vpn"
          hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> {
            return "cellular " + operator()
          }
          hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
          hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
          else -> null
        }
      } ?: "other"
      // endregion
      val properties = connectivity.getLinkProperties(network)
      val gateways = properties?.routes.orEmpty().filter { it.isDefaultRoute }
        .mapNotNull { it.gateway?.hostAddress }.sorted()
      val servers = properties?.dnsServers.orEmpty().mapNotNull { it.hostAddress }.sorted()
      return "$transport $gateways $servers"
    }
    @Suppress("DEPRECATION")
    val info = connectivity.activeNetworkInfo ?: return "none"
    @Suppress("DEPRECATION")
    return if (info.type == ConnectivityManager.TYPE_MOBILE) {
      "cellular " + operator()
    } else {
      info.typeName + " " + info.extraInfo
    }
  }

  @JvmStatic
  fun deleteLeftProfilesAfterStart() {
    // Not on the way of the first frames, as it loads WebView
    if (isLeftProfilesDeletionScheduled) {
      return
    }
    isLeftProfilesDeletionScheduled = true
    UI.post({
      try {
        deleteLeftProfiles(true)
      } catch (e: RuntimeException) {
        // WebView missing, disabled or being updated: the next start deletes them
      }
    }, LEFT_PROFILES_DELAY_MS)
  }

  private fun deleteLeftProfiles(isStart: Boolean) {
    // Once in a process, before its first carrier: the profiles of carriers of processes before
    if (hasDeletedLeftProfiles) {
      return
    }
    val listed = Settings.instance().webProxyProfiles
    if ((isStart && listed == null) || !tgx.flavor.hasWebView(AppContext.get())) {
      return
    }
    for (name in listed.orEmpty().toSet() + tgx.flavor.webProxyProfileNames(PROFILE_PREFIX)) {
      tgx.flavor.deleteWebProxyProfile(name)
    }
    // WebView gives a folder of a profile it doesn't know, with its data, to the next new profile
    if (tgx.flavor.hasWebProxyProfiles() &&
      tgx.flavor.webProxyProfileNames("").all { it == DEFAULT_PROFILE }
    ) {
      val context = AppContext.get()
      val roots = File(context.applicationInfo.dataDir).listFiles().orEmpty()
        .filter { it.name.startsWith("app_webview") } +
        context.cacheDir.listFiles().orEmpty().filter { it.name.startsWith("WebView") }
      for (root in roots) {
        root.listFiles().orEmpty()
          .filter { it.isDirectory && it.name.startsWith("Profile ") }
          .forEach { it.deleteRecursively() }
      }
    }
    // Only once all went, so that a failure leaves them to the next try
    Settings.instance().takeWebProxyProfiles()
    hasDeletedLeftProfiles = true
  }

  private fun drain(key: Key, inbox: Inbox) {
    inbox.isScheduled.set(false)
    // Before the carrier is made, data waits in the queue
    val carrier = carriers[key] ?: return
    while (!inbox.isClosed) {
      carrier.deliver(inbox.data.poll() ?: break)
    }
  }

  private fun send(
    tdlib: Tdlib,
    key: Key,
    inbox: Inbox,
    message: TdApi.WebProxyCarrierMessage,
    size: Int
  ) {
    if (inbox.isClosed) {
      return
    }
    if (inbox.toTdlib.incrementAndGet() > MAX_TO_TDLIB_MESSAGES ||
      inbox.toTdlibBytes.addAndGet(size.toLong()) > MAX_TO_TDLIB_BYTES
    ) {
      val carrier = carriers[key]
      report(tdlib, key, inbox, TdApi.WebProxyCarrierErrorTerminated())
      carrier?.close()
      return
    }
    tdlib.sendOptional(TdApi.ProcessWebProxyCarrierMessage(key.carrierId, message)) {
      inbox.toTdlib.decrementAndGet()
      inbox.toTdlibBytes.addAndGet(-size.toLong())
    }
  }

  private fun report(tdlib: Tdlib, key: Key, inbox: Inbox, error: TdApi.WebProxyCarrierError) {
    if (!inboxes.remove(key, inbox)) {
      return
    }
    inbox.isClosed = true
    carriers.remove(key)
    if (temporary == key) {
      temporary = null
    }
    inbox.temporaryKey?.let {
      temporaryErrors[it] = TemporaryError(error, SystemClock.uptimeMillis())
    }
    tdlib.sendOptional(TdApi.ReportWebProxyCarrierError(key.carrierId, error), ignored)
  }

  private class TemporaryError(val error: TdApi.WebProxyCarrierError, val uptimeMillis: Long)

  private val temporaryErrors = ConcurrentHashMap<String, TemporaryError>()

  private fun temporaryKey(accountId: Int, origin: String, pathPrefix: String): String =
    "$accountId $origin$pathPrefix".lowercase(Locale.ROOT)

  @JvmStatic
  fun onTemporaryError(
    accountId: Int,
    carrier: TdApi.WebProxyCarrier,
    error: TdApi.WebProxyCarrierError
  ) {
    val key = temporaryKey(accountId, carrier.origin, carrier.pathPrefix)
    temporaryErrors[key] = TemporaryError(error, SystemClock.uptimeMillis())
  }

  @JvmStatic
  fun temporaryError(
    accountId: Int,
    proxy: TdApi.Proxy,
    uptimeMillis: Long
  ): TdApi.WebProxyCarrierError? {
    // TDLib answers a test only with WEB_PROXY_CARRIER_FAILED, whatever the app reported
    val type = proxy.type as? TdApi.ProxyTypeWeb ?: return null
    val pathPrefix = if (type.path.isEmpty()) "/" else "/${type.path}/"
    val origin = "https://${originHost(proxy.server)}"
    val last = temporaryErrors[temporaryKey(accountId, origin, pathPrefix)]
    return if (last != null && last.uptimeMillis >= uptimeMillis) last.error else null
  }

  private fun originHost(server: String): String {
    // As TDLib makes the origin of a carrier of the server
    var host = server.trim()
    if (host.startsWith("https://", ignoreCase = true)) {
      host = host.substring("https://".length)
    }
    host = host.removeSuffix(".").lowercase(Locale.ROOT)
    return try {
      IDN.toASCII(host).lowercase(Locale.ROOT)
    } catch (e: IllegalArgumentException) {
      host
    }
  }
}
