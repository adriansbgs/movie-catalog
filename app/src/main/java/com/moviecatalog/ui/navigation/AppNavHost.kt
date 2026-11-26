package com.moviecatalog.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.moviecatalog.ui.detail.DetailRoute
import com.moviecatalog.ui.home.HomeRoute
import kotlinx.serialization.Serializable

@Serializable data object HomeDestination

@Serializable data class DetailDestination(val movieId: Int)

// No @Preview: the graph needs Hilt view models. HomeScreen and DetailScreen previews cover the UI.
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(navController = navController, startDestination = HomeDestination) {
                composable<HomeDestination> { entry ->
                    ProvideNavScope(this) {
                        HomeRoute(onMovieClick = { id -> entry.ifResumed { navController.navigate(DetailDestination(id)) } })
                    }
                }
                composable<DetailDestination> {
                    // dropUnlessResumed: a second tap during the exit transition must not pop Home too.
                    ProvideNavScope(this) { DetailRoute(onBack = dropUnlessResumed { navController.popBackStack() }) }
                }
            }
        }
    }
}

@Composable
private fun ProvideNavScope(scope: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides scope, content = content)
}

// navigate() drops this entry below RESUMED at once, so the 2nd and 3rd tap of a burst are ignored.
// Same rule as dropUnlessResumed, which only takes a no-arg lambda.
internal fun NavBackStackEntry.ifResumed(block: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) block()
}
