<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Product;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Log;

class ProductModerationController extends Controller
{
    public function index(Request $request)
    {
        $status = $request->query('status', 'pending_review');
        $search = trim((string) $request->query('search', ''));

        $query = Product::with(['category', 'seller'])->latest();

        if (in_array($status, ['pending_review', 'approved', 'rejected'], true)) {
            $query->where('review_status', $status);
        }

        if ($search !== '') {
            $query->where(function ($q) use ($search): void {
                $q->where('name', 'like', "%{$search}%")
                    ->orWhereHas('seller', fn ($seller) => $seller->where('name', 'like', "%{$search}%"));
            });
        }

        $products = $query->paginate(20)->withQueryString();

        $stats = [
            'pending_review' => Product::where('review_status', 'pending_review')->count(),
            'approved' => Product::where('review_status', 'approved')->count(),
            'rejected' => Product::where('review_status', 'rejected')->count(),
            'all' => Product::count(),
        ];

        return view('admin.products.moderation', compact('products', 'stats', 'status', 'search'));
    }

    public function approve(Product $product)
    {
        $product->update([
            'review_status' => 'approved',
            'rejection_reason' => null,
            'status' => (int) $product->stock > 0 ? 'available' : 'sold_out',
        ]);

        Log::info('Produk konsinyasi disetujui', [
            'product_id' => $product->id,
            'admin_id' => auth()->id(),
        ]);

        return redirect()->back()->with('success', "Produk '{$product->name}' berhasil disetujui.");
    }

    public function reject(Request $request, Product $product)
    {
        $validated = $request->validate([
            'rejection_reason' => 'required|string|max:1000',
        ]);

        $product->update([
            'review_status' => 'rejected',
            'rejection_reason' => $validated['rejection_reason'],
            'status' => 'discontinued',
        ]);

        Log::info('Produk konsinyasi ditolak', [
            'product_id' => $product->id,
            'admin_id' => auth()->id(),
            'reason' => $validated['rejection_reason'],
        ]);

        return redirect()->back()->with('success', "Produk '{$product->name}' ditolak.");
    }
}
