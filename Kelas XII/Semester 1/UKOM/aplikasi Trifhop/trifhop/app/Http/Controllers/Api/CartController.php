<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\CartItem;
use App\Models\Product;
use Illuminate\Http\Request;

class CartController extends Controller
{
    public function index(Request $request)
    {
        $items = CartItem::with(['product.seller', 'product.category'])
            ->where('user_id', $request->user()->id)
            ->latest()
            ->get()
            ->filter(fn (CartItem $item) => $item->product !== null && ($item->product->sale_type ?? 'fixed') === 'fixed')
            ->values()
            ->map(fn (CartItem $item) => [
                'id' => $item->id,
                'quantity' => $item->quantity,
                'variant' => $item->variant,
                'product' => $item->product,
            ]);

        return response()->json([
            'success' => true,
            'message' => 'Keranjang berhasil diambil',
            'data' => $items,
        ]);
    }

    public function store(Request $request)
    {
        $validated = $request->validate([
            'product_id' => 'required|integer|exists:products,id',
            'quantity' => 'nullable|integer|min:1|max:99',
            'variant' => 'nullable|string|max:100',
        ]);

        $product = Product::find($validated['product_id']);
        if (!$product) {
            return response()->json(['success' => false, 'message' => 'Produk tidak ditemukan'], 422);
        }
        $quantity = (int) ($validated['quantity'] ?? 1);

        if (($product->sale_type ?? 'fixed') === 'auction') {
            return response()->json(['success' => false, 'message' => 'Barang lelang tidak bisa dibeli lewat keranjang. Ikuti lelangnya dari halaman detail.'], 422);
        }

        if (($product->review_status ?? 'approved') !== 'approved') {
            return response()->json(['success' => false, 'message' => 'Produk belum disetujui untuk dijual'], 422);
        }

        $available = (int) $product->stock - (int) $product->reserved_stock;
        if ($product->status !== 'available' || $available <= 0) {
            return response()->json(['success' => false, 'message' => 'Produk tidak tersedia'], 422);
        }

        $item = CartItem::firstOrNew([
            'user_id' => $request->user()->id,
            'product_id' => $product->id,
        ]);
        $item->quantity = min($available, (int) ($item->exists ? $item->quantity : 0) + $quantity);
        if (!empty($validated['variant'])) {
            $item->variant = $validated['variant'];
        }
        $item->save();

        return response()->json([
            'success' => true,
            'message' => 'Produk ditambahkan ke keranjang',
            'data' => $item->fresh()->load('product'),
        ], 201);
    }

    public function update(Request $request, int $productId)
    {
        $validated = $request->validate(['quantity' => 'required|integer|min:1|max:99']);

        $item = CartItem::where('user_id', $request->user()->id)
            ->where('product_id', $productId)
            ->first();

        if (!$item) {
            return response()->json(['success' => false, 'message' => 'Item tidak ada di keranjang'], 404);
        }

        $item->update(['quantity' => $validated['quantity']]);

        return response()->json(['success' => true, 'message' => 'Jumlah diperbarui', 'data' => $item->fresh()]);
    }

    public function destroy(Request $request, int $productId)
    {
        CartItem::where('user_id', $request->user()->id)
            ->where('product_id', $productId)
            ->delete();

        return response()->json(['success' => true, 'message' => 'Produk dihapus dari keranjang']);
    }

    public function clear(Request $request)
    {
        CartItem::where('user_id', $request->user()->id)->delete();

        return response()->json(['success' => true, 'message' => 'Keranjang dikosongkan']);
    }

    public function sync(Request $request)
    {
        $validated = $request->validate([
            'items' => 'required|array',
            'items.*.product_id' => 'required|integer|exists:products,id',
            'items.*.quantity' => 'required|integer|min:1|max:99',
        ]);

        $userId = $request->user()->id;
        $synced = [];

        foreach ($validated['items'] as $row) {
            $product = Product::find($row['product_id']);
            if (!$product || ($product->sale_type ?? 'fixed') === 'auction') {
                continue;
            }

            $item = CartItem::updateOrCreate(
                ['user_id' => $userId, 'product_id' => $product->id],
                ['quantity' => (int) $row['quantity']]
            );
            $synced[] = $item->product_id;
        }

        CartItem::where('user_id', $userId)
            ->when(count($synced) > 0, fn ($q) => $q->whereNotIn('product_id', $synced))
            ->when(count($synced) === 0, fn ($q) => $q)
            ->delete();

        return $this->index($request);
    }
}