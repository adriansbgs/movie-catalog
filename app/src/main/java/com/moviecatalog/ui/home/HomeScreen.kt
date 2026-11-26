package com.moviecatalog.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.moviecatalog.R
import com.moviecatalog.domain.Movie
import com.moviecatalog.ui.common.BillingLine
import com.moviecatalog.ui.common.ErrorKind
import com.moviecatalog.ui.common.OfflineCachedSnackbar
import com.moviecatalog.ui.common.PosterImage
import com.moviecatalog.ui.common.SkeletonBlock
import com.moviecatalog.ui.common.StateMessage
import com.moviecatalog.ui.common.TryAgainButton
import com.moviecatalog.ui.common.focusRing
import com.moviecatalog.ui.common.toErrorKind
import com.moviecatalog.ui.navigation.sharedPoster
import com.moviecatalog.ui.preview.PreviewData
import com.moviecatalog.ui.preview.pagingItemsOf
import com.moviecatalog.ui.theme.Dimens
import com.moviecatalog.ui.theme.MovieCatalogTheme
import java.io.IOException
import kotlinx.coroutines.flow.first

private const val POSTER_RATIO = 2f / 3f
private const val BACKDROP_RATIO = 16f / 9f
private const val HERO_SCRIM_FRACTION = 0.6f
private const val SKELETON_TILES = 9
private const val FADE_MS = 200

@Composable
fun HomeRoute(onMovieClick: (Int) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val movies = viewModel.movies.collectAsLazyPagingItems()
    val newAndPopular by viewModel.newAndPopular.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        // Wait for the cached page first: refreshing earlier holds the grid on the skeleton until the network answers.
        // ponytail: on a fresh install the mediator's own initial refresh plus this one fetch page 1 twice, once.
        snapshotFlow { movies.itemCount > 0 }.first { it }
        // Back from Detail with an offline error still on the grid: try once more instead of showing a stale snackbar.
        if (viewModel.consumeInitialSync()) {
            movies.refresh()
        } else if (movies.loadState.refresh is LoadState.Error) {
            movies.refresh()
            viewModel.refreshFeatured()
        }
    }
    HomeScreen(
        movies = movies,
        newAndPopular = newAndPopular,
        onMovieClick = onMovieClick,
        onRefresh = { movies.refresh(); viewModel.refreshFeatured() },
    )
}

