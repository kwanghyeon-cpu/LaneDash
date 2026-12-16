package com.khcompany.lanedash.game

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkErrorsTest {
    @Test
    fun offlineAndTimeoutAreToldApart() {
        assertEquals(NetworkErrorKind.OFFLINE, classifyNetworkError(UnknownHostException("x")))
        assertEquals(NetworkErrorKind.OFFLINE, classifyNetworkError(IOException("x")))
        assertEquals(NetworkErrorKind.TIMEOUT, classifyNetworkError(SocketTimeoutException("x")))
    }

    @Test
    fun wrappedCausesAreFollowedAndTheRestIsATemporaryError() {
        assertEquals(NetworkErrorKind.OFFLINE, classifyNetworkError(RuntimeException(UnknownHostException("x"))))
        assertEquals(NetworkErrorKind.SERVER, classifyNetworkError(IllegalStateException("boom")))
    }
}
