<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

class Auction extends Model
{
    public const SHIPPING_ESTIMATE = 20000;

    protected $fillable = [
        'product_id',
        'seller_id',
        'start_price',
        'current_price',
        'min_increment',
        'buyout_price',
        'duration_days',
        'starts_at',
        'ends_at',
        'original_ends_at',
        'extension_count',
        'status',
        'round',
        'bids_count',
        'current_bid_id',
        'current_winner_id',
        'winner_id',
        'winning_bid_id',
        'order_id',
        'rejection_reason',
        'cancellation_reason',
        'cancelled_at',
        'closed_at',
        'payment_deadline',
        'view_count',
    ];

    protected $casts = [
        'start_price' => 'integer',
        'current_price' => 'integer',
        'min_increment' => 'integer',
        'buyout_price' => 'integer',
        'duration_days' => 'integer',
        'starts_at' => 'datetime',
        'ends_at' => 'datetime',
        'original_ends_at' => 'datetime',
        'closed_at' => 'datetime',
        'cancelled_at' => 'datetime',
        'payment_deadline' => 'datetime',
        'extension_count' => 'integer',
        'round' => 'integer',
        'bids_count' => 'integer',
        'view_count' => 'integer',
    ];

    public function product(): BelongsTo
    {
        return $this->belongsTo(Product::class);
    }

    public function seller(): BelongsTo
    {
        return $this->belongsTo(User::class, 'seller_id');
    }

    public function bids(): HasMany
    {
        return $this->hasMany(AuctionBid::class)->latest();
    }

    public function currentBids(): HasMany
    {
        // Jangan memakai $this->round di definisi relasi: saat eager loading
        // Eloquent membangun relasi dari instance kosong, sehingga round bernilai
        // null dan semua bid hilang. Filter round dilakukan di AuctionResource.
        return $this->hasMany(AuctionBid::class)->latest('id');
    }

    public function currentWinner(): BelongsTo
    {
        return $this->belongsTo(User::class, 'current_winner_id');
    }

    public function winner(): BelongsTo
    {
        return $this->belongsTo(User::class, 'winner_id');
    }

    public function watchers(): HasMany
    {
        return $this->hasMany(AuctionWatcher::class);
    }

    public function order(): BelongsTo
    {
        return $this->belongsTo(Transaction::class, 'order_id');
    }

    public function isActive(): bool
    {
        return $this->status === 'active'
            && (!$this->starts_at || now()->gte($this->starts_at))
            && $this->ends_at
            && now()->lt($this->ends_at);
    }

    public function canBeRelisted(): bool
    {
        if ($this->status === 'unsold') {
            return true;
        }

        // Lelang yang dibatalkan sebelum tayang belum pernah lolos review,
        // jadi jangan biarkan penjual mengaktifkannya kembali tanpa review.
        return $this->status === 'cancelled'
            && $this->product?->review_status === 'approved';
    }

    public function getMinNextBidAttribute(): int
    {
        if ((int) $this->bids_count === 0) {
            return (int) $this->start_price;
        }

        return (int) $this->current_price + (int) $this->min_increment;
    }

    public function getStatusLabelAttribute(): string
    {
        return match ($this->status) {
            'pending_review' => 'Menunggu review',
            'active' => $this->ends_at && now()->gte($this->ends_at)
                ? 'Waktu habis'
                : ($this->starts_at && now()->lt($this->starts_at) ? 'Akan dimulai' : 'Lelang berlangsung'),
            'ended' => 'Lelang selesai',
            'sold' => 'Terjual',
            'unsold' => 'Tidak terjual',
            'cancelled' => 'Dibatalkan',
            'rejected' => 'Ditolak',
            default => ucfirst(str_replace('_', ' ', $this->status)),
        };
    }

    public function getTotalWithShippingAttribute(): int
    {
        return (int) $this->current_price + self::SHIPPING_ESTIMATE;
    }
}