/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 05/04/2015 at 08:53
 */
package org.thunderdog.challegram

import android.content.Context
import androidx.work.Configuration
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import org.thunderdog.challegram.push.FirebaseDeviceTokenRetriever
import org.thunderdog.challegram.service.PushHandler
import org.thunderdog.challegram.telegram.TdlibManager
import org.thunderdog.challegram.unsorted.AppContext
import org.thunderdog.challegram.unsorted.DeviceTokenRetrieverInstance
import org.thunderdog.challegram.unsorted.Settings
import org.thunderdog.challegram.util.text.CodeHighlighter
import tgx.bridge.*
import tgx.extension.TelegramXExtension
import tgx.flavor.TgxApplication

class BaseApplication : TgxApplication(), Configuration.Provider {
  companion object {
    lateinit var scope: CoroutineScope
  }

  override fun onCreate() {
    super.onCreate()
    // region @MadeByLLM("gpt-6", id = "disk-full-crash-recovery")
    storageProcess = isStorageProcess()
    if (storageProcess) {
      return
    }
    // endregion
    scope = MainScope()

    PushManagerBridge.initialize(
      scope,

      object : PushManagerFactory {
        override fun onCreatePushManager(): PushManager =
          PushHandler()
      },
      object : DeviceTokenRetrieverFactory {
        override fun onCreateNewTokenRetriever(context: Context): DeviceTokenRetriever {
          val defaultTokenRetriever = FirebaseDeviceTokenRetriever()
          val tokenRetriever = TelegramXExtension.createNewTokenRetriever(context)
          return tokenRetriever?.takeIf {
            !BuildConfig.EXPERIMENTAL && (
              Settings.instance().isExperimentEnabled(Settings.EXPERIMENT_FLAG_FORCE_ALTERNATIVE_PUSH_SERVICE) ||
              !defaultTokenRetriever.isAvailable(applicationContext)
            )
          } ?: defaultTokenRetriever
        }
      }
    )

    AppContext.init(applicationContext)

    if (!BuildConfig.EXPERIMENTAL) {
      val deviceTokenRetriever = DeviceTokenRetrieverInstance.get()
      TelegramXExtension.configure(this, deviceTokenRetriever)
      if (deviceTokenRetriever !is FirebaseDeviceTokenRetriever) {
        FirebaseMessaging.getInstance().isAutoInitEnabled = false
      }
    }
  }

  // region @MadeByLLM("gpt-6", id = "disk-full-crash-recovery")
  private var storageProcess = false

  private fun isStorageProcess(): Boolean {
    val processName = if (android.os.Build.VERSION.SDK_INT >= 28) {
      android.app.Application.getProcessName()
    } else {
      val manager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
      manager.runningAppProcesses?.firstOrNull { it.pid == android.os.Process.myPid() }?.processName
    }
    return processName == "$packageName:storage"
  }
  // endregion

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    // region @MadeByLLM("gpt-6", id = "disk-full-crash-recovery")
    if (storageProcess) {
      return
    }
    // endregion
    TdlibManager.trimMemory(level)
    CodeHighlighter.trimMemory(level)
  }

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()
}
