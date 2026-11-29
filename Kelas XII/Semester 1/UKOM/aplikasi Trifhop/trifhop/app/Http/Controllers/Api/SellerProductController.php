<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\ProductResource;
use App\Models\Product;
use App\Models\TransactionDetail;
use App\Models\WalletTransaction;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;

class SellerProductController extends Controller
{
    /**
     * Daftar produk konsinyasi milik user yang login.
     * GET /api/my-products
     */
    public function index(Request $request)
    {
        $products = Product::with(['category', 'seller', 'variants'])
            ->where('user_id', $request->user()->id)
            ->latest()
            ->get();

        $productItems = $products->map(function (Product $product): array {
            $details = TransactionDetail::with('transaction')
                ->where('product_id', $product->id)
                ->whereHas('transaction')
                ->latest()
                ->get();

            $latest = $details->first();
            $soldCount = (int) $details->sum('quantity');
            $latestOrder = $latest?->transaction;
            $credited = $latest
                ? WalletTransaction::where('reference_type', 'transaction_detail')
                    ->where('reference_id', $latest->id)
                    ->where('type', 'credit')
                    ->exists()
                : false;
            $creditedAmount = $credited
                ? (float) WalletTransaction::where('reference_type', 'transaction_detail')
                    ->where('reference_id', $latest->id)
                    ->where('type', 'credit')
                    ->value('amount')
                : 0.0;

            $saleStatus = 'not_sold';
            $saleMessage = 'Belum ada pembelian';
            if ($latestOrder) {
                $saleStatus = match ($latestOrder->status) {
                    'pending' => 'purchased',
                    'packed' => 'packed',
                    'sent' => 'shipped',
                    'finished' => 'finished',
                    default => 'purchased',
                };
                $saleMessage = match ($saleStatus) {
                    'purchased' => 'Sudah dibeli, menunggu diproses',
                    'packed' => 'Sudah dibeli dan sedang dikemas',
                    'shipped' => 'Sudah dibeli dan sedang dikirim',
                    'finished' => $credited ? 'Pesanan selesai, saldo sudah masuk' : 'Pesanan selesai',
                    default => 'Sudah dibeli',
                };
            }

            $payload = (new ProductResource($product))->resolve(request());
            $payload['sold_count'] = $soldCount;
            $payload['sale_status'] = $saleStatus;
            $payload['sale_message'] = $saleMessage;
            $payload['order_status'] = $latestOrder?->status;
            $payload['sold_at'] = $latestOrder?->ordered_at?->toISOString();
            $payload['is_credited'] = $credited;
            $payload['credited_amount'] = $creditedAmount;

            return $payload;
        });

        return response()->json([
            'success' => true,
            'message' => 'Produk saya berhasil diambil',
            'data' => $productItems,
        ]);
    }

    /**
     * Kirim produk thrift untuk dimoderasi admin.
     * POST /api/products (multipart/form-data)
     */
    public function store(Request $request)
    {
        try {
            $validated = $request->validate([
                'name' => 'required|string|max:255',
                'category_id' => 'required|integer|exists:categories,id',
                'price' => 'required|numeric|min:1000',
                'condition' => 'required|string|max:50',
                'description' => 'nullable|string|max:5000',
                'size' => 'nullable|string|max:50',
                'brand' => 'nullable|string|max:100',
                'color' => 'nullable|string|max:50',
                'stock' => 'nullable|integer|min:1|max:100',
                'image' => 'required|image|mimes:jpeg,png,jpg,webp|max:5120',
                'additional_images.*' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:5120',
                'variants' => 'nullable|string|max:1000',
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Data produk belum lengkap atau tidak valid.',
                'errors' => $e->errors(),
            ], 422);
        }

        try {
            $imageName = null;
            if ($request->hasFile('image')) {
                $image = $request->file('image');
                // Jaga-jaga jika klien mengirim beberapa part dengan nama 'image':
                // PHP bisa mengembalikan array, ambil file pertama sebagai foto utama.
                if (is_array($image)) {
                    $image = reset($image);
                }
                $imageName = now()->format('YmdHis') . '_' . Str::random(10) . '.' . $image->getClientOriginalExtension();

                $directory = public_path('images/products');
                if (!is_dir($directory)) {
                    mkdir($directory, 0755, true);
                }

                $image->move($directory, $imageName);
            }

            // Handle additional images
            $additionalImageUrls = [];
            if ($request->hasFile('additional_images')) {
                foreach ($request->file('additional_images') as $index => $img) {
                    $addImgName = now()->format('YmdHis') . '_' . Str::random(10) . '_' . $index . '.' . $img->getClientOriginalExtension();
                    $img->move(public_path('images/products'), $addImgName);
                    $additionalImageUrls[] = '/images/products/' . $addImgName;
                }
            }

            $product = Product::create([
                'user_id' => $request->user()->id,
                'category_id' => $validated['category_id'],
                'name' => $validated['name'],
                'description' => $validated['description'] ?? '',
                'price' => (int) round($validated['price']),
                'stock' => (int) ($validated['stock'] ?? 1),
                'reserved_stock' => 0,
                'condition' => $validated['condition'],
                'size' => $validated['size'] ?? null,
                'color' => $validated['color'] ?? null,
                'brand' => $validated['brand'] ?? null,
                'image_url' => '/images/products/' . $imageName,
                'additional_images' => $additionalImageUrls,
                'status' => 'available',
                'review_status' => 'pending_review',
                'is_featured' => false,
                'rating' => 0,
            ]);

            // Varian opsional: bisa dikirim sebagai JSON array atau dipisah koma.
            $variantLabels = [];
            if (!empty($validated['variants'])) {
                $decoded = json_decode($validated['variants'], true);
                $labels = is_array($decoded) ? $decoded : explode(',', $validated['variants']);
                foreach ($labels as $label) {
                    if (!is_string($label)) {
                        continue;
                    }
                    $clean = Str::limit(trim($label), 100, '');
                    if ($clean !== '' && !in_array($clean, $variantLabels, true)) {
                        $variantLabels[] = $clean;
                    }
                }
                $variantLabels = array_slice($variantLabels, 0, 10);
            }

            foreach ($variantLabels as $label) {
                $product->variants()->create(['label' => $label]);
            }

            $product->load(['category', 'seller', 'variants']);

            return response()->json([
                'success' => true,
                'message' => 'Produk berhasil dikirim dan sedang menunggu moderasi admin.',
                'data' => new ProductResource($product),
            ], 201);
        } catch (\Throwable $e) {
            Log::error('Gagal menyimpan produk konsinyasi', [
                'user_id' => $request->user()?->id,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Produk gagal disimpan. Silakan coba lagi.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }
}
