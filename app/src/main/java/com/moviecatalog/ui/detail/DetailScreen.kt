package com.moviecatalog.ui.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.moviecatalog.R
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.Review
import com.moviecatalog.ui.common.BillingLine
import com.moviecatalog.ui.common.ErrorKind
import com.moviecatalog.ui.common.PosterImage
import com.moviecatalog.ui.common.SkeletonBlock
import com.moviecatalog.ui.common.StateMessage
import com.moviecatalog.ui.navigation.sharedPoster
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
private const val OVERVIEW_ID = "overview" // TMDB review ids are hex hashes, so this cannot collide.
private const val BACKDROP_RATIO = 16f / 9f
private const val PARALLAX_FACTOR = 0.5f
private const val TOP_SCRIM_ALPHA = 0.7f
private const val BOTTOM_SCRIM_FRACTION = 0.65f
private const val BACK_BUTTON_ALPHA = 0.8f
private const val SKELETON_TEXT_BARS = 3
private const val SKELETON_TITLE_FRACTION = 0.6f

// Play button centre at about 38% of the hero height: bias = 0.38 * 2 - 1.
private val PlayButtonAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = -0.24f)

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
 * actually overflows. [expanded] is hoisted to [DetailScreen] so it survives process death (see expandedIds there).
 */
@Composable
private fun ExpandableText(
    text: String,
    collapsedLines: Int,
    @StringRes moreRes: Int,
    style: TextStyle,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                onClick = onToggle,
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
internal fun ReviewCard(review: Review, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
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
            expanded = expanded,
            onToggle = onToggle,
            modifier = Modifier.padding(top = Dimens.Space12),
        )
    }
}

/** Content padding for everything below the hero: gutter plus side system insets (landscape). */
@Composable
private fun Modifier.gutter(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = Dimens.ScreenGutter)

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.semantics { heading() })
}

/** Velvet 80% circle, 40dp visual inside the 48dp touch target of [IconButton]. */
@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onBack,
        modifier = modifier,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = BACK_BUTTON_ALPHA),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
    }
}

/** Amber 64dp play circle plus "Watch trailer". Only this is tappable, never the whole hero (DESIGN.md section 7.2). */
@Composable
private fun PlayTrailerButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.play_trailer_description, title)
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(Dimens.Space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(Dimens.PlayButton)
                .shadow(Dimens.PlayButtonShadow, CircleShape)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(Dimens.Space32),
            )
        }
        Text(
            stringResource(R.string.watch_trailer),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = Dimens.Space8).clearAndSetSemantics {},
        )
    }
}

/**
 * Backdrop (poster crop, then Lobby + Movie icon as fallbacks) with top and bottom scrims and the play button.
 * [parallaxOffset] is read in the graphics layer only, so scrolling never recomposes the hero.
 */
