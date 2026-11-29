<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

class Address extends Model
{
    use HasFactory;

    protected $fillable = [
        'user_id',
        'label',
        'recipient_name',
        'phone',
        'address',
        'district',
        'city',
        'province',
        'postal_code',
        'is_default',
    ];

    protected $casts = [
        'is_default' => 'boolean',
    ];

    protected $appends = ['full_address'];

    public function user()
    {
        return $this->belongsTo(User::class);
    }

    /**
     * Alamat lengkap satu baris (dipakai saat checkout).
     */
    public function getFullAddressAttribute(): string
    {
        return collect([
            $this->address,
            $this->district,
            $this->city,
            $this->province,
            $this->postal_code,
        ])
            ->map(fn ($part) => is_string($part) ? trim($part) : '')
            ->filter(fn (string $part) => $part !== '')
            ->implode(', ');
    }
}