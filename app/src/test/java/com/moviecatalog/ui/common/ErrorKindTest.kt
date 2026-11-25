package com.moviecatalog.ui.common

import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ErrorKindTest {
    private fun httpException(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))

    @Test fun ioException_isOffline() { assertEquals(ErrorKind.Offline, IOException().toErrorKind()) }
    @Test fun http401_isUnauthorized() { assertEquals(ErrorKind.Unauthorized, httpException(401).toErrorKind()) }
    @Test fun http404_isNotFound() { assertEquals(ErrorKind.NotFound, httpException(404).toErrorKind()) }
    @Test fun unknown_isUnknown() { assertEquals(ErrorKind.Unknown, IllegalStateException().toErrorKind()) }
}
