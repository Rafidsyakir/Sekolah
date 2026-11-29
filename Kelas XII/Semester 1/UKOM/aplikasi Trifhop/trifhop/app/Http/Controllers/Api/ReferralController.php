<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\PointsLedger;
use App\Models\User;
use App\Support\Points;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class ReferralController extends Controller
{
    public function index(Request $request): JsonResponse
    {
        $user = $request->user();
        $code = $user->ensureReferralCode();

        $history = PointsLedger::where('user_id', $user->id)
            ->latest()
            ->limit(50)
            ->get(['id', 'points', 'type', 'description', 'created_at']);

        return response()->json([
            'success' => true,
            'message' => 'Poin dan referral berhasil dimuat.',
            'data' => [
                'points' => (int) $user->points,
                'referral_code' => $code,
                'referred_count' => User::where('referred_by', $user->id)->count(),
                'total_earned' => (int) PointsLedger::where('user_id', $user->id)->where('points', '>', 0)->sum('points'),
                'rules' => [
                    'earn_per_order' => '1 poin setiap Rp 10.000 total pesanan selesai',
                    'referral_bonus' => Points::REFERRAL_BONUS . ' poin saat teman menyelesaikan pesanan pertama',
                    'redeem_rate' => '1 poin = Rp ' . Points::RUPIAH_PER_POINT . ', maksimal 50% subtotal produk',
                ],
                'history' => $history,
            ],
        ]);
    }
}