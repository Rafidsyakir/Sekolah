<?php

namespace App\Services;

use App\Models\Coupon;
use App\Models\CouponUsage;
use App\Models\Offer;
use App\Models\PointsLedger;
use App\Models\Transaction;
use App\Models\User;
use App\Support\Notifier;
use App\Support\Points;
use Illuminate\Support\Facades\DB;
use RuntimeException;

/**
 * Membatalkan pesanan yang belum selesai:
 * - stok dikembalikan (atau reservasi dilepas bila belum dibayar)
 * - poin yang ditukar dikembalikan
 * - kuota kupon dikembalikan
 * - offer nego diaktifkan lagi
 * - pembeli & penjual mendapat notifikasi
 */
class OrderCancellationService
{
    public function cancel(Transaction $order, string $actor = 'admin', array $allowedStatuses = ['pending', 'packed', 'sent'], bool $requireUnpaid = false): array
    {
        return DB::transaction(function () use ($order, $actor, $allowedStatuses, $requireUnpaid) {
            $locked = Transaction::with(['details.product', 'user'])->lockForUpdate()->findOrFail($order->id);

            if ($locked->status === 'cancelled') {
                // Idempoten: bila data lama masih menyisakan lelang ended,
                // lepaskan juga saat pembatalan diulang.
                if ($locked->order_type === 'auction' && $locked->auction_id) {
                    app(AuctionService::class)->releaseCancelledAuctionOrder($locked);
                }

                return [
                    'already_cancelled' => true,
                    'points_refunded' => 0,
                    'coupon_released' => false,
                    'paid' => false,
                    'refund' => ['status' => 'not_paid', 'message' => null],
                ];
            }

            if ($locked->status === 'finished') {
                throw new RuntimeException('Pesanan yang sudah selesai tidak dapat dibatalkan.');
            }

            if (!in_array($locked->status, $allowedStatuses, true)) {
                throw new RuntimeException('Status pesanan tidak dapat dibatalkan.');
            }

            $paid = $locked->paid_at !== null
                || in_array(strtolower((string) $locked->payment_status), ['paid', 'settlement', 'capture', 'success', 'settled'], true);

            // Scheduler hanya boleh membatalkan pesanan yang benar-benar belum
            // dibayar. Bila webhook Midtrans sudah masuk, jangan disentuh.
            if ($requireUnpaid && $paid) {
                return [
                    'already_cancelled' => false,
                    'skipped' => true,
                    'points_refunded' => 0,
                    'coupon_released' => false,
                    'paid' => true,
                    'refund' => ['status' => 'not_paid', 'message' => null],
                ];
            }

            // Stok: pesanan yang sudah dibayar sudah memotong stok, yang belum dibayar masih reservasi.
            $locked->restoreStockAfterRefund();
            $locked->releaseStockReservation();

            // Poin yang dipakai untuk pesanan ini dikembalikan sekali saja.
            $pointsRefunded = 0;
            $pointsUsed = (int) $locked->points_used;
            if ($pointsUsed > 0) {
                $alreadyRefunded = PointsLedger::where('transaction_id', $locked->id)
                    ->where('type', 'refund')
                    ->exists();

                if (!$alreadyRefunded) {
                    $buyer = User::find($locked->user_id);
                    if ($buyer) {
                        Points::add(
                            $buyer,
                            $pointsUsed,
                            'refund',
                            'Pengembalian poin pesanan #' . $locked->invoice_code,
                            $locked->id
                        );
                        $pointsRefunded = $pointsUsed;
                    }
                }
            }

            // Kupon: hapus pemakaian dan kembalikan kuota.
            $couponReleased = false;
            $usage = CouponUsage::where('transaction_id', $locked->id)->first();
            if ($usage) {
                Coupon::whereKey($usage->coupon_id)
                    ->where('used_count', '>', 0)
                    ->decrement('used_count');
                $usage->delete();
                $couponReleased = true;
            }

            // Offer yang sudah dipakai dikembalikan ke accepted agar bisa dipakai lagi.
            Offer::where('transaction_id', $locked->id)->update([
                'status' => 'accepted',
                'transaction_id' => null,
            ]);

            // cancelled_at tidak ada di tabel transactions, jadi update langsung.
            $locked->update(['status' => 'cancelled']);

            // Pesanan lelang yang dibatalkan tidak boleh meninggalkan lelang
            // berstatus ended dan terus tampil sebagai "Menunggu bayar".
            if ($locked->order_type === 'auction' && $locked->auction_id) {
                app(AuctionService::class)->releaseCancelledAuctionOrder($locked);
            }

            $refund = app(PaymentRefundService::class)->refund($locked);
            $refundNote = match ($refund['status']) {
                'succeeded' => ' Dana telah dikembalikan ke metode pembayaran asal.',
                'manual' => ' Pembayaran akan diproses refund manual oleh admin.',
                'failed' => ' Refund otomatis gagal; admin akan memproses refund manual.',
                default => '',
            };
            $notified = [];

            if ($locked->user) {
                Notifier::send(
                    (int) $locked->user_id,
                    'order_cancelled',
                    'Pesanan dibatalkan',
                    "Pesanan {$locked->invoice_code} telah dibatalkan." . $refundNote,
                    ['order_id' => $locked->id, 'invoice_code' => $locked->invoice_code]
                );
                $notified[] = (int) $locked->user_id;
            }

            $sellerIds = $locked->details
                ->map(fn ($detail) => $detail->product?->user_id)
                ->filter()
                ->unique();

            foreach ($sellerIds as $sellerId) {
                Notifier::send(
                    (int) $sellerId,
                    'order_cancelled',
                    'Pesanan dibatalkan',
                    "Pesanan {$locked->invoice_code} dibatalkan oleh {$actor}.",
                    ['order_id' => $locked->id, 'invoice_code' => $locked->invoice_code]
                );
            }

            return [
                'already_cancelled' => false,
                'skipped' => false,
                'points_refunded' => $pointsRefunded,
                'coupon_released' => $couponReleased,
                'paid' => $paid,
                'refund' => $refund,
                'notified' => $notified,
            ];
        });
    }
}