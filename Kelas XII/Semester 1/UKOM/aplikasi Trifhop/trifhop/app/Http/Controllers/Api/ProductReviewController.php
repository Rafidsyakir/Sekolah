<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Product;
use App\Models\ProductReview;
use App\Models\ReviewImage;
use App\Models\Transaction;
use Illuminate\Http\Request;
use Illuminate\Support\Str;

class ProductReviewController extends Controller
{
    public function index(int $productId)
    {
        $product = Product::findOrFail($productId);
        $reviews = ProductReview::with(['user:id,name', 'images'])
            ->where('product_id', $product->id)
            ->where('is_published', true)
            ->latest()
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Review berhasil diambil',
            'data' => [
                'average_rating' => round((float) $reviews->avg('rating'), 1),
                'review_count' => $reviews->count(),
                'reviews' => $reviews,
            ],
        ]);
    }

    public function store(Request $request, int $productId)
    {
        $validated = $request->validate([
            'rating' => ['required', 'integer', 'min:1', 'max:5'],
            'comment' => ['nullable', 'string', 'max:1000'],
            'images.*' => ['nullable', 'image', 'mimes:jpeg,png,jpg,webp', 'max:5120'],
        ]);

        $product = Product::findOrFail($productId);
        $hasPaidPurchase = Transaction::where('user_id', $request->user()->id)
            ->whereIn('payment_status', ['PAID', 'SETTLEMENT', 'CAPTURE'])
            ->whereHas('details', fn ($query) => $query->where('product_id', $product->id))
            ->exists();

        if (!$hasPaidPurchase) {
            return response()->json([
                'success' => false,
                'message' => 'Rating hanya dapat diberikan setelah pembelian berhasil dibayar',
            ], 403);
        }

        $review = ProductReview::updateOrCreate(
            ['user_id' => $request->user()->id, 'product_id' => $product->id],
            ['rating' => $validated['rating'], 'comment' => $validated['comment'] ?? null, 'is_published' => true]
        );

        // Handle review images
        if ($request->hasFile('images')) {
            // Delete old images
            $oldImages = $review->images;
            foreach ($oldImages as $img) {
                if ($img->image_url && file_exists(public_path($img->image_url))) {
                    unlink(public_path($img->image_url));
                }
                $img->delete();
            }

            // Save new images
            foreach ($request->file('images') as $index => $img) {
                $imgName = now()->format('YmdHis') . '_' . Str::random(10) . '_' . $index . '.' . $img->getClientOriginalExtension();
                $directory = public_path('images/reviews');
                if (!is_dir($directory)) {
                    mkdir($directory, 0755, true);
                }
                $img->move($directory, $imgName);

                ReviewImage::create([
                    'review_id' => $review->id,
                    'image_url' => '/images/reviews/' . $imgName,
                    'sort_order' => $index,
                ]);
            }
        }

        return response()->json([
            'success' => true,
            'message' => 'Review berhasil disimpan',
            'data' => $review->load(['user:id,name', 'images']),
        ], $review->wasRecentlyCreated ? 201 : 200);
    }

    public function destroy(Request $request, int $productId)
    {
        ProductReview::where('user_id', $request->user()->id)
            ->where('product_id', $productId)
            ->delete();

        return response()->json([
            'success' => true,
            'message' => 'Review berhasil dihapus',
        ]);
    }
}
