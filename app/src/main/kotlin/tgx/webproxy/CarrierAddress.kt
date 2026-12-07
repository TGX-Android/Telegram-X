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
  fun isCanonical(url: String): Boolean {
    // The main frame may load only the canonical URL, as it was given, fragment included
    return url == this.url
  }

  /** The canonical URL as a request has it, without its fragment */
  val requestUrl: String = url.substringBefore('#')

  fun isAllowedRequest(url: String): Boolean {
    // Requests of the page, by their URL as WebView shows it
    val uri = parse(url) ?: return false
    return isOnOrigin(uri) && (uri.rawPath ?: "").startsWith(pathPrefix)
  }

  private fun isOnOrigin(uri: URI): Boolean =
    uri.scheme == "https" && uri.rawUserInfo == null && (uri.port == -1 || uri.port == 443) &&
      uri.host?.lowercase(Locale.ROOT) == host

  override fun toString(): String = "CarrierAddress($origin)"

  companion object {
    @JvmStatic
    fun of(url: String, origin: String, pathPrefix: String): CarrierAddress? {
      val originUri = parse(origin) ?: return null
      val host = originUri.host?.lowercase(Locale.ROOT) ?: return null
      // The origin alone, of a name, not of an address: no user, port, path, query or fragment
      if (originUri.scheme != "https" || originUri.rawUserInfo != null || originUri.port != -1 ||
        !originUri.rawPath.isNullOrEmpty() || originUri.rawQuery != null ||
        originUri.rawFragment != null || isAddress(host) || origin != "https://$host"
      ) {
        return null
      }
      if (!pathPrefix.startsWith("/") || pathPrefix.contains("..") || pathPrefix.contains("//")) {
        return null
      }
      val address = CarrierAddress(url, origin, host, pathPrefix)
      val uri = parse(url) ?: return null
      return if (address.isOnOrigin(uri) && (uri.rawPath ?: "").startsWith(pathPrefix)) {
        address
      } else {
        null
      }
    }

    private fun parse(url: String): URI? =
      try {
        URI(url)
      } catch (e: Exception) {
        null
      }

    private fun isAddress(host: String): Boolean {
      // IPv4 and IPv6 literals: a web proxy is reached by its name only
      return host.startsWith("[") || host.contains(':') || host.matches(Regex("[0-9.]+"))
    }
  }
}
