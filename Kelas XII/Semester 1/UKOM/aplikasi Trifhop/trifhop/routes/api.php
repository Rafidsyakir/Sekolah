<?php

use Illuminate\Support\Facades\Route;
use App\Http\Controllers\Api\AuthController;
use App\Http\Controllers\Api\ProductController;
use App\Http\Controllers\Api\CategoryController;
use App\Http\Controllers\Api\OrderController;
use App\Http\Controllers\Api\CheckoutController;
use App\Http\Controllers\Api\UserController;
use App\Http\Controllers\Api\WishlistController;
use App\Http\Controllers\Api\ProductReviewController;
use App\Http\Controllers\Api\CouponController;
use App\Http\Controllers\Api\SellerProductController;
use App\Http\Controllers\Api\SellerController;
use App\Http\Controllers\Api\WalletController;
use App\Http\Controllers\Api\StoreController;
use App\Http\Controllers\Api\AddressController;
use App\Http\Controllers\Api\ShippingController;
use App\Http\Controllers\Api\NotificationController;
use App\Http\Controllers\Api\CartController;
use App\Http\Controllers\Api\ChatController;
use App\Http\Controllers\Api\ReferralController;

/*
|--------------------------------------------------------------------------
| API Routes
|--------------------------------------------------------------------------
*/

// PUBLIC ROUTES (No authentication required)
// Batasi percobaan autentikasi untuk mengurangi brute force dan spam OTP.
Route::middleware('throttle:10,1')->group(function () {
    Route::post('/register', [AuthController::class, 'register']);
    Route::post('/register/verify-otp', [AuthController::class, 'verifyRegistrationOtp']);
    Route::post('/register/resend-otp', [AuthController::class, 'resendRegistrationOtp']);
    Route::post('/forgot-password/request', [AuthController::class, 'requestPasswordResetOtp']);
    Route::post('/forgot-password/resend', [AuthController::class, 'resendPasswordResetOtp']);
    Route::post('/forgot-password/reset', [AuthController::class, 'resetPasswordWithOtp']);
    Route::post('/login', [AuthController::class, 'login']);
    Route::post('/auth/google', [AuthController::class, 'googleLogin']);
});

// Products
Route::get('/products', [ProductController::class, 'index']);
Route::get('/products/{id}/reviews', [ProductReviewController::class, 'index']);
Route::get('/products/{id}', [ProductController::class, 'show']);
Route::get('/products/category/{categorySlug}', [ProductController::class, 'byCategory']);

// Toko penjual (publik)
Route::get('/sellers/{id}', [StoreController::class, 'show']);

// Categories
Route::get('/categories', [CategoryController::class, 'index']);
Route::get('/categories/{id}', [CategoryController::class, 'show']);

// 🔧 Midtrans Webhook (PUBLIC - called directly by Midtrans server)
Route::post('/midtrans/notification', [CheckoutController::class, 'notification']);

// PROTECTED ROUTES (Requires authentication)
Route::middleware('auth:sanctum')->group(function () {
    // Auth
    Route::post('/logout', [AuthController::class, 'logout']);
    Route::get('/me', [AuthController::class, 'me']);
    
    // User Profile
    Route::get('/user', [UserController::class, 'profile']);
    Route::put('/user/profile', [UserController::class, 'updateProfile']);
    Route::post('/user/change-password', [UserController::class, 'changePassword']);
    Route::post('/coupons/validate', [CouponController::class, 'validateCode']);

    // Seller Dashboard
    Route::prefix('seller')->group(function () {
        Route::get('/stats', [SellerController::class, 'stats']);
        Route::get('/products', [SellerController::class, 'products']);
        Route::get('/orders', [SellerController::class, 'orders']);
        Route::get('/earnings', [SellerController::class, 'earnings']);
        Route::post('/orders/{id}/packed', [SellerController::class, 'markPacked']);
        Route::post('/orders/{id}/shipping', [SellerController::class, 'ship']);
    });

    // Seller consignment and wallet
    Route::get('/my-products', [SellerProductController::class, 'index']);
    Route::post('/products', [SellerProductController::class, 'store']);
    Route::get('/wallet', [WalletController::class, 'index']);
    Route::post('/wallet/withdraw', [WalletController::class, 'withdraw']);

    // Chat pembeli - penjual
    Route::get('/chats', [ChatController::class, 'index']);
    Route::post('/chats', [ChatController::class, 'store']);
    Route::get('/chats/unread-count', [ChatController::class, 'unreadCount']);
    Route::get('/chats/{id}', [ChatController::class, 'show']);
    Route::post('/chats/{id}/messages', [ChatController::class, 'send']);
    Route::get('/referral', [ReferralController::class, 'index']);
    Route::get('/offers/mine', [ChatController::class, 'mine']);
    Route::post('/offers/{id}/respond', [ChatController::class, 'respondOffer']);

    // Ongkos kirim
    Route::post('/shipping/cost', [ShippingController::class, 'cost']);

    // Notifikasi aplikasi
    Route::get('/notifications', [NotificationController::class, 'index']);
    Route::get('/notifications/unread-count', [NotificationController::class, 'unreadCount']);
    Route::post('/notifications/read-all', [NotificationController::class, 'markAllRead']);
    Route::post('/notifications/{id}/read', [NotificationController::class, 'markRead']);

    // Keranjang tersinkron
    Route::get('/cart', [CartController::class, 'index']);
    Route::post('/cart', [CartController::class, 'store']);
    Route::post('/cart/sync', [CartController::class, 'sync']);
    Route::delete('/cart', [CartController::class, 'clear']);
    Route::put('/cart/{productId}', [CartController::class, 'update']);
    Route::delete('/cart/{productId}', [CartController::class, 'destroy']);

    // Alamat pengiriman
    Route::get('/addresses', [AddressController::class, 'index']);
    Route::post('/addresses', [AddressController::class, 'store']);
    Route::put('/addresses/{id}', [AddressController::class, 'update']);
    Route::delete('/addresses/{id}', [AddressController::class, 'destroy']);
    Route::post('/addresses/{id}/default', [AddressController::class, 'setDefault']);

    // Wishlist
    Route::get('/wishlist', [WishlistController::class, 'index']);
    Route::post('/wishlist', [WishlistController::class, 'store']);
    Route::post('/wishlist/sync', [WishlistController::class, 'sync']);
    Route::delete('/wishlist/{productId}', [WishlistController::class, 'destroy']);

    // Product reviews
    Route::post('/products/{productId}/reviews', [ProductReviewController::class, 'store']);
    Route::delete('/products/{productId}/reviews', [ProductReviewController::class, 'destroy']);
    
    // Orders
    Route::post('/orders', [OrderController::class, 'store']);
    Route::post('/checkout', [CheckoutController::class, 'checkout']);
    Route::get('/orders/current', [OrderController::class, 'current']);
    Route::get('/orders/past', [OrderController::class, 'past']);
    Route::get('/orders/{id}', [OrderController::class, 'show']);
    Route::get('/orders/{id}/payment-status', [CheckoutController::class, 'checkPaymentStatus']);
    Route::post('/orders/{id}/confirm-received', [OrderController::class, 'confirmReceived']);
Route::post('/orders/{id}/cancel', [OrderController::class, 'cancel']);
    Route::get('/orders/track/{invoiceCode}', [OrderController::class, 'track']);
});