@Composable
private fun TrailerHero(detail: MovieDetail, height: Dp, parallaxOffset: () -> Int, onTrailerClick: (String) -> Unit) {
    val scrim = MaterialTheme.colorScheme.scrim
    Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
        PosterImage(
            url = detail.backdropUrl ?: detail.posterUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer { translationY = parallaxOffset() * PARALLAX_FACTOR },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(Dimens.DetailTopScrim)
                .background(Brush.verticalGradient(listOf(scrim.copy(alpha = TOP_SCRIM_ALPHA), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(BOTTOM_SCRIM_FRACTION)
                .background(Brush.verticalGradient(listOf(Color.Transparent, scrim))),
        )
        detail.trailerYoutubeKey?.let { key ->
            PlayTrailerButton(detail.title, onClick = { onTrailerClick(key) }, modifier = Modifier.align(PlayButtonAlignment))
        }
    }
}

/** Poster, title and billing stacked over the hero bottom; the poster hangs 40dp below it. Grows downward at large font scales. */
@Composable
private fun TitleBlock(detail: MovieDetail, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().gutter(), verticalAlignment = Alignment.Bottom) {
        // Decorative here: the title text right next to it is the heading TalkBack reads.
        PosterImage(
            url = detail.posterUrl,
            contentDescription = null,
            modifier = Modifier
                .sharedPoster(detail.id)
                .size(Dimens.DetailPosterWidth, Dimens.DetailPosterHeight)
                .clip(MaterialTheme.shapes.medium),
        )
        Column(Modifier.weight(1f).padding(start = Dimens.Space16), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(
                detail.title,
                style = MaterialTheme.typography.displaySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            BillingLine(
                year = detail.releaseDate?.takeIf { it.isNotBlank() }?.take(4),
                rating = detail.rating,
                runtimeMinutes = detail.runtimeMinutes,
                voteCount = detail.voteCount,
            )
        }
    }
}

@Composable
private fun DetailHeader(detail: MovieDetail, heroHeight: Dp, parallaxOffset: () -> Int, onTrailerClick: (String) -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        TrailerHero(detail, heroHeight, parallaxOffset, onTrailerClick)
        TitleBlock(detail, Modifier.padding(top = heroHeight + Dimens.DetailPosterOverhang - Dimens.DetailPosterHeight))
    }
}

/** Non-clickable Velvet chips, then the no-trailer note in place of a dead button. */
@Composable
private fun GenresAndTrailerNote(detail: MovieDetail, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.InSectionGap)) {
        if (detail.genres.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                detail.genres.forEach { genre ->
                    Text(
                        genre,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.small)
                            .padding(horizontal = Dimens.Space12, vertical = Dimens.Space4),
                    )
                }
            }
        }
        if (detail.trailerYoutubeKey == null) {
            Text(
                stringResource(R.string.no_trailer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OverviewSection(overview: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.InSectionGap)) {
        SectionTitle(stringResource(R.string.overview))
        if (overview.isBlank()) {
            Text(
                stringResource(R.string.no_overview),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ExpandableText(overview, OVERVIEW_LINES, R.string.read_more, MaterialTheme.typography.bodyLarge, expanded, onToggle)
        }
    }
}

@Composable
private fun DetailContent(
    detail: MovieDetail,
    listState: LazyListState,
    heroHeight: Dp,
    expandedIds: List<String>,
    onToggle: (String) -> Unit,
    onTrailerClick: (String) -> Unit,
) {
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + Dimens.Space32
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottom), modifier = Modifier.fillMaxSize()) {
        item(key = "header") {
            DetailHeader(
                detail,
                heroHeight,
                parallaxOffset = { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else 0 },
                onTrailerClick = onTrailerClick,
            )
        }
        item(key = "genres") { GenresAndTrailerNote(detail, Modifier.gutter().padding(top = Dimens.Space16)) }
        item(key = "overview") {
            OverviewSection(
                detail.overview,
                expanded = OVERVIEW_ID in expandedIds,
                onToggle = { onToggle(OVERVIEW_ID) },
                modifier = Modifier.gutter().padding(top = Dimens.SectionGap),
            )
        }
        item(key = "reviews") {
            SectionTitle(
                stringResource(R.string.reviews_header, detail.reviews.size),
                Modifier.gutter().padding(top = Dimens.SectionGap),
            )
        }
        if (detail.reviews.isEmpty()) {
            item(key = "noReviews") {
                Text(
                    stringResource(R.string.no_reviews),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.gutter().padding(top = Dimens.InSectionGap),
                )
            }
        }
        items(detail.reviews, key = { "review-${it.id}" }) { review ->
            ReviewCard(
                review,
                expanded = review.id in expandedIds,
                onToggle = { onToggle(review.id) },
                modifier = Modifier.gutter().padding(top = Dimens.InSectionGap),
            )
        }
    }
}

/** Ink bar with back, one-line title and a small amber play, shown once the title block scrolls under it. */
@Composable
private fun CollapsedBar(title: String, trailerKey: String?, onBack: () -> Unit, onTrailerClick: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .height(Dimens.CollapsedBarHeight)
            .padding(horizontal = Dimens.Space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = Dimens.Space8),
        )
        if (trailerKey != null) {
            // IconButton: 40dp amber circle inside a 48dp touch target.
            IconButton(
                onClick = { onTrailerClick(trailerKey) },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_trailer_description, title))
            }
        }
    }
}

