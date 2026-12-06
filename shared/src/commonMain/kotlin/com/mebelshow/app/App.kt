package com.mebelshow.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mebelshow.app.main.MainScreen
import com.mebelshow.app.main.MainTab
import com.mebelshow.app.navigation.MainRoute
import com.mebelshow.app.navigation.ProductRoute
import com.mebelshow.app.navigation.SearchRoute
import com.mebelshow.app.navigation.StoreRoute
import com.mebelshow.core.design.components.LocalIsOnline
import com.mebelshow.core.design.components.OfflineBanner
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.domain.Connectivity
import com.mebelshow.core.domain.SiteLink
import com.mebelshow.core.domain.parseSiteLink
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.platformActions
import com.mebelshow.feature.assistant.presentation.AssistantScreen
import com.mebelshow.feature.catalog.presentation.CatalogFilter
import com.mebelshow.feature.catalog.presentation.city.CitySheet
import com.mebelshow.feature.catalog.presentation.city.CityViewModel
import com.mebelshow.feature.catalog.presentation.home.HomeScreen
import com.mebelshow.feature.catalog.presentation.products.CatalogScreen
import com.mebelshow.feature.favorites.presentation.FavoriteMarksViewModel
import com.mebelshow.feature.favorites.presentation.FavoritesScreen
import com.mebelshow.feature.product.presentation.details.ProductScreen
import com.mebelshow.feature.search.presentation.SearchScreen
import com.mebelshow.feature.store.presentation.details.StoreScreen
import com.mebelshow.feature.store.presentation.list.StoresScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Общий корень приложения для всех платформ. До него должен быть вызван initKoin.
 * Тема пока всегда как в телефоне; выбирать её вручную будут в профиле.
 */
@Composable
fun App() {
    val isOnline by koinInject<Connectivity>().isOnline.collectAsStateWithLifecycle()

    AppTheme {
        CompositionLocalProvider(LocalIsOnline provides isOnline) {
            Box(Modifier.fillMaxSize()) {
                Navigation(rememberNavController())
                AnimatedVisibility(
                    visible = !isOnline,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it },
                    // Над нижней панелью вкладок, чтобы не закрывать её.
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = OfflineBannerOffset),
                ) {
                    OfflineBanner()
                }
            }
        }
    }
}

private val OfflineBannerOffset = 96.dp

/** Экраны друг о друге не знают: куда ведёт нажатие, решается здесь. */
@Composable
private fun Navigation(
    navController: NavHostController,
    marksViewModel: FavoriteMarksViewModel = koinViewModel(),
    catalogFilter: CatalogFilter = koinInject(),
    cityViewModel: CityViewModel = koinViewModel(),
    incomingLinks: IncomingLinks = koinInject(),
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Home) }
    val platform = platformActions()
    val openLink: (SiteLink) -> Unit = { link ->
        when (link) {
            SiteLink.Home -> selectedTab = MainTab.Home
            is SiteLink.Catalog -> {
                catalogFilter.show(categories = setOfNotNull(link.category), onlyDiscounted = link.onlyDiscounted)
                // Город из ссылки становится выбранным: так его видно и в других разделах.
                link.city?.let(cityViewModel::choose)
                selectedTab = MainTab.Catalog
            }
            is SiteLink.Search -> navController.navigate(SearchRoute(link.query))
            SiteLink.Stores -> selectedTab = MainTab.Stores
            SiteLink.Favorites -> selectedTab = MainTab.Favorites
            is SiteLink.Product -> navController.navigate(ProductRoute(link.slug))
            is SiteLink.Store -> navController.navigate(StoreRoute(link.slug))
            is SiteLink.External -> platform.open(link.url)
        }
    }
    val favoriteSlugs by marksViewModel.slugs.collectAsStateWithLifecycle()
    val favorites = remember(favoriteSlugs) {
        FavoriteMarks(favoriteSlugs) { product, isFavorite -> marksViewModel.setFavorite(product.slug, isFavorite) }
    }

    NavHost(
        navController = navController,
        startDestination = MainRoute,
        // Новая страница въезжает справа, как в Android и iOS.
        enterTransition = { slideInHorizontally { it } },
        exitTransition = { slideOutHorizontally { -it / 4 } },
        popEnterTransition = { slideInHorizontally { -it / 4 } },
        popExitTransition = { slideOutHorizontally { it } },
    ) {
        composable<MainRoute> { entry ->
            Main(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                favorites = favorites,
                onSearchClick = { entry.ifResumed { navController.navigate(SearchRoute()) } },
                onLinkClick = { link -> entry.ifResumed { openLink(link) } },
                onProductClick = { slug -> entry.ifResumed { navController.navigate(ProductRoute(slug)) } },
                onStoreClick = { slug -> entry.ifResumed { navController.navigate(StoreRoute(slug)) } },
            )
        }
        composable<ProductRoute> { entry ->
            ProductScreen(
                slug = entry.toRoute<ProductRoute>().slug,
                favorites = favorites,
                onBack = { entry.ifResumed { navController.popBackStack() } },
                onProductClick = { slug -> entry.ifResumed { navController.navigate(ProductRoute(slug)) } },
                onStoreClick = { slug -> entry.ifResumed { navController.navigate(StoreRoute(slug)) } },
            )
        }
        composable<StoreRoute> { entry ->
            StoreScreen(
                slug = entry.toRoute<StoreRoute>().slug,
                favorites = favorites,
                onBack = { entry.ifResumed { navController.popBackStack() } },
                onProductClick = { slug -> entry.ifResumed { navController.navigate(ProductRoute(slug)) } },
            )
        }
        composable<SearchRoute> { entry ->
            SearchScreen(
                initialQuery = entry.toRoute<SearchRoute>().query,
                favorites = favorites,
                onBack = { entry.ifResumed { navController.popBackStack() } },
                onProductClick = { slug -> entry.ifResumed { navController.navigate(ProductRoute(slug)) } },
                onCategoryClick = { slug ->
                    entry.ifResumed {
                        catalogFilter.show(categories = setOf(slug))
                        selectedTab = MainTab.Catalog
                        navController.popBackStack(MainRoute, inclusive = false)
                    }
                },
                onPhotoMatch = { match ->
                    // Ответ приходит через несколько секунд, нажатий тут нет — проверка ifResumed не нужна.
                    catalogFilter.show(categories = match.categories, color = match.color)
                    selectedTab = MainTab.Catalog
                    navController.popBackStack(MainRoute, inclusive = false)
                },
            )
        }
    }

    // После NavHost: к этому моменту у навигации уже есть экраны, куда переходить.
    val incoming by incomingLinks.next.collectAsStateWithLifecycle()
    LaunchedEffect(incoming) {
        val url = incoming ?: return@LaunchedEffect
        incomingLinks.handled(url)
        when (val link = parseSiteLink(url)) {
            // Страница открывается поверх того, что уже открыто, — «Назад» вернёт туда.
            is SiteLink.Product, is SiteLink.Store, is SiteLink.Search -> openLink(link)
            // В браузер не отправляем: система вернула бы ссылку сюда же. Просто показываем разделы.
            is SiteLink.External -> navController.popBackStack(MainRoute, inclusive = false)
            else -> {
                navController.popBackStack(MainRoute, inclusive = false)
                openLink(link)
            }
        }
    }
}

