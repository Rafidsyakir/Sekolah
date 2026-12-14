package com.example.trifhop.ui.navigation

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.trifhop.data.local.CartManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.local.WishlistManager
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.OrderRepository
import com.example.trifhop.data.repository.ProductRepository
import com.example.trifhop.data.repository.WishlistRepository
import com.example.trifhop.ui.screens.*
import com.example.trifhop.ui.components.*
import com.example.trifhop.ui.components.pressScale
import com.example.trifhop.viewmodel.MainViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Main Screen dengan Bottom Navigation + Premium Animations
 */
@Composable
fun MainScreen(
    darkTheme: Boolean = true,
    onDarkThemeChange: (Boolean) -> Unit = {},
    deepLinkRoute: String? = null,
    onDeepLinkHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    
    // Initialize dependencies
    val cartManager = CartManager.getInstance(context)
    val wishlistManager = WishlistManager.getInstance(context)
    val userPreferences = UserPreferences(context)
    val productRepository = ProductRepository(RetrofitClient.apiService)
    val orderRepository = OrderRepository(RetrofitClient.apiService)
    val wishlistRepository = WishlistRepository(RetrofitClient.apiService)
    
    // Check if user is logged in
    val startDestination = if (userPreferences.isLoggedIn()) "home" else "login"
    
    val currentRoute by navController.currentBackStackEntryAsState()
    val currentRouteStr = currentRoute?.destination?.route ?: ""
    val showBottomBar = currentRouteStr in listOf("home", "explore", "auctions", "wishlist", "cart", "profile") ||
        currentRouteStr.startsWith("explore?categoryId")
    
    LaunchedEffect(deepLinkRoute, currentRouteStr) {
        val target = deepLinkRoute ?: return@LaunchedEffect
        val onAuthScreen = currentRouteStr == Screen.Login.route ||
            currentRouteStr == Screen.Register.route
        if (currentRouteStr.isEmpty() || onAuthScreen) return@LaunchedEffect

        // Produk dan toko boleh dibuka tamu; pesanan/chat tetap butuh login.
        val isPublicTarget = target.startsWith("detail/") || target.startsWith("store/")
        if (userPreferences.isLoggedIn() || isPublicTarget) {
            navController.navigate(target) { launchSingleTop = true }
            onDeepLinkHandled()
        } else {
            // Tautan privat tidak bisa dibuka tamu; jangan biarkan loop saat back.
            onDeepLinkHandled()
            navController.navigate(Screen.Login.route) { launchSingleTop = true }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { 
            if (showBottomBar) {
                BottomNavigationBar(navController) 
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(if (showBottomBar) paddingValues else PaddingValues(0.dp)),
            // Add smooth transitions
            enterTransition = { slideInFromRight() + fadeInTransition() },
            exitTransition = { fadeOutTransition() },
            popEnterTransition = { slideInFromLeft() + fadeInTransition() },
            popExitTransition = { slideOutToRight() + fadeOutTransition() }
        ) {
            // Authentication Screens
            composable(Screen.Login.route) {
                LoginScreen(
                    navController = navController,
                    userPreferences = userPreferences,
                    darkTheme = darkTheme,
                    onDarkThemeChange = onDarkThemeChange
                )
            }
            
            composable(Screen.Register.route) {
                RegisterScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.ForgotPassword.route) {
                ForgotPasswordScreen(navController = navController)
            }
            
            // Main Screens
            composable(Screen.Home.route) {
                HomeScreen(
                    navController = navController,
                    productRepository = productRepository,
                    cartManager = cartManager,
                    darkTheme = darkTheme,
                    onDarkThemeChange = onDarkThemeChange
                )
            }
            
            composable(Screen.Explore.route) {
                ExploreScreen(
                    navController = navController,
                    productRepository = productRepository,
                    cartManager = cartManager
                )
            }
            
            // Explore dengan filter category dari home screen
            composable(
                route = "explore?categoryId={categoryId}",
                arguments = listOf(navArgument("categoryId") {
                    type = NavType.IntType
                    defaultValue = -1
                })
            ) { backStackEntry ->
                val categoryId = backStackEntry.arguments?.getInt("categoryId")?.takeIf { it != -1 }
                ExploreScreen(
                    navController = navController,
                    productRepository = productRepository,
                    cartManager = cartManager,
                    categoryId = categoryId
                )
            }
            
            composable(Screen.Wishlist.route) {
                WishlistScreen(
                    navController = navController,
                    productRepository = productRepository,
                    wishlistManager = wishlistManager,
                    wishlistRepository = wishlistRepository,
                    userPreferences = userPreferences
                )
            }
            
            composable(Screen.Cart.route) {
                CartScreen(
                    navController = navController,
                    cartManager = cartManager,
                    userPreferences = userPreferences
                )
            }
            
            composable(Screen.Profile.route) {
                ProfileScreen(
                    navController = navController,
                    userPreferences = userPreferences,
                    orderRepository = orderRepository
                )
            }
            
            // Product Detail Screen
            composable(
                route = "detail/{productId}",
                arguments = listOf(navArgument("productId") { type = NavType.IntType })
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getInt("productId") ?: 0
                val viewModel: MainViewModel = viewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
                ProductDetailScreen(
                    productId = productId,
                    viewModel = viewModel,
                    userPreferences = userPreferences,
                    onBackClick = { navController.popBackStack() },
                    onVisitStore = { sellerId ->
                        navController.navigate(Screen.Store.createRoute(sellerId))
                    },
                    onChatSeller = { conversationId ->
                        navController.navigate(Screen.ChatRoom.createRoute(conversationId))
                    },
                    onBuyNow = { id, quantity, variant ->
                        navController.navigate(Screen.CheckoutBuyNow.createRoute(id, quantity, variant))
                    },
                    onOpenAuction = { auctionId ->
                        navController.navigate(Screen.AuctionDetail.createRoute(auctionId))
                    },
                    onProductClick = { id ->
                        navController.navigate(Screen.ProductDetail.createRoute(id))
                    },
                    onLoginRequired = {
                        navController.navigate(Screen.Login.route)
                    },
                    onSeeCategory = { categoryId ->
                        navController.navigate("explore?categoryId=$categoryId")
                    }
                )
            }
            
            // Toko penjual
            composable(
                route = "store/{sellerId}",
                arguments = listOf(navArgument("sellerId") { type = NavType.IntType })
            ) { backStackEntry ->
                val sellerId = backStackEntry.arguments?.getInt("sellerId") ?: 0
                StoreScreen(
                    navController = navController,
                    sellerId = sellerId,
                    wishlistManager = wishlistManager
                )
            }

            // Lelang
            composable(Screen.AuctionList.route) {
                AuctionListScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(
                route = "auction/{auctionId}",
                arguments = listOf(navArgument("auctionId") { type = NavType.IntType })
            ) { backStackEntry ->
                val auctionId = backStackEntry.arguments?.getInt("auctionId") ?: 0
                AuctionDetailScreen(
                    navController = navController,
                    userPreferences = userPreferences,
                    orderRepository = orderRepository,
                    auctionId = auctionId
                )
            }

            composable(Screen.CreateAuction.route) {
                CreateAuctionScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(
                route = Screen.EditAuction.route,
                arguments = listOf(navArgument("auctionId") { type = NavType.IntType })
            ) { backStackEntry ->
                val auctionId = backStackEntry.arguments?.getInt("auctionId") ?: 0
                CreateAuctionScreen(
                    navController = navController,
                    userPreferences = userPreferences,
                    editAuctionId = auctionId
                )
            }

            composable(Screen.MyAuctions.route) {
                MyAuctionsScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.Address.route) {
                AddressScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            // Checkout & Payment Screens
            composable(Screen.Checkout.route) {
                CheckoutScreen(
                    navController = navController,
                    cartManager = cartManager,
                    orderRepository = orderRepository,
                    userPreferences = userPreferences
                )
            }

            // Beli langsung dari detail produk (keranjang tidak diubah)
            composable(
                route = Screen.CheckoutBuyNow.route,
                arguments = listOf(
                    navArgument("productId") { type = NavType.IntType },
                    navArgument("quantity") {
                        type = NavType.IntType
                        defaultValue = 1
                    },
                    navArgument("variant") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                CheckoutScreen(
                    navController = navController,
                    cartManager = cartManager,
                    orderRepository = orderRepository,
                    userPreferences = userPreferences,
                    buyNowProductId = backStackEntry.arguments
                        ?.getInt("productId")
                        ?.takeIf { it > 0 },
                    buyNowQuantity = backStackEntry.arguments?.getInt("quantity") ?: 1,
                    buyNowVariant = backStackEntry.arguments
                        ?.getString("variant")
                        ?.takeIf { it.isNotBlank() }
                )
            }
            
            composable(Screen.PaymentSuccess.route) {
                PaymentSuccessScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    },
                    onViewOrderStatus = {
                        navController.navigate(Screen.OrderHistory.route)
                    }
                )
            }

            // Order Tracking Screen
            composable(
                route = "order_tracking/{orderId}",
                arguments = listOf(navArgument("orderId") { type = NavType.IntType })
            ) { backStackEntry ->
                val orderId = backStackEntry.arguments?.getInt("orderId") ?: 0
                OrderTrackingScreen(
                    navController = navController,
                    orderRepository = orderRepository,
                    userPreferences = userPreferences,
                    orderId = orderId
                )
            }
            
            // Profile Sub-screens
            composable(Screen.Notifications.route) {
                NotificationsScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }
            
            composable(Screen.ChatList.route) {
                ChatListScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(
                route = Screen.ChatRoom.route,
                arguments = listOf(navArgument("conversationId") { type = NavType.IntType })
            ) { backStackEntry ->
                ChatRoomScreen(
                    navController = navController,
                    userPreferences = userPreferences,
                    conversationId = backStackEntry.arguments?.getInt("conversationId") ?: 0
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    navController = navController,
                    userPreferences = userPreferences,
                    darkTheme = darkTheme,
                    onDarkThemeChange = onDarkThemeChange
                )
            }

            composable(Screen.ConnectionInfo.route) {
                ConnectionInfoScreen(navController = navController)
            }
            
            composable(Screen.OrderHistory.route) {
                OrderHistoryScreen(
                    navController = navController,
                    orderRepository = orderRepository,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.SellItem.route) {
                SellItemScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.MyProducts.route) {
                MyProductsScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.Wallet.route) {
                WalletScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.Points.route) {
                PointsScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }

            composable(Screen.SellerDashboard.route) {
                SellerDashboardScreen(
                    navController = navController,
                    userPreferences = userPreferences
                )
            }
        }
    }
}

private data class BottomNavItem(
    val label: String,
    val route: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun isSelected(route: String): Boolean = currentDestination?.hierarchy?.any {
        it.route == route || (route == Screen.Explore.route && it.route?.startsWith("explore?") == true)
    } == true

    val items = listOf(
        BottomNavItem("Beranda", Screen.Home.route, Icons.Outlined.Home, Icons.Filled.Home),
        BottomNavItem("Jelajah", Screen.Explore.route, Icons.Outlined.Search, Icons.Filled.Search),
        BottomNavItem("Lelang", Screen.AuctionList.route, Icons.Outlined.Gavel, Icons.Filled.Gavel),
        BottomNavItem("Favorit", Screen.Wishlist.route, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
        BottomNavItem("Keranjang", Screen.Cart.route, Icons.Outlined.ShoppingCart, Icons.Filled.ShoppingCart),
        BottomNavItem("Profil", Screen.Profile.route, Icons.Outlined.Person, Icons.Filled.Person)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = isSelected(item.route)
                val pillWidth by animateDpAsState(
                    targetValue = if (selected) 42.dp else 28.dp,
                    animationSpec = tween(durationMillis = 180),
                    label = "nav_pill"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_icon_scale"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(200),
                    label = "nav_pill_color"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                                  else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "nav_icon_tint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                                  else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "nav_label_color"
                )
                val interaction = androidx.compose.runtime.remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(interaction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current
                        ) {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        fontSize = 9.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        letterSpacing = if (selected) 0.1.sp else 0.sp,
                        color = labelColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}