<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\ProductResource;
use App\Models\Product;
use App\Models\TransactionDetail;
use App\Models\WalletTransaction;
use Illuminate\Http\Request;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;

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
        $validated = $this->validatePayload($request, true);

        try {
            $mainImage = $this->moveMainImage($request->file('image'));
            $additionalImages = $this->moveAdditionalImages($request);

            $product = Product::create([
                'user_id' => $request->user()->id,
                'category_id' => $validated['category_id'],
                'name' => $validated['name'],
                'description' => $validated['description'],
                'price' => (int) round($validated['price']),
                'stock' => (int) $validated['stock'],
                'weight' => (int) $validated['weight'],
                'reserved_stock' => 0,
                'condition' => $validated['condition'],
                'size' => $validated['size'] ?? null,
                'color' => $validated['color'] ?? null,
                'brand' => $validated['brand'] ?? null,
                'image_url' => $mainImage,
                'additional_images' => $additionalImages,
                'status' => (int) $validated['stock'] > 0 ? 'available' : 'sold_out',
                'review_status' => 'pending_review',
                'rejection_reason' => null,
                'is_featured' => false,
                'rating' => 0,
            ]);

            $this->syncVariants($product, $validated['variants'] ?? null);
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

    /**
     * Kirim ulang produk yang ditolak setelah diperbaiki.
     * POST /api/my-products/{product}/resubmit
     */
    public function resubmit(Request $request, Product $product)
    {
        if ((int) $product->user_id !== (int) $request->user()->id) {
            return response()->json([
                'success' => false,
                'message' => 'Produk ini bukan milik akun Anda.',
            ], 403);
        }

        if ($product->review_status !== 'rejected') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya produk yang ditolak yang dapat dikirim ulang.',
            ], 422);
        }

        $validated = $this->validatePayload($request, false);

        try {
            $updates = [
                'category_id' => $validated['category_id'],
                'name' => $validated['name'],
                'description' => $validated['description'],
                'price' => (int) round($validated['price']),
                'stock' => (int) $validated['stock'],
                'weight' => (int) $validated['weight'],
                'condition' => $validated['condition'],
                'size' => $validated['size'] ?? null,
                'color' => $validated['color'] ?? null,
                'brand' => $validated['brand'] ?? null,
                'status' => (int) $validated['stock'] > 0 ? 'available' : 'sold_out',
                'review_status' => 'pending_review',
                'rejection_reason' => null,
            ];

            if ($request->hasFile('image')) {
                $this->deleteProductImage($product->image_url);
                $updates['image_url'] = $this->moveMainImage($request->file('image'));
            }

            if ($request->hasFile('additional_images')) {
                foreach (($product->additional_images ?? []) as $oldImage) {
                    $this->deleteProductImage($oldImage);
                }
                $updates['additional_images'] = $this->moveAdditionalImages($request);
            }

            $product->update($updates);

            if ($request->exists('variants')) {
                $product->variants()->delete();
                $this->syncVariants($product, $validated['variants'] ?? null);
            }

            $product->load(['category', 'seller', 'variants']);

            return response()->json([
                'success' => true,
                'message' => 'Perbaikan produk terkirim. Menunggu moderasi ulang admin.',
                'data' => new ProductResource($product->fresh(['category', 'seller', 'variants'])),
            ]);
        } catch (\Throwable $e) {
            Log::error('Gagal mengirim ulang produk', [
                'product_id' => $product->id,
                'user_id' => $request->user()?->id,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Produk gagal dikirim ulang. Silakan coba lagi.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }

    /**
     * @return array<string,mixed>
     */
    private function validatePayload(Request $request, bool $imageRequired): array
    {
        return $request->validate([
            'name' => 'required|string|min:3|max:255',
            'category_id' => 'required|integer|exists:categories,id',
            'price' => 'required|numeric|min:1000',
            'condition' => ['required', 'string', Rule::in(['new', 'like_new', 'good', 'worn', 'used'])],
            'description' => 'required|string|min:20|max:5000',
            'size' => 'nullable|string|max:50',
            'brand' => 'nullable|string|max:100',
            'color' => 'nullable|string|max:50',
            'stock' => 'required|integer|min:1|max:100',
            'weight' => 'required|integer|min:100|max:50000',
            'image' => [$imageRequired ? 'required' : 'nullable', 'image', 'mimes:jpeg,png,jpg,webp', 'max:5120'],
            'additional_images' => 'nullable|array|max:4',
            'additional_images.*' => 'nullable|image|mimes:jpeg,png,jpg,webp|max:5120',
            'variants' => 'nullable|string|max:1000',
        ], [
            'condition.in' => 'Kondisi produk tidak valid.',
            'description.required' => 'Deskripsi produk wajib diisi.',
            'description.min' => 'Deskripsi minimal 20 karakter agar pembeli mendapat informasi jujur.',
            'stock.required' => 'Stok wajib diisi minimal 1.',
            'weight.required' => 'Berat produk wajib diisi (gram).',
            'weight.min' => 'Berat minimal 100 gram.',
            'additional_images.max' => 'Tambahan foto maksimal 4 file (total 5 foto).',
        ]);
    }

    private function moveMainImage(?UploadedFile $image): string
    {
        if (!$image) {
            throw new \RuntimeException('Foto utama wajib diunggah.');
        }

        $name = now()->format('YmdHis') . '_' . Str::random(10) . '.' . strtolower($image->getClientOriginalExtension());
        $this->ensureProductDirectory();
        $image->move(public_path('images/products'), $name);

        return '/images/products/' . $name;
    }

    /**
     * @return list<string>
     */
    private function moveAdditionalImages(Request $request): array
    {
        $urls = [];
        $this->ensureProductDirectory();

        foreach ((array) $request->file('additional_images', []) as $index => $image) {
            if (!$image instanceof UploadedFile) {
                continue;
            }
            $name = now()->format('YmdHis') . '_' . Str::random(10) . '_' . $index . '.' . strtolower($image->getClientOriginalExtension());
            $image->move(public_path('images/products'), $name);
            $urls[] = '/images/products/' . $name;
        }

        return $urls;
    }

    private function ensureProductDirectory(): void
    {
        $directory = public_path('images/products');
        if (!is_dir($directory)) {
            mkdir($directory, 0755, true);
        }
    }

    private function deleteProductImage(?string $path): void
    {
        if (!$path || !str_starts_with($path, '/images/products/')) {
            return;
        }

        $absolute = public_path(ltrim($path, '/'));
        if (is_file($absolute)) {
            @unlink($absolute);
        }
    }

    private function syncVariants(Product $product, ?string $raw): void
    {
        if (!$raw) {
            return;
        }

        $decoded = json_decode($raw, true);
        $labels = is_array($decoded) ? $decoded : explode(',', $raw);
        $clean = [];

        foreach ($labels as $label) {
            if (!is_string($label)) {
                continue;
            }
            $value = Str::limit(trim($label), 100, '');
            if ($value !== '' && !in_array($value, $clean, true)) {
                $clean[] = $value;
            }
        }

        foreach (array_slice($clean, 0, 10) as $label) {
            $product->variants()->create(['label' => $label]);
        }
    }
}
