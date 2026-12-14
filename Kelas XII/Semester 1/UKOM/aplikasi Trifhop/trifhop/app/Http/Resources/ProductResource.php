<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class ProductResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'user_id' => $this->user_id,
            'category_id' => (int) $this->category_id,
            'name' => $this->name,
            'description' => $this->description ?? '',
            'specifications' => $this->specifications,
            'price' => (float) $this->price,
            'stock' => (int) $this->stock,
            'weight' => (int) ($this->weight ?? 500),
            'reserved_stock' => (int) $this->reserved_stock,
            'condition' => $this->condition ?? '',
            'size' => $this->size ?? '',
            'color' => $this->color,
            'brand' => $this->brand,
            'image_url' => $this->image_url ?? '',
            'absolute_image_url' => $this->absolute_image_url,
            'additional_images' => $this->additional_images ?? [],
            'absolute_additional_images' => $this->getAbsoluteAdditionalImages(),
            'variants' => $this->whenLoaded('variants', fn () => $this->variants->pluck('label')->values()->all()),
            'status' => $this->status ?? 'available',
            'sale_type' => $this->sale_type ?? 'fixed',
            'auction_id' => $this->whenLoaded('auction', fn () => $this->auction?->id),
            'review_status' => $this->review_status ?? 'approved',
            'rejection_reason' => $this->rejection_reason,
            'is_featured' => (bool) $this->is_featured,
            'rating' => (int) $this->rating,
            'view_count' => (int) $this->view_count,
            'purchase_count' => (int) $this->purchase_count,
            'formatted_price' => $this->formatted_price,
            'is_available' => $this->is_available,
            'created_at' => $this->created_at,
            'updated_at' => $this->updated_at,
            'category' => $this->whenLoaded('category'),
            'seller' => $this->whenLoaded('seller', function () {
                if (!$this->seller) {
                    return null;
                }

                $badge = $this->seller->sellerBadge();

                return [
                    'id' => $this->seller->id,
                    'name' => $this->seller->name,
                    'badge' => $badge['label'],
                    'completed_sales' => $badge['sales'],
                    'rating_avg' => $badge['rating'],
                ];
            }),
        ];
    }

    /**
     * Get absolute URLs for additional images.
     *
     * Memakai PublicUrl agar host otomatis mengikuti ngrok/LAN yang aktif.
     */
    private function getAbsoluteAdditionalImages(): array
    {
        $images = $this->additional_images ?? [];
        if (empty($images)) {
            return [];
        }

        return array_values(array_filter(array_map(
            fn ($img) => \App\Support\PublicUrl::storageUrl($img),
            $images
        )));
    }
}
