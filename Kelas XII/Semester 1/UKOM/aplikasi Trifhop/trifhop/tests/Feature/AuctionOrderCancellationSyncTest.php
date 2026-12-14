<?php

namespace Tests\Feature;

use App\Models\Auction;
use App\Models\Category;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\TransactionDetail;
use App\Models\User;
use App\Services\AuctionService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class AuctionOrderCancellationSyncTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $email, string $role = 'customer'): User
    {
        return User::create([
            'name' => ucfirst($role) . ' Lelang',
            'email' => $email,
            'password' => Hash::make('rahasia123'),
            'role' => $role,
        ]);
    }

    private function auctionOrder(User $seller, User $buyer, string $status = 'pending'): array
    {
        $category = Category::create([
            'name' => 'Kategori Lelang ' . uniqid(),
            'slug' => 'kategori-lelang-' . uniqid(),
            'is_active' => true,
        ]);

        $product = Product::create([
            'user_id' => $seller->id,
            'category_id' => $category->id,
            'name' => 'Kamera Analog Canon Uji',
            'description' => 'Barang lelang untuk pengujian.',
            'price' => 150000,
            'stock' => 0,
            'condition' => 'used',
            'image_url' => 'https://example.com/kamera.jpg',
            'status' => 'sold_out',
            'sale_type' => 'auction',
            'review_status' => 'approved',
        ]);

        $auction = Auction::create([
            'product_id' => $product->id,
            'seller_id' => $seller->id,
            'start_price' => 100000,
            'current_price' => 150000,
            'min_increment' => 5000,
            'duration_days' => 3,
            'starts_at' => now()->subDays(2),
            'ends_at' => now()->subDay(),
            'original_ends_at' => now()->subDay(),
            'status' => 'ended',
            'bids_count' => 1,
            'current_winner_id' => $buyer->id,
            'winner_id' => $buyer->id,
            'closed_at' => now()->subDay(),
            'payment_deadline' => now()->subHour(),
        ]);

        $order = Transaction::create([
            'user_id' => $buyer->id,
            'invoice_code' => 'TRFLELANG' . strtoupper(substr(md5(uniqid()), 0, 8)),
            'total_price' => 170000,
            'status' => $status,
            'order_type' => 'auction',
            'auction_id' => $auction->id,
            'payment_status' => 'UNPAID',
            'customer_name' => $buyer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Lelang No. 1',
            'ordered_at' => now()->subDay(),
        ]);

        TransactionDetail::create([
            'transaction_id' => $order->id,
            'product_id' => $product->id,
            'price_at_purchase' => 150000,
            'quantity' => 1,
            'stock_reserved' => false,
            'stock_decremented' => true,
            'stock_restored' => false,
        ]);

        $auction->update(['order_id' => $order->id]);

        return [$auction, $order, $product];
    }

    public function test_cancelling_auction_order_moves_auction_out_of_waiting_payment(): void
    {
        $seller = $this->user('seller.lelang@example.com', 'seller');
        $buyer = $this->user('buyer.lelang@example.com');
        [$auction, $order, $product] = $this->auctionOrder($seller, $buyer);

        Sanctum::actingAs($buyer);

        $this->postJson("/api/orders/{$order->id}/cancel")
            ->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.status', 'cancelled');

        $auction->refresh();
        $this->assertSame('unsold', $auction->status);
        $this->assertNull($auction->winner_id);
        $this->assertNull($auction->winning_bid_id);
        $this->assertNull($auction->payment_deadline);
        $this->assertSame('available', $product->refresh()->status);
        $this->assertSame(1, $product->stock);
        $this->assertTrue((bool) $order->refresh()->details()->first()->stock_restored);
    }

    public function test_unpaid_auction_winner_is_expired_and_stock_audit_is_synced(): void
    {
        $seller = $this->user('seller.expired@example.com', 'seller');
        $buyer = $this->user('buyer.expired@example.com');
        [$auction, $order, $product] = $this->auctionOrder($seller, $buyer);

        $expired = app(AuctionService::class)->expireUnpaidWinners();

        $this->assertSame(1, $expired);
        $this->assertSame('cancelled', $order->refresh()->status);
        $this->assertSame('EXPIRED', $order->payment_status);
        $this->assertSame('unsold', $auction->refresh()->status);
        $this->assertNull($auction->payment_deadline);
        $this->assertSame(1, $product->refresh()->stock);
        $this->assertSame(0, $product->purchase_count);

        $detail = $order->details()->first();
        $this->assertFalse((bool) $detail->stock_decremented);
        $this->assertTrue((bool) $detail->stock_restored);
    }

    public function test_admin_auction_list_repairs_auction_for_already_cancelled_order(): void
    {
        $admin = $this->user('admin.lelang@example.com', 'admin');
        $seller = $this->user('seller.batal@example.com', 'seller');
        $buyer = $this->user('buyer.batal@example.com');
        [$auction, $order, $product] = $this->auctionOrder($seller, $buyer, 'cancelled');

        // Simulasikan data lama: pesanan sudah dibatalkan tetapi lelang
        // masih berstatus ended dan produk belum dikembalikan.
        $auction->update(['status' => 'ended']);

        $this->actingAs($admin)
            ->get('/admin/auctions?status=unpaid')
            ->assertOk()
            ->assertDontSee($product->name);

        $this->assertSame('unsold', $auction->refresh()->status);
        $this->assertNull($auction->winner_id);
        $this->assertSame('available', $product->refresh()->status);
        $this->assertSame($order->id, $auction->order_id);
    }
}
