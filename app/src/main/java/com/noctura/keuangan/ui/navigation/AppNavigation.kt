package com.noctura.keuangan.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.noctura.keuangan.data.repository.FinanceRepository
import com.noctura.keuangan.ui.components.AppMotion
import com.noctura.keuangan.ui.components.DefaultBottomNavItems
import com.noctura.keuangan.ui.components.FloatingPillBottomBar
import com.noctura.keuangan.ui.export.ExportScreen
import com.noctura.keuangan.ui.export.ExportViewModel
import com.noctura.keuangan.ui.home.HomeScreen
import com.noctura.keuangan.ui.home.HomeViewModel
import com.noctura.keuangan.ui.reports.DailyReportScreen
import com.noctura.keuangan.ui.reports.DailyReportViewModel
import com.noctura.keuangan.ui.reports.TransactionDetailScreen
import com.noctura.keuangan.ui.reports.TransactionDetailViewModel
import com.noctura.keuangan.ui.reports.WeeklyReportScreen
import com.noctura.keuangan.ui.reports.WeeklyReportViewModel
import com.noctura.keuangan.ui.savings.SavingsDetailScreen
import com.noctura.keuangan.ui.savings.SavingsListScreen
import com.noctura.keuangan.ui.savings.SavingsViewModel
import com.noctura.keuangan.ui.theme.BgPage
import java.time.LocalDate

object AppRoutes {
    const val HOME = "home"
    const val DAILY = "daily"
    const val DAILY_WITH_DATE = "daily?date={date}"
    const val WEEKLY = "weekly"
    const val SAVINGS = "savings"
    const val SAVINGS_DETAIL = "savings/{savingsId}"
    const val TRANSACTION_DETAIL = "transaction/{rootId}"
    const val EXPORT = "export"

    fun dailyFor(isoDate: String) = "daily?date=$isoDate"
    fun savingsDetail(id: Long) = "savings/$id"
    fun transactionDetail(rootId: Long) = "transaction/$rootId"
}

@Composable
fun AppNavigation(repository: FinanceRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in setOf(
        AppRoutes.HOME,
        AppRoutes.DAILY,
        AppRoutes.DAILY_WITH_DATE,
        AppRoutes.WEEKLY,
        AppRoutes.SAVINGS
    )
    val selectedTabRoute = when {
        currentRoute == AppRoutes.DAILY || currentRoute == AppRoutes.DAILY_WITH_DATE -> AppRoutes.DAILY
        else -> currentRoute
    }

    Scaffold(
        containerColor = BgPage,
        bottomBar = {
            if (showBottomBar) {
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    FloatingPillBottomBar(
                        items = DefaultBottomNavItems,
                        currentRoute = selectedTabRoute,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(
                        animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> fullWidth / 5 }
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(
                        animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> -fullWidth / 5 }
                    )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(
                        animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> -fullWidth / 5 }
                    )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(
                        animationSpec = tween(AppMotion.NAV_DURATION_MS, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> fullWidth / 5 }
                    )
            }
        ) {
            composable(AppRoutes.HOME) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(repository)
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenTransaction = { rootId ->
                        navController.navigate(AppRoutes.transactionDetail(rootId))
                    },
                    onOpenExport = {
                        navController.navigate(AppRoutes.EXPORT)
                    },
                    contentPadding = innerPadding
                )
            }

            composable(
                route = AppRoutes.DAILY_WITH_DATE,
                arguments = listOf(
                    navArgument("date") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val dateArg = entry.arguments?.getString("date")
                val initialDate = dateArg?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                } ?: LocalDate.now()
                val dailyViewModel: DailyReportViewModel = viewModel(
                    factory = DailyReportViewModel.Factory(repository, initialDate)
                )
                DailyReportScreen(
                    viewModel = dailyViewModel,
                    onOpenTransaction = { rootId ->
                        navController.navigate(AppRoutes.transactionDetail(rootId))
                    },
                    contentPadding = innerPadding
                )
            }

            composable(AppRoutes.WEEKLY) {
                val weeklyViewModel: WeeklyReportViewModel = viewModel(
                    factory = WeeklyReportViewModel.Factory(repository)
                )
                WeeklyReportScreen(
                    viewModel = weeklyViewModel,
                    onOpenDaily = { date ->
                        navController.navigate(AppRoutes.dailyFor(date.toString()))
                    },
                    contentPadding = innerPadding
                )
            }

            composable(AppRoutes.SAVINGS) {
                val savingsViewModel: SavingsViewModel = viewModel(
                    factory = SavingsViewModel.Factory(repository)
                )
                SavingsListScreen(
                    viewModel = savingsViewModel,
                    onOpenDetail = { id ->
                        navController.navigate(AppRoutes.savingsDetail(id))
                    },
                    contentPadding = innerPadding
                )
            }

            composable(
                route = AppRoutes.SAVINGS_DETAIL,
                arguments = listOf(navArgument("savingsId") { type = NavType.LongType })
            ) { entry ->
                val savingsId = entry.arguments?.getLong("savingsId") ?: 0L
                val savingsViewModel: SavingsViewModel = viewModel(
                    factory = SavingsViewModel.Factory(repository)
                )
                SavingsDetailScreen(
                    savingsId = savingsId,
                    viewModel = savingsViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenTransaction = { rootId ->
                        navController.navigate(AppRoutes.transactionDetail(rootId))
                    }
                )
            }

            composable(
                route = AppRoutes.TRANSACTION_DETAIL,
                arguments = listOf(navArgument("rootId") { type = NavType.LongType })
            ) { entry ->
                val rootId = entry.arguments?.getLong("rootId") ?: 0L
                val detailViewModel: TransactionDetailViewModel = viewModel(
                    factory = TransactionDetailViewModel.Factory(repository, rootId)
                )
                TransactionDetailScreen(
                    viewModel = detailViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.EXPORT) {
                val exportViewModel: ExportViewModel = viewModel(
                    factory = ExportViewModel.Factory(repository)
                )
                ExportScreen(
                    viewModel = exportViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(label: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = label)
    }
}
