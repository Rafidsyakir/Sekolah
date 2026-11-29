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

        if (!$seller || $seller->isAdmin()) {
            return response()->json([
                'success' => false,
                'message' => 'Toko tidak ditemukan',
            ], 404);
        }

        $products = Product::with(['category', 'seller'])
            ->where('user_id', $seller->id)
            ->where('review_status', 'approved')
            ->where('status', 'available')
            ->whereColumn('stock', '>', 'reserved_stock')
            ->latest()
            ->get();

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