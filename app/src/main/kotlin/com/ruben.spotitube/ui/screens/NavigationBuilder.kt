/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ruben.spotitube.ui.screens.artist.ArtistAlbumsScreen
import com.ruben.spotitube.ui.screens.artist.ArtistItemsScreen
import com.ruben.spotitube.ui.screens.artist.ArtistScreen
import com.ruben.spotitube.ui.screens.artist.ArtistSongsScreen
import com.ruben.spotitube.ui.screens.library.LibraryScreen
import com.ruben.spotitube.ui.screens.playlist.AutoPlaylistScreen
import com.ruben.spotitube.ui.screens.playlist.CachePlaylistScreen
import com.ruben.spotitube.ui.screens.playlist.LocalPlaylistScreen
import com.ruben.spotitube.ui.screens.playlist.OnlinePlaylistScreen
import com.ruben.spotitube.ui.screens.playlist.TopPlaylistScreen
import com.ruben.spotitube.ui.screens.search.OnlineSearchResult
import com.ruben.spotitube.ui.screens.settings.IntegrationScreen
import com.ruben.spotitube.ui.screens.settings.MusicTogetherScreen
import com.ruben.spotitube.ui.screens.settings.SettingsScreen
import com.ruben.spotitube.ui.screens.settings.StorageSettings
import com.ruben.spotitube.ui.screens.settings.UpdateScreen

fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    latestVersionName: String,
    onHomeVisible: () -> Unit = {},
) {
    composable(Screens.Home.route) {
        HomeScreen(navController, onVisible = onHomeVisible)
    }
    composable(Screens.Explore.route) {
        ExploreScreen(navController)
    }
    composable(
        route = "library_search/{type}?download={download}&addTo={addTo}",
        arguments = listOf(
            navArgument("type") { type = NavType.StringType },
            navArgument("download") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("addTo") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        ),
    ) { backStackEntry ->
        ExploreScreen(
            navController,
            initialSearchType = backStackEntry.arguments?.getString("type"),
            isDownloadMode = backStackEntry.arguments?.getBoolean("download") ?: false,
            addToPlaylistId = backStackEntry.arguments?.getString("addTo"),
        )
    }
    composable(
        route = "add_songs/{playlistId}",
        arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
    ) {
        com.ruben.spotitube.ui.screens.playlist.AddSongsScreen(navController = navController)
    }
    composable(
        Screens.Library.route,
    ) {
        LibraryScreen(navController)
    }
    composable("history") {
        HistoryScreen(navController)
    }
    composable("stats") {
        StatsScreen(navController)
    }
    composable("year_in_music") {
        YearInMusicScreen(navController)
    }
    composable(Screens.MoodAndGenres.route) {
        MoodAndGenresScreen(navController)
    }
    composable("account") {
        AccountScreen(navController)
    }
    // TEMPORAL-TEST
    composable("style_showcase") {
        StyleShowcaseScreen(navController)
    }
    composable("new_release") {
        NewReleaseScreen(navController, scrollBehavior)
    }
    composable("charts_screen") {
        ChartsScreen(navController)
    }
    composable(
        route = "browse/{browseId}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
            }
        )
    ) {
        BrowseScreen(
            navController,
            scrollBehavior,
            it.arguments?.getString("browseId")
        )
    }
    composable(
        route = "search/{query}",
        arguments =
            listOf(
                navArgument("query") {
                    type = NavType.StringType
                },
            ),
        enterTransition = {
            fadeIn(tween(250))
        },
        exitTransition = {
            if (targetState.destination.route?.startsWith("search/") == true) {
                fadeOut(tween(200))
            } else {
                fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            if (initialState.destination.route?.startsWith("search/") == true) {
                fadeIn(tween(250))
            } else {
                fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            fadeOut(tween(200))
        },
    ) {
        OnlineSearchResult(navController)
    }
    composable(
        route = "album/{albumId}",
        arguments =
            listOf(
                navArgument("albumId") {
                    type = NavType.StringType
                },
            ),
    ) {
        AlbumScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        ArtistScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/songs",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/albums",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            }
        )
    ) {
        ArtistAlbumsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/items?browseId={browseId}&params={params}&title={title}",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
                navArgument("browseId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("title") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
    ) { backStackEntry ->
        val artistId = backStackEntry.arguments?.getString("artistId")
        val browseId = backStackEntry.arguments?.getString("browseId")
        val params = backStackEntry.arguments?.getString("params")
        val title = backStackEntry.arguments?.getString("title")
        ArtistItemsScreen(navController, scrollBehavior)
    }
    composable(
        route = "online_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "local_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        LocalPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "auto_playlist/{playlist}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
                },
            ),
    ) {
        AutoPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "cache_playlist/{playlist}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
                },
            ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "top_playlist/{top}",
        arguments =
            listOf(
                navArgument("top") {
                    type = NavType.StringType
                },
            ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "youtube_browse/{browseId}?params={params}&title={title}",
        arguments =
            listOf(
                navArgument("browseId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("title") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
    ) {
        YouTubeBrowseScreen(navController)
    }
    composable("settings") {
        SettingsScreen(navController, scrollBehavior, latestVersionName)
    }
    composable(
        route = "similar_artists/{index}",
        arguments = listOf(navArgument("index") { type = NavType.IntType })
    ) { backStackEntry ->
        SimilarArtistsScreen(navController, backStackEntry.arguments?.getInt("index") ?: 0)
    }

    composable("settings/storage") {
        StorageSettings(navController, scrollBehavior)
    }
    composable("settings/integration") {
        IntegrationScreen(navController, scrollBehavior)
    }
    composable(
        route = "settings/music_together?code={code}",
        arguments = listOf(
            navArgument("code") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val initialCode = backStackEntry.arguments?.getString("code")
        MusicTogetherScreen(navController, scrollBehavior, initialCode = initialCode)
    }
    composable("settings/update") {
        UpdateScreen(navController, scrollBehavior)
    }
    composable(
        route = "downloaded_origin/{type}/{originId}",
        arguments = listOf(
            navArgument("type") { type = NavType.StringType },
            navArgument("originId") { type = NavType.StringType }
        )
    ) {
        DownloadedOriginScreen(navController)
    }
}