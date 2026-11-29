<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Foundation\Auth\User as Authenticatable;
use Illuminate\Notifications\Notifiable;
use Illuminate\Support\Str;
use Laravel\Sanctum\HasApiTokens;

/**
 * @method bool isAdmin()
 * @method bool isCustomer()
 */
class User extends Authenticatable
{
    use HasApiTokens, HasFactory, Notifiable;

    protected $fillable = [
        'name',
        'email',
        'password',
        'role',
        'phone',
        'address',
        'email_verified_at',
        'referral_code',
        'referred_by',
        'points',
    ];

    protected $hidden = [
        'password',
        'remember_token',
    ];

    protected $casts = [
        'email_verified_at' => 'datetime',
        'password' => 'hashed',
        'referred_by' => 'integer',
        'points' => 'integer',
    ];

    public static function generateReferralCode(): string
    {
        do {
            $code = strtoupper(Str::random(8));
        } while (self::where('referral_code', $code)->exists());

        return $code;
    }

    public function ensureReferralCode(): string
    {
        if (blank($this->referral_code)) {
            $this->forceFill(['referral_code' => self::generateReferralCode()])->save();
        }

        return (string) $this->referral_code;
    }

    public function referrer()
    {
        return $this->belongsTo(User::class, 'referred_by');
    }

    /**
     * Badge penjual berdasarkan pesanan selesai dan rata-rata rating.
     */
    public function sellerBadge(): array
    {
        static $cache = [];

        if (array_key_exists($this->id, $cache)) {
            return $cache[$this->id];
        }

        $sales = (int) TransactionDetail::query()
            ->whereHas('product', fn ($query) => $query->where('user_id', $this->id))
            ->whereHas('transaction', fn ($query) => $query->where('status', 'finished'))
            ->sum('quantity');

        $rating = (float) ProductReview::query()
            ->whereHas('product', fn ($query) => $query->where('user_id', $this->id))
            ->avg('rating');

        $label = null;
        if ($sales >= 10 && $rating >= 4.5) {
            $label = 'Star Seller';
        } elseif ($sales >= 5 && $rating >= 4.0) {
            $label = 'Terpercaya';
        } elseif ($sales >= 1) {
            $label = 'Penjual Aktif';
        }

        return $cache[$this->id] = [
            'label' => $label,
            'sales' => $sales,
            'rating' => round($rating, 1),
        ];
    }

    // Relasi ke transactions (legacy)
    public function transactions()
    {
        return $this->hasMany(Transaction::class);
    }

    // Relasi ke orders (Midtrans/Checkout)
    public function orders()
    {
        return $this->hasMany(Order::class);
    }

    // Dompet & ledger saldo
    public function wallet()
    {
        return $this->hasOne(Wallet::class);
    }

    public function walletTransactions()
    {
        return $this->hasMany(WalletTransaction::class);
    }

    // Alamat pengiriman tersimpan
    public function addresses()
    {
        return $this->hasMany(Address::class);
    }

    // Produk konsinyasi yang dijual user
    public function products()
    {
        return $this->hasMany(Product::class);
    }

    // Check if user is admin
    public function isAdmin()
    {
        return $this->role === 'admin';
    }

    // Check if user is customer
    public function isCustomer()
    {
        return $this->role === 'customer';
    }
}
