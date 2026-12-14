/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

// TEMPORAL-TEST: Pantalla temporal de muestra del sistema de estilos ARMORY

package com.ruben.spotitube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.ArmoryButton
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.ArmoryGradients
import com.ruben.spotitube.ArmoryIcon
import com.ruben.spotitube.ArmoryIconButton
import com.ruben.spotitube.ArmoryTopBar
import com.ruben.spotitube.DynamicPlayerBackground
import com.ruben.spotitube.GlobalFont
import com.ruben.spotitube.LyricsGlassStyle
import com.ruben.spotitube.MainHeadingColor
import com.ruben.spotitube.PlayerSliderColors
import com.ruben.spotitube.SectionHeader

// TEMPORAL-TEST: Estructuras de datos de auditoría
private enum class UsageState { USED, INDIRECT, UNUSED }

// TEMPORAL-TEST
private data class UsageSite(
    val file: String,
    val composable: String,
    val uses: Int,
    val route: String?,
    val requiresArgs: Boolean
)

// TEMPORAL-TEST
private data class UsageInfo(
    val state: UsageState,
    val externalCount: Int,
    val sites: List<UsageSite>,
    val chain: String? = null
)

// TEMPORAL-TEST: Mapeo de nombre visible a clave de diccionario
private fun glassKey(name: String): String = when (name) {
    "Frosted Dark" -> "FrostedDark"
    "Frosted Light" -> "FrostedLight"
    "Clear Glass" -> "ClearGlass"
    "Ultra Clear" -> "UltraClear"
    "Smoky Glass" -> "SmokyGlass"
    "Golden Glass" -> "GoldenGlass"
    "Midnight Glass" -> "MidnightGlass"
    "Emerald Glass" -> "EmeraldGlass"
    "Sunset Glass" -> "SunsetGlass"
    else -> name
}

// TEMPORAL-TEST: Definición de claves por sección para cálculo dinámico de contadores
private val typographyKeys = listOf("brandStyle", "displayStyle", "headlineStyle", "sectionStyle", "titleStyle", "bodyStyle", "labelStyle", "captionStyle", "GlobalFont")
private val colorsKeys = listOf(
    "AbsoluteBlack", "Background", "SurfaceBlack", "SurfaceElevated", "SurfaceBorder", "SurfaceBorderMuted",
    "Gold0", "Gold1", "Gold2", "Gold3", "Gold4", "Gold5",
    "Silver1", "Silver2", "Silver3", "Silver4", "Silver5",
    "Copper1", "Copper2", "Copper3", "Copper4", "Copper5",
    "Rust1", "Rust2", "Rust3", "Rust4", "Rust5",
    "Diamond1", "Diamond2", "Diamond3", "Diamond4", "Diamond5",
    "TextPrimary", "TextSecondary", "TextMuted", "TextGold", "SuccessGreen", "PlayerScrim"
)
private val gradientsKeys = listOf(
    "MetallicGold", "MetallicSilverHeader", "HeaderGold", "MetallicCopper", "MetallicSilver",
    "GoldCopperGradient", "GoldSilverGradient", "GoldRustGradient", "GoldDiamondGradient",
    "GlassGoldBackground", "ObsidianGradient", "CardOverlay", "JetBlack"
)
private val glassKeys = listOf(
    "FrostedDark", "FrostedLight", "ClearGlass", "UltraClear", "SmokyGlass",
    "GoldenGlass", "MidnightGlass", "EmeraldGlass", "SunsetGlass", "LyricsGlassStyle.Default",
    "LyricsGlassStyle.AllStyles", "LyricsGlassStyle.fromPalette"
)
private val componentsKeys = listOf(
    "ArmoryTopBar (String)", "ArmoryTopBar (@Composable)", "ArmoryButton (icon)", "ArmoryButton (painter)",
    "ArmoryIcon (ImageVector)", "ArmoryIcon (Painter)", "ArmoryIconButton (ImageVector)", "ArmoryIconButton (Painter)",
    "SectionHeader", "PlayerSliderColors", "DynamicPlayerBackground"
)
private val newReleaseKeys = listOf("MetallicGold")

