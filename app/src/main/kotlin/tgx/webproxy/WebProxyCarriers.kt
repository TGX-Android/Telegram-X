package tgx.webproxy

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The one owner of all carriers of web proxies of the process, of every account: TDLib makes a
 * WebProxyManager for each Td, so each account opens carriers of its own. Updates come on the
 * thread of each client of TDLib, carriers live on the main thread.
 */
object WebProxyCarriers {
  private class Key(val accountId: Int, val carrierId: Int) {
    override fun equals(other: Any?): Boolean =
      other is Key && other.accountId == accountId && other.carrierId == carrierId

    override fun hashCode(): Int = accountId * 31 + carrierId
  }

  /** Data of TDLib on its way to the main thread, drained by one runnable while it isn't empty */
  private class Inbox {
    val data = ConcurrentLinkedQueue<ByteArray>()
    val isScheduled = AtomicBoolean()
    @Volatile var isClosed = false
  }

  /** A profile of one account, made in one network, see [takeProfile] */
  private class Profile(val name: String, val accountId: Int) {
    var isUsed = false
    var lastUsedAt = 0L
  }

  /** Names of profiles of carriers start with it */
  const val PROFILE_PREFIX = "carrier-"
  private const val DEFAULT_PROFILE = "Default"
  private const val LEFT_PROFILES_DELAY_MS = 10_000L

  /** Test hook: the key of the network of the moment, instead of the network itself */
  @JvmStatic
  var testNetworkKey: String? = null

  private val inboxes = ConcurrentHashMap<Key, Inbox>()
  // Main thread only
  private val carriers = HashMap<Key, WebProxyCarrier>()
  private var temporary: Key? = null
  private val profiles = HashMap<Pair<Int, String>, Profile>()
  private var profileCount = 0
  private var hasDeletedLeftProfiles = false

  private val ignored = Client.ResultHandler { }

  @JvmStatic
  fun isSupported(): Boolean {
    // A bridge that pages can't reach by reflection: addJavascriptInterface from Android 4.2
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1
  }

  @JvmStatic
  fun open(tdlib: Tdlib, carrier: TdApi.WebProxyCarrier) {
    val key = Key(tdlib.id(), carrier.id)
    inboxes[key] = Inbox()
    UI.post { openOnMain(tdlib, key, carrier) }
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
    // Messages of the carrier after the update are ignored: nothing more is delivered either
    inboxes.remove(key)?.isClosed = true
    UI.post {
      carriers.remove(key)?.close()
      if (temporary == key) {
        temporary = null
      }
    }
  }

