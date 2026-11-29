<?php

namespace App\Support;

use App\Models\PointsLedger;
use App\Models\User;

/**
 * Aturan poin Trifhop:
 * - Belanja selesai: 1 poin per Rp 10.000 total pesanan.
 * - Referral: 50 poin untuk pengundang saat undangan menyelesaikan pesanan pertama.
 * - Tukar: 1 poin = Rp 500, maksimal 50% subtotal produk per pesanan.
 */
class Points
{
    public const RUPIAH_PER_POINT = 500;

    public const REFERRAL_BONUS = 50;

    public static function add(User $user, int $points, string $type, ?string $description = null, ?int $transactionId = null): void
    {
        if ($points <= 0) {
            return;
        }

        $user->increment('points', $points);

        PointsLedger::create([
            'user_id' => $user->id,
            'points' => $points,
            'type' => $type,
            'description' => $description,
            'transaction_id' => $transactionId,
        ]);
    }

    public static function spend(User $user, int $points, ?string $description = null, ?int $transactionId = null): void
    {
        if ($points <= 0) {
            return;
        }

        $user->decrement('points', $points);

        PointsLedger::create([
            'user_id' => $user->id,
            'points' => -$points,
            'type' => 'redeem',
            'description' => $description,
            'transaction_id' => $transactionId,
        ]);
    }

    public static function earnedForOrder(float $total): int
    {
        return (int) floor(max(0, $total) / 10000);
    }

    public static function maxRedeemable(float $subtotal, int $balance): int
    {
        if ($balance <= 0 || $subtotal <= 0) {
            return 0;
        }

        $bySubtotal = (int) floor(($subtotal * 0.5) / self::RUPIAH_PER_POINT);

        return max(0, min($balance, $bySubtotal));
    }
}