// TEMPORAL-TEST: Mapa con resolución transitiva aplicada
private val usage: Map<String, UsageInfo> = mapOf(
    // Colores
    "Gold0" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "Gold0 → SubsectionAndMetadataColor → labelStyle / captionStyle → Pantallas de la app"),
    "Gold1" to UsageInfo(UsageState.USED, 81, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 1, null, false),
        UsageSite("LoginActivity.kt", "LoginActivity", 6, null, false),
        UsageSite("ArmoryDialogDefaults.kt", "ArmoryDialogDefaults", 2, null, false),
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("LyricsScreen.kt", "LyricsScreen", 12, null, false),
        UsageSite("Player.kt", "Player", 2, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 6, null, false),
        UsageSite("Thumbnail.kt", "Thumbnail", 1, null, false),
        UsageSite("ExploreScreen.kt", "ExploreScreen", 1, "explore", false),
        UsageSite("LoginScreen.kt", "LoginScreen", 8, null, false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 3, "year_in_music", false),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 2, null, false),
        UsageSite("LibraryMixScreen.kt", "LibraryMixScreen", 1, null, false),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 1, null, false),
        UsageSite("AddSongsScreen.kt", "AddSongsScreen", 12, "add_songs/{playlistId}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 3, "local_playlist/{playlistId}", true),
        UsageSite("OnlineSearchScreen.kt", "OnlineSearchScreen", 8, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 2, null, false),
        UsageSite("StorageSettings.kt", "StorageSettings", 5, "settings/storage", false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 3, "settings/update", false),
        UsageSite("PlayerColorExtractor.kt", "PlayerColorExtractor", 1, null, false)
    )),
    "Gold2" to UsageInfo(UsageState.USED, 28, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 3, null, false),
        UsageSite("LoginActivity.kt", "LoginActivity", 1, null, false),
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("LyricsCardLayouts.kt", "LyricsCardLayouts", 1, null, false),
        UsageSite("SortHeader.kt", "SortHeader", 2, null, false),
        UsageSite("Player.kt", "Player", 2, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 1, null, false),
        UsageSite("MoodAndGenresScreen.kt", "MoodAndGenresScreen", 1, "mood_and_genres", false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 3, "year_in_music", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 3, "artist/{artistId}", true),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 1, null, false),
        UsageSite("LibraryMixScreen.kt", "LibraryMixScreen", 1, null, false),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 1, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false),
        UsageSite("StorageSettings.kt", "StorageSettings", 3, "settings/storage", false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 3, "settings/update", false)
    )),
    "Gold3" to UsageInfo(UsageState.USED, 12, listOf(
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("ExploreScreen.kt", "ExploreScreen", 1, "explore", false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 3, "year_in_music", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 2, "artist/{artistId}", true),
        UsageSite("LibraryAlbumsScreen.kt", "LibraryAlbumsScreen", 1, null, false),
        UsageSite("LibraryArtistsScreen.kt", "LibraryArtistsScreen", 1, null, false),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 1, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    )),
    "Gold4" to UsageInfo(UsageState.USED, 3, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 2, null, false),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 1, null, false)
    )),
    "Gold5" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("LibraryComponents.kt", "LibraryComponents", 2, null, false)
    )),
    "Silver1" to UsageInfo(UsageState.USED, 3, listOf(
        UsageSite("ExploreScreen.kt", "ExploreScreen", 1, "explore", false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 2, "year_in_music", false)
    )),
    "Silver2" to UsageInfo(UsageState.USED, 11, listOf(
        UsageSite("LyricsScreen.kt", "LyricsScreen", 4, null, false),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 1, null, false),
        UsageSite("LibraryMixScreen.kt", "LibraryMixScreen", 1, null, false),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 1, null, false),
        UsageSite("AddSongsScreen.kt", "AddSongsScreen", 3, "add_songs/{playlistId}", true),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false)
    )),
    "Silver3" to UsageInfo(UsageState.USED, 8, listOf(
        UsageSite("PlayerComponents.kt", "PlayerComponents", 2, null, false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 3, "artist/{artistId}", true),
        UsageSite("LibraryAlbumsScreen.kt", "LibraryAlbumsScreen", 1, null, false),
        UsageSite("LibraryArtistsScreen.kt", "LibraryArtistsScreen", 1, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false)
    )),
    "Silver4" to UsageInfo(UsageState.USED, 11, listOf(
        UsageSite("LoginActivity.kt", "LoginActivity", 2, null, false),
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 1, null, false),
        UsageSite("LibraryMixScreen.kt", "LibraryMixScreen", 1, null, false),
        UsageSite("AddSongsScreen.kt", "AddSongsScreen", 1, "add_songs/{playlistId}", true),
        UsageSite("PlayerBackgroundColorUtils.kt", "PlayerBackgroundColorUtils", 5, null, false)
    )),
    "Silver5" to UsageInfo(UsageState.USED, 3, listOf(
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("LibraryComponents.kt", "LibraryComponents", 1, null, false),
        UsageSite("LibraryMixScreen.kt", "LibraryMixScreen", 1, null, false)
    )),
    "Copper1" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("StorageSettings.kt", "StorageSettings", 2, "settings/storage", false)
    )),
    "Copper2" to UsageInfo(UsageState.USED, 11, listOf(
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 3, "year_in_music", false),
        UsageSite("LibraryMixScreen.kt", "LibraryMixScreen", 1, null, false),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 1, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false),
        UsageSite("StorageSettings.kt", "StorageSettings", 2, "settings/storage", false),
        UsageSite("PlayerBackgroundColorUtils.kt", "PlayerBackgroundColorUtils", 3, null, false)
    )),
    "Copper3" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "Copper3 → MetallicCopper → AlbumScreen / LyricsScreen / LocalPlaylistScreen"),
    "Copper4" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "Copper4 → ArmoryTheme (tertiaryContainer) → MainActivity / LoginActivity / DebugActivity (uso efectivo depende de componente Material3)"),
    "Copper5" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "Rust1" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    )),
    "Rust2" to UsageInfo(UsageState.USED, 6, listOf(
        UsageSite("OnlinePlaylistScreen.kt", "OnlinePlaylistScreen", 2, "online_playlist/{playlistId}", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 2, "top_playlist/{top}", true),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    )),
    "Rust3" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "Rust4" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "Rust4 → ArmoryTheme (errorContainer) → MainActivity / LoginActivity / DebugActivity (uso efectivo depende de componente Material3)"),
    "Rust5" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "Diamond1" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "Diamond2" to UsageInfo(UsageState.USED, 3, listOf(
        UsageSite("PlayerComponents.kt", "PlayerComponents", 2, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false)
    )),
    "Diamond3" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false)
    )),
    "Diamond4" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "Diamond5" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "SurfaceBlack" to UsageInfo(UsageState.USED, 25, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 3, null, false),
        UsageSite("LyricsCardLayouts.kt", "LyricsCardLayouts", 1, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 3, null, false),
        UsageSite("ExploreScreen.kt", "ExploreScreen", 1, "explore", false),
        UsageSite("HomeScreenComponents.kt", "HomeScreen", 1, "home", false),
        UsageSite("LoginScreen.kt", "LoginScreen", 4, null, false),
        UsageSite("MoodAndGenresScreen.kt", "MoodAndGenresScreen", 2, "mood_and_genres", false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 2, "year_in_music", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 1, "artist/{artistId}", true),
        UsageSite("AddSongsScreen.kt", "AddSongsScreen", 1, "add_songs/{playlistId}", true),
        UsageSite("OnlineSearchScreen.kt", "OnlineSearchScreen", 1, null, false),
        UsageSite("SearchPreviewScreen.kt", "SearchPreviewScreen", 1, null, false),
        UsageSite("StorageSettings.kt", "StorageSettings", 3, "settings/storage", false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    )),
    "SurfaceElevated" to UsageInfo(UsageState.USED, 7, listOf(
        UsageSite("SortHeader.kt", "SortHeader", 1, null, false),
        UsageSite("LoginScreen.kt", "LoginScreen", 1, null, false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 1, "year_in_music", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 3, "artist/{artistId}", true),
        UsageSite("StorageSettings.kt", "StorageSettings", 1, "settings/storage", false)
    )),
    "SurfaceBorder" to UsageInfo(UsageState.USED, 20, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 3, null, false),
        UsageSite("HomeScreenComponents.kt", "HomeScreen", 5, "home", false),
        UsageSite("LoginScreen.kt", "LoginScreen", 6, null, false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 1, "year_in_music", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 3, "artist/{artistId}", true),
        UsageSite("StorageSettings.kt", "StorageSettings", 3, "settings/storage", false)
    )),
    "SurfaceBorderMuted" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "SurfaceBorderMuted → ArmoryTheme (outlineVariant) → MainActivity / LoginActivity / DebugActivity (uso efectivo depende de componente Material3)"),
    "TextPrimary" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "TextPrimary → titleStyle / ArmoryTheme → Items / MainActivity / LoginActivity"),
    "TextSecondary" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("Items.kt", "Items", 1, null, false)
    )),
    "TextMuted" to UsageInfo(UsageState.USED, 10, listOf(
        UsageSite("LyricsCardLayouts.kt", "LyricsCardLayouts", 1, null, false),
        UsageSite("Player.kt", "Player", 1, null, false),
        UsageSite("LoginScreen.kt", "LoginScreen", 4, null, false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 1, "year_in_music", false),
        UsageSite("StorageSettings.kt", "StorageSettings", 2, "settings/storage", false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    )),
    "TextGold" to UsageInfo(UsageState.USED, 16, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 1, null, false),
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("SortHeader.kt", "SortHeader", 1, null, false),
        UsageSite("AlbumScreen.kt", "AlbumScreen", 6, "album/{albumId}", true),
        UsageSite("MoodAndGenresScreen.kt", "MoodAndGenresScreen", 1, "mood_and_genres", false),
        UsageSite("AutoPlaylistScreen.kt", "AutoPlaylistScreen", 2, "auto_playlist/{playlist}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 4, "local_playlist/{playlistId}", true)
    )),
    "SuccessGreen" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("UpdateScreen.kt", "UpdateScreen", 2, "settings/update", false)
    )),
    "PlayerScrim" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "AbsoluteBlack" to UsageInfo(UsageState.USED, 4, listOf(
        UsageSite("Items.kt", "Items", 2, null, false),
        UsageSite("LoginScreen.kt", "LoginScreen", 1, null, false),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 1, null, false)
    )),
    "Background" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "Background → ArmoryTopBar / ArmoryTheme → Pantallas de la app"),

    // Gradientes
    "MetallicGold" to UsageInfo(UsageState.USED, 10, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 2, null, false),
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("LyricsScreen.kt", "LyricsScreen", 2, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 1, null, false),
        UsageSite("AccountScreen.kt", "AccountScreen", 1, "account", false),
        UsageSite("HomeScreenComponents.kt", "HomeScreen", 2, "home", false),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 1, null, false)
    )),
    "MetallicSilverHeader" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 2, null, false)
    )),
    "HeaderGold" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "HeaderGold → brandStyle / displayStyle → ArmoryHeader / StatsScreen / YearInMusicScreen"),
    "MetallicCopper" to UsageInfo(UsageState.USED, 20, listOf(
        UsageSite("LyricsScreen.kt", "LyricsScreen", 4, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 2, null, false),
        UsageSite("AlbumScreen.kt", "AlbumScreen", 2, "album/{albumId}", true),
        UsageSite("DownloadedOriginScreen.kt", "DownloadedOriginScreen", 1, "downloaded_origin/{type}/{originId}", true),
        UsageSite("LibraryPlaylistsScreen.kt", "LibraryPlaylistsScreen", 4, null, false),
        UsageSite("AutoPlaylistScreen.kt", "AutoPlaylistScreen", 2, "auto_playlist/{playlist}", true),
        UsageSite("CachePlaylistScreen.kt", "CachePlaylistScreen", 1, "cache_playlist/{playlist}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 1, "local_playlist/{playlistId}", true),
        UsageSite("OnlinePlaylistScreen.kt", "OnlinePlaylistScreen", 1, "online_playlist/{playlistId}", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 2, "top_playlist/{top}", true)
    )),
    "MetallicSilver" to UsageInfo(UsageState.USED, 20, listOf(
        UsageSite("LyricsScreen.kt", "LyricsScreen", 4, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 2, null, false),
        UsageSite("AccountScreen.kt", "AccountScreen", 1, "account", false),
        UsageSite("AlbumScreen.kt", "AlbumScreen", 2, "album/{albumId}", true),
        UsageSite("DownloadedOriginScreen.kt", "DownloadedOriginScreen", 1, "downloaded_origin/{type}/{originId}", true),
        UsageSite("AutoPlaylistScreen.kt", "AutoPlaylistScreen", 2, "auto_playlist/{playlist}", true),
        UsageSite("CachePlaylistScreen.kt", "CachePlaylistScreen", 2, "cache_playlist/{playlist}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 2, "local_playlist/{playlistId}", true),
        UsageSite("OnlinePlaylistScreen.kt", "OnlinePlaylistScreen", 2, "online_playlist/{playlistId}", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 2, "top_playlist/{top}", true)
    )),
    "GoldCopperGradient" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "GoldSilverGradient" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "GoldRustGradient" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "GoldDiamondGradient" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "GlassGoldBackground" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "ObsidianGradient" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("AccountScreen.kt", "AccountScreen", 2, "account", false)
    )),
    "CardOverlay" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "JetBlack" to UsageInfo(UsageState.UNUSED, 0, emptyList()),

    // Tipografía
    "GlobalFont" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "GlobalFont → AppTypography.* → Pantallas de la app"),
    "brandStyle" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryHeader", 1, null, false)
    )),
    "displayStyle" to UsageInfo(UsageState.USED, 8, listOf(
        UsageSite("StatsScreen.kt", "StatsScreen", 1, "stats", false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 7, "year_in_music", false)
    )),
    "headlineStyle" to UsageInfo(UsageState.USED, 7, listOf(
        UsageSite("DebugActivity.kt", "DebugActivity", 1, null, false),
        UsageSite("LyricsV2.kt", "LyricsV2", 1, null, false),
        UsageSite("RegionGroupsEditorDialog.kt", "RegionGroupsEditorDialog", 1, null, false),
        UsageSite("ReleaseNotesCard.kt", "ReleaseNotesCard", 1, null, false),
        UsageSite("AddToPlaylistDialog.kt", "AddToPlaylistDialog", 1, null, false),
        UsageSite("LoadingScreen.kt", "LoadingScreen", 1, null, false)
    )),
    "sectionStyle" to UsageInfo(UsageState.USED, 18, listOf(
        UsageSite("MainActivity.kt", "MainActivity", 1, null, false),
        UsageSite("ArmoryDialogDefaults.kt", "ArmoryDialogDefaults", 1, null, false),
        UsageSite("ArtistSeparatorsDialog.kt", "ArtistSeparatorsDialog", 2, null, false),
        UsageSite("AssignTagsDialog.kt", "AssignTagsDialog", 2, null, false),
        UsageSite("Dialog.kt", "Dialog", 1, null, false),
        UsageSite("LyricsV2.kt", "LyricsV2", 5, null, false),
        UsageSite("NavigationTitle.kt", "NavigationTitle", 1, null, false),
        UsageSite("Preference.kt", "Preference", 2, null, false),
        UsageSite("TagsManagementDialog.kt", "TagsManagementDialog", 3, null, false),
        UsageSite("MusicTogetherScreen.kt", "MusicTogetherScreen", 1, "settings/music_together", false)
    )),
    "titleStyle" to UsageInfo(UsageState.USED, 21, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 1, null, false),
        UsageSite("DebugActivity.kt", "DebugActivity", 3, null, false),
        UsageSite("CollectionInspectDialog.kt", "CollectionInspectDialog", 1, null, false),
        UsageSite("EmptyPlaceholder.kt", "EmptyPlaceholder", 1, null, false),
        UsageSite("Items.kt", "Items", 10, null, false),
        UsageSite("LyricsShareCarouselSheet.kt", "LyricsShareCarouselSheet", 1, null, false),
        UsageSite("NewMenuComponents.kt", "NewMenuComponents", 1, null, false),
        UsageSite("RegionGroupsEditorDialog.kt", "RegionGroupsEditorDialog", 1, null, false),
        UsageSite("ThumbnailCornerRadiusSelector.kt", "ThumbnailCornerRadiusSelector", 1, null, false),
        UsageSite("LoadingScreen.kt", "LoadingScreen", 1, null, false)
    )),
    "bodyStyle" to UsageInfo(UsageState.USED, 57, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 1, null, false),
        UsageSite("DebugActivity.kt", "DebugActivity", 2, null, false),
        UsageSite("MainActivity.kt", "MainActivity", 1, null, false),
        UsageSite("MainScreen.kt", "MainScreen", 1, null, false),
        UsageSite("AddReviewDialog.kt", "AddReviewDialog", 3, null, false),
        UsageSite("ArtistSeparatorsDialog.kt", "ArtistSeparatorsDialog", 1, null, false),
        UsageSite("AssignTagsDialog.kt", "AssignTagsDialog", 2, null, false),
        UsageSite("CollectionInspectDialog.kt", "CollectionInspectDialog", 2, null, false),
        UsageSite("CreatePlaylistDialog.kt", "CreatePlaylistDialog", 2, null, false),
        UsageSite("DownloadProgressPopup.kt", "DownloadProgressPopup", 1, null, false),
        UsageSite("Items.kt", "Items", 10, null, false),
        UsageSite("Lyrics.kt", "Lyrics", 2, null, false),
        UsageSite("LyricsShareCarouselSheet.kt", "LyricsShareCarouselSheet", 5, null, false),
        UsageSite("LyricsV2.kt", "LyricsV2", 3, null, false),
        UsageSite("MarkdownText.kt", "MarkdownText", 1, null, false),
        UsageSite("Preference.kt", "Preference", 6, null, false),
        UsageSite("RegionGroupsEditorDialog.kt", "RegionGroupsEditorDialog", 1, null, false),
        UsageSite("ReleaseNotesCard.kt", "ReleaseNotesCard", 1, null, false),
        UsageSite("TagChip.kt", "TagChip", 1, null, false),
        UsageSite("TagsManagementDialog.kt", "TagsManagementDialog", 1, null, false),
        UsageSite("ThumbnailCornerRadiusSelector.kt", "ThumbnailCornerRadiusSelector", 6, null, false),
        UsageSite("AddToPlaylistDialog.kt", "AddToPlaylistDialog", 2, null, false),
        UsageSite("LoadingScreen.kt", "LoadingScreen", 1, null, false),
        UsageSite("LyricsMenu.kt", "LyricsMenu", 1, null, false)
    )),
    "labelStyle" to UsageInfo(UsageState.USED, 33, listOf(
        UsageSite("DebugActivity.kt", "DebugActivity", 2, null, false),
        UsageSite("MainActivity.kt", "MainActivity", 1, null, false),
        UsageSite("AddReviewDialog.kt", "AddReviewDialog", 3, null, false),
        UsageSite("ArmoryDialogDefaults.kt", "ArmoryDialogDefaults", 1, null, false),
        UsageSite("CollectionInspectDialog.kt", "CollectionInspectDialog", 1, null, false),
        UsageSite("Dialog.kt", "Dialog", 1, null, false),
        UsageSite("GridMenu.kt", "GridMenu", 3, null, false),
        UsageSite("Items.kt", "Items", 3, null, false),
        UsageSite("LyricsShareCarouselSheet.kt", "LyricsShareCarouselSheet", 5, null, false),
        UsageSite("LyricsV2.kt", "LyricsV2", 2, null, false),
        UsageSite("Material3SettingsGroup.kt", "Material3SettingsGroup", 1, null, false),
        UsageSite("NavigationTile.kt", "NavigationTile", 1, null, false),
        UsageSite("NewMenuComponents.kt", "NewMenuComponents", 1, null, false),
        UsageSite("Preference.kt", "Preference", 1, null, false),
        UsageSite("SortHeader.kt", "SortHeader", 1, null, false),
        UsageSite("TagsManagementDialog.kt", "TagsManagementDialog", 1, null, false),
        UsageSite("ThumbnailCornerRadiusSelector.kt", "ThumbnailCornerRadiusSelector", 2, null, false),
        UsageSite("AddToPlaylistDialogOnline.kt", "AddToPlaylistDialogOnline", 1, null, false),
        UsageSite("LyricsMenu.kt", "LyricsMenu", 1, null, false)
    )),
    "captionStyle" to UsageInfo(UsageState.USED, 16, listOf(
        UsageSite("DebugActivity.kt", "DebugActivity", 1, null, false),
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 1, null, false),
        UsageSite("Dialog.kt", "Dialog", 1, null, false),
        UsageSite("DownloadProgressPopup.kt", "DownloadProgressPopup", 2, null, false),
        UsageSite("Items.kt", "Items", 1, null, false),
        UsageSite("LyricsShareCarouselSheet.kt", "LyricsShareCarouselSheet", 1, null, false),
        UsageSite("NavigationTitle.kt", "NavigationTitle", 1, null, false),
        UsageSite("Preference.kt", "Preference", 2, null, false),
        UsageSite("RegionGroupsEditorDialog.kt", "RegionGroupsEditorDialog", 1, null, false),
        UsageSite("TagsManagementDialog.kt", "TagsManagementDialog", 1, null, false),
        UsageSite("ThumbnailCornerRadiusSelector.kt", "ThumbnailCornerRadiusSelector", 2, null, false),
        UsageSite("AddToPlaylistDialog.kt", "AddToPlaylistDialog", 1, null, false),
        UsageSite("AddToPlaylistDialogOnline.kt", "AddToPlaylistDialogOnline", 1, null, false)
    )),

    // Cristal
    "FrostedDark" to UsageInfo(UsageState.USED, 5, listOf(
        UsageSite("Lyrics.kt", "Lyrics", 1, null, false),
        UsageSite("LyricsCardConfig.kt", "LyricsCardConfig", 1, null, false),
        UsageSite("LyricsImageCard.kt", "LyricsImageCard", 1, null, false),
        UsageSite("LyricsV2.kt", "LyricsV2", 1, null, false),
        UsageSite("ComposeToImage.kt", "ComposeToImage", 1, null, false)
    )),
    "FrostedLight" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "FrostedLight → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "ClearGlass" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "ClearGlass → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "UltraClear" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "UltraClear → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "SmokyGlass" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "SmokyGlass → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "GoldenGlass" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "GoldenGlass → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "MidnightGlass" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "MidnightGlass → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "EmeraldGlass" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "EmeraldGlass → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "SunsetGlass" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "SunsetGlass → LyricsGlassStyle.AllStyles → LyricsShareCarouselSheet / LyricsV2"),
    "LyricsGlassStyle.Default" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "LyricsGlassStyle.AllStyles" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("LyricsShareCarouselSheet.kt", "LyricsShareCarouselSheet", 1, null, false),
        UsageSite("LyricsV2.kt", "LyricsV2", 1, null, false)
    )),
    "LyricsGlassStyle.fromPalette" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("LyricsV2.kt", "LyricsV2", 1, null, false)
    )),

    // Componentes
    "ArmoryTopBar (String)" to UsageInfo(UsageState.USED, 21, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryHeader", 1, null, false),
        UsageSite("AccountScreen.kt", "AccountScreen", 1, "account", false),
        UsageSite("BrowseScreen.kt", "BrowseScreen", 1, "browse/{browseId}", true),
        UsageSite("ChartsScreen.kt", "ChartsScreen", 1, "charts_screen", false),
        UsageSite("DownloadedOriginScreen.kt", "DownloadedOriginScreen", 1, "downloaded_origin/{type}/{originId}", true),
        UsageSite("HistoryScreen.kt", "HistoryScreen", 1, "history", false),
        UsageSite("NewReleaseScreen.kt", "NewReleaseScreen", 1, "new_release", false),
        UsageSite("SimilarArtistsScreen.kt", "SimilarArtistsScreen", 1, "similar_artists/{index}", true),
        UsageSite("StatsScreen.kt", "StatsScreen", 1, "stats", false),
        UsageSite("YouTubeBrowseScreen.kt", "YouTubeBrowseScreen", 1, "youtube_browse/{browseId}?params={params}&title={title}", false),
        UsageSite("ArtistAlbumsScreen.kt", "ArtistAlbumsScreen", 1, "artist/{artistId}/albums", true),
        UsageSite("ArtistItemsScreen.kt", "ArtistItemsScreen", 1, "artist/{artistId}/items?browseId={browseId}&params={params}&title={title}", true),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 1, "artist/{artistId}", true),
        UsageSite("ArtistSongsScreen.kt", "ArtistSongsScreen", 1, "artist/{artistId}/songs", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 1, "top_playlist/{top}", true),
        UsageSite("IntegrationScreen.kt", "IntegrationScreen", 1, "settings/integration", false),
        UsageSite("SettingsScreen.kt", "SettingsScreen", 1, "settings", false),
        UsageSite("StorageSettings.kt", "StorageSettings", 1, "settings/storage", false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    )),
    "ArmoryTopBar (@Composable)" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("MusicTogetherScreen.kt", "MusicTogetherScreen", 1, "settings/music_together", false)
    )),
    "ArmoryButton (icon)" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("ArtistScreen.kt", "ArtistScreen", 1, "artist/{artistId}", true)
    )),
    "ArmoryButton (painter)" to UsageInfo(UsageState.UNUSED, 0, emptyList()),
    "ArmoryIcon (ImageVector)" to UsageInfo(UsageState.USED, 10, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryCard", 3, null, false),
        UsageSite("NewReleaseScreen.kt", "NewReleaseScreen", 2, "new_release", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 4, "artist/{artistId}", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 1, "top_playlist/{top}", true)
    )),
    "ArmoryIcon (Painter)" to UsageInfo(UsageState.INDIRECT, 0, emptyList(), "ArmoryIcon (Painter) → ArmoryIconButton (Painter) → ArmoryComponents.kt (MiniPlayer)"),
    "ArmoryIconButton (ImageVector)" to UsageInfo(UsageState.USED, 32, listOf(
        UsageSite("AlbumScreen.kt", "AlbumScreen", 3, "album/{albumId}", true),
        UsageSite("HistoryScreen.kt", "HistoryScreen", 5, "history", false),
        UsageSite("StatsScreen.kt", "StatsScreen", 1, "stats", false),
        UsageSite("YearInMusicScreen.kt", "YearInMusicScreen", 1, "year_in_music", false),
        UsageSite("YouTubeBrowseScreen.kt", "YouTubeBrowseScreen", 1, "youtube_browse/{browseId}?params={params}&title={title}", false),
        UsageSite("ArtistItemsScreen.kt", "ArtistItemsScreen", 3, "artist/{artistId}/items?browseId={browseId}&params={params}&title={title}", true),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 1, "artist/{artistId}", true),
        UsageSite("ArtistSongsScreen.kt", "ArtistSongsScreen", 1, "artist/{artistId}/songs", true),
        UsageSite("AutoPlaylistScreen.kt", "AutoPlaylistScreen", 3, "auto_playlist/{playlist}", true),
        UsageSite("CachePlaylistScreen.kt", "CachePlaylistScreen", 3, "cache_playlist/{playlist}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 3, "local_playlist/{playlistId}", true),
        UsageSite("OnlinePlaylistScreen.kt", "OnlinePlaylistScreen", 3, "online_playlist/{playlistId}", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 3, "top_playlist/{top}", true),
        UsageSite("SettingsScreen.kt", "SettingsScreen", 1, "settings", false)
    )),
    "ArmoryIconButton (Painter)" to UsageInfo(UsageState.USED, 2, listOf(
        UsageSite("ArmoryComponents.kt", "MiniPlayer", 2, null, false)
    )),
    "SectionHeader" to UsageInfo(UsageState.USED, 9, listOf(
        UsageSite("AlbumScreen.kt", "AlbumScreen", 1, "album/{albumId}", true),
        UsageSite("ChartsScreen.kt", "ChartsScreen", 1, "charts_screen", false),
        UsageSite("HistoryScreen.kt", "HistoryScreen", 2, "history", false),
        UsageSite("NewReleaseScreen.kt", "NewReleaseScreen", 1, "new_release", false),
        UsageSite("YouTubeBrowseScreen.kt", "YouTubeBrowseScreen", 1, "youtube_browse/{browseId}?params={params}&title={title}", false),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 3, "artist/{artistId}", true)
    )),
    "PlayerSliderColors" to UsageInfo(UsageState.USED, 9, listOf(
        UsageSite("BigSeekBar.kt", "BigSeekBar", 2, null, false),
        UsageSite("PlayerComponents.kt", "PlayerComponents", 7, null, false)
    )),
    "DynamicPlayerBackground" to UsageInfo(UsageState.UNUSED, 0, emptyList()),

    // Modelos (eliminados)


    // Parámetros
    "overImage" to UsageInfo(UsageState.USED, 21, listOf(
        UsageSite("AlbumScreen.kt", "AlbumScreen", 3, "album/{albumId}", true),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 2, "artist/{artistId}", true),
        UsageSite("AutoPlaylistScreen.kt", "AutoPlaylistScreen", 3, "auto_playlist/{playlist}", true),
        UsageSite("CachePlaylistScreen.kt", "CachePlaylistScreen", 3, "cache_playlist/{playlist}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 3, "local_playlist/{playlistId}", true),
        UsageSite("OnlinePlaylistScreen.kt", "OnlinePlaylistScreen", 3, "online_playlist/{playlistId}", true),
        UsageSite("TopPlaylistScreen.kt", "TopPlaylistScreen", 4, "top_playlist/{top}", true)
    )),
    "opaque" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryHeader", 1, null, false)
    )),
    "centerTitle" to UsageInfo(UsageState.USED, 5, listOf(
        UsageSite("AlbumScreen.kt", "AlbumScreen", 1, "album/{albumId}", true),
        UsageSite("AutoPlaylistScreen.kt", "AutoPlaylistScreen", 1, "auto_playlist/{playlist}", true),
        UsageSite("CachePlaylistScreen.kt", "CachePlaylistScreen", 1, "cache_playlist/{playlist}", true),
        UsageSite("LocalPlaylistScreen.kt", "LocalPlaylistScreen", 1, "local_playlist/{playlistId}", true),
        UsageSite("OnlinePlaylistScreen.kt", "OnlinePlaylistScreen", 1, "online_playlist/{playlistId}", true)
    )),
    "containerAlpha" to UsageInfo(UsageState.USED, 1, listOf(
        UsageSite("ArmoryComponents.kt", "ArmoryHeader", 1, null, false)
    )),
    "scrollBehavior" to UsageInfo(UsageState.USED, 18, listOf(
        UsageSite("BrowseScreen.kt", "BrowseScreen", 2, "browse/{browseId}", true),
        UsageSite("NewReleaseScreen.kt", "NewReleaseScreen", 2, "new_release", false),
        UsageSite("ArtistAlbumsScreen.kt", "ArtistAlbumsScreen", 2, "artist/{artistId}/albums", true),
        UsageSite("ArtistItemsScreen.kt", "ArtistItemsScreen", 2, "artist/{artistId}/items?browseId={browseId}&params={params}&title={title}", true),
        UsageSite("ArtistScreen.kt", "ArtistScreen", 2, "artist/{artistId}", true),
        UsageSite("ArtistSongsScreen.kt", "ArtistSongsScreen", 2, "artist/{artistId}/songs", true),
        UsageSite("MusicTogetherScreen.kt", "MusicTogetherScreen", 2, "settings/music_together", false),
        UsageSite("SettingsScreen.kt", "SettingsScreen", 1, "settings", false),
        UsageSite("StorageSettings.kt", "StorageSettings", 2, "settings/storage", false),
        UsageSite("UpdateScreen.kt", "UpdateScreen", 1, "settings/update", false)
    ))
)

