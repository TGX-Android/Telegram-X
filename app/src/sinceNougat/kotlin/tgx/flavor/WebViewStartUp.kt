@file:JvmName("WebViewStartUp")

package tgx.flavor

import android.content.Context
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewOutcomeReceiver
import androidx.webkit.WebViewStartUpConfig
import androidx.webkit.WebViewStartUpResult
import androidx.webkit.WebViewStartupException
import java.util.concurrent.Executors

private val executor by lazy {
  Executors.newSingleThreadExecutor { Thread(it, "WebViewStartUp").apply { isDaemon = true } }
}

fun startUpWebView(context: Context, after: Runnable) {
  // Most of the loading of Chromium off the main thread; after runs on it, also on a failure
  val config = WebViewStartUpConfig.Builder(executor).build()
  WebViewCompat.startUpWebView(context, config,
    object : WebViewOutcomeReceiver<WebViewStartUpResult, WebViewStartupException> {
      override fun onResult(result: WebViewStartUpResult) = after.run()

      override fun onError(error: WebViewStartupException) = after.run()
    }
  )
}
