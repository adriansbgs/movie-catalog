package com.moviecatalog.ui.detail

import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val ReviewDateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/** TMDB ISO timestamp -> "Jan 5, 2024". Anything unparseable is shown as is. */
fun formatReviewDate(iso: String): String = try {
    OffsetDateTime.parse(iso).format(ReviewDateFormat)
} catch (_: DateTimeParseException) {
    iso
}