// TEMPORAL-TEST: Función de contador dinámico por sección
private fun sectionCounter(keys: List<String>): String {
    val unusedCount = keys.count { (usage[it]?.state ?: UsageState.UNUSED) == UsageState.UNUSED }
    return "$unusedCount sin uso de ${keys.size}"
}

// TEMPORAL-TEST
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleShowcaseScreen(
    navController: NavController,
) {
    var selectedSymbolForSheet by remember { mutableStateOf<Pair<String, UsageInfo>?>(null) }
    val sheetState = rememberModalBottomSheetState()

    Scaffold(
        topBar = {
            ArmoryTopBar(
                title = "Muestra de estilo ARMORY",
                onBack = navController::navigateUp,
            )
        },
        containerColor = ArmoryColors.AbsoluteBlack
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // TEMPORAL-TEST: Leyenda fija como primer item
            item {
                Spacer(modifier = Modifier.height(8.dp))
                ShowcaseLegendHeader()
            }

            item {
                ShowcaseSectionHeader("1. Tipografía (Baskerville y Jerarquía)", sectionCounter(typographyKeys))
                ShowcaseTypographySection(onSymbolClick = { selectedSymbolForSheet = it })
            }

            item {
                ShowcaseSectionHeader("2. Colores (ArmoryColors)", sectionCounter(colorsKeys))
                ShowcaseColorsSection(onSymbolClick = { selectedSymbolForSheet = it })
            }

            item {
                ShowcaseSectionHeader("3. Gradientes Metálicos (ArmoryGradients)", sectionCounter(gradientsKeys))
                ShowcaseGradientsSection(onSymbolClick = { selectedSymbolForSheet = it })
            }

            item {
                ShowcaseSectionHeader("4. Estilos de Cristal / Vidrio (LyricsGlassStyle)", sectionCounter(glassKeys))
                ShowcaseGlassSection(onSymbolClick = { selectedSymbolForSheet = it })
            }

            item {
                ShowcaseSectionHeader("5. Componentes Reutilizables", sectionCounter(componentsKeys))
                ShowcaseComponentsSection(onSymbolClick = { selectedSymbolForSheet = it })
            }

            item {
                ShowcaseSectionHeader("6. Resalte \"+ Nuevo\" de \"Lo nuevo de\"", sectionCounter(newReleaseKeys))
                ShowcaseNewReleaseSection()
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        // TEMPORAL-TEST: Sheet con detalles de sites, cadenas y opciones de Navegación / Recreación
        selectedSymbolForSheet?.let { (symbolName, info) ->
            ModalBottomSheet(
                onDismissRequest = { selectedSymbolForSheet = null },
                sheetState = sheetState,
                containerColor = ArmoryColors.SurfaceBlack,
                contentColor = ArmoryColors.TextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = symbolName,
                            fontFamily = GlobalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ArmoryColors.Gold2
                        )
                        UsageBadge(state = info.state, count = info.externalCount)
                    }

                    if (info.chain != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceElevated),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.Gold2),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Cadena de Consumo Transitivo:", fontFamily = GlobalFont, fontSize = 11.sp, color = ArmoryColors.Gold1, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(info.chain, fontFamily = GlobalFont, fontSize = 12.sp, color = ArmoryColors.TextPrimary)
                            }
                        }
                    }

                    Text(
                        text = "Usos externos totales: ${info.externalCount} en ${info.sites.size} archivo(s)",
                        fontFamily = GlobalFont,
                        fontSize = 13.sp,
                        color = ArmoryColors.TextSecondary
                    )

                    val firstNavigableSite = info.sites.firstOrNull { it.route != null && !it.requiresArgs && it.route != "style_showcase" }
                    val firstNonNavigableSite = info.sites.firstOrNull()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        info.sites.forEach { site ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceElevated),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${site.file} → ${site.composable}",
                                        fontFamily = GlobalFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = ArmoryColors.TextGold
                                    )
                                    Text(
                                        text = "Usos: ${site.uses} | Ruta: ${site.route ?: "—"}",
                                        fontFamily = GlobalFont,
                                        fontSize = 11.sp,
                                        color = ArmoryColors.TextMuted
                                    )

                                    if (site == firstNavigableSite && site.route != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                selectedSymbolForSheet = null
                                                navController.navigate(site.route)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ArmoryColors.Gold2),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = ArmoryColors.AbsoluteBlack, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Abrir pantalla (${site.route})", color = ArmoryColors.AbsoluteBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TEMPORAL-TEST: Botón Recrear solo si no hay pantalla abrible
                    if (firstNavigableSite == null && firstNonNavigableSite != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceElevated),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.Gold1),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Recreación en miniatura (Site: ${firstNonNavigableSite.file}):", fontFamily = GlobalFont, fontSize = 12.sp, color = ArmoryColors.Gold1, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                RenderMiniSymbol(symbolName)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

