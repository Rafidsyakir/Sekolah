<?php

namespace App\Services;

use App\Models\PointsLedger;
use App\Models\Transaction;
use App\Models\User;
use App\Support\Points;

/**
 * Satu tempat untuk menyelesaikan pesanan: kredit saldo seller,
 * poin belanja pembeli, dan bonus referral. Dipakai oleh konfirmasi
 * pembeli maupun admin agar hasilnya selalu konsisten.
 */
class OrderCompletionService
{
    public function __construct(private WalletService $walletService)
    {
    }

    /**
     * @return array{credited_total: float}
     */
    public function complete(Transaction $order): array
    {
        $order->loadMissing(['details.product.seller']);

        $creditedTotal = 0.0;

        if ($order->status !== 'finished') {
            foreach ($order->details as $detail) {
                $seller = $detail->product?->seller;
                if (!$seller) {
                    continue;
                }

                $amount = (float) $detail->price_at_purchase * (int) $detail->quantity;
                $credited = $this->walletService->credit(
                    $seller,
                    $amount,
                    'Dana penjualan pesanan #' . $order->invoice_code,
                    'transaction_detail',
                    $detail->id
                );

                if ($credited !== null) {
                    $creditedTotal += $amount;
                }
            }

            $order->updateStatus('finished');
        }

        $this->awardPoints($order);

        return ['credited_total' => $creditedTotal];
    }

    private function awardPoints(Transaction $order): void
    {
        $buyer = User::find($order->user_id);
        if (!$buyer) {
            return;
        }

        $alreadyEarned = PointsLedger::where('transaction_id', $order->id)
            ->where('type', 'earn')
            ->exists();

        if (!$alreadyEarned) {
            $earned = Points::earnedForOrder((float) $order->total_price);
            if ($earned > 0) {
                Points::add($buyer, $earned, 'earn', 'Poin dari pesanan #' . $order->invoice_code, $order->id);
            }
        }

        $referrerId = (int) $buyer->referred_by;
        if ($referrerId <= 0) {
            return;
        }

        $bonusGiven = PointsLedger::where('user_id', $referrerId)
            ->where('type', 'referral')
            ->where('transaction_id', $order->id)
            ->exists();

        if ($bonusGiven) {
            return;
        }

        $previousFinished = Transaction::where('user_id', $buyer->id)
            ->where('status', 'finished')
            ->where('id', '!=', $order->id)
            ->exists();

        if ($previousFinished) {
            return;
        }

        $referrer = User::find($referrerId);
        if ($referrer) {
            Points::add($referrer, Points::REFERRAL_BONUS, 'referral', 'Bonus referral dari ' . $buyer->name, $order->id);
        }
    }
}