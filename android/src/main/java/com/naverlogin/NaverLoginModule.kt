package com.naverlogin

import android.os.Handler
import android.os.Looper
import com.facebook.react.bridge.LifecycleEventListener
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableNativeMap
import com.facebook.react.common.LifecycleState
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.core.data.datastore.NidOAuthInitializingCallback
import com.navercorp.nid.oauth.domain.vo.LoginResult
import com.navercorp.nid.oauth.domain.vo.NidOAuthLoginState
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.util.NidLoginCallback
import com.navercorp.nid.oauth.util.NidOAuthCallback
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class NaverLoginModule(
  reactContext: ReactApplicationContext,
) : NativeNaverLoginSpec(reactContext),
  LifecycleEventListener {
  companion object {
    const val NAME = NativeNaverLoginSpec.NAME

    // A dismissed login and a declined consent screen are both cancellations, as on iOS.
    // The SDK reports activity_is_single_task when the user leaves the Naver app and
    // reopens this app from the launcher.
    private val CANCEL_CODES = setOf("access_denied", "activity_is_single_task", "user_cancel")
    private const val NOT_READY_MESSAGE =
      "Naver SDK is not ready. Call NaverLogin.initialize() with a consumerKey and an appName first."
    private const val POLL_INTERVAL_MS = 50L
    private const val READY_TIMEOUT_MS = 5_000L
    private const val TOKEN_TIMEOUT_MS = 1_000L

    // The SDK's own default. It treats a token without a stored expiry as expired.
    private const val UNKNOWN_EXPIRY = "0"
  }

  private val mainHandler = Handler(Looper.getMainLooper())

  // Confined to the main thread.
  private var pendingLogin: PendingLogin? = null

  @Volatile private var initError: String? = null

  @Volatile private var isInvalidated = false

  private class PendingLogin(
    val promise: Promise,
  ) {
    var hasLeftApp = false
    var isAnswered = false
    var isSettled = false
  }

  init {
    reactContext.addLifecycleEventListener(this)
  }

  override fun invalidate() {
    isInvalidated = true
    mainHandler.removeCallbacksAndMessages(null)
    reactApplicationContext.removeLifecycleEventListener(this)
    super.invalidate()
  }

  override fun onHostResume() = Unit

  override fun onHostPause() {
    pendingLogin?.hasLeftApp = true
  }

  override fun onHostDestroy() = Unit

  // -------------------------------------------------------------------------
  // initialize
  // -------------------------------------------------------------------------

  override fun initialize(params: ReadableMap) {
    initError = null
    NidOAuth.initialize(
      context = reactApplicationContext,
      clientId = params.getString("consumerKey") ?: "",
      clientName = params.getString("appName") ?: "",
      callback =
        object : NidOAuthInitializingCallback {
          override fun onSuccess() = Unit

          override fun onFailure(e: Exception) {
            initError = e.message ?: "Naver SDK initialization failed."
          }
        },
    )
  }

  // The SDK's data store is read asynchronously, so its state lags behind both
  // initialize() and every return to the foreground.
  private fun whenReady(
    onReady: () -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    pollOnMain(
      timeoutMs = READY_TIMEOUT_MS,
      condition = { initError != null || isSdkReady() },
    ) {
      val error = initError
      when {
        error != null -> onUnavailable(error)
        isSdkReady() -> onReady()
        else -> onUnavailable(NOT_READY_MESSAGE)
      }
    }
  }

  private fun isSdkReady(): Boolean =
    when (NidOAuth.getState()) {
      NidOAuthLoginState.NEED_LOGIN, NidOAuthLoginState.OK -> true
      else -> false
    }

  private fun pollOnMain(
    timeoutMs: Long,
    condition: () -> Boolean,
    isTimeCounted: () -> Boolean = { true },
    onDone: () -> Unit,
  ) {
    var remainingMs = timeoutMs
    mainHandler.post(
      object : Runnable {
        override fun run() {
          if (isInvalidated) return
          if (condition() || remainingMs <= 0) {
            onDone()
          } else {
            if (isTimeCounted()) remainingMs -= POLL_INTERVAL_MS
            mainHandler.postDelayed(this, POLL_INTERVAL_MS)
          }
        }
      },
    )
  }

  // -------------------------------------------------------------------------
  // login
  // -------------------------------------------------------------------------

  override fun login(
    scopes: ReadableArray,
    nonce: String?,
    promise: Promise,
  ) {
    val nidScopes = toNidScopes(scopes)
    mainHandler.post {
      val previous = pendingLogin
      if (previous != null) {
        if (!isAbandoned(previous)) {
          promise.resolve(buildFailure("A login request is already in progress."))
          return@post
        }
        finish(previous, buildFailure("The login was replaced by a newer request.", isCancel = true))
      }

      val login = PendingLogin(promise)
      pendingLogin = login
      startLogin(login, nidScopes, nonce)
    }
  }

  // The SDK does not report every way to leave its screens. When this app is in front
  // again and no answer came, only a new request can release the old one.
  private fun isAbandoned(login: PendingLogin): Boolean = login.hasLeftApp && !login.isAnswered && isHostResumed()

  private fun isHostResumed(): Boolean = reactApplicationContext.lifecycleState == LifecycleState.RESUMED

  private fun finish(
    login: PendingLogin,
    result: WritableNativeMap,
  ) {
    if (login.isSettled) return
    login.isSettled = true
    if (pendingLogin === login) pendingLogin = null
    login.promise.resolve(result)
  }

  private fun startLogin(
    login: PendingLogin,
    scopes: Set<NidScope>,
    nonce: String?,
  ) {
    var isStarted = false
    pollOnMain(
      timeoutMs = READY_TIMEOUT_MS,
      condition = {
        isStarted = !login.isSettled && initError == null && isSdkReady() && requestLogin(login, scopes, nonce)
        isStarted || login.isSettled || initError != null
      },
    ) {
      if (!isStarted) finish(login, buildFailure(initError ?: NOT_READY_MESSAGE))
    }
  }

  /** Returns false when the SDK dropped the request, which it does without calling back. */
  private fun requestLogin(
    login: PendingLogin,
    scopes: Set<NidScope>,
    nonce: String?,
  ): Boolean {
    val activity = reactApplicationContext.getCurrentActivity()
    if (activity == null) {
      finish(login, buildFailure("NaverLogin.login() called with no current Activity."))
      return true
    }
    val callback = loginCallback(login)
    return try {
      NidOAuth.requestLogin(activity, callback, scopes, nonce)
      NidOAuth.oauthLoginCallback === callback
    } catch (e: Exception) {
      finish(login, buildFailure(e.message ?: "Failed to start the Naver login."))
      true
    }
  }

  private fun loginCallback(login: PendingLogin): NidLoginCallback {
    val previousToken = NidOAuth.getAccessToken()
    val previousExpiresAt = NidOAuth.getExpiresAt()
    return object : NidLoginCallback {
      override fun onSuccess(result: LoginResult) {
        login.isAnswered = true
        // The callback can run before the SDK's cached snapshot holds the new expiry,
        // and the snapshot does not change while the app is in the background.
        // If Naver returns the same token again, the expiry can stay the same.
        val hasToken = { NidOAuth.getAccessToken() == result.accessToken }
        val isStored = {
          hasToken() && (previousToken == result.accessToken || NidOAuth.getExpiresAt() != previousExpiresAt)
        }
        pollOnMain(TOKEN_TIMEOUT_MS, isStored, ::isHostResumed) {
          finish(login, buildSuccess(result, if (hasToken()) NidOAuth.getExpiresAt().toString() else UNKNOWN_EXPIRY))
        }
      }

      override fun onFailure(
        errorCode: String,
        errorDesc: String,
      ) {
        finish(
          login,
          buildFailure(
            message = errorDesc.ifEmpty { errorCode },
            isCancel = errorCode in CANCEL_CODES,
            errorCode = errorCode,
            errorDescription = errorDesc,
          ),
        )
      }
    }
  }

  private fun toNidScopes(scopes: ReadableArray): Set<NidScope> =
    (0 until scopes.size())
      .mapNotNull { scopes.getString(it) }
      .map {
        when (it) {
          "openid" -> NidScope.OpenID
          "profile" -> NidScope.Profile
          else -> NidScope.Custom(it)
        }
      }.toSet()

  private fun buildSuccess(
    result: LoginResult,
    expiresAt: String,
  ): WritableNativeMap {
    val successResponse =
      WritableNativeMap().apply {
        putString("accessToken", result.accessToken)
        putString("expiresAtUnixSecondString", expiresAt)
        putString("tokenType", NidOAuth.getTokenType() ?: "Bearer")
        result.idToken?.let { putString("idToken", it.rawValue) }
      }
    return WritableNativeMap().apply {
      putBoolean("isSuccess", true)
      putMap("successResponse", successResponse)
    }
  }

  private fun buildFailure(
    message: String,
    isCancel: Boolean = false,
    errorCode: String = "",
    errorDescription: String = "",
  ): WritableNativeMap {
    val failureResponse =
      WritableNativeMap().apply {
        putString("message", message)
        putBoolean("isCancel", isCancel)
        putString("lastErrorCodeFromNaverSDK", errorCode)
        putString("lastErrorDescriptionFromNaverSDK", errorDescription)
      }
    return WritableNativeMap().apply {
      putBoolean("isSuccess", false)
      putMap("failureResponse", failureResponse)
    }
  }

  // -------------------------------------------------------------------------
  // logout
  // -------------------------------------------------------------------------

  override fun logout(promise: Promise) {
    NidOAuth.logout(settle(promise, "LOGOUT_FAILED"))
  }

  // -------------------------------------------------------------------------
  // deleteToken
  // -------------------------------------------------------------------------

  // disconnect() revokes on the server first and clears local state only after success.
  override fun deleteToken(promise: Promise) {
    whenReady(
      onReady = { NidOAuth.disconnect(settle(promise, "DELETE_TOKEN_FAILED")) },
      onUnavailable = { message -> promise.reject("DELETE_TOKEN_FAILED", message) },
    )
  }

  private fun settle(
    promise: Promise,
    code: String,
  ): NidOAuthCallback =
    object : NidOAuthCallback {
      override fun onSuccess() {
        promise.resolve(null)
      }

      override fun onFailure(
        errorCode: String,
        errorDesc: String,
      ) {
        promise.reject(code, errorDesc.ifEmpty { errorCode })
      }
    }

  // -------------------------------------------------------------------------
  // getProfile
  // -------------------------------------------------------------------------

  override fun getProfile(
    accessToken: String,
    promise: Promise,
  ) {
    Thread {
      val connection =
        (URL("https://openapi.naver.com/v1/nid/me").openConnection() as HttpURLConnection).also {
          it.requestMethod = "GET"
          it.setRequestProperty("Authorization", "Bearer $accessToken")
          it.connectTimeout = 10_000
          it.readTimeout = 10_000
        }
      try {
        val responseCode = connection.responseCode
        if (responseCode != 200) {
          promise.reject("PROFILE_HTTP_ERROR", "HTTP $responseCode")
          return@Thread
        }

        val body = BufferedReader(InputStreamReader(connection.inputStream)).readText()
        val json = JSONObject(body)
        promise.resolve(jsonObjectToWritableMap(json))
      } catch (e: Exception) {
        promise.reject("PROFILE_ERROR", e.message ?: "Unknown error", e)
      } finally {
        connection.disconnect()
      }
    }.start()
  }

  // -------------------------------------------------------------------------
  // JSON helper
  // -------------------------------------------------------------------------

  private fun jsonObjectToWritableMap(json: JSONObject): WritableNativeMap {
    val map = WritableNativeMap()
    json.keys().forEach { key ->
      when (val value = json.opt(key)) {
        is JSONObject -> map.putMap(key, jsonObjectToWritableMap(value))
        is String -> map.putString(key, value)
        is Int -> map.putInt(key, value)
        is Long -> map.putDouble(key, value.toDouble())
        is Double -> map.putDouble(key, value)
        is Boolean -> map.putBoolean(key, value)
        JSONObject.NULL, null -> map.putNull(key)
        else -> map.putString(key, value.toString())
      }
    }
    return map
  }
}
