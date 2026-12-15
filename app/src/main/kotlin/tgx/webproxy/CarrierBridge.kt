package tgx.webproxy

/** Messages carry the document they came from, so that only the current one is answered */
interface CarrierBridge {
  /** Binary messages cross as ArrayBuffers; otherwise as strings, "b" with base64 or "t" */
  val isBinary: Boolean

  fun postText(document: Any, text: String)

  fun postBinary(document: Any, data: ByteArray)

  fun remove()

  interface Listener {
    /** One of [text] and [data] is set; [document] tells the document that posted it */
    fun onMessage(text: String?, data: ByteArray?, isMainFrame: Boolean, document: Any)

    /** The page posted more than the bridge holds before the main thread takes it */
    fun onFlood()
  }
}
