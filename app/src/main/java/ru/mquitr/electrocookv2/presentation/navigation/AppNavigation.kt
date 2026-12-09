package ru.mquitr.electrocookv2.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.mquitr.electrocookv2.data.local.LocalRecipesRepository
import ru.mquitr.electrocookv2.data.preferences.TodayPlanStore
import ru.mquitr.electrocookv2.domain.model.Recipe
import ru.mquitr.electrocookv2.presentation.components.BottomNavigationBar
import ru.mquitr.electrocookv2.presentation.components.TopBar
import ru.mquitr.electrocookv2.presentation.screens.about.AboutScreen
import ru.mquitr.electrocookv2.presentation.screens.delivery.DeliveryScreen
import ru.mquitr.electrocookv2.presentation.screens.favorites.FavoritesScreen
import ru.mquitr.electrocookv2.presentation.screens.home.HomeScreen
import ru.mquitr.electrocookv2.presentation.screens.onboarding.OnboardingScreen
import ru.mquitr.electrocookv2.presentation.screens.packages.PackagesScreen
import ru.mquitr.electrocookv2.presentation.screens.recipe.LocalRecipeRoute
import ru.mquitr.electrocookv2.presentation.screens.search.SearchScreen
import ru.mquitr.electrocookv2.presentation.screens.settings.SettingsScreen
import ru.mquitr.electrocookv2.presentation.screens.today.TodayScreen

@Composable
fun App(
    darkTheme: Boolean,
    onThemeChanged: (Boolean) -> Unit,
    todayPlanStore: TodayPlanStore,
    openToday: Boolean,
    onTodayOpened: () -> Unit
) {

    val navController = rememberNavController()
    val context = LocalContext.current
    val repository = remember(context) { LocalRecipesRepository(context) }
    val recipes by remember(repository) {
        repository.observeRecipesWithDetails()
    }.collectAsState(initial = null as List<Recipe>?)
    val plan by todayPlanStore.state.collectAsState()

    LaunchedEffect(openToday) {
        if (openToday) {
            navController.navigate(Screen.Today.route) {
                launchSingleTop = true
            }
            onTodayOpened()
        }
    }

    // Room выдаёт согласованный снимок после транзакции обновления пакета.
    // Не очищаем план, пока первоначальная загрузка базы не завершилась.
    LaunchedEffect(recipes, plan) {
        recipes?.let { todayPlanStore.reconcile(it) }
    }

    val navBackStackEntry by
    navController.currentBackStackEntryAsState()

    val currentRoute =
        navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            if (currentRoute != Screen.Onboarding.route) {
                TopBar(
                    currentRoute = currentRoute
                        ?: Screen.Home.route,

                    onPackagesClick = {
                        navController.navigate(
                            Screen.Packages.route
                        )
                    },

                    onDeliveryClick = {
                        navController.navigate(Screen.Delivery.route) { launchSingleTop = true }
                    },

                    onSettingsClick = {
                        navController.navigate(
                            Screen.Settings.route
                        )
                    },

                    onAboutClick = {
                        navController.navigate(
                            Screen.About.route
                        )
                    }
                )
            }
        },

        bottomBar = {
            if (currentRoute != Screen.Onboarding.route) {
                BottomNavigationBar(navController)
            }
        }

    ) { paddingValues ->

        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(paddingValues),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) }
        ) {

            composable(Screen.Home.route) {
                HomeScreen(
                    navController = navController
                )
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    onRecipeClick = { recipeId ->
                        navController.navigate(
                            "recipe/$recipeId"
                        )
                    }
                )
            }

            composable(Screen.Favorites.route) {
                FavoritesScreen(
                    navController = navController
                )
            }

            composable(Screen.Today.route) {
                TodayScreen(
                    plan = plan,
                    availableRecipes = recipes,
                    onRemoveRecipe = { id ->
                        recipes?.let { todayPlanStore.setRecipeSelected(id, false, it) }
                    },
                    onPurchasedChange = { key, purchased ->
                        recipes?.let { todayPlanStore.setPurchased(key, purchased, it) }
                    },
                    onRecipeClick = { id -> navController.navigate("recipe/$id") },
                    onOrderProducts = {
                        navController.navigate(Screen.Delivery.route) { launchSingleTop = true }
                    },
                    onFindRecipes = {
                        navController.navigate(Screen.Search.route) {
                            popUpTo(navController.graph.startDestinationId)
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Delivery.route) {
                DeliveryScreen()
            }

            composable(Screen.Packages.route) {
                PackagesScreen()
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    darkTheme = darkTheme,
                    onThemeChanged = onThemeChanged,

                    onManagePackagesClick = {
                        navController.navigate(
                            Screen.Packages.route
                        )
                    }
                )
            }

            composable(Screen.About.route) {
                AboutScreen(
                    onShowOnboarding = {
                        navController.navigate(Screen.Onboarding.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    isReplay = true,
                    onFinish = {
                        if (navController.currentDestination?.route == Screen.Onboarding.route) {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(
                route = "recipe/{recipeId}",
                arguments = listOf(
                    navArgument("recipeId") {
                        type = NavType.IntType
                    }
                )
            ) { backStackEntry ->

                val recipeId =
                    backStackEntry.arguments
                        ?.getInt("recipeId")
                        ?: return@composable

                LocalRecipeRoute(
                    recipeId = recipeId,
                    isPlannedToday = recipeId in plan.recipeIds,
                    onTodaySelectionChanged = if (recipes?.any { it.id == recipeId } == true) {
                        { selected ->
                            recipes?.let { todayPlanStore.setRecipeSelected(recipeId, selected, it) }
                        }
                    } else null
                )
            }
        }
    }
}
