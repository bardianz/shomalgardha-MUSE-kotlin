package ir.shomalgardha.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.shomalgardha.android.data.api.ApiClient
import ir.shomalgardha.android.data.model.VenueKind
import ir.shomalgardha.android.data.repository.ContentRepository
import ir.shomalgardha.android.data.repository.PostRepository
import ir.shomalgardha.android.ui.screens.ArticleDetailScreen
import ir.shomalgardha.android.ui.screens.ArticleListScreen
import ir.shomalgardha.android.ui.screens.CitiesScreen
import ir.shomalgardha.android.ui.screens.CityDetailScreen
import ir.shomalgardha.android.ui.screens.HomeScreen
import ir.shomalgardha.android.ui.screens.NearbyCafesScreen
import ir.shomalgardha.android.ui.screens.VenueDetailScreen
import ir.shomalgardha.android.ui.screens.VenueListScreen
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.Forest900
import ir.shomalgardha.android.ui.theme.SeaGlass

object Routes {
    const val HOME = "home"
    const val CAFES = "cafes"
    const val NEARBY = "nearby"
    const val PLACES = "places"
    const val ARTICLES = "articles"
    const val CITIES = "cities"
    const val CAFE_DETAIL = "cafe/{id}"
    const val PLACE_DETAIL = "place/{id}"
    const val ARTICLE_DETAIL = "article/{id}"
    const val CITY_DETAIL = "city/{slug}/{name}"
    fun cafe(id: Int) = "cafe/$id"
    fun place(id: Int) = "place/$id"
    fun article(id: Int) = "article/$id"
    fun city(slug: String, name: String) = "city/$slug/${java.net.URLEncoder.encode(name, "UTF-8")}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val center: Boolean = false)

private val tabs = listOf(
    Tab(Routes.HOME, "خانه", Icons.Filled.Home),
    Tab(Routes.CAFES, "کافه‌ها", Icons.Filled.LocalCafe),
    Tab(Routes.NEARBY, "نزدیک من", Icons.Filled.MyLocation, center = true),
    Tab(Routes.PLACES, "جاذبه‌ها", Icons.Filled.Terrain),
    Tab(Routes.ARTICLES, "مقالات", Icons.AutoMirrored.Filled.Article),
)

@Composable
fun ShomalgardhaNavHost() {
    val context = LocalContext.current
    val api = remember { ApiClient.create(context) }
    val content = remember { ContentRepository(api) }
    val posts = remember { PostRepository(api) }
    val nav = rememberNavController()

    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = currentRoute in tabs.map { it.route } || currentRoute == Routes.CITIES

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavHost(navController = nav, startDestination = Routes.HOME, modifier = Modifier.fillMaxSize()) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = factory { HomeViewModel(content, posts) })
                val state by vm.state.collectAsState()
                HomeScreen(
                    state = state, onRetry = { vm.refresh() },
                    onCafe = { nav.navigate(Routes.cafe(it)) },
                    onPlace = { nav.navigate(Routes.place(it)) },
                    onArticle = { nav.navigate(Routes.article(it)) },
                    onSeeCafes = { nav.navigate(Routes.CAFES) },
                    onSeeArticles = { nav.navigate(Routes.ARTICLES) },
                    onSeePlaces = { nav.navigate(Routes.PLACES) },
                    onSeeCities = { nav.navigate(Routes.CITIES) },
                    onNearby = { nav.navigate(Routes.NEARBY) },
                    onCity = { slug, name -> nav.navigate(Routes.city(slug, name)) },
                )
            }
            composable(Routes.CAFES) {
                val vm: VenueListViewModel = viewModel(factory = factory { VenueListViewModel(content, "cafe") })
                val state by vm.state.collectAsState()
                VenueListScreen("کافه‌های شمال", "هر کافه، یک قرار تازه", state, { vm.refresh() },
                    onOpen = { nav.navigate(Routes.cafe(it)) })
            }
            composable(Routes.PLACES) {
                val vm: VenueListViewModel = viewModel(factory = factory { VenueListViewModel(content, "place") })
                val state by vm.state.collectAsState()
                VenueListScreen("جاذبه‌های طبیعت", "دریاچه‌ها، سدها و دل جنگل", state, { vm.refresh() },
                    onOpen = { nav.navigate(Routes.place(it)) })
            }
            composable(Routes.NEARBY) {
                val vm: VenueListViewModel = viewModel(factory = factory { VenueListViewModel(content, "cafe") })
                val state by vm.state.collectAsState()
                NearbyCafesScreen(state, { vm.refresh() }, onOpenCafe = { nav.navigate(Routes.cafe(it)) })
            }
            composable(Routes.ARTICLES) {
                val vm: ArticlesViewModel = viewModel(factory = factory { ArticlesViewModel(posts) })
                val state by vm.state.collectAsState()
                val loadingMore by vm.loadingMore.collectAsState()
                ArticleListScreen(state, loadingMore, vm.hasMore, { vm.refresh() }, { vm.loadMore() },
                    onOpen = { nav.navigate(Routes.article(it)) })
            }
            composable(Routes.CITIES) {
                val vm: CitiesViewModel = viewModel(factory = factory { CitiesViewModel(content) })
                val state by vm.state.collectAsState()
                CitiesScreen(state, { vm.refresh() },
                    onOpenCity = { slug, name -> nav.navigate(Routes.city(slug, name)) })
            }
            composable(
                Routes.CAFE_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: return@composable
                val vm: VenueDetailViewModel = viewModel(factory = factory { VenueDetailViewModel(content) })
                val state by vm.state.collectAsState()
                androidx.compose.runtime.LaunchedEffect(id) { vm.load("cafe", id) }
                VenueDetailScreen(state, VenueKind.CAFE) { nav.popBackStack() }
            }
            composable(
                Routes.PLACE_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: return@composable
                val vm: VenueDetailViewModel = viewModel(factory = factory { VenueDetailViewModel(content) })
                val state by vm.state.collectAsState()
                androidx.compose.runtime.LaunchedEffect(id) { vm.load("place", id) }
                VenueDetailScreen(state, VenueKind.PLACE) { nav.popBackStack() }
            }
            composable(
                Routes.ARTICLE_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: return@composable
                val vm: ArticleDetailViewModel = viewModel(factory = factory { ArticleDetailViewModel(posts) })
                val state by vm.state.collectAsState()
                androidx.compose.runtime.LaunchedEffect(id) { vm.load(id) }
                ArticleDetailScreen(state) { nav.popBackStack() }
            }
            composable(
                Routes.CITY_DETAIL,
                arguments = listOf(
                    navArgument("slug") { type = NavType.StringType },
                    navArgument("name") { type = NavType.StringType },
                ),
            ) { entry ->
                val slug = entry.arguments?.getString("slug") ?: ""
                val name = runCatching {
                    java.net.URLDecoder.decode(entry.arguments?.getString("name") ?: "", "UTF-8")
                }.getOrDefault(slug)
                val vm: VenueListViewModel = viewModel(factory = factory { VenueListViewModel(content, "cafe") })
                val cafeState by vm.state.collectAsState()
                val placesVm: VenueListViewModel = viewModel(key = "places-$slug", factory = factory { VenueListViewModel(content, "place") })
                val placeState by placesVm.state.collectAsState()
                val cafes = (cafeState as? UiState.Success)?.data?.filter { it.citySlug == slug } ?: emptyList()
                val places = (placeState as? UiState.Success)?.data?.filter { it.citySlug == slug } ?: emptyList()
                CityDetailScreen(
                    cityName = name, citySlug = slug, cafes = cafes, places = places,
                    loading = cafeState is UiState.Loading || placeState is UiState.Loading,
                    onBack = { nav.popBackStack() },
                    onCafe = { nav.navigate(Routes.cafe(it)) },
                    onPlace = { nav.navigate(Routes.place(it)) },
                )
            }
        }

        AnimatedVisibility(
            visible = showBar,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BottomBar(currentRoute) { route ->
                nav.navigate(route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
}

@Composable
private fun BottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)
            .shadow(18.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp)).background(Forest900)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route || (currentRoute == Routes.CITIES && tab.route == Routes.HOME)
            if (tab.center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(AmberSun)
                        .clickable { onSelect(tab.route) }, contentAlignment = Alignment.Center) {
                        Icon(tab.icon, tab.label, tint = Forest900, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AmberSun else SeaGlass, fontWeight = FontWeight.Bold)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(60.dp).clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(tab.route) }.padding(vertical = 4.dp)) {
                    Icon(tab.icon, tab.label, Modifier.size(24.dp),
                        tint = if (selected) AmberSun else Color.White.copy(alpha = .75f))
                    Spacer(Modifier.height(3.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AmberSun else Color.White.copy(alpha = .75f),
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
                    if (selected) Spacer(Modifier.height(2.dp).width(18.dp).clip(RoundedCornerShape(50)).background(AmberSun))
                }
            }
        }
    }
}
