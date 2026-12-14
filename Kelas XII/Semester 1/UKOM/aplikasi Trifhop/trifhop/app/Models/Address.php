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
        'delivery_note',
        'latitude',
        'longitude',
        'is_default',
    ];

    protected $casts = [
        'is_default' => 'boolean',
        'latitude' => 'float',
        'longitude' => 'float',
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
        $parts = collect([
            $this->address,
            $this->district,
            $this->city,
            $this->province,
            $this->postal_code,
        ]);

        // Patokan/instruksi kurir ikut dibawa ke snapshot pesanan.
        if (is_string($this->delivery_note) && trim($this->delivery_note) !== '') {
            $parts->push('Catatan: ' . trim($this->delivery_note));
        }

        return $parts
            ->map(fn ($part) => is_string($part) ? trim($part) : '')
            ->filter(fn (string $part) => $part !== '')
            ->implode(', ');
    }
}