<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class AuctionBid extends Model
{
    protected $fillable = [
        'auction_id',
        'user_id',
        'amount',
        'status',
        'round',
        'is_buyout',
        'ip_address',
        'user_agent',
    ];

    protected $casts = [
        'amount' => 'integer',
        'round' => 'integer',
        'is_buyout' => 'boolean',
    ];

    public function auction()
    {
        return $this->belongsTo(Auction::class);
    }

    public function user()
    {
        return $this->belongsTo(User::class);
    }
}