private sealed interface HomePhase {
    data object Loading : HomePhase
    data class Failed(val kind: ErrorKind) : HomePhase
    data object Empty : HomePhase
    data object Content : HomePhase
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    movies: LazyPagingItems<Movie>,
    newAndPopular: List<Movie>,
    onMovieClick: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    val refresh = movies.loadState.refresh
    val isEmpty = movies.itemCount == 0
    val phase = when {
        isEmpty && refresh is LoadState.Loading -> HomePhase.Loading
        isEmpty && refresh is LoadState.Error -> HomePhase.Failed(refresh.error.toErrorKind())
        isEmpty && refresh is LoadState.NotLoading && movies.loadState.append.endOfPaginationReached -> HomePhase.Empty
        else -> HomePhase.Content
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    // Hoisted so scroll and hero page survive state changes, item recycling and rotation.
    val gridState = rememberLazyGridState()
    val pagerState = rememberPagerState { newAndPopular.size }

    // The copy says "Offline", so other refresh errors over a cached grid stay silent.
    val offlineWithCache = !isEmpty && refresh is LoadState.Error && refresh.error.toErrorKind() == ErrorKind.Offline
    OfflineCachedSnackbar(offlineWithCache, snackbarHostState, onRefresh)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { DiscoverTopBar(scrollBehavior) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val pullState = rememberPullToRefreshState()
        val isRefreshing = refresh is LoadState.Loading && !isEmpty
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = isRefreshing,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            AnimatedContent(
                targetState = phase,
                contentKey = { it::class },
                transitionSpec = { fadeIn(tween(FADE_MS)) togetherWith fadeOut(tween(FADE_MS)) },
                label = "homePhase",
            ) { current ->
                when (current) {
                    HomePhase.Loading -> HomeSkeleton(innerPadding)
                    is HomePhase.Failed -> PullableState { FailedState(current.kind, onRetry = onRefresh) }
                    HomePhase.Empty -> PullableState {
                        StateMessage(Icons.Outlined.Movie, R.string.home_empty_title, R.string.home_empty_body, onAction = null)
                    }
                    HomePhase.Content -> MovieGrid(movies, newAndPopular, gridState, pagerState, innerPadding, onMovieClick)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoverTopBar(scrollBehavior: TopAppBarScrollBehavior) {
    TopAppBar(
        title = {
            Text(
                stringResource(R.string.discover),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

/** Full-screen states must stay scrollable, or PullToRefreshBox never sees the pull. */
@Composable
private fun PullableState(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

@Composable
private fun FailedState(kind: ErrorKind, onRetry: () -> Unit) {
    when (kind) {
        ErrorKind.Offline -> StateMessage(Icons.Rounded.CloudOff, R.string.home_offline_title, R.string.home_offline_body, onRetry)
        // A bad token will not fix itself, so no retry button (DESIGN.md section 8).
        ErrorKind.Unauthorized -> StateMessage(Icons.Rounded.ErrorOutline, R.string.unauthorized_title, R.string.unauthorized_body, onAction = null)
        ErrorKind.NotFound, ErrorKind.Unknown ->
            StateMessage(Icons.Rounded.ErrorOutline, R.string.generic_error_title, R.string.generic_error_body, onRetry)
    }
}

/** Grid insets: gutter plus side system insets (landscape) and the navigation bar at the bottom. */
@Composable
private fun gridPadding(innerPadding: PaddingValues): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = innerPadding.calculateStartPadding(direction) + Dimens.ScreenGutter,
        end = innerPadding.calculateEndPadding(direction) + Dimens.ScreenGutter,
        top = Dimens.Space8,
        bottom = innerPadding.calculateBottomPadding() + Dimens.Space24,
    )
}

@Composable
private fun MovieGrid(
    movies: LazyPagingItems<Movie>,
    newAndPopular: List<Movie>,
    gridState: LazyGridState,
    pagerState: PagerState,
    innerPadding: PaddingValues,
    onMovieClick: (Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(Dimens.PosterGridMinSize),
        state = gridState,
        contentPadding = gridPadding(innerPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.GridGap),
        verticalArrangement = Arrangement.spacedBy(Dimens.GridGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (newAndPopular.isNotEmpty()) {
            item(key = "hero", span = { GridItemSpan(maxLineSpan) }, contentType = "hero") {
                NewAndPopularHero(newAndPopular, pagerState, onMovieClick)
            }
        }
        items(count = movies.itemCount, key = movies.itemKey { it.id }, contentType = { "poster" }) { index ->
            movies[index]?.let { MovieCard(it, onClick = { onMovieClick(it.id) }) }
        }
        footer(movies)
    }
}

private fun LazyGridScope.footer(movies: LazyPagingItems<Movie>) {
    when (movies.loadState.append) {
        is LoadState.Loading -> item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().padding(Dimens.Space16), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(Dimens.FooterSpinner), color = MaterialTheme.colorScheme.primary)
            }
        }
        is LoadState.Error -> item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
            AppendErrorFooter(onRetry = movies::retry)
        }
        is LoadState.NotLoading -> Unit
    }
}

@Composable
private fun AppendErrorFooter(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = Dimens.Space16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.append_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Dimens.Space12))
        TryAgainButton(onRetry)
    }
}

@Composable
private fun MovieCard(movie: Movie, onClick: () -> Unit) {
    Column(Modifier.clip(MaterialTheme.shapes.medium).focusRing(MaterialTheme.shapes.medium).clickable(onClick = onClick)) {
        PosterImage(
            url = movie.posterUrl,
            contentDescription = movie.title,
            modifier = Modifier.sharedPoster(movie.id).fillMaxWidth().aspectRatio(POSTER_RATIO).clip(MaterialTheme.shapes.medium),
        )
        Spacer(Modifier.height(Dimens.Space8))
        // minLines keeps every card in a row the same height (DESIGN.md section 7.1).
        // Hidden from TalkBack: the poster's content description already reads the title.
        Text(
            movie.title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.clearAndSetSemantics {},
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        BillingLine(year = movie.releaseYear, rating = movie.rating)
    }
}

/** Lets a full-span item ignore the grid's side gutter, so the pager's next page peeks from the screen edge. */
private fun Modifier.bleedHorizontally(bleed: Dp) = layout { measurable, constraints ->
    val extra = (bleed * 2).roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed.roundToPx(), 0) }
}

@Composable
private fun NewAndPopularHero(movies: List<Movie>, pagerState: PagerState, onMovieClick: (Int) -> Unit) {
    Column(Modifier.bleedHorizontally(Dimens.ScreenGutter).padding(bottom = Dimens.Space24 - Dimens.GridGap)) {
        Column(Modifier.padding(horizontal = Dimens.ScreenGutter)) {
            Text(
                stringResource(R.string.new_and_popular),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.new_and_popular_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Dimens.Space12))
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = Dimens.ScreenGutter),
            pageSpacing = Dimens.GridGap,
            key = { movies[it].id },
        ) { page ->
            val movie = movies[page]
            HeroPage(
                movie = movie,
                description = stringResource(R.string.hero_page_description, movie.title, page + 1, movies.size),
                onClick = { onMovieClick(movie.id) },
            )
        }
        Spacer(Modifier.height(Dimens.Space12))
        PageIndicator(count = movies.size, current = pagerState.currentPage)
    }
}

