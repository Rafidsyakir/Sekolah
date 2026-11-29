<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\ProductResource;
use App\Models\Wishlist;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;

class WishlistController extends Controller
{
    public function index(Request $request)
    {
        $wishlists = Wishlist::with(['product.category', 'product.seller'])
            ->where('user_id', $request->user()->id)
            ->latest()
            ->get();

        $products = $wishlists->pluck('product')->filter()->values();

        return response()->json([
            'success' => true,
            'message' => 'Wishlist berhasil diambil',
            'data' => ProductResource::collection($products)->resolve($request),
        ]);
    }

    public function store(Request $request)
    {
        $validated = $request->validate([
            'product_id' => ['required', 'integer', Rule::exists('products', 'id')->whereNull('deleted_at')],
        ]);

        $wishlist = Wishlist::firstOrCreate([
            'user_id' => $request->user()->id,
            'product_id' => $validated['product_id'],
        ]);

        return response()->json([
            'success' => true,
            'message' => $wishlist->wasRecentlyCreated
                ? 'Produk ditambahkan ke wishlist'
                : 'Produk sudah ada di wishlist',
            'data' => ['product_id' => (int) $validated['product_id'], 'is_wishlisted' => true],
        ], $wishlist->wasRecentlyCreated ? 201 : 200);
    }

    public function destroy(Request $request, int $productId)
    {
        $deleted = Wishlist::where('user_id', $request->user()->id)
            ->where('product_id', $productId)
            ->delete();

        return response()->json([
            'success' => true,
            'message' => $deleted ? 'Produk dihapus dari wishlist' : 'Produk tidak ada di wishlist',
            'data' => ['product_id' => $productId, 'is_wishlisted' => false],
        ]);
    }

    public function sync(Request $request)
    {
        $validated = $request->validate([
            'product_ids' => ['array'],
            'product_ids.*' => ['integer', Rule::exists('products', 'id')->whereNull('deleted_at')],
        ]);

        foreach (array_unique($validated['product_ids'] ?? []) as $productId) {
            Wishlist::firstOrCreate([
                'user_id' => $request->user()->id,
                'product_id' => $productId,
            ]);
        }

        return $this->index($request);
    }
}
