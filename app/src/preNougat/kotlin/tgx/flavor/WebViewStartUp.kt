@file:JvmName("WebViewStartUp")

package tgx.flavor

import android.content.Context

fun startUpWebView(@Suppress("UNUSED_PARAMETER") context: Context, after: Runnable) {
  // androidx.webkit of these flavors can't start WebView off the main thread
  after.run()
}
