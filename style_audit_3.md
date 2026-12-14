# 3. RUTAS DEL NAVHOST

| ruta con placeholders | argumentos declarados | composable que invoca | archivo:línea |
| :--- | :--- | :--- | :--- |
| `"home"` | Ninguno | `HomeScreen` | `NavigationBuilder.kt:43` |
| `"explore"` | Ninguno | `ExploreScreen` | `NavigationBuilder.kt:46` |
| `"library_search/{type}?download={download}&addTo={addTo}"` | `type` (String), `download` (Bool, default false), `addTo` (String, default null) | `ExploreScreen` | `NavigationBuilder.kt:49` |
| `"add_songs/{playlistId}"` | `playlistId` (String) | `AddSongsScreen` | `NavigationBuilder.kt:71` |
| `"library"` | Ninguno | `LibraryScreen` | `NavigationBuilder.kt:77` |
| `"history"` | Ninguno | `HistoryScreen` | `NavigationBuilder.kt:82` |
| `"stats"` | Ninguno | `StatsScreen` | `NavigationBuilder.kt:85` |
| `"year_in_music"` | Ninguno | `YearInMusicScreen` | `NavigationBuilder.kt:88` |
| `"mood_and_genres"` | Ninguno | `MoodAndGenresScreen` | `NavigationBuilder.kt:91` |
| `"account"` | Ninguno | `AccountScreen` | `NavigationBuilder.kt:94` |
| `"style_showcase"` | Ninguno | `StyleShowcaseScreen` | `NavigationBuilder.kt:98` |
| `"new_release"` | Ninguno | `NewReleaseScreen` | `NavigationBuilder.kt:101` |
| `"charts_screen"` | Ninguno | `ChartsScreen` | `NavigationBuilder.kt:104` |
| `"browse/{browseId}"` | `browseId` (String) | `BrowseScreen` | `NavigationBuilder.kt:107` |
| `"search/{query}"` | `query` (String) | `OnlineSearchResult` | `NavigationBuilder.kt:121` |
| `"album/{albumId}"` | `albumId` (String) | `AlbumScreen` | `NavigationBuilder.kt:152` |
| `"artist/{artistId}"` | `artistId` (String) | `ArtistScreen` | `NavigationBuilder.kt:163` |
| `"artist/{artistId}/songs"` | `artistId` (String) | `ArtistSongsScreen` | `NavigationBuilder.kt:174` |
| `"artist/{artistId}/albums"` | `artistId` (String) | `ArtistAlbumsScreen` | `NavigationBuilder.kt:185` |
| `"artist/{artistId}/items?browseId={browseId}&params={params}&title={title}"` | `artistId` (String), `browseId` (String, nullable), `params` (String, nullable), `title` (String, nullable) | `ArtistItemsScreen` | `NavigationBuilder.kt:195` |
| `"online_playlist/{playlistId}"` | `playlistId` (String) | `OnlinePlaylistScreen` | `NavigationBuilder.kt:222` |
| `"local_playlist/{playlistId}"` | `playlistId` (String) | `LocalPlaylistScreen` | `NavigationBuilder.kt:233` |
| `"auto_playlist/{playlist}"` | `playlist` (String) | `AutoPlaylistScreen` | `NavigationBuilder.kt:244` |
| `"cache_playlist/{playlist}"` | `playlist` (String) | `CachePlaylistScreen` | `NavigationBuilder.kt:255` |
| `"top_playlist/{top}"` | `top` (String) | `TopPlaylistScreen` | `NavigationBuilder.kt:266` |
| `"youtube_browse/{browseId}?params={params}&title={title}"` | `browseId` (String, nullable), `params` (String, nullable), `title` (String, nullable) | `YouTubeBrowseScreen` | `NavigationBuilder.kt:278` |
| `"settings"` | Ninguno | `SettingsScreen` | `NavigationBuilder.kt:298` |
| `"similar_artists/{index}"` | `index` (Int) | `SimilarArtistsScreen` | `NavigationBuilder.kt:301` |
| `"settings/storage"` | Ninguno | `StorageSettings` | `NavigationBuilder.kt:308` |
| `"settings/integration"` | Ninguno | `IntegrationScreen` | `NavigationBuilder.kt:311` |
| `"settings/music_together?code={code}"` | `code` (String, nullable, default null) | `MusicTogetherScreen` | `NavigationBuilder.kt:314` |
| `"settings/update"` | Ninguno | `UpdateScreen` | `NavigationBuilder.kt:327` |
| `"downloaded_origin/{type}/{originId}"` | `type` (String), `originId` (String) | `DownloadedOriginScreen` | `NavigationBuilder.kt:330` |

---

## CÓDIGO EXACTO DE CADA COMPOSABLE DECLARADO EN EL NAVHOST

```kotlin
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
```