// TEMPORAL-TEST: Mini renderizador sin dependencias de ViewModels/Red/Room
@Composable
private fun RenderMiniSymbol(symbolName: String) {
    when (symbolName) {
        "Gold1", "Gold2", "Gold3", "Gold4", "Gold5" -> {
            val color = when(symbolName) {
                "Gold1" -> ArmoryColors.Gold1
                "Gold2" -> ArmoryColors.Gold2
                "Gold3" -> ArmoryColors.Gold3
                "Gold4" -> ArmoryColors.Gold4
                else -> ArmoryColors.Gold5
            }
            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(color))
        }
        "MetallicGold", "MetallicCopper", "MetallicSilver" -> {
            val brush = when(symbolName) {
                "MetallicCopper" -> ArmoryGradients.MetallicCopper
                "MetallicSilver" -> ArmoryGradients.MetallicSilver
                else -> ArmoryGradients.MetallicGold
            }
            Box(modifier = Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(6.dp)).background(brush))
        }
        "ArmoryIconButton (Painter)" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArmoryIconButton(icon = Icons.Filled.PlayArrow, contentDescription = "Play", onClick = {})
            }
        }
        else -> {
            Text("No recreable: el símbolo requiere parámetros dinámicos de ejecución o contexto de ViewModel", fontFamily = GlobalFont, fontSize = 11.sp, color = ArmoryColors.TextMuted)
        }
    }
}

