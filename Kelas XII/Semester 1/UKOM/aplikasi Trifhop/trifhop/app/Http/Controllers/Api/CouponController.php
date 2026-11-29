<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Coupon;
use Illuminate\Http\Request;

class CouponController extends Controller
{
    public function validateCode(Request $request)
    {
        $validated = $request->validate([
            'code' => ['required', 'string', 'max:50'],
            'subtotal' => ['required', 'integer', 'min:0'],
        ]);

        $userId = (int) $request->user()->id;
        $coupon = Coupon::whereRaw('LOWER(code) = ?', [strtolower($validated['code'])])->first();
        if (!$coupon) {
            return response()->json([
                'success' => false,
                'message' => 'Kode kupon tidak ditemukan.',
            ], 422);
        }
        if (!$coupon->isValidFor((int) $validated['subtotal'])) {
            return response()->json([
                'success' => false,
                'message' => 'Kupon tidak valid, sudah habis, atau tidak memenuhi syarat.',
            ], 422);
        }
        if ($coupon->userQuotaLeft($userId) < 1) {
            return response()->json([
                'success' => false,
                'message' => 'Kupon ini sudah kamu pakai dan tidak bisa dipakai lagi.',
            ], 422);
        }

        return response()->json([
            'success' => true,
            'message' => 'Kupon berhasil digunakan',
            'data' => [
                'code' => $coupon->code,
                'discount_amount' => $coupon->calculateDiscount((int) $validated['subtotal']),
                'per_user_limit' => max(1, (int) $coupon->per_user_limit),
                'user_quota_left' => $coupon->userQuotaLeft($userId),
            ],
        ]);
    }
}
