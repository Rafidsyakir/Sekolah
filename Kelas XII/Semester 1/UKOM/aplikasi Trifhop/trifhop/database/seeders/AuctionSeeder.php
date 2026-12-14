<?php

namespace Database\Seeders;

use App\Models\Auction;
use App\Models\Category;
use App\Models\Product;
use App\Models\User;
use Illuminate\Database\Seeder;

class AuctionSeeder extends Seeder
{
    public function run(): void
    {
        $category = Category::first();
        if (!$category) {
            return;
        }

        $seller = User::where('role', 'customer')
            ->whereHas('products')
            ->first()
            ?? User::where('role', 'customer')->first()
            ?? User::first();

        if (!$seller) {
            return;
        }

        $template = Product::whereNotNull('image_url')->first();
        $image = $template?->image_url ?: '/images/logo.png';

        $items = [
            [
                'name' => 'Kamera Analog Canon AE-1',
                'description' => 'Kamera film legendaris tahun 1980-an. Body mulus, light seal sudah diganti, lensa 50mm f/1.8 jernih. Cocok untuk koleksi dan hunting foto analog.',
                'condition' => 'good',
                'price' => 850000,
                'increment' => 50000,
                'buyout' => 1500000,
                'duration' => 3,
            ],
            [
                'name' => 'Jaket Vintage Levi\'s 70500',
                'description' => 'Trucker jacket Levi\'s vintage original, denim indigo sudah pudar natural. Ukuran M, semua kancing lengkap, ada sedikit fading di bagian siku.',
                'condition' => 'good',
                'price' => 225000,
                'increment' => 15000,
                'buyout' => 450000,
                'duration' => 5,
            ],
            [
                'name' => 'Jam Tangan Seiko 5 Klasik',
                'description' => 'Seiko 5 automatic vintage, dial biru, strap kulit cokelat. Mesin berjalan normal, minus pemakaian wajar pada bezel.',
                'condition' => 'like-new',
                'price' => 375000,
                'increment' => 25000,
                'buyout' => null,
                'duration' => 3,
            ],
            [
                'name' => 'Topi Baseball Vintage Distressed',
                'description' => 'Topi baseball vintage dengan efek distressed natural. Strap adjustable, cocok untuk gaya kasual. Contoh lelang yang menunggu review admin.',
                'condition' => 'good',
                'price' => 65000,
                'increment' => 10000,
                'buyout' => 150000,
                'duration' => 2,
                'status' => 'pending_review',
            ],
        ];

        foreach ($items as $index => $item) {
            $isPending = ($item['status'] ?? 'active') === 'pending_review';
            $product = Product::firstOrCreate(
                ['name' => $item['name'], 'user_id' => $seller->id],
                [
                    'category_id' => $category->id,
                    'description' => $item['description'],
                    'price' => $item['price'],
                    'stock' => 1,
                    'reserved_stock' => 0,
                    'condition' => $item['condition'],
                    'size' => 'M',
                    'color' => null,
                    'brand' => null,
                    'image_url' => $image,
                    'additional_images' => [],
                    'status' => $isPending ? 'pending_review' : 'available',
                    'sale_type' => 'auction',
                    'review_status' => $isPending ? 'pending_review' : 'approved',
                    'is_featured' => $index === 0,
                ]
            );

            $product->update([
                'sale_type' => 'auction',
                'review_status' => $isPending ? 'pending_review' : 'approved',
                'status' => $isPending ? 'pending_review' : 'available',
                'stock' => 1,
                'price' => $item['price'],
            ]);

            Auction::updateOrCreate(
                ['product_id' => $product->id],
                [
                    'seller_id' => $seller->id,
                    'start_price' => $item['price'],
                    'current_price' => $item['price'],
                    'min_increment' => $item['increment'],
                    'buyout_price' => $item['buyout'],
                    'duration_days' => $item['duration'],
                    'starts_at' => $isPending ? null : now()->subHour(),
                    'ends_at' => $isPending ? null : now()->addDays($item['duration']),
                    'original_ends_at' => $isPending ? null : now()->addDays($item['duration']),
                    'status' => $isPending ? 'pending_review' : 'active',
                    'bids_count' => 0,
                ]
            );
        }
    }
}
