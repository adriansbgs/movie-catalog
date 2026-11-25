package com.moviecatalog.ui.common

import java.io.IOException
import retrofit2.HttpException

enum class ErrorKind { Offline, Unauthorized, NotFound, Unknown }

fun Throwable.toErrorKind(): ErrorKind = when (this) {
    is IOException -> ErrorKind.Offline
    is HttpException -> when (code()) {
        401 -> ErrorKind.Unauthorized
        404 -> ErrorKind.NotFound
        else -> ErrorKind.Unknown
    }
    else -> ErrorKind.Unknown
}
