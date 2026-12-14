<?php

namespace Tests\Feature;

use App\Models\Auction;
use App\Models\AuctionBid;
use App\Models\Category;
use App\Models\Product;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class AuctionBidHistoryTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $name, string $email): User
    {
        return User::create([
            'name' => $name,
            'email' => $email,
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);
    }

    public function test_auction_detail_returns_current_round_bid_history_with_bidder_names(): void
    {
        $seller = $this->user('Penjual Lelang', 'seller.riwayat@example.com');
        $firstBidder = $this->user('Rfffdd 3012', 'bidder.satu@example.com');
        $secondBidder = $this->user('rafi', 'bidder.dua@example.com');

        $category = Category::create([
            'name' => 'Kategori Riwayat',
            'slug' => 'kategori-riwayat-' . uniqid(),
            'is_active' => true,
        ]);

        $product = Product::create([
            'user_id' => $seller->id,
            'category_id' => $category->id,
            'name' => 'Hoodie Lelang Riwayat',
            'description' => 'Produk untuk pengujian riwayat penawaran.',
            'price' => 50000,
            'stock' => 1,
            'condition' => 'used',
            'image_url' => 'https://example.com/hoodie.jpg',
            'status' => 'available',
            'sale_type' => 'auction',
            'review_status' => 'approved',
        ]);

        $auction = Auction::create([
            'product_id' => $product->id,
            'seller_id' => $seller->id,
            'start_price' => 50000,
            'current_price' => 75000,
            'min_increment' => 10000,
            'duration_days' => 3,
            'starts_at' => now()->subHour(),
            'ends_at' => now()->addDay(),
            'status' => 'active',
            'round' => 1,
            'bids_count' => 2,
            'current_winner_id' => $secondBidder->id,
        ]);

        AuctionBid::create([
            'auction_id' => $auction->id,
            'user_id' => $firstBidder->id,
            'amount' => 65000,
            'status' => 'outbid',
            'round' => 1,
            'created_at' => now()->subMinutes(5),
        ]);

        AuctionBid::create([
            'auction_id' => $auction->id,
            'user_id' => $secondBidder->id,
            'amount' => 75000,
            'status' => 'active',
            'round' => 1,
            'created_at' => now()->subMinute(),
        ]);

        // Bid dari ronde sebelumnya tidak boleh ikut tampil.
        AuctionBid::create([
            'auction_id' => $auction->id,
            'user_id' => $firstBidder->id,
            'amount' => 55000,
            'status' => 'outbid',
            'round' => 0,
            'created_at' => now()->subDay(),
        ]);

        $this->getJson("/api/auctions/{$auction->id}")
            ->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonCount(2, 'data.bids')
            ->assertJsonPath('data.bids.0.user_name', 'rafi')
            ->assertJsonPath('data.bids.0.amount', 75000)
            ->assertJsonPath('data.bids.1.user_name', 'Rfffdd 3012')
            ->assertJsonPath('data.bids.1.amount', 65000);
    }
}
