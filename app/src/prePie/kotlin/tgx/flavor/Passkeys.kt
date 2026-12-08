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
 */
@file:JvmName("Passkeys")

package tgx.flavor

import android.app.Activity
import android.os.CancellationSignal
import android.view.View
import org.drinkless.tdlib.TdApi
import tgx.app.PasskeyCallback

fun isSupported(): Boolean = false

fun createPasskey(
  activity: Activity,
  parameters: String,
  callback: PasskeyCallback<TdApi.AddLoginPasskey>
): CancellationSignal? =
  null

fun getPasskey(
  activity: Activity,
  parameters: String,
  onlyImmediatelyAvailable: Boolean,
  callback: PasskeyCallback<TdApi.CheckAuthenticationPasskey>
): CancellationSignal? =
  null

fun hasPendingPasskey(): Boolean = false

fun setPendingPasskey(
  views: Array<View>,
  parameters: String,
  callback: PasskeyCallback<TdApi.CheckAuthenticationPasskey>
) = Unit

fun challengeLifetime(parameters: String): Long = 0L

fun userIdOfPasskey(check: TdApi.CheckAuthenticationPasskey): Long = 0L