// TEMPORAL-TEST: Leyenda superior con resumen calculado
@Composable
private fun ShowcaseLegendHeader() {
    val usedCount = usage.values.count { it.state == UsageState.USED }
    val indirectCount = usage.values.count { it.state == UsageState.INDIRECT }
    val unusedCount = usage.values.count { it.state == UsageState.UNUSED }

    Card(
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.Gold2),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Resumen de Auditoría de Estilos ARMORY",
                fontFamily = GlobalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = ArmoryColors.Gold1
            )

            Text(
                text = "Usados $usedCount · Indirectos $indirectCount · Sin uso $unusedCount",
                fontFamily = GlobalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = ArmoryColors.TextPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UsageBadge(UsageState.USED, count = 1)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("USED", fontSize = 11.sp, color = ArmoryColors.TextSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UsageBadge(UsageState.INDIRECT, count = 0)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("INDIRECT", fontSize = 11.sp, color = ArmoryColors.TextSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UsageBadge(UsageState.UNUSED, count = 0)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("UNUSED", fontSize = 11.sp, color = ArmoryColors.TextSecondary)
                }
            }
        }
    }
}

// TEMPORAL-TEST: Indicador visual de estado de uso
@Composable
private fun UsageBadge(state: UsageState, count: Int, onClick: (() -> Unit)? = null) {
    val (bgColor, label) = when (state) {
        UsageState.USED -> Pair(ArmoryColors.SuccessGreen, "$count")
        UsageState.INDIRECT -> Pair(ArmoryColors.Gold2, "→")
        UsageState.UNUSED -> Pair(ArmoryColors.Rust2, "X")
    }

    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(bgColor)
            .then(if (onClick != null && (state == UsageState.USED || state == UsageState.INDIRECT)) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = ArmoryColors.AbsoluteBlack
        )
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseSectionHeader(title: String, counter: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = GlobalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MainHeadingColor,
            )
            Text(
                text = counter,
                fontFamily = GlobalFont,
                fontSize = 11.sp,
                color = ArmoryColors.Rust1,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseUsageLabel(text: String) {
    Text(
        text = "Se usa en: $text",
        fontFamily = GlobalFont,
        fontSize = 12.sp,
        color = ArmoryColors.TextMuted,
        modifier = Modifier.padding(top = 4.dp)
    )
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseTypographySection(onSymbolClick: (Pair<String, UsageInfo>) -> Unit) {
    val items = listOf(
        "brandStyle" to ("brandStyle (40sp Bold - Brush HeaderGold)" to AppTypography.brandStyle),
        "displayStyle" to ("displayStyle (32sp Bold - Brush HeaderGold)" to AppTypography.displayStyle),
        "headlineStyle" to ("headlineStyle (24sp Bold - MainHeadingColor)" to AppTypography.headlineStyle),
        "sectionStyle" to ("sectionStyle (20sp Bold - SectionHeadingColor)" to AppTypography.sectionStyle),
        "titleStyle" to ("titleStyle (18sp Normal - TextPrimary #FFFFFF)" to AppTypography.titleStyle),
        "bodyStyle" to ("bodyStyle (14sp Normal - TextSecondary #B0B0B0)" to AppTypography.bodyStyle),
        "labelStyle" to ("labelStyle (14sp Bold - SubsectionAndMetadataColor #F2DDAF)" to AppTypography.labelStyle),
        "captionStyle" to ("captionStyle (12sp Normal - SubsectionAndMetadataColor #F2DDAF)" to AppTypography.captionStyle)
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items.forEach { (key, pair) ->
                val (label, style) = pair
                val info = usage[key] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = style, modifier = Modifier.weight(1f))
                    UsageBadge(state = info.state, count = info.externalCount, onClick = { onSymbolClick(key to info) })
                }
            }
            ShowcaseUsageLabel("Encabezados de marca, títulos de pantalla, secciones, canciones y subtítulos")
        }
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseColorsSection(onSymbolClick: (Pair<String, UsageInfo>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ColorGroupCard("Superficies y Fondos", listOf(
            "AbsoluteBlack" to ArmoryColors.AbsoluteBlack,
            "Background" to ArmoryColors.Background,
            "SurfaceBlack" to ArmoryColors.SurfaceBlack,
            "SurfaceElevated" to ArmoryColors.SurfaceElevated,
            "SurfaceBorder" to ArmoryColors.SurfaceBorder,
            "SurfaceBorderMuted" to ArmoryColors.SurfaceBorderMuted,
        ), onSymbolClick)

        ColorGroupCard("Paleta Dorada (Gold)", listOf(
            "Gold0" to ArmoryColors.Gold0,
            "Gold1" to ArmoryColors.Gold1,
            "Gold2" to ArmoryColors.Gold2,
            "Gold3" to ArmoryColors.Gold3,
            "Gold4" to ArmoryColors.Gold4,
            "Gold5" to ArmoryColors.Gold5,
        ), onSymbolClick)

        ColorGroupCard("Paleta Plateada (Silver)", listOf(
            "Silver1" to ArmoryColors.Silver1,
            "Silver2" to ArmoryColors.Silver2,
            "Silver3" to ArmoryColors.Silver3,
            "Silver4" to ArmoryColors.Silver4,
            "Silver5" to ArmoryColors.Silver5,
        ), onSymbolClick)

        ColorGroupCard("Paleta Cobre (Copper)", listOf(
            "Copper1" to ArmoryColors.Copper1,
            "Copper2" to ArmoryColors.Copper2,
            "Copper3" to ArmoryColors.Copper3,
            "Copper4" to ArmoryColors.Copper4,
            "Copper5" to ArmoryColors.Copper5,
        ), onSymbolClick)

        ColorGroupCard("Paleta Óxido (Rust)", listOf(
            "Rust1" to ArmoryColors.Rust1,
            "Rust2" to ArmoryColors.Rust2,
            "Rust3" to ArmoryColors.Rust3,
            "Rust4" to ArmoryColors.Rust4,
            "Rust5" to ArmoryColors.Rust5,
        ), onSymbolClick)

        ColorGroupCard("Paleta Diamante (Diamond)", listOf(
            "Diamond1" to ArmoryColors.Diamond1,
            "Diamond2" to ArmoryColors.Diamond2,
            "Diamond3" to ArmoryColors.Diamond3,
            "Diamond4" to ArmoryColors.Diamond4,
            "Diamond5" to ArmoryColors.Diamond5,
        ), onSymbolClick)

        ColorGroupCard("Texto y Estado", listOf(
            "TextPrimary" to ArmoryColors.TextPrimary,
            "TextSecondary" to ArmoryColors.TextSecondary,
            "TextMuted" to ArmoryColors.TextMuted,
            "TextGold" to ArmoryColors.TextGold,
            "SuccessGreen" to ArmoryColors.SuccessGreen,
            "PlayerScrim" to ArmoryColors.PlayerScrim,
        ), onSymbolClick)

        ShowcaseUsageLabel("Fondos de la aplicación, contenedores, divisores, bordes de botones y estado activo")
    }
}

// TEMPORAL-TEST
@Composable
private fun ColorGroupCard(
    groupName: String,
    colors: List<Pair<String, Color>>,
    onSymbolClick: (Pair<String, UsageInfo>) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = groupName,
                fontFamily = GlobalFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = ArmoryColors.Gold1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colors.forEach { (name, color) ->
                    val info = usage[name] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
                    val isUnused = info.state == UsageState.UNUSED
                    val isIndirect = info.state == UsageState.INDIRECT

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .then(if (isUnused) Modifier.alpha(0.3f) else Modifier)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(color)
                                .border(
                                    width = 1.dp,
                                    color = when {
                                        isUnused -> ArmoryColors.Rust2
                                        isIndirect -> ArmoryColors.Gold2
                                        else -> Color.White.copy(alpha = 0.2f)
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = name,
                            fontFamily = GlobalFont,
                            fontSize = 9.sp,
                            color = ArmoryColors.TextSecondary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        UsageBadge(state = info.state, count = info.externalCount, onClick = { onSymbolClick(name to info) })
                    }
                }
            }
        }
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseGradientsSection(onSymbolClick: (Pair<String, UsageInfo>) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val gradients = listOf(
                "MetallicGold" to ArmoryGradients.MetallicGold,
                "MetallicSilverHeader" to ArmoryGradients.MetallicSilverHeader,
                "HeaderGold" to ArmoryGradients.HeaderGold,
                "MetallicCopper" to ArmoryGradients.MetallicCopper,
                "MetallicSilver" to ArmoryGradients.MetallicSilver,
                "GoldCopperGradient" to ArmoryGradients.GoldCopperGradient,
                "GoldSilverGradient" to ArmoryGradients.GoldSilverGradient,
                "GoldRustGradient" to ArmoryGradients.GoldRustGradient,
                "GoldDiamondGradient" to ArmoryGradients.GoldDiamondGradient,
                "GlassGoldBackground" to ArmoryGradients.GlassGoldBackground,
                "ObsidianGradient" to ArmoryGradients.ObsidianGradient,
                "CardOverlay" to ArmoryGradients.CardOverlay,
                "JetBlack" to ArmoryGradients.JetBlack
            )

            gradients.forEach { (name, brush) ->
                GradientBar(name, brush, onSymbolClick)
            }
            ShowcaseUsageLabel("Botones de control del reproductor, tarjetas de género/mood, encabezados, fondos de pantalla")
        }
    }
}

