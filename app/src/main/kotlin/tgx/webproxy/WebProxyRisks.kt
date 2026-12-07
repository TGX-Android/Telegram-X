package tgx.webproxy

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi

/** A risk of web proxies on this phone, told before one is saved */
class WebProxyRisk(
  val kind: Kind,
  val isRemovedByUpdate: Boolean,
  val absentFromAndroid: String
) {
  enum class Kind {
    RENDERER_IN_APP,
    SHARED_PROFILE,
    LATE_HARDENING,
    BRIDGE_IN_FRAMES
  }
}

object WebProxyRisks {
  @JvmStatic
  fun of(
    context: Context,
    capabilities: WebViewCapabilities
  ): List<WebProxyRisk> {
    // Versions of Chromium of each capability, against the newest WebView of this Android
    val sdk = Build.VERSION.SDK_INT
    val newest = newestWebView(sdk)
    val canRunApart = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
      !(sdk < Build.VERSION_CODES.R && isLowRam32(context))
    val risks = ArrayList<WebProxyRisk>()
    if (!capabilities.isRendererApart) {
      risks += WebProxyRisk(WebProxyRisk.Kind.RENDERER_IN_APP, canRunApart && newest >= 78, "11")
    }
    if (!capabilities.hasProfiles) {
      risks += WebProxyRisk(WebProxyRisk.Kind.SHARED_PROFILE, canRunApart && newest >= 119, "11")
    }
    if (!capabilities.hasDocumentStartScript) {
      risks += WebProxyRisk(WebProxyRisk.Kind.LATE_HARDENING, newest >= 101, "6.0")
    }
    if (!capabilities.hasWebMessageListener) {
      risks += WebProxyRisk(WebProxyRisk.Kind.BRIDGE_IN_FRAMES, newest >= 83, "5.0")
    }
    return risks
  }

  private fun newestWebView(sdk: Int): Int =
    // WebView of Android 4.x isn't updatable
    when {
      sdk >= Build.VERSION_CODES.Q -> Int.MAX_VALUE
      sdk >= Build.VERSION_CODES.O -> 138
      sdk >= Build.VERSION_CODES.N -> 119
      sdk >= Build.VERSION_CODES.M -> 106
      sdk >= Build.VERSION_CODES.LOLLIPOP -> 95
      else -> 0
    }

  @RequiresApi(Build.VERSION_CODES.O)
  private fun isLowRam32(context: Context): Boolean {
    // Android 8.0–10 keeps the renderer in the app on 32-bit phones with little memory
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    return manager.isLowRamDevice && Build.SUPPORTED_64_BIT_ABIS.isEmpty()
  }
}
