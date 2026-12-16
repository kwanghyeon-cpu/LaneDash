package com.khcompany.lanedash.game

import androidx.annotation.StringRes
import com.google.firebase.firestore.FirebaseFirestoreException
import com.khcompany.lanedash.R
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.TimeoutCancellationException

/** What kind of failure a network call hit, so the player sees a plain reason instead of e.message. */
enum class NetworkErrorKind { OFFLINE, TIMEOUT, SERVER }

fun classifyNetworkError(e: Throwable): NetworkErrorKind = when (e) {
    is SocketTimeoutException, is TimeoutCancellationException -> NetworkErrorKind.TIMEOUT
    is UnknownHostException, is IOException -> NetworkErrorKind.OFFLINE
    is FirebaseFirestoreException -> when (e.code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> NetworkErrorKind.OFFLINE
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> NetworkErrorKind.TIMEOUT
        else -> NetworkErrorKind.SERVER
    }
    else -> e.cause?.takeIf { it !== e }?.let { classifyNetworkError(it) } ?: NetworkErrorKind.SERVER
}

@StringRes
fun NetworkErrorKind.messageRes(): Int = when (this) {
    NetworkErrorKind.OFFLINE -> R.string.error_offline
    NetworkErrorKind.TIMEOUT -> R.string.error_timeout
    NetworkErrorKind.SERVER -> R.string.error_server
}
