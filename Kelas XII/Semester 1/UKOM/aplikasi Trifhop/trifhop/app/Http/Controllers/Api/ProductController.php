<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\ProductResource;
use App\Models\Product;
use Illuminate\Http\Request;

class ProductController extends Controller
{
    /**
     * Katalog publik: hanya produk approved + available.
     */
    public function index(Request $request)
    {
        try {
            $query = Product::with(['category', 'seller', 'variants'])
                ->where('review_status', 'approved')
                ->where('status', 'available')
                ->where('sale_type', 'fixed')
                ->whereColumn('stock', '>', 'reserved_stock');

            if ($request->filled('seller_id')) {
                $query->where('user_id', $request->integer('seller_id'));
            }

            if ($request->filled('category_id')) {
                $query->where('category_id', $request->integer('category_id'));
            }

            if ($request->filled('search')) {
                $search = trim((string) $request->query('search'));
                $query->where(function ($q) use ($search): void {
                    $q->where('name', 'like', "%{$search}%")
                        ->orWhere('description', 'like', "%{$search}%")
                        ->orWhere('brand', 'like', "%{$search}%");
                });
            }

            if ($request->filled('condition')) {
                $query->where('condition', $request->query('condition'));
            }

            if ($request->filled('size')) {
                $query->where('size', $request->query('size'));
            }

            if ($request->filled('min_price')) {
                $query->where('price', '>=', $request->query('min_price'));
            }
            if ($request->filled('max_price')) {
                $query->where('price', '<=', $request->query('max_price'));
            }

            $allowedSorts = ['created_at', 'price', 'name', 'purchase_count'];
            $sortBy = in_array($request->query('sort_by'), $allowedSorts, true)
                ? $request->query('sort_by')
                : 'created_at';
            $sortOrder = strtolower((string) $request->query('sort_order', 'desc')) === 'asc' ? 'asc' : 'desc';
            $query->orderBy($sortBy, $sortOrder);

            $products = $query->get();

            return response()->json([
                'success' => true,
                'message' => 'Products retrieved successfully',
                'data' => ProductResource::collection($products),
            ]);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Failed to fetch products',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }

    /**
     * Detail produk publik. Produk yang belum disetujui tetap bisa dilihat
     * oleh pemiliknya (dan admin) agar pratinjau dari "Barang Jualan Saya" berfungsi.
     */
    public function show(Request $request, $id)
    {
        try {
            $product = Product::with(['category', 'seller', 'variants', 'auction'])->find($id);

            if (!$product) {
                return response()->json([
                    'success' => false,
                    'message' => 'Product not found',
                ], 404);
            }

            if (($product->review_status ?? 'approved') !== 'approved') {
                $viewer = $request->user('sanctum');
                $isOwner = $viewer && (int) $viewer->id === (int) $product->user_id;
                $isAdmin = $viewer && ($viewer->role ?? null) === 'admin';

                if (!$isOwner && !$isAdmin) {
                    return response()->json([
                        'success' => false,
                        'message' => 'Product not found',
                    ], 404);
                }
            }

            return response()->json([
                'success' => true,
                'message' => 'Product retrieved successfully',
                'data' => new ProductResource($product),
            ]);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Failed to fetch product',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }

    /**
     * Produk berdasarkan slug kategori.
     */
    public function byCategory($categorySlug)
    {
        try {
            $products = Product::with(['category', 'seller'])
                ->whereHas('category', function ($query) use ($categorySlug): void {
                    $query->where('slug', $categorySlug);
                })
                ->where('review_status', 'approved')
                ->where('status', 'available')
                ->where('sale_type', 'fixed')
                ->whereColumn('stock', '>', 'reserved_stock')
                ->latest()
                ->get();

            return response()->json([
                'success' => true,
                'message' => 'Products retrieved successfully',
                'data' => ProductResource::collection($products),
            ]);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Failed to fetch products',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }
}