/** Same shape as the content: 16:9 backdrop block, a title bar and three text bars (DESIGN.md section 8). */
@Composable
private fun DetailSkeleton() {
    val loading = stringResource(R.string.loading_movie_details)
    Column(Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = loading }) {
        SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(BACKDROP_RATIO), RectangleShape)
        Column(Modifier.gutter().padding(top = Dimens.Space24), verticalArrangement = Arrangement.spacedBy(Dimens.InSectionGap)) {
            SkeletonBlock(Modifier.fillMaxWidth(SKELETON_TITLE_FRACTION).height(Dimens.SkeletonTitleBar), MaterialTheme.shapes.small)
            repeat(SKELETON_TEXT_BARS) { index ->
                val width = if (index == SKELETON_TEXT_BARS - 1) SKELETON_TITLE_FRACTION else 1f
                SkeletonBlock(Modifier.fillMaxWidth(width).height(Dimens.SkeletonTextBar), MaterialTheme.shapes.small)
            }
        }
    }
}

@Composable
private fun DetailFailed(kind: ErrorKind, onRetry: () -> Unit) {
    // Scrollable so the message never clips at 1.5x font scale or in landscape.
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(
            Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight),
            contentAlignment = Alignment.Center,
        ) {
            when (kind) {
                ErrorKind.Offline ->
                    StateMessage(Icons.Rounded.CloudOff, R.string.home_offline_title, R.string.detail_offline_body, onRetry)
                // Neither a missing movie nor a bad token fixes itself, so no retry (DESIGN.md section 8).
                ErrorKind.NotFound ->
                    StateMessage(Icons.Rounded.ErrorOutline, R.string.not_found_title, R.string.not_found_body, onAction = null)
                ErrorKind.Unauthorized ->
                    StateMessage(Icons.Rounded.ErrorOutline, R.string.unauthorized_title, R.string.unauthorized_body, onAction = null)
                ErrorKind.Unknown ->
                    StateMessage(Icons.Rounded.ErrorOutline, R.string.generic_error_title, R.string.generic_error_body, onRetry)
            }
        }
    }
}

// No @Preview: needs a Hilt view model. DetailScreen previews cover the UI.
@Composable
fun DetailRoute(onBack: () -> Unit, viewModel: DetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var youtubeFailed by remember { mutableStateOf(false) }
    val youtubeError = stringResource(R.string.youtube_unavailable)
    LaunchedEffect(youtubeFailed) {
        if (youtubeFailed) {
            snackbarHostState.showSnackbar(youtubeError)
            youtubeFailed = false
        }
    }
    DetailScreen(
        state = state,
        onRetry = viewModel::retry,
        onBack = onBack,
        // Not embedded (user decision): the YouTube app opens it if installed, otherwise the browser.
        onTrailerClick = { key ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, "https://www.youtube.com/watch?v=$key".toUri()))
            } catch (_: ActivityNotFoundException) {
                youtubeFailed = true
            }
        },
        snackbarHostState = snackbarHostState,
    )
}

private sealed interface DetailPhase {
    data object Loading : DetailPhase
    data class Failed(val kind: ErrorKind) : DetailPhase
    data class Content(val detail: MovieDetail) : DetailPhase
}

