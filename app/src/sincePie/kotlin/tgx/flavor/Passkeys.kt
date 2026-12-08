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
import androidx.core.content.ContextCompat
import androidx.credentials.CreateCredentialResponse
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialInterruptedException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialUnsupportedException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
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
  val request = try {
    GetCredentialRequest.Builder()
      .addCredentialOption(GetPublicKeyCredentialOption(publicKeyOptions(parameters)))
      .setPreferImmediatelyAvailableCredentials(onlyImmediatelyAvailable)
      .build()
  } catch (e: Exception) {
    callback.onPasskeyError(e.toString())
    return null
  }
  val cancellationSignal = CancellationSignal()
  CredentialManager.create(activity).getCredentialAsync(
    activity,
    request,
    cancellationSignal,
    ContextCompat.getMainExecutor(activity),
    object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
      override fun onResult(result: GetCredentialResponse) {
        val check = try {
          val json = (result.credential as PublicKeyCredential).authenticationResponseJson
          val credential = JSONObject(json)
          val response = credential.getJSONObject("response")
          TdApi.CheckAuthenticationPasskey(
            credential.getString("id"),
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

      override fun onError(e: GetCredentialException) {
        when (e) {
          is GetCredentialCancellationException,
          is GetCredentialInterruptedException -> callback.onPasskeyCancelled()
          is NoCredentialException,
          is GetCredentialUnsupportedException -> callback.onPasskeyUnavailable()
          else -> callback.onPasskeyError("${e.type}: ${e.errorMessage}")
        }
      }
    }
  )
  return cancellationSignal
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
