<?php

namespace App\Services;

use App\Models\Transaction;
use App\Support\Notifier;
use Illuminate\Support\Facades\Log;

/**
 * Menutup pesanan reguler yang tidak dibayar dalam 24 jam.
 *
 * Pembatalan memakai OrderCancellationService agar stok, poin, kupon,
 * dan offer nego dikembalikan dengan aturan yang sama seperti pembatalan
 * manual. Pemeriksaan status dan pembayaran dilakukan di dalam lock agar
 * webhook Midtrans yang datang bersamaan tidak mengubah pesanan yang sudah
 * dibayar.
 */
class OrderExpiryService
{
    public const PAYMENT_WINDOW_HOURS = 24;

    public function expireUnpaidOrders(int $limit = 100): int
    {
        $orders = Transaction::query()
            ->where('order_type', '!=', 'auction')
            ->where('status', 'pending')
            ->where(function ($query): void {
                $query->whereNull('payment_status')
                    ->orWhereIn('payment_status', ['UNPAID', 'PENDING']);
            })
            ->whereNotNull('ordered_at')
            ->where('ordered_at', '<=', now()->subHours(self::PAYMENT_WINDOW_HOURS))
            ->orderBy('ordered_at')
            ->limit($limit)
            ->get();

        $expired = 0;

        foreach ($orders as $order) {
            try {
                $result = app(OrderCancellationService::class)->cancel($order, 'sistem', ['pending'], true);

                if (!empty($result['skipped']) || !empty($result['already_cancelled'])) {
                    continue;
                }

                // Update bersyarat: jangan menimpa PAID bila webhook pembayaran
                // masuk tepat setelah pembatalan commit.
                $updated = Transaction::whereKey($order->id)
                    ->where('status', 'cancelled')
                    ->where(function ($query): void {
                        $query->whereNull('payment_status')
                            ->orWhereIn('payment_status', ['UNPAID', 'PENDING']);
                    })
                    ->update(['payment_status' => 'EXPIRED']);

                if ($updated === 0) {
                    continue;
                }

                $expired++;

                Notifier::send(
                    (int) $order->user_id,
                    'order_expired',
                    'Batas pembayaran terlewat',
                    'Pesanan ' . $order->invoice_code . ' otomatis dibatalkan karena belum dibayar dalam 24 jam.',
                    ['order_id' => $order->id, 'invoice_code' => $order->invoice_code]
                );
            } catch (\Throwable $e) {
                Log::warning('Gagal mengekspansi pesanan', [
                    'order_id' => $order->id,
                    'error' => $e->getMessage(),
                ]);
            }
        }

        return $expired;
    }
}
