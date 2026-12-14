package com.example.trifhop.ui.navigation

import android.net.Uri

/**
 * Sealed class untuk Routes di aplikasi
 */
sealed class Screen(val route: String) {
    // Authentication
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object ForgotPassword : Screen("forgot_password")
    
    // Main Navigation (Bottom Bar)
    data object Home : Screen("home")
    data object Explore : Screen("explore")
    data object Wishlist : Screen("wishlist")
    data object Cart : Screen("cart")
    data object Profile : Screen("profile")
    
    // Product
    data object ProductDetail : Screen("detail/{productId}") {
        fun createRoute(productId: Int) = "detail/$productId"
    }
    
    // Toko penjual
    data object Store : Screen("store/{sellerId}") {
        fun createRoute(sellerId: Int) = "store/$sellerId"
    }

    // Lelang
    data object AuctionList : Screen("auctions")
    data object AuctionDetail : Screen("auction/{auctionId}") {
        fun createRoute(auctionId: Int) = "auction/$auctionId"
    }
    data object CreateAuction : Screen("create_auction")
    data object EditAuction : Screen("edit_auction/{auctionId}") {
        fun createRoute(auctionId: Int) = "edit_auction/$auctionId"
    }
    data object MyAuctions : Screen("my_auctions")

    // Checkout & Orders
    data object Checkout : Screen("checkout")

    // Beli langsung dari detail produk tanpa mengubah isi keranjang
    data object CheckoutBuyNow : Screen("checkout_buy_now/{productId}/{quantity}?variant={variant}") {
        fun createRoute(productId: Int, quantity: Int = 1, variant: String? = null): String {
            val safeQuantity = quantity.coerceAtLeast(1)
            val base = "checkout_buy_now/$productId/$safeQuantity"
            return if (variant.isNullOrBlank()) base
            else "$base?variant=${Uri.encode(variant)}"
        }
    }
    data object PaymentSuccess : Screen("payment_success")
    data object OrderTracking : Screen("order_tracking/{orderId}") {
        fun createRoute(orderId: Int) = "order_tracking/$orderId"
    }

    // Profile Sub-screens
    data object Notifications : Screen("notifications")
    data object Settings : Screen("settings")
    data object OrderHistory : Screen("order_history")
    data object SellItem : Screen("sell_item")
    data object Wallet : Screen("wallet")
    data object Points : Screen("points")
    data object MyProducts : Screen("my_products")
    data object SellerDashboard : Screen("seller_dashboard")
    data object Address : Screen("addresses")
    data object ConnectionInfo : Screen("connection_info")
    data object ChatList : Screen("chats")
    data object ChatRoom : Screen("chat/{conversationId}") {
        fun createRoute(conversationId: Int) = "chat/$conversationId"
    }
}