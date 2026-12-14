<?php

namespace App\Http\Resources;

use App\Models\Auction;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class AuctionResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        $viewer = $request->user('sanctum');
        $myBid = null;
        $isWatching = false;

        if ($viewer) {
            $myBid = $this->bids()->where('user_id', $viewer->id)->where('round', $this->round)->latest()->first();
            $isWatching = $this->watchers()->where('user_id', $viewer->id)->exists();
        }

        $endsAt = $this->ends_at;
        $remaining = $endsAt ? max(0, now()->diffInSeconds($endsAt, false)) : 0;
        $isSeller = $viewer && (int) $viewer->id === (int) $this->seller_id;
        $isLeading = $viewer && (int) $this->current_winner_id === (int) $viewer->id;
        $isWinner = $viewer && (int) $this->winner_id === (int) $viewer->id;
        $canBid = $viewer && $this->isActive() && !$isSeller && !$isLeading;
        $winnerOrder = ($isWinner || $isSeller) ? $this->order : null;

        return [
            'id' => $this->id,
            'product_id' => $this->product_id,
            'seller_id' => $this->seller_id,
            'start_price' => (int) $this->start_price,
            'current_price' => (int) $this->current_price,
            'min_increment' => (int) $this->min_increment,
            'buyout_price' => $this->buyout_price !== null ? (int) $this->buyout_price : null,
            'duration_days' => (int) $this->duration_days,
            'status' => $this->status,
            'status_label' => $this->status_label,
            'round' => (int) $this->round,
            'bids_count' => (int) $this->bids_count,
            'starts_at' => optional($this->starts_at)->toIso8601String(),
            'ends_at' => optional($this->ends_at)->toIso8601String(),
            'closed_at' => optional($this->closed_at)->toIso8601String(),
            'remaining_seconds' => max(0, (int) $remaining),
            'server_time' => now()->toIso8601String(),
            'ends_at_epoch' => $endsAt ? $endsAt->getTimestamp() * 1000 : null,
            'min_next_bid' => $this->min_next_bid,
            'shipping_estimate' => Auction::SHIPPING_ESTIMATE,
            'total_with_shipping' => (int) $this->current_price + Auction::SHIPPING_ESTIMATE,
            'extension_count' => (int) $this->extension_count,
            'order_id' => $this->order_id,
            'payment_deadline' => optional($this->payment_deadline)->toIso8601String(),
            'shipping_address' => $isWinner ? $winnerOrder?->shipping_address : null,
            'shipping_recipient' => $isWinner ? $winnerOrder?->customer_name : null,
            'order_payment_status' => ($isWinner || $isSeller) ? $winnerOrder?->payment_status : null,
            'rejection_reason' => $this->rejection_reason,
            'cancellation_reason' => $this->cancellation_reason,
            'cancelled_at' => optional($this->cancelled_at)->toIso8601String(),
            'can_bid' => $canBid,
            'is_seller' => (bool) $isSeller,
            'is_leading' => (bool) $isLeading,
            'is_winner' => (bool) $isWinner,
            'viewer_id' => $viewer?->id,
            'is_watching' => $isWatching,
            'can_relist' => $viewer && ($isSeller || ($viewer->role ?? null) === 'admin') && $this->canBeRelisted(),
            'my_status' => $myBid?->status,
            'my_bid' => $myBid ? [
                'id' => $myBid->id,
                'amount' => (int) $myBid->amount,
                'status' => $myBid->status,
                'created_at' => optional($myBid->created_at)->toIso8601String(),
            ] : null,
            'current_winner' => $this->whenLoaded('currentWinner', fn () => $this->currentWinner ? [
                'id' => $this->currentWinner->id,
                'name' => $this->currentWinner->name,
            ] : null),
            'winner' => $this->whenLoaded('winner', fn () => $this->winner ? [
                'id' => $this->winner->id,
                'name' => $this->winner->name,
            ] : null),
            'product' => $this->whenLoaded('product', fn () => $this->product
                ? new ProductResource($this->product->loadMissing(['category', 'seller', 'variants']))
                : null),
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
            'bids' => $this->whenLoaded('currentBids', fn () => $this->currentBids
                ->where('round', (int) $this->round)
                ->map(fn ($bid) => [
                'id' => $bid->id,
                'user_id' => $bid->user_id,
                'user_name' => $bid->user?->name ?? 'Pembeli',
                'amount' => (int) $bid->amount,
                'status' => $bid->status,
                'is_buyout' => (bool) $bid->is_buyout,
                'created_at' => optional($bid->created_at)->toIso8601String(),
            ])->values()),
            'created_at' => optional($this->created_at)->toIso8601String(),
            'updated_at' => optional($this->updated_at)->toIso8601String(),
        ];
    }
}