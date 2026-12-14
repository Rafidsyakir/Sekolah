<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\AuctionResource;
use App\Models\Address;
use App\Models\Auction;
use App\Models\Product;
use App\Models\ProductVariant;
use App\Services\AuctionService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use Throwable;

class AuctionController extends Controller
{
    public function index(Request $request)
    {
        $query = Auction::with([
            'product.category',
            'product.seller',
            'product.variants',
            'seller',
            'currentWinner',
        ]);

        $status = (string) $request->query('status', 'active');
        if ($status === 'active') {
            $query->where('status', 'active')->where('ends_at', '>', now());
        } elseif ($status === 'ending') {
            $query->where('status', 'active')->where('ends_at', '>', now())->orderBy('ends_at');
        } elseif ($status === 'history') {
            $query->whereIn('status', ['ended', 'sold', 'unsold', 'cancelled']);
        } elseif (in_array($status, ['pending_review', 'ended', 'unsold', 'sold', 'cancelled'], true)) {
            $query->where('status', $status);
        } else {
            $query->whereIn('status', ['active', 'ended', 'unsold', 'sold']);
        }

        if ($request->filled('category_id')) {
            $categoryId = $request->integer('category_id');
            $query->whereHas('product', fn ($q) => $q->where('category_id', $categoryId));
        }

        if ($request->filled('search')) {
            $search = trim((string) $request->query('search'));
            $query->whereHas('product', function ($q) use ($search): void {
                $q->where('name', 'like', "%{$search}%")
                    ->orWhere('description', 'like', "%{$search}%")
                    ->orWhere('brand', 'like', "%{$search}%");
            });
        }

        if ($request->filled('seller_id')) {
            $query->where('seller_id', $request->integer('seller_id'));
        }

        $auctions = $query
            ->orderByRaw("CASE WHEN status = 'active' THEN 0 ELSE 1 END")
            ->orderBy('ends_at')
            ->limit(50)
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Daftar lelang berhasil diambil',
            'data' => AuctionResource::collection($auctions),
        ]);
    }

    public function show(Request $request, Auction $auction)
    {
        $viewer = $request->user('sanctum');
        if (in_array($auction->status, ['pending_review', 'rejected'], true)) {
            $isOwner = $viewer && (int) $viewer->id === (int) $auction->seller_id;
            $isAdmin = $viewer && ($viewer->role ?? null) === 'admin';
            if (!$isOwner && !$isAdmin) {
                return response()->json(['success' => false, 'message' => 'Lelang tidak ditemukan.'], 404);
            }
        }

        $auction->increment('view_count');
        $auction->load([
            'product.category',
            'product.seller',
            'product.variants',
            'seller',
            'currentWinner',
            'winner',
            'currentBids.user',
            'order',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Detail lelang berhasil diambil',
            'data' => new AuctionResource($auction),
        ]);
    }

    public function updateShippingAddress(Request $request, Auction $auction)
    {
        $user = $request->user();
        if (!$user) {
            return response()->json(['success' => false, 'message' => 'Unauthenticated'], 401);
        }

        if ((int) $auction->winner_id !== (int) $user->id) {
            return response()->json(['success' => false, 'message' => 'Hanya pemenang lelang yang dapat mengubah alamat pengiriman.'], 403);
        }

        $data = $request->validate([
            'address_id' => ['required', 'integer'],
        ]);

        $address = Address::where('user_id', $user->id)->find((int) $data['address_id']);
        if (!$address) {
            return response()->json(['success' => false, 'message' => 'Alamat tidak ditemukan pada akun ini.'], 422);
        }

        $order = $auction->order;
        if (!$order) {
            return response()->json(['success' => false, 'message' => 'Pesanan pemenang belum tersedia.'], 404);
        }

        $paidStatuses = ['paid', 'settlement', 'capture', 'success', 'refunded'];
        if (in_array(strtolower((string) $order->payment_status), $paidStatuses, true)
            || strtolower((string) $order->status) === 'cancelled') {
            return response()->json(['success' => false, 'message' => 'Alamat tidak dapat diubah karena pesanan sudah diproses.'], 422);
        }

        $order->update([
            'customer_name' => $address->recipient_name ?: $user->name,
            'customer_phone' => $address->phone ?: ($user->phone ?? '-'),
            'shipping_address' => $address->full_address,
        ]);

        $auction->load([
            'product.category',
            'product.seller',
            'product.variants',
            'seller',
            'currentWinner',
            'winner',
            'currentBids.user',
            'order',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Alamat pengiriman lelang berhasil diperbarui.',
            'data' => new AuctionResource($auction),
        ]);
    }

    public function store(Request $request)
    {
        $user = $request->user();
        if (!$user) {
            return response()->json(['success' => false, 'message' => 'Unauthenticated'], 401);
        }

        try {
            $validated = $request->validate([
                'name' => 'required|string|max:255',
                'category_id' => 'required|integer|exists:categories,id',
                'start_price' => 'required|numeric|min:1000',
                'min_increment' => 'required|numeric|min:1000',
                'buyout_price' => 'nullable|numeric|min:1000',
                'duration_days' => 'required|integer|in:1,3,5,7',
                'condition' => 'required|string|max:50',
                'description' => 'nullable|string|max:5000',
                'size' => 'nullable|string|max:50',
                'brand' => 'nullable|string|max:100',
                'color' => 'nullable|string|max:50',
                'image' => 'required|image|mimes:jpeg,png,jpg,webp|max:5120',
                'additional_images.*' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:5120',
                'variants' => 'nullable|string|max:1000',
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Data lelang belum lengkap atau tidak valid.',
                'errors' => $e->errors(),
            ], 422);
        }

        if (!empty($validated['buyout_price']) && (float) $validated['buyout_price'] <= (float) $validated['start_price']) {
            return response()->json([
                'success' => false,
                'message' => 'Harga beli langsung harus lebih tinggi dari harga awal.',
            ], 422);
        }

        try {
            $image = $request->file('image');
            if (is_array($image)) {
                $image = reset($image);
            }
            $imageName = now()->format('YmdHis') . '_' . Str::random(10) . '.' . $image->getClientOriginalExtension();
            $directory = public_path('images/products');
            if (!is_dir($directory)) {
                mkdir($directory, 0755, true);
            }
            $image->move($directory, $imageName);

            $additionalImageUrls = [];
            if ($request->hasFile('additional_images')) {
                foreach ($request->file('additional_images') as $index => $additional) {
                    $addName = now()->format('YmdHis') . '_' . Str::random(10) . '_' . $index . '.' . $additional->getClientOriginalExtension();
                    $additional->move($directory, $addName);
                    $additionalImageUrls[] = '/images/products/' . $addName;
                }
            }

            $auction = DB::transaction(function () use ($request, $validated, $imageName, $additionalImageUrls) {
                $product = Product::create([
                    'user_id' => $request->user()->id,
                    'category_id' => $validated['category_id'],
                    'name' => $validated['name'],
                    'description' => $validated['description'] ?? '',
                    'price' => (int) round($validated['start_price']),
                    'stock' => 1,
                    'reserved_stock' => 0,
                    'condition' => $validated['condition'],
                    'size' => $validated['size'] ?? null,
                    'color' => $validated['color'] ?? null,
                    'brand' => $validated['brand'] ?? null,
                    'image_url' => '/images/products/' . $imageName,
                    'additional_images' => $additionalImageUrls,
                    'status' => 'available',
                    'sale_type' => 'auction',
                    'review_status' => 'pending_review',
                    'is_featured' => false,
                    'rating' => 0,
                ]);

                $variants = [];
                if (!empty($validated['variants'])) {
                    $decoded = json_decode($validated['variants'], true);
                    $labels = is_array($decoded) ? $decoded : explode(',', $validated['variants']);
                    foreach ($labels as $label) {
                        if (!is_string($label)) {
                            continue;
                        }
                        $clean = Str::limit(trim($label), 100, '');
                        if ($clean !== '' && !in_array($clean, $variants, true)) {
                            $variants[] = $clean;
                        }
                    }
                    foreach (array_slice($variants, 0, 10) as $label) {
                        ProductVariant::create(['product_id' => $product->id, 'label' => $label]);
                    }
                }

                return Auction::create([
                    'product_id' => $product->id,
                    'seller_id' => $request->user()->id,
                    'start_price' => (int) round($validated['start_price']),
                    'current_price' => (int) round($validated['start_price']),
                    'min_increment' => (int) round($validated['min_increment']),
                    'buyout_price' => !empty($validated['buyout_price']) ? (int) round($validated['buyout_price']) : null,
                    'duration_days' => (int) $validated['duration_days'],
                    'status' => 'pending_review',
                ]);
            });

            $auction->load(['product.category', 'product.seller', 'product.variants', 'seller']);

            return response()->json([
                'success' => true,
                'message' => 'Lelang berhasil dikirim dan menunggu review admin.',
                'data' => new AuctionResource($auction),
            ], 201);
        } catch (Throwable $e) {
            Log::error('Gagal membuat lelang', [
                'user_id' => $request->user()?->id,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Lelang gagal dibuat. Silakan coba lagi.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }

    public function bid(Request $request, Auction $auction, AuctionService $service)
    {
        $validated = $request->validate([
            'amount' => 'required|integer|min:1',
        ]);

        try {
            $auction = $service->placeBid($auction, $request->user(), (int) $validated['amount']);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => collect($e->errors())->flatten()->first() ?: 'Bid tidak valid.',
                'errors' => $e->errors(),
            ], 422);
        }

        $auction->load(['product.category', 'product.seller', 'product.variants', 'seller', 'currentWinner', 'winner', 'currentBids.user']);

        return response()->json([
            'success' => true,
            'message' => 'Bid berhasil dipasang.',
            'data' => new AuctionResource($auction),
        ]);
    }

    public function buyout(Request $request, Auction $auction, AuctionService $service)
    {
        try {
            $auction = $service->buyout($auction, $request->user());
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => collect($e->errors())->flatten()->first() ?: 'Beli langsung tidak tersedia.',
                'errors' => $e->errors(),
            ], 422);
        }

        $auction->load(['product.category', 'product.seller', 'product.variants', 'seller', 'currentWinner', 'winner', 'currentBids.user']);

        return response()->json([
            'success' => true,
            'message' => 'Beli langsung berhasil. Pesanan pemenang sudah dibuat.',
            'data' => new AuctionResource($auction),
        ]);
    }

    public function watch(Request $request, Auction $auction)
    {
        $watcher = $auction->watchers()->where('user_id', $request->user()->id)->first();
        if ($watcher) {
            $watcher->delete();
            $watching = false;
        } else {
            $auction->watchers()->create(['user_id' => $request->user()->id]);
            $watching = true;
        }

        return response()->json([
            'success' => true,
            'message' => $watching ? 'Lelang dipantau.' : 'Pemantauan lelang dibatalkan.',
            'data' => ['is_watching' => $watching],
        ]);
    }

    public function myAuctions(Request $request)
    {
        $auctions = Auction::with(['product.category', 'product.seller', 'product.variants', 'seller', 'currentWinner', 'winner'])
            ->where('seller_id', $request->user()->id)
            ->latest()
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Lelang saya berhasil diambil',
            'data' => AuctionResource::collection($auctions),
        ]);
    }

    public function myBids(Request $request)
    {
        $auctions = Auction::with(['product.category', 'product.seller', 'product.variants', 'seller', 'currentWinner', 'winner', 'currentBids.user'])
            ->whereHas('bids', fn ($q) => $q->where('user_id', $request->user()->id))
            ->latest()
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Riwayat bid berhasil diambil',
            'data' => AuctionResource::collection($auctions),
        ]);
    }

    public function cancel(Request $request, Auction $auction)
    {
        if ((int) $auction->seller_id !== (int) $request->user()->id) {
            return response()->json(['success' => false, 'message' => 'Kamu bukan pemilik lelang ini.'], 403);
        }
        if ((int) $auction->bids_count > 0) {
            return response()->json(['success' => false, 'message' => 'Lelang yang sudah memiliki bid tidak bisa dibatalkan.'], 422);
        }
        if ($auction->status !== 'pending_review') {
            return response()->json(['success' => false, 'message' => 'Lelang sudah diproses admin.'], 422);
        }

        $auction->update([
            'status' => 'cancelled',
            'cancellation_reason' => 'Dibatalkan oleh penjual sebelum lelang ditayangkan.',
            'cancelled_at' => now(),
            'closed_at' => now(),
        ]);
        $auction->product?->update(['status' => 'discontinued', 'stock' => 1]);

        return response()->json(['success' => true, 'message' => 'Lelang dibatalkan.']);
    }

    public function resubmit(Request $request, Auction $auction)
    {
        $user = $request->user();
        if (!$user) {
            return response()->json(['success' => false, 'message' => 'Unauthenticated'], 401);
        }

        if ((int) $auction->seller_id !== (int) $user->id) {
            return response()->json(['success' => false, 'message' => 'Kamu bukan pemilik lelang ini.'], 403);
        }

        if ($auction->status !== 'rejected') {
            return response()->json(['success' => false, 'message' => 'Hanya lelang yang ditolak yang dapat diperbaiki dan diajukan ulang.'], 422);
        }

        try {
            $validated = $request->validate([
                'name' => 'required|string|max:255',
                'category_id' => 'required|integer|exists:categories,id',
                'start_price' => 'required|numeric|min:1000',
                'min_increment' => 'required|numeric|min:1000',
                'buyout_price' => 'nullable|numeric|min:1000',
                'duration_days' => 'required|integer|in:1,3,5,7',
                'condition' => 'required|string|max:50',
                'description' => 'nullable|string|max:5000',
                'size' => 'nullable|string|max:50',
                'brand' => 'nullable|string|max:100',
                'color' => 'nullable|string|max:50',
                'image' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:5120',
                'additional_images.*' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:5120',
                'variants' => 'nullable|string|max:1000',
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Data perbaikan lelang belum lengkap atau tidak valid.',
                'errors' => $e->errors(),
            ], 422);
        }

        if (!empty($validated['buyout_price']) && (float) $validated['buyout_price'] <= (float) $validated['start_price']) {
            return response()->json([
                'success' => false,
                'message' => 'Harga beli langsung harus lebih tinggi dari harga awal.',
            ], 422);
        }

        try {
            $mainImageUrl = null;
            if ($request->hasFile('image')) {
                $image = $request->file('image');
                if (is_array($image)) {
                    $image = reset($image);
                }
                $mainImageUrl = $this->moveUploadedImage($image, 'produk_' . $request->user()->id);
            }

            $additionalImageUrls = [];
            if ($request->hasFile('additional_images')) {
                foreach ($request->file('additional_images') as $index => $additional) {
                    $additionalImageUrls[] = $this->moveUploadedImage($additional, 'produk_' . $request->user()->id . '_tambahan_' . $index);
                }
            }

            DB::transaction(function () use ($request, $validated, $auction, $mainImageUrl, $additionalImageUrls): void {
                $product = $auction->product;
                if (!$product) {
                    throw ValidationException::withMessages(['product' => 'Produk lelang tidak ditemukan.']);
                }

                $productData = [
                    'category_id' => $validated['category_id'],
                    'name' => $validated['name'],
                    'description' => $validated['description'] ?? '',
                    'price' => (int) round($validated['start_price']),
                    'stock' => 1,
                    'condition' => $validated['condition'],
                    'size' => $validated['size'] ?? null,
                    'color' => $validated['color'] ?? null,
                    'brand' => $validated['brand'] ?? null,
                    'status' => 'available',
                    'sale_type' => 'auction',
                    'review_status' => 'pending_review',
                    'rejection_reason' => null,
                ];

                if ($mainImageUrl) {
                    $productData['image_url'] = $mainImageUrl;
                }

                if (!empty($additionalImageUrls)) {
                    $existing = is_array($product->additional_images) ? $product->additional_images : [];
                    $productData['additional_images'] = array_values(array_slice(array_unique(array_merge($existing, $additionalImageUrls)), 0, 8));
                }

                $product->update($productData);

                if ($request->has('variants')) {
                    ProductVariant::where('product_id', $product->id)->delete();
                    $variants = [];
                    $decoded = json_decode((string) $validated['variants'], true);
                    $labels = is_array($decoded) ? $decoded : explode(',', (string) $validated['variants']);
                    foreach ($labels as $label) {
                        if (!is_string($label)) {
                            continue;
                        }
                        $clean = Str::limit(trim($label), 100, '');
                        if ($clean !== '' && !in_array($clean, $variants, true)) {
                            $variants[] = $clean;
                        }
                    }
                    foreach (array_slice($variants, 0, 10) as $label) {
                        ProductVariant::create(['product_id' => $product->id, 'label' => $label]);
                    }
                }

                $auction->update([
                    'start_price' => (int) round($validated['start_price']),
                    'current_price' => (int) round($validated['start_price']),
                    'min_increment' => (int) round($validated['min_increment']),
                    'buyout_price' => !empty($validated['buyout_price']) ? (int) round($validated['buyout_price']) : null,
                    'duration_days' => (int) $validated['duration_days'],
                    'status' => 'pending_review',
                    'starts_at' => null,
                    'ends_at' => null,
                    'original_ends_at' => null,
                    'closed_at' => null,
                    'rejection_reason' => null,
                    'cancellation_reason' => null,
                    'cancelled_at' => null,
                    'payment_deadline' => null,
                    'winner_id' => null,
                    'winning_bid_id' => null,
                    'current_bid_id' => null,
                    'current_winner_id' => null,
                    'order_id' => null,
                    'bids_count' => 0,
                    'extension_count' => 0,
                ]);
            });

            $auction->refresh()->load(['product.category', 'product.seller', 'product.variants', 'seller']);

            return response()->json([
                'success' => true,
                'message' => 'Perbaikan lelang terkirim dan menunggu review admin.',
                'data' => new AuctionResource($auction),
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => collect($e->errors())->flatten()->first() ?: 'Perbaikan lelang tidak valid.',
                'errors' => $e->errors(),
            ], 422);
        } catch (Throwable $e) {
            Log::error('Gagal memperbaiki lelang', [
                'auction_id' => $auction->id,
                'user_id' => $request->user()?->id,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Perbaikan lelang gagal dikirim. Silakan coba lagi.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }

    public function relist(Request $request, Auction $auction, AuctionService $service)
    {
        try {
            $auction = $service->relist($auction, $request->user());
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => collect($e->errors())->flatten()->first() ?: 'Lelang tidak dapat ditayangkan ulang.',
                'errors' => $e->errors(),
            ], 422);
        }

        $auction->load(['product.category', 'product.seller', 'product.variants', 'seller', 'currentWinner', 'winner', 'currentBids.user']);

        return response()->json([
            'success' => true,
            'message' => 'Lelang berhasil ditayangkan ulang.',
            'data' => new AuctionResource($auction),
        ]);
    }

    public function myWatched(Request $request)
    {
        $auctions = Auction::with(['product.category', 'product.seller', 'product.variants', 'seller', 'currentWinner', 'winner'])
            ->whereHas('watchers', fn ($q) => $q->where('user_id', $request->user()->id))
            ->orderByRaw("CASE WHEN status = 'active' THEN 0 ELSE 1 END")
            ->orderBy('ends_at')
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Lelang yang dipantau berhasil diambil',
            'data' => AuctionResource::collection($auctions),
        ]);
    }

    private function moveUploadedImage($image, string $prefix): string
    {
        $imageName = now()->format('YmdHis') . '_' . Str::random(10) . '_' . Str::slug($prefix) . '.' . $image->getClientOriginalExtension();
        $directory = public_path('images/products');
        if (!is_dir($directory)) {
            mkdir($directory, 0755, true);
        }
        $image->move($directory, $imageName);

        return '/images/products/' . $imageName;
    }
}