<?php

namespace App\Services;

use App\Models\Transaction;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Midtrans\Config;
use Midtrans\Transaction as MidtransTransaction;

/**
 * Refund otomatis ke Midtrans untuk pesanan yang sudah dibayar.
 * Bila transaksi tidak punya ID Midtrans / kunci API, refund ditandai manual.
 */
class PaymentRefundService
{
    private const PAID_STATUSES = ['paid', 'settlement', 'capture', 'success', 'settled'];

    public function refund(Transaction $order): array
    {
        $paid = in_array(strtolower((string) $order->payment_status), self::PAID_STATUSES, true);

        if (!$paid) {
            return ['attempted' => false, 'status' => 'not_paid', 'message' => null];
        }

        if ($order->refund_status === 'succeeded') {
            return [
                'attempted' => false,
                'status' => 'succeeded',
                'message' => 'Pembayaran sudah pernah direfund.',
            ];
        }

        $amount = (int) round((float) $order->total_price);
        $refundKey = 'refund-' . $order->id . '-' . $order->invoice_code;
        $serverKey = (string) config('services.midtrans.server_key');

        if (empty($order->midtrans_order_id) || empty($serverKey)) {
            $order->update([
                'refund_status' => 'manual',
                'refund_amount' => $amount,
                'refund_failure_reason' => empty($order->midtrans_order_id)
                    ? 'Pesanan tidak memiliki ID transaksi Midtrans.'
                    : 'Kunci server Midtrans belum dikonfigurasi.',
            ]);

            return [
                'attempted' => false,
                'status' => 'manual',
                'message' => 'Refund perlu diproses manual oleh admin.',
            ];
        }

        Config::$serverKey = $serverKey;
        Config::$clientKey = (string) config('services.midtrans.client_key');
        Config::$isProduction = config('services.midtrans.mode', 'sandbox') === 'production';
        Config::$isSanitized = true;
        Config::$is3ds = (bool) config('services.midtrans.enable_3d_secure', true);
        Config::$curlOptions[CURLOPT_HTTPHEADER] = [];
        Config::$curlOptions[CURLOPT_TIMEOUT] = 30;

        $order->update([
            'refund_status' => 'processing',
            'refund_amount' => $amount,
            'refund_failure_reason' => null,
        ]);

        try {
            $response = MidtransTransaction::refund($order->midtrans_order_id, [
                'refund_key' => $refundKey,
                'amount' => $amount,
                'reason' => 'Pesanan ' . $order->invoice_code . ' dibatalkan',
            ]);

            $reference = $refundKey;
            if (is_array($response)) {
                $reference = (string) ($response['refund_chargeback_id'] ?? $response['refund_key'] ?? $refundKey);
            } elseif (is_object($response)) {
                $reference = (string) ($response->refund_chargeback_id ?? $response->refund_key ?? $refundKey);
            }

            $order->update([
                'payment_status' => 'REFUNDED',
                'refund_status' => 'succeeded',
                'refund_reference' => $reference,
                'refund_failure_reason' => null,
                'refunded_at' => now(),
            ]);

            Log::info('Refund Midtrans berhasil', [
                'order_id' => $order->id,
                'invoice' => $order->invoice_code,
                'amount' => $amount,
                'reference' => $reference,
            ]);

            return [
                'attempted' => true,
                'status' => 'succeeded',
                'message' => 'Dana berhasil direfund ke metode pembayaran asal.',
            ];
        } catch (\Throwable $e) {
            $order->update([
                'refund_status' => 'failed',
                'refund_failure_reason' => Str::limit($e->getMessage(), 1000),
            ]);

            Log::error('Refund Midtrans gagal', [
                'order_id' => $order->id,
                'invoice' => $order->invoice_code,
                'error' => $e->getMessage(),
            ]);

            return [
                'attempted' => true,
                'status' => 'failed',
                'message' => 'Refund otomatis gagal: ' . $e->getMessage(),
            ];
        }
    }
}