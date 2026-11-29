<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

class Coupon extends Model
{
    use HasFactory;

    protected $fillable = [
        'code',
        'type',
        'value',
        'minimum_purchase',
        'maximum_discount',
        'usage_limit',
        'per_user_limit',
        'used_count',
        'starts_at',
        'expires_at',
        'is_active',
    ];

    protected $casts = [
        'value' => 'integer',
        'minimum_purchase' => 'integer',
        'maximum_discount' => 'integer',
        'usage_limit' => 'integer',
        'per_user_limit' => 'integer',
        'used_count' => 'integer',
        'starts_at' => 'datetime',
        'expires_at' => 'datetime',
        'is_active' => 'boolean',
    ];

    public function usages()
    {
        return $this->hasMany(CouponUsage::class);
    }

    public function usageCountFor(int $userId): int
    {
        return $this->usages()->where('user_id', $userId)->count();
    }

    public function userQuotaLeft(int $userId): int
    {
        return max(0, max(1, (int) $this->per_user_limit) - $this->usageCountFor($userId));
    }

    public function isValidFor(int $subtotal): bool
    {
        $now = now();

        return $this->is_active
            && $subtotal >= $this->minimum_purchase
            && (!$this->starts_at || $now->greaterThanOrEqualTo($this->starts_at))
            && (!$this->expires_at || $now->lessThanOrEqualTo($this->expires_at))
            && (!$this->usage_limit || $this->used_count < $this->usage_limit);
    }

    public function calculateDiscount(int $subtotal): int
    {
        if ($this->type === 'percentage') {
            $discount = (int) floor($subtotal * ($this->value / 100));
            return $this->maximum_discount
                ? min($discount, $this->maximum_discount)
                : $discount;
        }

        return min($this->value, $subtotal);
    }
}
