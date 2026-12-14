<?php

namespace Tests\Feature;

use App\Models\Category;
use App\Models\Coupon;
use App\Models\CouponUsage;
use App\Models\PointsLedger;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\TransactionDetail;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class OrderExpiryTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $email, string $role = 'customer'): User
    {
        return User::create([
            'name' => ucfirst($role) . ' Expiry',
            'email' => $email,
            'password' => Hash::make('Rahasia#123'),
            'role' => $role,
        ]);
    }

    private function product(User $seller): Product
    {
        $category = Category::create([
            'name' => 'Kategori Expiry ' . uniqid(),
            'slug' => 'kategori-expiry-' . uniqid(),
            'is_active' => true,
        ]);

        return Product::create([
            'user_id' => $seller->id,
            'category_id' => $category->id,
            'name' => 'Produk Expiry',
            'description' => 'Produk untuk tes kedaluwarsa.',
            'price' => 50000,
            'stock' => 5,
            'reserved_stock' => 1,
            'condition' => 'used',
            'image_url' => 'https://example.com/expiry.jpg',
            'status' => 'available',
            'review_status' => 'approved',
        ]);
    }

    private function order(User $buyer, Product $product, array $overrides = []): Transaction
    {
        $order = Transaction::create(array_merge([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFEXP' . strtoupper(substr(md5(uniqid()), 0, 8)),
            'total_price' => 45000,
            'status' => 'pending',
            'payment_status' => 'UNPAID',
            'customer_name' => $buyer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Expiry No. 1',
            'ordered_at' => now()->subHours(25),
        ], $overrides));

        TransactionDetail::create([
            'transaction_id' => $order->id,
            'product_id' => $product->id,
            'price_at_purchase' => 50000,
            'quantity' => 1,
            'variant' => 'Test',
            'stock_reserved' => true,
            'stock_decremented' => false,
        ]);

        return $order;
    }

    public function test_unpaid_regular_order_expires_after_24_hours_and_restores_everything(): void
    {
        $buyer = $this->user('buyer.expiry@example.com');
        $seller = $this->user('seller.expiry@example.com', 'seller');
        $product = $this->product($seller);
        $buyer->update(['points' => 20]);

        $coupon = Coupon::create([
            'code' => 'EXPIRY10',
            'type' => 'fixed',
            'value' => 5000,
            'minimum_purchase' => 0,
            'used_count' => 1,
            'is_active' => true,
            'per_user_limit' => 1,
        ]);

        $order = $this->order($buyer, $product, [
            'coupon_code' => $coupon->code,
            'points_used' => 10,
            'points_discount' => 5000,
        ]);

        CouponUsage::create([
            'coupon_id' => $coupon->id,
            'user_id' => $buyer->id,
            'transaction_id' => $order->id,
        ]);

        $this->artisan('orders:expire')->assertExitCode(0);
        // Menjalankan scheduler lagi tidak boleh menggandakan refund/notifikasi.
        $this->artisan('orders:expire')->assertExitCode(0);

        $this->assertSame('cancelled', $order->refresh()->status);
        $this->assertSame('EXPIRED', $order->payment_status);
        $this->assertSame(0, $product->refresh()->reserved_stock);
        $this->assertSame(30, $buyer->refresh()->points);
        $this->assertSame(0, $coupon->refresh()->used_count);
        $this->assertDatabaseMissing('coupon_usages', ['transaction_id' => $order->id]);
        $this->assertDatabaseHas('points_ledger', [
            'transaction_id' => $order->id,
            'type' => 'refund',
            'points' => 10,
        ]);
        $this->assertDatabaseHas('app_notifications', [
            'user_id' => $buyer->id,
            'type' => 'order_cancelled',
        ]);
        $this->assertSame(1, PointsLedger::where('transaction_id', $order->id)
            ->where('type', 'refund')
            ->count());
    }

    public function test_paid_order_is_never_expired_even_if_ordered_long_ago(): void
    {
        $buyer = $this->user('buyer.paid.expiry@example.com');
        $seller = $this->user('seller.paid.expiry@example.com', 'seller');
        $product = $this->product($seller);
        $order = $this->order($buyer, $product, [
            'payment_status' => 'PAID',
            'ordered_at' => now()->subDays(3),
        ]);

        $this->artisan('orders:expire')->assertExitCode(0);

        $this->assertSame('pending', $order->refresh()->status);
        $this->assertSame('PAID', $order->payment_status);
    }

    public function test_checkout_rejects_order_that_passed_payment_deadline(): void
    {
        $buyer = $this->user('buyer.checkout.expiry@example.com');
        $seller = $this->user('seller.checkout.expiry@example.com', 'seller');
        $product = $this->product($seller);
        $order = $this->order($buyer, $product);

        Sanctum::actingAs($buyer);

        $this->postJson('/api/checkout', ['order_id' => $order->id])
            ->assertStatus(422)
            ->assertJsonPath('success', false)
            ->assertJsonPath('message', 'Batas waktu pembayaran 24 jam sudah lewat. Silakan buat pesanan baru.');
    }

    public function test_fresh_unpaid_order_is_not_expired(): void
    {
        $buyer = $this->user('buyer.fresh.expiry@example.com');
        $seller = $this->user('seller.fresh.expiry@example.com', 'seller');
        $product = $this->product($seller);
        $order = $this->order($buyer, $product, ['ordered_at' => now()->subHours(23)]);

        $this->artisan('orders:expire')->assertExitCode(0);

        $this->assertSame('pending', $order->refresh()->status);
    }
}
