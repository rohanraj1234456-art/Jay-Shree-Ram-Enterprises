package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderDetailPaymentScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.StoreViewModel

private object Routes {
    const val SHOP = "shop"
    const val CART = "cart"
    const val BUY_NOW = "buy_now"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
    const val PRODUCT_DETAIL = "product/{productId}"
    const val ORDER_DETAIL = "order/{orderId}"

    fun product(id: String) = "product/$id"
    fun order(id: String) = "order/$id"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun StoreAppShell(viewModel: StoreViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val cartBadge by viewModel.cartBadgeCount.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { msg ->
            snackbarHostState.showSnackbar(msg.text)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val tabs = remember {
        listOf(
            BottomNavTab(Routes.SHOP, R.string.nav_shop, Icons.Filled.Storefront, Icons.Outlined.Storefront),
            BottomNavTab(Routes.CART, R.string.nav_cart, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
            BottomNavTab(Routes.ORDERS, R.string.nav_orders, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
            BottomNavTab(Routes.PROFILE, R.string.nav_account, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }
    val showTopLevelNav = currentRoute in tabs.map { it.route }

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = EspressoDark,
                        contentColor = IvoryCanvas,
                        actionColor = SaffronPrimary
                    )
                }
            },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                label = { Text(stringResource(tab.labelRes)) },
                                icon = {
                                    if (tab.route == Routes.CART && cartBadge > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = SaffronPrimary, contentColor = Color.White) {
                                                    Text("$cartBadge")
                                                }
                                            }
                                        ) {
                                            Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null)
                                        }
                                    } else {
                                        Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null)
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EspressoDark,
                                    selectedTextColor = EspressoDark,
                                    indicatorColor = SaffronContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                label = { Text(stringResource(tab.labelRes)) },
                                icon = {
                                    Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null)
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SHOP
                    ) {
                        composable(Routes.SHOP) {
                            HomeScreen(
                                viewModel = viewModel,
                                onProductClick = { id -> navController.navigate(Routes.product(id)) },
                                onCartClick = { switchTab(Routes.CART) },
                                onAdminClick = { navController.navigate(Routes.ADMIN) }
                            )
                        }
                        composable(
                            route = Routes.PRODUCT_DETAIL,
                            arguments = listOf(navArgument("productId") { type = NavType.StringType })
                        ) { entry ->
                            val pid = entry.arguments?.getString("productId").orEmpty()
                            ProductDetailScreen(
                                productId = pid,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onBuyNowCheckout = { navController.navigate(Routes.BUY_NOW) },
                                onOpenCart = { switchTab(Routes.CART) }
                            )
                        }
                        composable(Routes.CART) {
                            CartCheckoutScreen(
                                viewModel = viewModel,
                                isBuyNowMode = false,
                                onBack = { switchTab(Routes.SHOP) },
                                onContinueShopping = { switchTab(Routes.SHOP) },
                                onOrderCreated = { orderId ->
                                    navController.navigate(Routes.order(orderId))
                                }
                            )
                        }
                        composable(Routes.BUY_NOW) {
                            CartCheckoutScreen(
                                viewModel = viewModel,
                                isBuyNowMode = true,
                                onBack = { navController.popBackStack() },
                                onContinueShopping = { switchTab(Routes.SHOP) },
                                onOrderCreated = { orderId ->
                                    navController.popBackStack()
                                    navController.navigate(Routes.order(orderId))
                                }
                            )
                        }
                        composable(Routes.ORDERS) {
                            OrdersScreen(
                                viewModel = viewModel,
                                onOrderClick = { id -> navController.navigate(Routes.order(id)) },
                                onBrowseShop = { switchTab(Routes.SHOP) }
                            )
                        }
                        composable(
                            route = Routes.ORDER_DETAIL,
                            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                        ) { entry ->
                            val oid = entry.arguments?.getString("orderId").orEmpty()
                            OrderDetailPaymentScreen(
                                orderId = oid,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                viewModel = viewModel,
                                onOpenAdmin = { navController.navigate(Routes.ADMIN) }
                            )
                        }
                        composable(Routes.ADMIN) {
                            AdminDashboardScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
