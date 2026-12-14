<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\ProductResource;
use App\Models\Product;
use App\Models\ProductReview;
use App\Models\User;

class StoreController extends Controller
{
    /**
     * Profil toko publik penjual + produk yang sedang tayang.
     */
    public function show(int $id)
    {
        $seller = User::find($id);

        if (!$seller) {
            return response()->json([
                'success' => false,
                'message' => 'Toko tidak ditemukan',
            ], 404);
        }

        // Produk jual langsung di toko.
        $fixedProducts = Product::with(['category', 'seller', 'auction'])
            ->where('user_id', $seller->id)
            ->where('review_status', 'approved')
            ->where('status', 'available')
            ->where('sale_type', 'fixed')
            ->whereColumn('stock', '>', 'reserved_stock')
            ->latest()
            ->get();

        // Produk lelang yang masih berjalan juga tampil di halaman toko.
        $auctionProducts = Product::with(['category', 'seller', 'auction'])
            ->where('user_id', $seller->id)
            ->where('review_status', 'approved')
            ->where('sale_type', 'auction')
            ->whereHas('auction', function ($query): void {
                $query->where('status', 'active')->where('ends_at', '>', now());
            })
            ->latest()
            ->get();

        $products = $fixedProducts->concat($auctionProducts)->values();

        // Kartu toko menampilkan harga penawaran terkini untuk produk lelang.
        $products->each(function (Product $product): void {
            if ($product->sale_type === 'auction' && $product->auction) {
                $product->price = (int) ($product->auction->current_price ?? $product->price);
            }
        });

        $reviews = ProductReview::query()
            ->whereHas('product', function ($query) use ($seller): void {
                $query->where('user_id', $seller->id);
            });

        $reviewCount = (clone $reviews)->count();
        $rating = $reviewCount > 0 ? round((float) (clone $reviews)->avg('rating'), 2) : 0.0;

        return response()->json([
            'success' => true,
            'message' => 'Toko berhasil diambil',
            'data' => [
                'seller' => [
                    'id' => (int) $seller->id,
                    'name' => $seller->name ?: 'Penjual Trifhop',
                    'joined_at' => optional($seller->created_at)->toIso8601String(),
                    'product_count' => $products->count(),
                    'sold_count' => (int) Product::where('user_id', $seller->id)->sum('purchase_count'),
                    'rating' => $rating,
                    'review_count' => $reviewCount,
                ],
                'products' => ProductResource::collection($products)->resolve(request()),
            ],
        ]);
    }
}