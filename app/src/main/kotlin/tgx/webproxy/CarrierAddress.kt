package tgx.webproxy

import java.net.URI
import java.util.Locale

/** Where a carrier may go, a wrong field failing closed; never logged, as the URL holds a secret */
class CarrierAddress private constructor(
  val url: String,
  val origin: String,
  val host: String,
  val pathPrefix: String
) {
  fun isCanonical(url: String): Boolean = url == this.url

  val requestUrl: String = url.substringBefore('#')

  fun isAllowedRequest(url: String): Boolean {
    val uri = parse(url) ?: return false
    return isOnOrigin(uri) && isUnderPrefix(uri.rawPath ?: "")
  }

  private fun isUnderPrefix(path: String): Boolean =
    path.startsWith(pathPrefix) && (pathPrefix.endsWith("/") ||
      path.length == pathPrefix.length || path[pathPrefix.length] == '/')

  private fun isOnOrigin(uri: URI): Boolean =
    uri.scheme == "https" && uri.rawUserInfo == null && (uri.port == -1 || uri.port == 443) &&
      uri.host?.lowercase(Locale.ROOT) == host

  override fun toString(): String = "CarrierAddress($origin)"

  companion object {
    @JvmStatic
    fun of(url: String, origin: String, pathPrefix: String): CarrierAddress? {
      val originUri = parse(origin) ?: return null
      val host = originUri.host?.lowercase(Locale.ROOT) ?: return null
      if (originUri.scheme != "https" || originUri.rawUserInfo != null || originUri.port != -1 ||
        !originUri.rawPath.isNullOrEmpty() || originUri.rawQuery != null ||
        originUri.rawFragment != null || !isPublicName(host) || origin != "https://$host"
      ) {
        return null
      }
      // Also nothing that would end a source of the CSP of the page
      if (!PATH.matches(pathPrefix) || pathPrefix.contains("..") || pathPrefix.contains("//") ||
        ESCAPED.containsMatchIn(pathPrefix)
      ) {
        return null
      }
      val address = CarrierAddress(url, origin, host, pathPrefix)
      val uri = parse(url) ?: return null
      return if (address.isOnOrigin(uri) && address.isUnderPrefix(uri.rawPath ?: "")) {
        address
      } else {
        null
      }
    }

    private val PATH = Regex("/[A-Za-z0-9._~%/-]*")
    private val ESCAPED = Regex("%(2e|2f|5c|00)", RegexOption.IGNORE_CASE)
    private val LABEL = Regex("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?")
    private val NUMBER = Regex("[0-9]+|0x[0-9a-f]*")

    private fun parse(url: String): URI? =
      try {
        URI(url)
      } catch (e: Exception) {
        null
      }

    private fun isPublicName(host: String): Boolean {
      // A name of DNS of two labels or more: no address in any form WebView reads as one, e.g.
      // 0x7f.1 or 2130706433, and no name of the phone or of the local network
      val labels = host.split('.')
      return labels.size >= 2 && labels.all { LABEL.matches(it) } &&
        !NUMBER.matches(labels.last()) && labels.last() != "localhost" &&
        labels.last() != "local" && labels.last() != "internal"
    }
  }
}
