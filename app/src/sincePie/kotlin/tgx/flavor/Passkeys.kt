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
import android.os.Build
import android.os.CancellationSignal
import android.util.Base64
import android.view.View
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.content.ContextCompat
import androidx.credentials.CreateCredentialResponse
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PendingGetCredentialRequest
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialInterruptedException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialUnsupportedException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.pendingGetCredentialRequest
import org.drinkless.tdlib.TdApi
import org.json.JSONObject
import tgx.app.PasskeyCallback

fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

fun createPasskey(
  activity: Activity,
  parameters: String,
  callback: PasskeyCallback<TdApi.AddLoginPasskey>
): CancellationSignal? {
  val request = try {
    CreatePublicKeyCredentialRequest(publicKeyOptions(parameters))
  } catch (e: Exception) {
    callback.onPasskeyError(e.toString())
    return null
  }
  val cancellationSignal = CancellationSignal()
  CredentialManager.create(activity).createCredentialAsync(
    activity,
    request,
    cancellationSignal,
    ContextCompat.getMainExecutor(activity),
    object : CredentialManagerCallback<CreateCredentialResponse, CreateCredentialException> {
      override fun onResult(result: CreateCredentialResponse) {
        val passkey = try {
          val json = (result as CreatePublicKeyCredentialResponse).registrationResponseJson
          val response = JSONObject(json).getJSONObject("response")
          TdApi.AddLoginPasskey(
            String(decode(response.getString("clientDataJSON")), Charsets.UTF_8),
            decode(response.getString("attestationObject"))
          )
        } catch (e: Exception) {
          callback.onPasskeyError(e.toString())
          return
        }
        callback.onPasskey(passkey)
      }

      override fun onError(e: CreateCredentialException) {
        when (e) {
          is CreateCredentialCancellationException,
          is CreateCredentialInterruptedException -> callback.onPasskeyCancelled()
          is CreateCredentialNoCreateOptionException,
          is CreateCredentialUnsupportedException -> callback.onPasskeyUnavailable()
          else -> callback.onPasskeyError("${e.type}: ${e.errorMessage}")
        }
      }
    }
  )
  return cancellationSignal
}

fun getPasskey(
  activity: Activity,
  parameters: String,
  onlyImmediatelyAvailable: Boolean,
  callback: PasskeyCallback<TdApi.CheckAuthenticationPasskey>
): CancellationSignal? {
  val cancellationSignal = CancellationSignal()
  try {
    CredentialManager.create(activity).getCredentialAsync(
      activity,
      loginRequest(parameters, onlyImmediatelyAvailable),
      cancellationSignal,
      ContextCompat.getMainExecutor(activity),
      object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
        override fun onResult(result: GetCredentialResponse) {
          deliverPasskey(result, callback)
        }

        override fun onError(e: GetCredentialException) {
          when (e) {
            is GetCredentialCancellationException -> callback.onPasskeyCancelled()
            is NoCredentialException,
            is GetCredentialUnsupportedException -> callback.onPasskeyUnavailable()
            else -> callback.onPasskeyError("${e.type}: ${e.errorMessage}")
          }
        }
      }
    )
  } catch (e: Exception) {
    callback.onPasskeyError(e.toString())
    return null
  }
  return cancellationSignal
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.VANILLA_ICE_CREAM)
fun hasPendingPasskey(): Boolean =
  Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

fun setPendingPasskey(
  views: Array<View>,
  parameters: String,
  callback: PasskeyCallback<TdApi.CheckAuthenticationPasskey>
) {
  if (!hasPendingPasskey()) {
    return
  }
  // Parameters that can't make a request fail the request of a tap, which says so
  val request = try {
    loginRequest(parameters, false)
  } catch (e: Exception) {
    return
  }
  val pendingRequest = PendingGetCredentialRequest(request) { result ->
    deliverPasskey(result, callback)
  }
  for (view in views) {
    view.pendingGetCredentialRequest = pendingRequest
    view.removeOnAttachStateChangeListener(endAutofillOnDetach)
    view.addOnAttachStateChangeListener(endAutofillOnDetach)
  }
  // Autofill takes the request when a field is entered, so a focused one is entered again
  val focused = views.firstOrNull { it.isFocused } ?: return
  val autofill = focused.context.getSystemService(android.view.autofill.AutofillManager::class.java)
  autofill?.cancel()
  autofill?.notifyViewEntered(focused)
}

// Android 15 to 17 throw when Autofill answers for a field gone from the window, e.g. under the
// passcode shown on the way back from the passkey; a session ended first drops that answer
private val endAutofillOnDetach = object : View.OnAttachStateChangeListener {
  override fun onViewAttachedToWindow(view: View) = Unit

  override fun onViewDetachedFromWindow(view: View) {
    view.context.getSystemService(android.view.autofill.AutofillManager::class.java)?.cancel()
  }
}

private fun loginRequest(parameters: String, onlyImmediatelyAvailable: Boolean) =
  GetCredentialRequest.Builder()
    .addCredentialOption(GetPublicKeyCredentialOption(publicKeyOptions(parameters)))
    .setPreferImmediatelyAvailableCredentials(onlyImmediatelyAvailable)
    .build()

private fun deliverPasskey(
  result: GetCredentialResponse,
  callback: PasskeyCallback<TdApi.CheckAuthenticationPasskey>
) {
  val check = try {
    val credential = result.credential
    val json = (credential as? PublicKeyCredential)?.authenticationResponseJson
      ?: credential.data.getString(BUNDLE_KEY_AUTHENTICATION_RESPONSE_JSON)
      ?: error("${credential.type} without a response")
    val root = JSONObject(json)
    val response = root.getJSONObject("response")
    TdApi.CheckAuthenticationPasskey(
      root.getString("id"),
      String(decode(response.getString("clientDataJSON")), Charsets.UTF_8),
      decode(response.getString("authenticatorData")),
      decode(response.getString("signature")),
      decode(response.getString("userHandle"))
    )
  } catch (e: Exception) {
    callback.onPasskeyError(e.toString())
    return
  }
  callback.onPasskey(check)
}

// A response that androidx.credentials couldn't parse comes as CustomCredential with the same data
private const val BUNDLE_KEY_AUTHENTICATION_RESPONSE_JSON =
  "androidx.credentials.BUNDLE_KEY_AUTHENTICATION_RESPONSE_JSON"

fun challengeLifetime(parameters: String): Long =
  try {
    JSONObject(publicKeyOptions(parameters)).optLong("timeout")
  } catch (e: Exception) {
    0L
  }

fun userIdOfPasskey(check: TdApi.CheckAuthenticationPasskey): Long {
  // Telegram's user handle is "<dcId>:<userId>"
  val userHandle = String(check.userHandle, Charsets.UTF_8)
  return userHandle.substringAfter(':', "").toLongOrNull() ?: 0L
}

private fun publicKeyOptions(parameters: String): String {
  val root = JSONObject(parameters)
  return (root.optJSONObject("publicKey") ?: root).toString()
}

private fun decode(base64Url: String): ByteArray =
  Base64.decode(base64Url, Base64.URL_SAFE)
