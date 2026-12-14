<?php

namespace Tests\Feature;

use App\Models\Category;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\TransactionDetail;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class SellerOrderPaymentGuardTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $email, string $role = 'customer'): User
    {
        return User::create([
            'name' => ucfirst($role) . ' Guard',
            'email' => $email,
            'password' => Hash::make('Rahasia#123'),
            'role' => $role,
        ]);
    }

    private function order(User $seller, User $buyer, string $paymentStatus = 'UNPAID'): Transaction
    {
        $category = Category::create([
            'name' => 'Kategori Guard ' . uniqid(),
            'slug' => 'kategori-guard-' . uniqid(),
            'is_active' => true,
        ]);

        $product = Product::create([
            'user_id' => $seller->id,
            'category_id' => $category->id,
            'name' => 'Produk Guard',
            'description' => 'Produk untuk pengujian status.',
            'price' => 50000,
            'stock' => 1,
            'condition' => 'new',
            'image_url' => 'https://example.com/guard.jpg',
            'status' => 'available',
            'review_status' => 'approved',
        ]);

        $order = Transaction::create([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFGUARD' . strtoupper(substr(md5(uniqid()), 0, 8)),
            'total_price' => 70000,
            'status' => 'pending',
            'payment_status' => $paymentStatus,
            'customer_name' => $buyer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Guard No. 1',
            'ordered_at' => now(),
        ]);

        TransactionDetail::create([
            'transaction_id' => $order->id,
            'product_id' => $product->id,
            'price_at_purchase' => 50000,
            'quantity' => 1,
            'stock_reserved' => true,
            'stock_decremented' => false,
        ]);

        return $order;
    }

    public function test_seller_cannot_pack_or_ship_unpaid_order(): void
    {
        $seller = $this->user('seller.guard@example.com', 'seller');
        $buyer = $this->user('buyer.guard@example.com');
        $order = $this->order($seller, $buyer);

        Sanctum::actingAs($seller);

        $this->postJson("/api/seller/orders/{$order->id}/packed")
            ->assertStatus(422)
            ->assertJsonPath('success', false);

        $this->postJson("/api/seller/orders/{$order->id}/shipping", [
            'courier' => 'JNE',
            'courier_service' => 'REG',
            'tracking_number' => 'JNE123',
        ])
            ->assertStatus(422)
            ->assertJsonPath('success', false);

        $this->assertSame('pending', $order->refresh()->status);
    }

    public function test_seller_can_pack_paid_order(): void
    {
        $seller = $this->user('seller.paid.guard@example.com', 'seller');
        $buyer = $this->user('buyer.paid.guard@example.com');
        $order = $this->order($seller, $buyer, 'PAID');

        Sanctum::actingAs($seller);

        $this->postJson("/api/seller/orders/{$order->id}/packed")
            ->assertOk()
            ->assertJsonPath('success', true);

        $this->assertSame('packed', $order->refresh()->status);
    }
}
