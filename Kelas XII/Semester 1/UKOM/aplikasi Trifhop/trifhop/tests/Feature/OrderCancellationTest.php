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
use App\Services\PaymentRefundService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class OrderCancellationTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $email, string $role = 'customer'): User
    {
        return User::create([
            'name' => ucfirst($role) . ' Test',
            'email' => $email,
            'password' => Hash::make('rahasia123'),
            'role' => $role,
        ]);
    }

    private function product(User $seller, int $stock = 5, int $reserved = 0): Product
    {
        $category = Category::create([
            'name' => 'Kategori Test ' . uniqid(),
            'slug' => 'kategori-test-' . uniqid(),
            'is_active' => true,
        ]);

        return Product::create([
            'user_id' => $seller->id,
            'category_id' => $category->id,
            'name' => 'Produk Test Cancel',
            'description' => 'Untuk pengujian pembatalan.',
            'price' => 50000,
            'stock' => $stock,
            'reserved_stock' => $reserved,
            'condition' => 'used',
            'image_url' => 'https://example.com/test.jpg',
            'status' => 'available',
            'review_status' => 'approved',
        ]);
    }

    private function order(User $buyer, Product $product, array $overrides = []): Transaction
    {
        $order = Transaction::create(array_merge([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFCANCEL' . strtoupper(substr(md5(uniqid()), 0, 8)),
            'total_price' => 50000,
            'status' => 'pending',
            'payment_status' => 'UNPAID',
            'customer_name' => $buyer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Test No. 1',
            'ordered_at' => now(),
        ], $overrides));

        TransactionDetail::create([
            'transaction_id' => $order->id,
            'product_id' => $product->id,
            'price_at_purchase' => 50000,
            'quantity' => 1,
            'variant' => 'Test',
            'stock_reserved' => (bool) ($overrides['stock_reserved'] ?? true),
            'stock_decremented' => (bool) ($overrides['stock_decremented'] ?? false),
        ]);

        return $order;
    }

    public function test_buyer_can_cancel_pending_order_and_stock_reservation_is_released(): void
    {
        $buyer = $this->user('buyer.cancel@example.com');
        $seller = $this->user('seller.cancel@example.com', 'seller');
        $product = $this->product($seller, 5, 2);
        $buyer->update(['points' => 20]);
        $order = $this->order($buyer, $product, ['points_used' => 10, 'points_discount' => 5000]);

        Sanctum::actingAs($buyer);

        $this->postJson("/api/orders/{$order->id}/cancel")
            ->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.status', 'cancelled');

        $this->assertSame('cancelled', $order->refresh()->status);
        $this->assertSame(1, $product->refresh()->reserved_stock);
        $this->assertSame(5, $product->stock);
        $this->assertSame(30, $buyer->refresh()->points);
        $this->assertDatabaseHas('points_ledger', [
            'transaction_id' => $order->id,
            'type' => 'refund',
            'points' => 10,
        ]);
        $this->assertDatabaseHas('app_notifications', [
            'user_id' => $buyer->id,
            'type' => 'order_cancelled',
        ]);
    }

    public function test_buyer_cannot_cancel_order_that_seller_already_packed(): void
    {
        $buyer = $this->user('buyer.packed@example.com');
        $seller = $this->user('seller.packed@example.com', 'seller');
        $product = $this->product($seller);
        $order = $this->order($buyer, $product, ['status' => 'packed']);

        Sanctum::actingAs($buyer);

        $this->postJson("/api/orders/{$order->id}/cancel")
            ->assertStatus(422)
            ->assertJsonPath('success', false);

        $this->assertSame('packed', $order->refresh()->status);
    }

    public function test_buyer_cannot_cancel_another_users_order(): void
    {
        $buyer = $this->user('buyer.owner@example.com');
        $other = $this->user('buyer.other@example.com');
        $seller = $this->user('seller.owner@example.com', 'seller');
        $order = $this->order($buyer, $this->product($seller));

        Sanctum::actingAs($other);

        $this->postJson("/api/orders/{$order->id}/cancel")->assertNotFound();
        $this->assertSame('pending', $order->refresh()->status);
    }

    public function test_admin_cancel_paid_order_marks_refund_manual_then_can_mark_it_refunded(): void
    {
        config(['services.midtrans.server_key' => null]);

        $buyer = $this->user('buyer.paid@example.com');
        $admin = $this->user('admin.cancel@example.com', 'admin');
        $seller = $this->user('seller.paid@example.com', 'seller');
        $product = $this->product($seller, 5, 0);
        $order = $this->order($buyer, $product, [
            'status' => 'packed',
            'payment_status' => 'PAID',
            'stock_decremented' => true,
            'stock_reserved' => false,
        ]);

        $this->actingAs($admin)
            ->post("/admin/orders/{$order->id}/cancel")
            ->assertRedirect("/admin/orders/{$order->id}");

        $order->refresh();
        $this->assertSame('cancelled', $order->status);
        $this->assertSame('PAID', $order->payment_status);
        $this->assertSame('manual', $order->refund_status);
        $this->assertSame(50000, (int) $order->refund_amount);
        $this->assertSame(6, $product->refresh()->stock);

        $this->actingAs($admin)
            ->get("/admin/orders/{$order->id}")
            ->assertOk()
            ->assertSee('Refund manual')
            ->assertSee('Tandai Refund Selesai');

        $this->actingAs($admin)
            ->post("/admin/orders/{$order->id}/mark-refunded")
            ->assertRedirect();

        $order->refresh();
        $this->assertSame('REFUNDED', $order->payment_status);
        $this->assertSame('succeeded', $order->refund_status);
        $this->assertNotNull($order->refunded_at);
        $this->assertSame('manual-admin', $order->refund_reference);
        $this->assertDatabaseHas('app_notifications', [
            'user_id' => $buyer->id,
            'type' => 'order_refunded',
        ]);
    }

    public function test_late_payment_after_cancellation_does_not_restore_stock_twice_and_requests_refund(): void
    {
        config(['services.midtrans.server_key' => 'test-server-key']);

        $buyer = $this->user('buyer.late@example.com');
        $seller = $this->user('seller.late@example.com', 'seller');
        $product = $this->product($seller, 5, 0);
        $midtransOrderId = 'MID-LATE-' . uniqid();
        $order = $this->order($buyer, $product, [
            'status' => 'cancelled',
            'payment_status' => 'UNPAID',
            'midtrans_order_id' => $midtransOrderId,
            'stock_reserved' => false,
            'stock_decremented' => false,
        ]);

        $this->mock(PaymentRefundService::class, function ($mock): void {
            $mock->shouldReceive('refund')->once()->andReturnUsing(function (Transaction $order): array {
                $order->update([
                    'payment_status' => 'REFUNDED',
                    'refund_status' => 'succeeded',
                ]);

                return [
                    'attempted' => true,
                    'status' => 'succeeded',
                    'message' => 'Dana berhasil direfund.',
                ];
            });
        });

        $grossAmount = '50000.00';
        $payload = [
            'order_id' => $midtransOrderId,
            'transaction_status' => 'settlement',
            'gross_amount' => $grossAmount,
            'signature_key' => hash('sha512', $midtransOrderId . 'settlement' . $grossAmount . 'test-server-key'),
        ];

        $this->postJson('/api/midtrans/notification', $payload)
            ->assertOk()
            ->assertJsonPath('success', true);

        // Notifikasi settlement duplikat tidak boleh memicu refund kedua.
        $this->postJson('/api/midtrans/notification', $payload)
            ->assertOk()
            ->assertJsonPath('success', true);

        $this->assertSame(5, $product->refresh()->stock);
        $this->assertSame('REFUNDED', $order->refresh()->payment_status);
        $this->assertSame(0, $product->reserved_stock);
        $this->assertDatabaseHas('app_notifications', [
            'user_id' => $buyer->id,
            'type' => 'order_refunded',
        ]);
    }

    public function test_expire_notification_cancels_order_and_restores_points_and_coupon_once(): void
    {
        config(['services.midtrans.server_key' => 'test-server-key']);

        $buyer = $this->user('buyer.expire.notify@example.com');
        $seller = $this->user('seller.expire.notify@example.com', 'seller');
        $product = $this->product($seller, 5, 1);
        $buyer->update(['points' => 20]);

        $coupon = Coupon::create([
            'code' => 'NOTIFY10',
            'type' => 'fixed',
            'value' => 5000,
            'minimum_purchase' => 0,
            'used_count' => 1,
            'is_active' => true,
            'per_user_limit' => 1,
        ]);

        $midtransOrderId = 'MID-EXPIRE-' . uniqid();
        $order = $this->order($buyer, $product, [
            'midtrans_order_id' => $midtransOrderId,
            'coupon_code' => $coupon->code,
            'points_used' => 10,
            'points_discount' => 5000,
        ]);

        CouponUsage::create([
            'coupon_id' => $coupon->id,
            'user_id' => $buyer->id,
            'transaction_id' => $order->id,
        ]);

        $grossAmount = '50000.00';
        $payload = [
            'order_id' => $midtransOrderId,
            'transaction_status' => 'expire',
            'gross_amount' => $grossAmount,
            'signature_key' => hash('sha512', $midtransOrderId . 'expire' . $grossAmount . 'test-server-key'),
        ];

        $this->postJson('/api/midtrans/notification', $payload)->assertOk();
        $this->postJson('/api/midtrans/notification', $payload)->assertOk();

        $this->assertSame('cancelled', $order->refresh()->status);
        $this->assertSame('EXPIRED', $order->payment_status);
        $this->assertSame(0, $product->refresh()->reserved_stock);
        $this->assertSame(30, $buyer->refresh()->points);
        $this->assertSame(0, $coupon->refresh()->used_count);
        $this->assertDatabaseMissing('coupon_usages', ['transaction_id' => $order->id]);
        $this->assertSame(1, PointsLedger::where('transaction_id', $order->id)
            ->where('type', 'refund')
            ->count());
    }

    public function test_finished_order_cannot_be_cancelled(): void
    {
        $buyer = $this->user('buyer.finished@example.com');
        $admin = $this->user('admin.finished@example.com', 'admin');
        $seller = $this->user('seller.finished@example.com', 'seller');
        $order = $this->order($buyer, $this->product($seller), ['status' => 'finished']);

        $this->actingAs($admin)
            ->post("/admin/orders/{$order->id}/cancel")
            ->assertSessionHas('error');

        $this->assertSame('finished', $order->refresh()->status);
        $this->assertNull($order->refund_status);
    }
}