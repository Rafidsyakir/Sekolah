<?php

namespace Tests\Feature;

use App\Models\Category;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\User;
use App\Models\Wallet;
use App\Models\WalletTransaction;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Storage;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class ConsignmentWalletTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $email, string $role = 'customer'): User
    {
        return User::create([
            'name' => ucfirst(str_replace(['.', '@'], ' ', explode('@', $email)[0])),
            'email' => $email,
            'password' => Hash::make('rahasia123'),
            'role' => $role,
        ]);
    }

    private function category(): Category
    {
        return Category::firstOrCreate(
            ['slug' => 'jackets'],
            ['name' => 'Jackets']
        );
    }

    private function product(User $seller, array $overrides = []): Product
    {
        return Product::create(array_merge([
            'user_id' => $seller->id,
            'category_id' => $this->category()->id,
            'name' => 'Vintage Denim Jacket',
            'description' => 'Kondisi mulus',
            'price' => 150000,
            'stock' => 1,
            'reserved_stock' => 0,
            'condition' => 'good',
            'size' => 'M',
            'image_url' => '/images/products/test.jpg',
            'status' => 'available',
            'review_status' => 'approved',
        ], $overrides));
    }

    public function test_public_catalog_only_returns_approved_available_products(): void
    {
        $seller = $this->user('seller@example.com');

        $approved = $this->product($seller, ['name' => 'Approved Item']);
        $this->product($seller, ['name' => 'Pending Item', 'review_status' => 'pending_review']);
        $this->product($seller, ['name' => 'Rejected Item', 'review_status' => 'rejected']);
        $this->product($seller, ['name' => 'Sold Out Item', 'status' => 'sold_out']);

        $response = $this->getJson('/api/products');

        $response->assertOk()->assertJsonPath('success', true);
        $ids = collect($response->json('data'))->pluck('id');

        $this->assertTrue($ids->contains($approved->id));
        $this->assertCount(1, $ids);
    }

    public function test_seller_can_submit_consignment_product_as_pending_review(): void
    {
        Storage::fake('public');
        $seller = $this->user('seller.submit@example.com');
        Sanctum::actingAs($seller);

        $response = $this->post('/api/products', [
            'name' => 'Kemeja Flanel',
            'category_id' => $this->category()->id,
            'price' => 85000,
            'condition' => 'like_new',
            'description' => 'Jarang dipakai, bahan masih tebal dan tanpa noda.',
            'size' => 'L',
            'stock' => 1,
            'weight' => 500,
            'image' => UploadedFile::fake()->image('flannel.jpg', 800, 800),
        ], ['Accept' => 'application/json']);

        $response->assertStatus(201)
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.review_status', 'pending_review');

        $this->assertDatabaseHas('products', [
            'name' => 'Kemeja Flanel',
            'user_id' => $seller->id,
            'review_status' => 'pending_review',
        ]);
    }

    public function test_confirm_received_credits_seller_wallet_exactly_once(): void
    {
        $buyer = $this->user('buyer@example.com');
        $seller = $this->user('seller.wallet@example.com');
        $product = $this->product($seller);

        $order = Transaction::create([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFTESTWALLET01',
            'total_price' => 150000,
            'status' => 'sent',
            'payment_status' => 'PAID',
            'customer_name' => 'Buyer',
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Test',
            'ordered_at' => now(),
        ]);

        $detail = $order->details()->create([
            'product_id' => $product->id,
            'price_at_purchase' => 150000,
            'quantity' => 1,
        ]);

        Sanctum::actingAs($buyer);

        $this->postJson("/api/orders/{$order->id}/confirm-received")
            ->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonPath('credited_total', 150000);

        $order->refresh();
        $this->assertSame('finished', $order->status);
        $this->assertNotNull($order->finished_at);

        $wallet = Wallet::where('user_id', $seller->id)->first();
        $this->assertNotNull($wallet);
        $this->assertEquals(150000, (float) $wallet->balance);

        $this->assertDatabaseHas('wallet_transactions', [
            'wallet_id' => $wallet->id,
            'type' => 'credit',
            'reference_type' => 'transaction_detail',
            'reference_id' => $detail->id,
        ]);

        // Second confirmation must be idempotent and must not double-credit.
        $this->postJson("/api/orders/{$order->id}/confirm-received")
            ->assertOk()
            ->assertJsonPath('already_confirmed', true);

        $this->assertEquals(150000, (float) $wallet->refresh()->balance);
        $this->assertSame(1, WalletTransaction::where('wallet_id', $wallet->id)->count());
    }

    public function test_unpaid_order_cannot_be_confirmed_received(): void
    {
        $buyer = $this->user('buyer.unpaid@example.com');
        $seller = $this->user('seller.unpaid@example.com');
        $product = $this->product($seller);

        $order = Transaction::create([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFTESTUNPAID01',
            'total_price' => 150000,
            'status' => 'sent',
            'payment_status' => 'UNPAID',
            'customer_name' => 'Buyer',
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Test',
            'ordered_at' => now(),
        ]);

        $order->details()->create([
            'product_id' => $product->id,
            'price_at_purchase' => 150000,
            'quantity' => 1,
        ]);

        Sanctum::actingAs($buyer);

        $this->postJson("/api/orders/{$order->id}/confirm-received")
            ->assertStatus(422)
            ->assertJsonPath('success', false);

        $this->assertSame('sent', $order->refresh()->status);
        $this->assertNull(Wallet::where('user_id', $seller->id)->first());
    }

    public function test_seller_products_include_purchase_status(): void
    {
        $seller = $this->user('seller.status@example.com');
        $buyer = $this->user('buyer.status@example.com');
        $product = $this->product($seller, ['name' => 'Sold Status Jacket']);

        $order = Transaction::create([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFSTATUS01',
            'total_price' => 150000,
            'status' => 'sent',
            'payment_status' => 'PAID',
            'customer_name' => 'Buyer',
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Status',
            'ordered_at' => now(),
        ]);
        $order->details()->create([
            'product_id' => $product->id,
            'price_at_purchase' => 150000,
            'quantity' => 1,
        ]);

        Sanctum::actingAs($seller);
        $this->getJson('/api/my-products')
            ->assertOk()
            ->assertJsonPath('data.0.sold_count', 1)
            ->assertJsonPath('data.0.sale_status', 'shipped')
            ->assertJsonPath('data.0.is_credited', false);
    }

    public function test_wallet_endpoint_returns_balance_and_ledger(): void
    {
        $seller = $this->user('seller.ledger@example.com');
        $wallet = Wallet::create(['user_id' => $seller->id, 'balance' => 0]);

        WalletTransaction::create([
            'wallet_id' => $wallet->id,
            'user_id' => $seller->id,
            'type' => 'credit',
            'amount' => 50000,
            'balance_after' => 50000,
            'status' => 'completed',
            'description' => 'Penjualan produk',
        ]);
        $wallet->update(['balance' => 50000]);

        Sanctum::actingAs($seller);

        $this->getJson('/api/wallet')
            ->assertOk()
            ->assertJsonPath('data.balance', 50000)
            ->assertJsonCount(1, 'data.transactions');
    }

    public function test_withdraw_reduces_wallet_balance(): void
    {
        $seller = $this->user('seller.withdraw@example.com');
        $wallet = Wallet::create(['user_id' => $seller->id, 'balance' => 100000]);

        Sanctum::actingAs($seller);

        $this->postJson('/api/wallet/withdraw', [
            'amount' => 40000,
            'bank_name' => 'BCA',
            'account_number' => '1234567890',
            'account_name' => 'Seller Name',
        ])->assertOk()->assertJsonPath('data.wallet.balance', 60000);

        $this->assertEquals(60000, (float) $wallet->refresh()->balance);
        $this->assertDatabaseHas('wallet_transactions', [
            'wallet_id' => $wallet->id,
            'type' => 'debit',
            'amount' => 40000,
        ]);
    }
}
