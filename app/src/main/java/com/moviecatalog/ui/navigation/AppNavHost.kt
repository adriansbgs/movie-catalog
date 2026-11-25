package com.moviecatalog.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.moviecatalog.ui.home.HomeRoute
import kotlinx.serialization.Serializable

@Serializable data object HomeDestination

@Serializable data class DetailDestination(val movieId: Int)

// No @Preview: the graph needs Hilt view models. HomeScreen previews cover the UI.
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeDestination) {
        composable<HomeDestination> {
            HomeRoute(onMovieClick = { navController.navigate(DetailDestination(it)) })
        }
        // ponytail: empty placeholder so a poster tap doesn't crash; Task 8 adds the detail screen.
        composable<DetailDestination> {}
    }
}
