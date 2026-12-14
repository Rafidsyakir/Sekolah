<?php

use Illuminate\Support\Facades\Route;
use Illuminate\Support\Facades\Auth;
use App\Http\Controllers\Admin\AuthController;
use App\Http\Controllers\Admin\DashboardController;
use App\Http\Controllers\Admin\ProductController;
use App\Http\Controllers\Admin\CategoryController;
use App\Http\Controllers\Admin\CustomerController;
use App\Http\Controllers\Admin\OrderController;
use App\Http\Controllers\Admin\ShippingController;
use App\Http\Controllers\Admin\ReportController;
use App\Http\Controllers\Admin\SettingController;
use App\Http\Controllers\Admin\CouponController;
use App\Http\Controllers\Admin\ProductModerationController;
use App\Http\Controllers\Admin\AuctionController as AdminAuctionController;
use App\Http\Controllers\Admin\PointController;

/*
|--------------------------------------------------------------------------
| Web Routes
|--------------------------------------------------------------------------
*/

// Admin Login Routes
Route::get('/', [AuthController::class, 'showLoginForm'])->name('admin.login');
Route::get('/login', [AuthController::class, 'showLoginForm'])->name('login');
Route::get('/admin/login', [AuthController::class, 'showLoginForm'])->name('admin.login.alias');
Route::post('/login', [AuthController::class, 'login'])->name('admin.login.post')->middleware('throttle:10,1');

// Admin Routes (Require Admin Authentication)
Route::middleware(['admin'])->prefix('admin')->group(function () {
    
    // Logout
    Route::post('/logout', [AuthController::class, 'logout'])->name('admin.logout');
    
    // Dashboard
    Route::get('/dashboard', [DashboardController::class, 'index'])->name('admin.dashboard');

    // Inventory - Products Management
    Route::get('/products', [ProductController::class, 'index'])->name('admin.products.index');
    Route::get('/products/create', [ProductController::class, 'create'])->name('admin.products.create');
    Route::post('/products', [ProductController::class, 'store'])->name('admin.products.store');
    Route::get('/products/{id}/edit', [ProductController::class, 'edit'])->name('admin.products.edit');
    Route::put('/products/{id}', [ProductController::class, 'update'])->name('admin.products.update');
    Route::delete('/products/{id}', [ProductController::class, 'destroy'])->name('admin.products.destroy');

    // Product consignment moderation
    Route::get('/product-moderation', [ProductModerationController::class, 'index'])->name('admin.product-moderation.index');
    Route::post('/product-moderation/{product}/approve', [ProductModerationController::class, 'approve'])->name('admin.product-moderation.approve');
    Route::post('/product-moderation/{product}/reject', [ProductModerationController::class, 'reject'])->name('admin.product-moderation.reject');

    // Auctions Management
    Route::get('/auctions', [AdminAuctionController::class, 'index'])->name('admin.auctions.index');
    Route::get('/auctions/{auction}', [AdminAuctionController::class, 'show'])->name('admin.auctions.show');
    Route::post('/auctions/{auction}/approve', [AdminAuctionController::class, 'approve'])->name('admin.auctions.approve');
    Route::post('/auctions/{auction}/reject', [AdminAuctionController::class, 'reject'])->name('admin.auctions.reject');
    Route::post('/auctions/{auction}/close', [AdminAuctionController::class, 'close'])->name('admin.auctions.close');
    Route::post('/auctions/{auction}/cancel', [AdminAuctionController::class, 'cancel'])->name('admin.auctions.cancel');
    Route::post('/auctions/{auction}/relist', [AdminAuctionController::class, 'relist'])->name('admin.auctions.relist');

    // Categories Management
    Route::get('/categories', [CategoryController::class, 'index'])->name('admin.categories.index');
    Route::get('/categories/create', [CategoryController::class, 'create'])->name('admin.categories.create');
    Route::post('/categories', [CategoryController::class, 'store'])->name('admin.categories.store');
    Route::get('/categories/{id}/edit', [CategoryController::class, 'edit'])->name('admin.categories.edit');
    Route::put('/categories/{id}', [CategoryController::class, 'update'])->name('admin.categories.update');
    Route::delete('/categories/{id}', [CategoryController::class, 'destroy'])->name('admin.categories.destroy');

    // Coupons Management
    Route::get('/coupons', [CouponController::class, 'index'])->name('admin.coupons.index');
    Route::get('/coupons/create', [CouponController::class, 'create'])->name('admin.coupons.create');
    Route::post('/coupons', [CouponController::class, 'store'])->name('admin.coupons.store');
    Route::patch('/coupons/{coupon}/toggle', [CouponController::class, 'toggle'])->name('admin.coupons.toggle');
    Route::delete('/coupons/{coupon}', [CouponController::class, 'destroy'])->name('admin.coupons.destroy');

    // Customers Management
    Route::get('/customers', [CustomerController::class, 'index'])->name('admin.customers.index');
    Route::get('/customers/{id}', [CustomerController::class, 'show'])->name('admin.customers.show');

    // Pengiriman / Lacak Pesanan
    Route::get('/shipping', [ShippingController::class, 'index'])->name('admin.shipping.index');

    // Orders Management
    Route::get('/orders', [OrderController::class, 'index'])->name('admin.orders.index');
    Route::get('/orders/export', [OrderController::class, 'export'])->name('admin.orders.export');
    Route::get('/orders/{id}', [OrderController::class, 'show'])->name('admin.orders.show');
    Route::match(['POST', 'PATCH'], '/orders/{id}/update-status', [OrderController::class, 'updateStatus'])->name('admin.orders.update-status');
    Route::post('/orders/{order}/shipping', [ShippingController::class, 'update'])->name('admin.orders.shipping');
    Route::post('/orders/{id}/cancel', [OrderController::class, 'cancel'])->name('admin.orders.cancel');
    Route::post('/orders/{id}/mark-refunded', [OrderController::class, 'markRefunded'])->name('admin.orders.mark-refunded');

    // Points
    Route::get('/points', [PointController::class, 'index'])->name('admin.points.index');

    // Reports
    Route::get('/reports', [ReportController::class, 'index'])->name('admin.reports.index');
    Route::get('/reports/export', [ReportController::class, 'export'])->name('admin.reports.export');
    Route::get('/reports/pdf', [ReportController::class, 'pdf'])->name('admin.reports.pdf');

    // Settings Management
    Route::get('/settings', [SettingController::class, 'index'])->name('admin.settings.index');
    Route::post('/settings', [SettingController::class, 'update'])->name('admin.settings.update');
    Route::delete('/settings/logo', [SettingController::class, 'deleteLogo'])->name('admin.settings.delete-logo');
});