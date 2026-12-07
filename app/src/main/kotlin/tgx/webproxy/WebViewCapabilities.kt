package tgx.webproxy

/** Checked on the phone, never derived from the version of Android alone */
data class WebViewCapabilities(
  /** Package of the current provider of WebView, null when unknown */
  val packageName: String?,
  /** Its name for the user, e.g. "Android System WebView" or "Chrome", null when unknown */
  val name: String?,
  /** Its version, e.g. "142.0.7444.0", or of the engine in its user agent on Android 4.x */
  val version: String?,
  /** The renderer runs in a sandboxed process apart from the app */
  val isRendererApart: Boolean,
  /** Each carrier can have a profile of its own */
  val hasProfiles: Boolean,
  /** Scripts run in each document before the scripts of its page */
  val hasDocumentStartScript: Boolean,
  /** The bridge object is given only to frames of an origin, with the frame of each message */
  val hasWebMessageListener: Boolean,
  /** Binary messages cross as ArrayBuffer, without base64 */
  val hasArrayBuffer: Boolean,
  /** WebView can be started off the main thread */
  val hasStartUpOffMainThread: Boolean
) {
  override fun toString(): String =
    "WebView ${packageName ?: "?"} ${version ?: "?"}: renderer apart $isRendererApart, " +
      "profiles $hasProfiles, document start script $hasDocumentStartScript, " +
      "web message listener $hasWebMessageListener, array buffer $hasArrayBuffer, " +
      "start-up off the main thread $hasStartUpOffMainThread"
}
