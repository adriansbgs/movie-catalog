package com.moviecatalog.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.moviecatalog.R
import com.moviecatalog.ui.theme.Dimens
import com.moviecatalog.ui.theme.MovieCatalogTheme
import java.util.Locale

private const val SEPARATOR = " · "
private const val CROSSFADE_MS = 200

/** Joins the non-blank parts with " · ", so a missing value never leaves a double separator. */
fun billingParts(vararg parts: String?): String =
    parts.filterNot { it.isNullOrBlank() }.joinToString(SEPARATOR)

private fun formatRating(rating: Double) = String.format(Locale.US, "%.1f", rating)

/** 135 -> "2h 15m", 45 -> "45m", 120 -> "2h"; null or 0 (TMDB's "unknown") -> null. */
fun formatRuntime(minutes: Int?): String? = when {
    minutes == null || minutes <= 0 -> null
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

/**
 * Billing line (DESIGN.md section 4): Archivo labelLarge in Dust, only `★ 7.8` in Marquee.
 * Screen readers hear the rating as "Rated 7.8 out of 10". An empty line still reserves its height.
 */
@Composable
fun BillingLine(
    year: String?,
    rating: Double?,
    modifier: Modifier = Modifier,
    leading: String? = null,
    runtimeMinutes: Int? = null,
    voteCount: Int? = null,
) {
    // ponytail: TMDB reports 0.0 for unrated movies, so 0 is treated as "no rating".
    val ratingValue = rating?.takeIf { it > 0.0 }?.let(::formatRating)
    val votes = voteCount?.takeIf { ratingValue != null }?.let { "(" + String.format(Locale.US, "%,d", it) + ")" }
    val head = billingParts(leading, year, formatRuntime(runtimeMinutes))
    val accent = MaterialTheme.colorScheme.primary
    val text = buildAnnotatedString {
        append(head)
        if (ratingValue != null) {
            if (head.isNotEmpty()) append(SEPARATOR)
            withStyle(SpanStyle(color = accent)) { append("★ $ratingValue") }
            votes?.let { append(" $it") }
        }
    }
    val spoken = billingParts(head, ratingValue?.let { stringResource(R.string.rating_description, it) }, votes)
    Text(
        text = text,
        modifier = modifier.clearAndSetSemantics { if (spoken.isNotEmpty()) contentDescription = spoken },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Coil image with a 200ms crossfade. A Lobby block with an outlined Movie icon sits underneath,
 * so it shows while loading, on error, and when [url] is null.
 */
@Composable
fun PosterImage(url: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .semantics { contentDescription?.let { this.contentDescription = it } },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current).data(url).crossfade(CROSSFADE_MS).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Full screen state: Ember icon, titleMedium title, Dust body, amber "Try again" when [onAction] is set. */
@Composable
fun StateMessage(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Dimens.ScreenGutter),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Dimens.StateIcon))
        Spacer(Modifier.height(Dimens.Space16))
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Dimens.Space8))
        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onAction != null) {
            Spacer(Modifier.height(Dimens.Space24))
            TryAgainButton(onAction)
        }
    }
}

/** Amber "Try again", one of the four places the accent is allowed (DESIGN.md section 2). */
@Composable
fun TryAgainButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, shape = MaterialTheme.shapes.medium, modifier = modifier.focusRing(MaterialTheme.shapes.medium)) {
        Text(stringResource(R.string.try_again), style = MaterialTheme.typography.labelLarge)
    }
}

/** Static Lobby block for skeletons: no shimmer (DESIGN.md section 9). */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.medium) {
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainer))
}

@Preview
@Composable
private fun BillingLinePreview() {
    MovieCatalogTheme {
        Surface {
            Column(Modifier.padding(Dimens.Space16), verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                BillingLine(year = "2024", rating = 7.8)
                BillingLine(year = "2024", rating = 8.2, runtimeMinutes = 166, voteCount = 1234)
                BillingLine(year = null, rating = 6.5)
                BillingLine(year = "2023", rating = 0.0)
            }
        }
    }
}

@Preview
@Composable
private fun PosterImagePreview() {
    MovieCatalogTheme {
        PosterImage(
            url = null,
            contentDescription = "Sample Movie One",
            modifier = Modifier.width(Dimens.PosterGridMinSize).aspectRatio(2f / 3f).clip(MaterialTheme.shapes.medium),
        )
    }
}

@Preview(heightDp = 480)
@Composable
private fun StateMessagePreview() {
    MovieCatalogTheme {
        Surface {
            StateMessage(Icons.Rounded.CloudOff, R.string.home_offline_title, R.string.home_offline_body, onAction = {})
        }
    }
}

@Preview
@Composable
private fun TryAgainButtonPreview() {
    MovieCatalogTheme { TryAgainButton(onClick = {}) }
}

@Preview
@Composable
private fun SkeletonBlockPreview() {
    MovieCatalogTheme {
        Surface {
            SkeletonBlock(Modifier.padding(Dimens.Space16).fillMaxWidth().aspectRatio(16f / 9f), MaterialTheme.shapes.large)
        }
    }
}

/**
 * Shows "Offline. Showing movies saved on this device." with Try again while [show] is true.
 * A retry that fails fast lands on the same `show = true` with no false frame in between, so the
 * retry count is part of the effect key: every Try again re-arms the snackbar.
 */
// No @Preview: this draws nothing itself, it only drives the screen's SnackbarHost.
@Composable
fun OfflineCachedSnackbar(show: Boolean, hostState: SnackbarHostState, onRetry: () -> Unit) {
    val message = stringResource(R.string.offline_cached)
    val action = stringResource(R.string.try_again)
    var retries by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(show, retries) {
        if (show && hostState.showSnackbar(message, action, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
            onRetry()
            retries++
        }
    }
}

/**
 * Paper ring while keyboard or D-pad focus is on this clickable. The default focus overlay is a faint
 * tint that disappears on a photo or an amber fill, so every control gets a visible edge. Put it before `clickable`,
 * or pass it as the `modifier` of an M3 button.
 */
@Composable
fun Modifier.focusRing(shape: Shape): Modifier {
    var focused by remember { mutableStateOf(false) }
    val ring = if (focused) Modifier.border(Dimens.FocusRing, MaterialTheme.colorScheme.onSurface, shape) else Modifier
    return onFocusChanged { focused = it.hasFocus }.then(ring)
}