@Composable
private fun HeroPage(movie: Movie, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(BACKDROP_RATIO)
            .clip(MaterialTheme.shapes.large)
            .semantics { contentDescription = description }
            .focusRing(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        // Backdrop is decorative: the title is already in the page description.
        PosterImage(url = movie.backdropUrl ?: movie.posterUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(HERO_SCRIM_FRACTION)
                .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.scrim))),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(Dimens.Space16)
                .clearAndSetSemantics {},
        ) {
            Text(movie.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            BillingLine(year = movie.releaseYear, rating = movie.rating)
        }
    }
}

@Composable
private fun PageIndicator(count: Int, current: Int) {
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8, Alignment.CenterHorizontally),
    ) {
        repeat(count) { index ->
            val active = index == current
            val width by animateDpAsState(if (active) Dimens.PageDotActive else Dimens.PageDot, tween(FADE_MS), label = "dot")
            Box(
                Modifier
                    .size(width = width, height = Dimens.PageDot)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline),
            )
        }
    }
}

/** First load: same shape as the real layout, static Lobby blocks, amber 2dp bar on top (DESIGN.md section 8). */
@Composable
private fun HomeSkeleton(innerPadding: PaddingValues) {
    val loading = stringResource(R.string.loading_movies)
    Box(Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = loading }) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(Dimens.PosterGridMinSize),
            contentPadding = gridPadding(innerPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.GridGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.GridGap),
            userScrollEnabled = false,
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SkeletonBlock(
                    Modifier.padding(bottom = Dimens.Space24 - Dimens.GridGap).fillMaxWidth().aspectRatio(BACKDROP_RATIO),
                    MaterialTheme.shapes.large,
                )
            }
            items(SKELETON_TILES) { SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO)) }
        }
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(Dimens.ProgressBarHeight),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainer,
        )
    }
}

@Composable
private fun HomePreview(
    items: List<Movie>,
    newAndPopular: List<Movie> = PreviewData.movies.take(5),
    refresh: LoadState = LoadState.NotLoading(false),
    append: LoadState = LoadState.NotLoading(false),
) {
    MovieCatalogTheme {
        HomeScreen(pagingItemsOf(items, refresh, append), newAndPopular, onMovieClick = {}, onRefresh = {})
    }
}

@Preview(showSystemUi = true)
@Composable
private fun HomeContentPreview() = HomePreview(PreviewData.movies)

@Preview(showSystemUi = true)
@Composable
private fun HomeFirstLoadPreview() = HomePreview(emptyList(), emptyList(), refresh = LoadState.Loading)

@Preview(showSystemUi = true)
@Composable
private fun HomeOfflineEmptyPreview() = HomePreview(emptyList(), emptyList(), refresh = LoadState.Error(IOException()))

@Preview(showSystemUi = true)
@Composable
private fun HomeAppendErrorPreview() =
    HomePreview(PreviewData.movies, emptyList(), append = LoadState.Error(IOException()))

@Preview(showSystemUi = true)
@Composable
private fun HomeEmptyHeroPreview() = HomePreview(PreviewData.movies, emptyList())