  private fun openOnMain(tdlib: Tdlib, key: Key, carrier: TdApi.WebProxyCarrier) {
    val inbox = inboxes[key]
    if (inbox == null || inbox.isClosed) {
      return
    }
    val address = CarrierAddress.of(carrier.url, carrier.origin, carrier.pathPrefix)
    if (address == null) {
      report(tdlib, key, TdApi.WebProxyCarrierErrorUnsupported())
      return
    }
    if (carrier.isTemporary) {
      // Temporary carriers only test a proxy: one web view for them at a time
      if (temporary != null) {
        report(tdlib, key, TdApi.WebProxyCarrierErrorRefused())
        return
      }
      temporary = key
    }
    val startTime = SystemClock.uptimeMillis()
    takeProfile(key.accountId) { profile, isReused ->
      if (inboxes[key] !== inbox || inbox.isClosed) {
        // Closed while its profile was cleared
        return@takeProfile
      }
      val opened = WebProxyCarrier(AppContext.get(), address, carrier.bridgeObjectName,
        object : WebProxyCarrier.Host {
          override fun onText(text: String) {
            send(tdlib, key, TdApi.WebProxyCarrierMessageText(text))
          }

          override fun onBinary(data: ByteArray) {
            send(tdlib, key, TdApi.WebProxyCarrierMessageBinary(data))
          }

          override fun onFailed(error: TdApi.WebProxyCarrierError) {
            report(tdlib, key, error)
          }
        }, profile, isReused, startTime)
      // A carrier that failed while it was made, e.g. on a phone that can't, is already reported;
      // one that TDLib closed meanwhile goes at once
      if (inboxes[key] === inbox) {
        carriers[key] = opened
        drain(key, inbox)
      } else {
        opened.close()
      }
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
        profiles.keys.removeAll { it.first == accountId }
      }
    }
  }

  @JvmStatic
  fun takeProfile(accountId: Int, use: (String, Boolean) -> Unit) {
    // On the main thread, the profile of the account in the network of the moment, with whether
    // a carrier used it before, then cleared first. Its connections and TLS sessions, which a
    // clearing keeps, tell nothing new in the same network, where the address is the same; a new
    // network gets a fresh profile, so that nothing of the browser links two networks. A profile
    // stays loaded until the process ends, about 1.2 MB each: beyond the limit of the process an
    // account takes its own profile used longest ago in another network, and always may have one
    deleteLeftProfiles(false)
    val key = accountId to networkKey()
    val profile = profiles[key]
      ?: profiles.values.filter { it.accountId == accountId }
        .takeIf { profiles.size >= Config.WEB_PROXY_MAX_PROFILES }
        ?.minByOrNull { it.lastUsedAt }
        ?.also { moved -> profiles.values.remove(moved) }
      ?: newProfile(accountId)
    profiles[key] = profile
    profile.lastUsedAt = SystemClock.uptimeMillis()
    if (!profile.isUsed) {
      profile.isUsed = true
      use(profile.name, false)
    } else {
      tgx.flavor.clearWebProxyProfile(profile.name) { use(profile.name, true) }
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
      val capabilities = connectivity.getNetworkCapabilities(network)
      if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true &&
        !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
      ) {
        return "cellular " + operator()
      }
      val properties = connectivity.getLinkProperties(network)
      val gateways = properties?.routes.orEmpty().filter { it.isDefaultRoute }
        .mapNotNull { it.gateway?.hostAddress }.sorted()
      val servers = properties?.dnsServers.orEmpty().mapNotNull { it.hostAddress }.sorted()
      val transport = when {
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "vpn"
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "wifi"
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "ethernet"
        else -> "other"
      }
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
    // Not on the way of the first frames of the app, as it loads WebView: a carrier that comes
    // first deletes them itself
    UI.post({ deleteLeftProfiles(true) }, LEFT_PROFILES_DELAY_MS)
  }

  private fun deleteLeftProfiles(isStart: Boolean) {
    // Once in a process, before its first carrier, while it hasn't loaded any: the profiles of
    // carriers of the processes before, by their list and all that WebView has, e.g. of a process
    // that ended before listing one; at the start only when the list has some, as it loads WebView,
    // and only in a process that has shown UI, not e.g. in one of pushes
    if (hasDeletedLeftProfiles || (isStart && UI.getUiState() == UI.State.UNKNOWN)) {
      return
    }
    val listed = Settings.instance().takeWebProxyProfiles()
    if (isStart && listed == null) {
      return
    }
    hasDeletedLeftProfiles = true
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
  }

  private fun drain(key: Key, inbox: Inbox) {
    inbox.isScheduled.set(false)
    // Before the carrier is made, data waits in the queue
    val carrier = carriers[key] ?: return
    while (!inbox.isClosed) {
      carrier.deliver(inbox.data.poll() ?: break)
    }
  }

  private fun send(tdlib: Tdlib, key: Key, message: TdApi.WebProxyCarrierMessage) {
    if (inboxes[key]?.isClosed == false) {
      tdlib.sendOptional(TdApi.ProcessWebProxyCarrierMessage(key.carrierId, message), ignored)
    }
  }

  private fun report(tdlib: Tdlib, key: Key, error: TdApi.WebProxyCarrierError) {
    carriers.remove(key)
    if (temporary == key) {
      temporary = null
    }
    if (inboxes.remove(key)?.isClosed == false) {
      tdlib.sendOptional(TdApi.ReportWebProxyCarrierError(key.carrierId, error), ignored)
    }
  }
}