@Composable
fun DetailScreen(
    state: DetailUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onTrailerClick: (youtubeKey: String) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val detail = state.detail
    val phase = when {
        detail != null -> DetailPhase.Content(detail)
        state.error != null -> DetailPhase.Failed(state.error)
        else -> DetailPhase.Loading
    }

    // Hoisted above AnimatedContent: after process death the first frame is Loading (Room answers a frame later),
    // so state saved inside the Content subtree would not be restored. These two are.
    val listState = rememberLazyListState()
    var expandedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val heroHeight = Dimens.DetailHeroHeight + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Hero and bar both include the status bar inset, so it cancels out of heroHeight - barHeight.
    val thresholdPx = with(LocalDensity.current) { (Dimens.DetailHeroHeight - Dimens.CollapsedBarHeight).roundToPx() }
    val collapsed by remember(thresholdPx) {
        derivedStateOf {
            shouldShowCollapsedBar(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, thresholdPx)
        }
    }
    val showBar = detail != null && collapsed

    val offlineMessage = stringResource(R.string.offline_cached)
    val tryAgain = stringResource(R.string.try_again)
    // The copy says "Offline", so other errors over a cached movie stay silent.
    val offlineWithCache = detail != null && state.error == ErrorKind.Offline
    LaunchedEffect(offlineWithCache) {
        if (offlineWithCache) {
            val result = snackbarHostState.showSnackbar(offlineMessage, tryAgain, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) onRetry()
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = phase,
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(FADE_MS)) togetherWith fadeOut(tween(FADE_MS)) },
            label = "detailPhase",
        ) { current ->
            when (current) {
                DetailPhase.Loading -> DetailSkeleton()
                is DetailPhase.Failed -> DetailFailed(current.kind, onRetry)
                is DetailPhase.Content -> DetailContent(
                    current.detail,
                    listState,
                    heroHeight,
                    expandedIds,
                    onToggle = { id -> expandedIds = if (id in expandedIds) expandedIds - id else expandedIds + id },
                    onTrailerClick = onTrailerClick,
                )
            }
        }
        // Only one back button at a time: the round one until the collapsed bar takes over.
        if (!showBar) {
            BackButton(
                onBack,
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(Dimens.Space8),
            )
        }
        AnimatedVisibility(
            visible = showBar,
            enter = fadeIn(tween(FADE_MS)) + slideInVertically(tween(FADE_MS)) { -it },
            exit = fadeOut(tween(FADE_MS)) + slideOutVertically(tween(FADE_MS)) { -it },
        ) {
            detail?.let { CollapsedBar(it.title, it.trailerYoutubeKey, onBack, onTrailerClick) }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun DetailPreview(state: DetailUiState) {
    MovieCatalogTheme { DetailScreen(state, onRetry = {}, onBack = {}, onTrailerClick = {}) }
}

@Preview(showSystemUi = true)
@Composable
private fun DetailContentPreview() = DetailPreview(DetailUiState(PreviewData.movieDetail, isRefreshing = false))

@Preview(showSystemUi = true)
@Composable
private fun DetailNoTrailerNoReviewsPreview() = DetailPreview(
    DetailUiState(PreviewData.movieDetail.copy(trailerYoutubeKey = null, reviews = emptyList()), isRefreshing = false),
)

@Preview(showSystemUi = true)
@Composable
private fun DetailLoadingPreview() = DetailPreview(DetailUiState(null, isRefreshing = true))

@Preview(showSystemUi = true)
@Composable
private fun DetailOfflinePreview() = DetailPreview(DetailUiState(null, isRefreshing = false, error = ErrorKind.Offline))

@Preview(showSystemUi = true)
@Composable
private fun DetailNotFoundPreview() = DetailPreview(DetailUiState(null, isRefreshing = false, error = ErrorKind.NotFound))

@Preview
@Composable
private fun CollapsedBarPreview() {
    MovieCatalogTheme { CollapsedBar(PreviewData.movieDetail.title, trailerKey = "sample", onBack = {}, onTrailerClick = {}) }
}

@Preview
@Composable
private fun PlayTrailerButtonPreview() {
    MovieCatalogTheme { Surface { PlayTrailerButton(PreviewData.movieDetail.title, onClick = {}) } }
}

@Preview
@Composable
private fun ReviewCardCollapsedPreview() {
    MovieCatalogTheme { Surface { ReviewCard(PreviewData.review, expanded = false, onToggle = {}, Modifier.padding(Dimens.Space16)) } }
}

@Preview
@Composable
private fun ReviewCardExpandedPreview() {
    MovieCatalogTheme { Surface { ReviewCard(PreviewData.review, expanded = true, onToggle = {}, Modifier.padding(Dimens.Space16)) } }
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
                expanded = false,
                onToggle = {},
                modifier = Modifier.padding(Dimens.Space16),
            )
        }
    }
}