// TEMPORAL-TEST
@Composable
private fun GradientBar(
    name: String,
    brush: androidx.compose.ui.graphics.Brush,
    onSymbolClick: (Pair<String, UsageInfo>) -> Unit
) {
    val info = usage[name] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
    val isUnused = info.state == UsageState.UNUSED
    val isIndirect = info.state == UsageState.INDIRECT

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            fontFamily = GlobalFont,
            fontSize = 12.sp,
            color = ArmoryColors.TextPrimary,
            modifier = Modifier.weight(1.2f)
        )
        Box(
            modifier = Modifier
                .height(24.dp)
                .weight(2f)
                .clip(RoundedCornerShape(6.dp))
                .then(if (isUnused) Modifier.alpha(0.3f) else Modifier)
                .background(brush)
                .border(
                    width = 1.dp,
                    color = when {
                        isUnused -> ArmoryColors.Rust2
                        isIndirect -> ArmoryColors.Gold2
                        else -> Color.White.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(6.dp)
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        UsageBadge(state = info.state, count = info.externalCount, onClick = { onSymbolClick(name to info) })
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseGlassSection(onSymbolClick: (Pair<String, UsageInfo>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LyricsGlassStyle.AllStyles.forEach { glassStyle ->
            val key = glassKey(glassStyle.name)
            val info = usage[key] ?: UsageInfo(UsageState.INDIRECT, 0, emptyList())
            val isUnused = info.state == UsageState.UNUSED

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isUnused) Modifier.alpha(0.3f) else Modifier)
                    .clip(RoundedCornerShape(16.dp))
                    .background(glassStyle.glassTint)
                    .border(1.dp, glassStyle.surfaceTint.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = glassStyle.name,
                            fontFamily = GlobalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = glassStyle.textColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ejemplo de texto con secondaryTextColor en estilo cristalino",
                            fontFamily = GlobalFont,
                            fontSize = 13.sp,
                            color = glassStyle.secondaryTextColor
                        )
                    }
                    UsageBadge(state = info.state, count = info.externalCount, onClick = { onSymbolClick(key to info) })
                }
            }
        }
        ShowcaseUsageLabel("Tarjetas compartibles de letras de canciones (Lyrics Cards)")
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseComponentsSection(onSymbolClick: (Pair<String, UsageInfo>) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val buttonIconInfo = usage["ArmoryButton (icon)"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            val buttonPainterInfo = usage["ArmoryButton (painter)"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ArmoryButton (Aleaciones):", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    UsageBadge(state = buttonIconInfo.state, count = buttonIconInfo.externalCount, onClick = { onSymbolClick("ArmoryButton (icon)" to buttonIconInfo) })
                    UsageBadge(state = buttonPainterInfo.state, count = buttonPainterInfo.externalCount, onClick = { onSymbolClick("ArmoryButton (painter)" to buttonPainterInfo) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArmoryButton("MetallicGold", onClick = {}, brush = ArmoryGradients.MetallicGold, icon = Icons.Filled.PlayArrow)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArmoryButton("MetallicSilver", onClick = {}, brush = ArmoryGradients.MetallicSilver)
                ArmoryButton("MetallicCopper", onClick = {}, brush = ArmoryGradients.MetallicCopper)
            }

            val iconVecInfo = usage["ArmoryIcon (ImageVector)"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            val iconPtrInfo = usage["ArmoryIcon (Painter)"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ArmoryIcon (Activo e Inactivo):", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    UsageBadge(state = iconVecInfo.state, count = iconVecInfo.externalCount, onClick = { onSymbolClick("ArmoryIcon (ImageVector)" to iconVecInfo) })
                    UsageBadge(state = iconPtrInfo.state, count = iconPtrInfo.externalCount, onClick = { onSymbolClick("ArmoryIcon (Painter)" to iconPtrInfo) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                ArmoryIcon(icon = Icons.Filled.Star, contentDescription = "Activo", active = true)
                Text("Activo", fontFamily = GlobalFont, fontSize = 12.sp, color = ArmoryColors.TextPrimary)
                Spacer(modifier = Modifier.width(16.dp))
                ArmoryIcon(icon = Icons.Filled.Star, contentDescription = "Inactivo", active = false)
                Text("Inactivo", fontFamily = GlobalFont, fontSize = 12.sp, color = ArmoryColors.TextMuted)
            }

            val iconBtnVecInfo = usage["ArmoryIconButton (ImageVector)"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            val iconBtnPtrInfo = usage["ArmoryIconButton (Painter)"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ArmoryIconButton (Normal y overImage):", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    UsageBadge(state = iconBtnVecInfo.state, count = iconBtnVecInfo.externalCount, onClick = { onSymbolClick("ArmoryIconButton (ImageVector)" to iconBtnVecInfo) })
                    UsageBadge(state = iconBtnPtrInfo.state, count = iconBtnPtrInfo.externalCount, onClick = { onSymbolClick("ArmoryIconButton (Painter)" to iconBtnPtrInfo) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ArmoryIconButton(icon = Icons.Filled.Favorite, contentDescription = "Normal", onClick = {})
                ArmoryIconButton(icon = Icons.Filled.Favorite, contentDescription = "OverImage", overImage = true, onClick = {})
            }

            val secHeaderInfo = usage["SectionHeader"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SectionHeader:", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
                UsageBadge(state = secHeaderInfo.state, count = secHeaderInfo.externalCount, onClick = { onSymbolClick("SectionHeader" to secHeaderInfo) })
            }
            SectionHeader(text = "Sección Simple")
            SectionHeader(text = "Sección Interactiva", subtitle = "Subtítulo descriptivo", onClick = {})

            val sliderInfo = usage["PlayerSliderColors"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PlayerSliderColors en Slider:", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
                UsageBadge(state = sliderInfo.state, count = sliderInfo.externalCount, onClick = { onSymbolClick("PlayerSliderColors" to sliderInfo) })
            }
            var sliderValue by remember { mutableFloatStateOf(0.6f) }
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                colors = PlayerSliderColors.getSliderColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val dynBgInfo = usage["DynamicPlayerBackground"] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("DynamicPlayerBackground (Muestra de Tono Dinámico):", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
                UsageBadge(state = dynBgInfo.state, count = dynBgInfo.externalCount, onClick = { onSymbolClick("DynamicPlayerBackground" to dynBgInfo) })
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (dynBgInfo.state == UsageState.UNUSED) Modifier.alpha(0.3f) else Modifier)
            ) {
                DynamicPlayerBackground(dominantColor = ArmoryColors.Gold3) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Fondo Dinámico de Reproductor",
                            fontFamily = GlobalFont,
                            fontWeight = FontWeight.Bold,
                            color = ArmoryColors.TextPrimary
                        )
                    }
                }
            }

            // TEMPORAL-TEST: Badges para parámetros de componentes
            Text("Parámetros de Componentes:", fontFamily = GlobalFont, fontSize = 14.sp, color = ArmoryColors.Gold1)
            val params = listOf("overImage", "opaque", "centerTitle", "containerAlpha", "scrollBehavior")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                params.forEach { param ->
                    val paramInfo = usage[param] ?: UsageInfo(UsageState.UNUSED, 0, emptyList())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(param, fontSize = 11.sp, color = ArmoryColors.TextSecondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        UsageBadge(state = paramInfo.state, count = paramInfo.externalCount, onClick = { onSymbolClick(param to paramInfo) })
                    }
                }
            }

            ShowcaseUsageLabel("Barras de título superiores, botones de navegación, controles de reproducción, headers de secciones")
        }
    }
}

// TEMPORAL-TEST
@Composable
private fun ShowcaseNewReleaseSection() {
    Card(
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .border(
                        width = 2.dp,
                        brush = ArmoryGradients.MetallicGold,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ArmoryColors.SurfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tarjeta de Álbum",
                        fontFamily = GlobalFont,
                        fontSize = 12.sp,
                        color = ArmoryColors.TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(
                            brush = ArmoryGradients.MetallicGold,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "+ Nuevo",
                        color = ArmoryColors.AbsoluteBlack,
                        fontFamily = GlobalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
            ShowcaseUsageLabel("Tarjetas de lanzamientos de este mes en la sección 'Lo nuevo de...' del Inicio")
        }
    }
}


