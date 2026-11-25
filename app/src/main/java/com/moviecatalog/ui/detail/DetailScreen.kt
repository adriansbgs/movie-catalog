package com.moviecatalog.ui.detail

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.moviecatalog.R
import com.moviecatalog.domain.Review
import com.moviecatalog.ui.preview.PreviewData
import com.moviecatalog.ui.theme.Dimens
import com.moviecatalog.ui.theme.MovieCatalogTheme
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private const val FADE_MS = 200
private const val OVERVIEW_LINES = 5
private const val REVIEW_LINES = 4

private val ReviewDateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/** TMDB ISO timestamp -> "Jan 5, 2024". Anything unparseable is shown as is. */
fun formatReviewDate(iso: String): String = try {
    OffsetDateTime.parse(iso).format(ReviewDateFormat)
} catch (_: DateTimeParseException) {
    iso
}

/** The bar shows once the title block has passed under it: hero scrolled past `heroHeight - barHeight`, or gone. */
fun shouldShowCollapsedBar(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int, collapseThresholdPx: Int): Boolean =
    firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset >= collapseThresholdPx

/** 8.0 -> "8", 7.5 -> "7.5". */
private fun formatReviewRating(rating: Double): String =
    if (rating % 1.0 == 0.0) rating.toInt().toString() else String.format(Locale.US, "%.1f", rating)

/**
 * Text clamped to [collapsedLines] with a Paper "more" / "Show less" toggle that only appears when the text
 * actually overflows. The expanded flag survives rotation and process death.
 */
@Composable
private fun ExpandableText(
    text: String,
    collapsedLines: Int,
    @StringRes moreRes: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    var overflows by remember { mutableStateOf(false) }
    Column(modifier.animateContentSize(tween(FADE_MS))) {
        Text(
            text,
            style = style,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
        )
        if (expanded || overflows) {
            // Paper, not amber: "Read more" is not one of the four accent places (DESIGN.md section 2).
            TextButton(
                onClick = { expanded = !expanded },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                contentPadding = PaddingValues(),
            ) {
                Text(stringResource(if (expanded) R.string.show_less else moreRes), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ReviewAvatar(author: String, url: String?) {
    Box(
        Modifier.size(Dimens.ReviewAvatar).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        // Initial sits underneath, so it shows while the image loads, on error, and when there is no avatar.
        Text(
            author.firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current).data(url).crossfade(FADE_MS).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Lobby card: avatar, author, date and optional `★ 8/10`, then the review clamped to 4 lines. */
@Composable
internal fun ReviewCard(review: Review, modifier: Modifier = Modifier, initiallyExpanded: Boolean = false) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(Dimens.Space16),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            Box(Modifier.clearAndSetSemantics {}) { ReviewAvatar(review.author, review.avatarUrl) }
            Column {
                Text(review.author, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                    Text(
                        formatReviewDate(review.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    review.rating?.let(::formatReviewRating)?.let { value ->
                        val spoken = stringResource(R.string.rating_description, value)
                        Text(
                            stringResource(R.string.review_rating, value),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                        )
                    }
                }
            }
        }
        ExpandableText(
            review.content,
            collapsedLines = REVIEW_LINES,
            moreRes = R.string.show_more,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = Dimens.Space12),
            initiallyExpanded = initiallyExpanded,
        )
    }
}

@Preview
@Composable
private fun ReviewCardCollapsedPreview() {
    MovieCatalogTheme { Surface { ReviewCard(PreviewData.review, Modifier.padding(Dimens.Space16)) } }
}

@Preview
@Composable
private fun ReviewCardExpandedPreview() {
    MovieCatalogTheme { Surface { ReviewCard(PreviewData.review, Modifier.padding(Dimens.Space16), initiallyExpanded = true) } }
}

@Preview
@Composable
private fun ExpandableTextPreview() {
    MovieCatalogTheme {
        Surface {
            ExpandableText(
                PreviewData.movieDetail.overview,
                collapsedLines = OVERVIEW_LINES,
                moreRes = R.string.read_more,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(Dimens.Space16),
            )
        }
    }
}