/**
 * Нажатие, пока экран уезжает, уже ничего не значит. Без этой проверки двойное
 * «Назад» закрыло бы и разделы, оставив пустой экран, а двойное нажатие на
 * карточку открыло бы товар дважды.
 */
private inline fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) {
        action()
    }
}

/** Разделы с нижней панелью и общий для них выбор города. */
@Composable
private fun Main(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    favorites: FavoriteMarks,
    onSearchClick: () -> Unit,
    onLinkClick: (SiteLink) -> Unit,
    onProductClick: (String) -> Unit,
    onStoreClick: (String) -> Unit,
    cityViewModel: CityViewModel = koinViewModel(),
) {
    val city by cityViewModel.state.collectAsStateWithLifecycle()
    var isChoosingCity by rememberSaveable { mutableStateOf(false) }

    val chooseCity = { isChoosingCity = true }

    MainScreen(
        selected = selectedTab,
        onSelect = onSelectTab,
        cityName = city.selectedName,
        onSearchClick = onSearchClick,
        onCityClick = chooseCity,
        home = { padding, gridState ->
            HomeScreen(
                cityName = city.selectedName,
                contentPadding = padding,
                gridState = gridState,
                onProductClick = onProductClick,
                onCityClick = chooseCity,
                onOpenCatalog = { onSelectTab(MainTab.Catalog) },
                favorites = favorites,
            )
        },
        catalog = { padding, gridState ->
            CatalogScreen(
                cityName = city.selectedName,
                contentPadding = padding,
                gridState = gridState,
                onProductClick = onProductClick,
                onCityClick = chooseCity,
                favorites = favorites,
            )
        },
        assistant = { padding -> AssistantScreen(padding, onLinkClick) },
        stores = { padding, gridState ->
            StoresScreen(
                cityName = city.selectedName,
                contentPadding = padding,
                gridState = gridState,
                onStoreClick = onStoreClick,
                onCityClick = chooseCity,
            )
        },
        favorites = { padding, gridState ->
            FavoritesScreen(
                contentPadding = padding,
                gridState = gridState,
                favorites = favorites,
                onProductClick = onProductClick,
                onOpenCatalog = { onSelectTab(MainTab.Catalog) },
            )
        },
    )

    if (isChoosingCity) {
        CitySheet(city, cityViewModel, onDismiss = { isChoosingCity = false })
    }
}
