<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Transaction;
use App\Services\AuctionService;
use App\Services\OrderCancellationService;
use App\Services\OrderExpiryService;
use App\Services\PaymentRefundService;
use App\Support\Notifier;
use App\Support\PublicUrl;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Midtrans\Config;
use Midtrans\Transaction as MidtransTransaction;
use Midtrans\Snap;
use Exception;

class CheckoutController extends Controller
{
    /**
     * 🔧 MIDTRANS INTEGRATION: Create payment using Midtrans Snap API
     * 
     * REQUEST: POST /api/checkout
     * {
     *   "order_id": 1
     * }
     * 
     * RESPONSE:
     * {
     *   "success": true,
     *   "message": "Snap token Midtrans berhasil dibuat",
     *   "data": {
     *     "snap_token": "...",
     *     "redirect_url": "https://app.sandbox.midtrans.com/snap/v2/vtweb/...",
     *     "payment_url": "https://app.sandbox.midtrans.com/snap/v2/vtweb/..."
     *   }
     * }
     */
    public function checkout(Request $request)
    {
        $validated = $request->validate([
            'order_id' => 'required|integer|exists:transactions,id',
        ]);

        $order = Transaction::where('id', $validated['order_id'])
            ->where('user_id', $request->user()->id)
            ->first();

        if (!$order) {
            return response()->json([
                'success' => false,
                'message' => 'Order tidak ditemukan',
                'error' => 'Order dengan ID ' . $validated['order_id'] . ' tidak ada untuk user ini',
            ], 404);
        }

        try {
            // === Validasi data yang WAJIB ada sebelum memanggil Midtrans ===
            $user = $request->user();
            $userEmail = $user->email;
            if (empty($userEmail)) {
                return response()->json([
                    'success' => false,
                    'message' => 'Email pengguna tidak tersedia',
                    'error' => 'User email kosong - tidak bisa membuat transaksi pembayaran',
                    'debug' => config('app.debug') ? 'User email is empty' : null,
                ], 422);
            }

            $paidStatuses = ['PAID', 'SETTLEMENT', 'CAPTURE', 'SUCCESS'];
            if ($order->status !== 'pending' || in_array(strtoupper((string) $order->payment_status), $paidStatuses, true)) {
                return response()->json([
                    'success' => false,
                    'message' => 'Pesanan ini tidak dapat dibayar lagi.',
                ], 422);
            }

            if ($order->ordered_at && $order->ordered_at->lte(now()->subHours(OrderExpiryService::PAYMENT_WINDOW_HOURS))) {
                return response()->json([
                    'success' => false,
                    'message' => 'Batas waktu pembayaran 24 jam sudah lewat. Silakan buat pesanan baru.',
                ], 422);
            }

            $totalPrice = (int) $order->total_price;
            if ($totalPrice <= 0) {
                return response()->json([
                    'success' => false,
                    'message' => 'Total harga tidak valid',
                    'error' => "Total harga harus lebih dari 0. Nilai saat ini: $totalPrice",
                    'debug' => config('app.debug') ? "Amount must be greater than 0, got: {$totalPrice}" : null,
                ], 422);
            }

            // === Midtrans Configuration ===
            Config::$serverKey = (string) config('services.midtrans.server_key');
            Config::$clientKey = (string) config('services.midtrans.client_key');
            Config::$isSanitized = true;
            Config::$is3ds = (bool) config('services.midtrans.enable_3d_secure', true);
            // Midtrans SDK v2.6.2 reads this option directly on PHP 8+.
            Config::$curlOptions[CURLOPT_HTTPHEADER] = [];
            Config::$curlOptions[CURLOPT_TIMEOUT] = 30;

            // Set environment
            $mode = config('services.midtrans.mode', 'sandbox');
            Config::$isProduction = ($mode === 'production');

            if (empty(Config::$serverKey) || empty(Config::$clientKey)) {
                return response()->json([
                    'success' => false,
                    'message' => 'Konfigurasi Midtrans tidak lengkap',
                    'error' => 'MIDTRANS_SERVER_KEY atau MIDTRANS_CLIENT_KEY tidak dikonfigurasi di .env',
                    'debug' => config('app.debug') ? 'Midtrans keys not configured' : null,
                ], 500);
            }

            if ($order->midtrans_token && $order->midtrans_redirect_url) {
                return response()->json([
                    'success' => true,
                    'message' => 'Pembayaran untuk order ini sudah tersedia',
                    'data' => [
                        'order_id' => $order->id,
                        'transaction_id' => $order->midtrans_order_id,
                        'amount' => (float) $order->total_price,
                        'customer_email' => (string) $userEmail,
                        'description' => 'Pembayaran Trifhop',
                        'snap_token' => $order->midtrans_token,
                        'redirect_url' => $order->midtrans_redirect_url,
                        'payment_url' => $order->midtrans_redirect_url,
                        'mode' => $mode,
                    ],
                    'idempotent' => true,
                ]);
            }

            // Callback dipilih otomatis: env manual -> URL tunnel aktif -> APP_URL.
            // Jadi saat ngrok dipakai, Midtrans mengarah ke domain ngrok, bukan localhost.
            Config::$overrideNotifUrl = $this->notificationUrl();

            // === Prepare transaction data for Midtrans ===
            $orderId = 'TRIFHOP-ORDER-' . $order->id . '-' . time();

            // Get order items from database (transaction details)
            $items = [];
            $orderDetails = $order->details()->get() ?? [];
            if ($orderDetails && count($orderDetails) > 0) {
                foreach ($orderDetails as $detail) {
                    $items[] = [
                        'id' => (string) $detail->id,
                        'price' => (int) $detail->price_at_purchase,
                        'quantity' => (int) $detail->quantity,
                        'name' => (string) ($detail->product->name ?? 'Product #' . $detail->product_id),
                    ];
                }
            } else {
                // Fallback jika items tidak ada
                $items[] = [
                    'id' => (string) $order->id,
                    'price' => $totalPrice,
                    'quantity' => 1,
                    'name' => 'Trifhop Order #' . $order->id,
                ];
            }

            $transactionData = [
                'transaction_details' => [
                    'order_id' => $orderId,
                    'gross_amount' => $totalPrice,
                ],
                'customer_details' => [
                    'first_name' => $user->name ?? 'Customer',
                    'email' => $userEmail,
                    'phone' => $user->phone ?? '0',
                ],
                'item_details' => $items,
            ];

            Log::info('📤 Creating Midtrans transaction', [
                'order_id' => $orderId,
                'amount' => $totalPrice,
                'customer_email' => $userEmail,
                'items_count' => count($items),
            ]);

            // === Create Snap token ===
            $snapToken = Snap::getSnapToken($transactionData);

            // === Generate payment redirect URL ===
            $paymentUrl = 'https://app.' . ($mode === 'production' ? '' : 'sandbox.') . 'midtrans.com/snap/v2/vtweb/' . $snapToken;

            // === Update order with Midtrans transaction details ===
            $order->update([
                'payment_status' => 'PENDING',
                'midtrans_transaction_id' => $orderId,
                'midtrans_order_id' => $orderId,
                'midtrans_token' => $snapToken,
                'midtrans_redirect_url' => $paymentUrl,
            ]);

            Log::info('Midtrans Snap token created.', [
                'order_id' => $order->id,
                'midtrans_order_id' => $orderId,
            ]);

            return response()->json([
                'success' => true,
                'message' => 'Snap token Midtrans berhasil dibuat',
                'data' => [
                    'order_id' => $order->id,
                    'transaction_id' => $orderId,
                    'amount' => (float) $order->total_price,
                    'customer_email' => (string) $userEmail,
                    'description' => 'Pembayaran Trifhop',
                    'snap_token' => $snapToken,
                    'redirect_url' => $paymentUrl,
                    'payment_url' => $paymentUrl,
                    'mode' => $mode,
                ],
            ]);

        } catch (Exception $e) {
            // === Midtrans Exception Handling ===
            Log::error('❌ Midtrans checkout error', [
                'message' => $e->getMessage(),
                'exception_class' => get_class($e),
                'file' => $e->getFile(),
                'line' => $e->getLine(),
                'order_id' => $validated['order_id'] ?? null,
            ]);

            // Check for specific error types
            $errorMessage = $e->getMessage();
            $statusCode = 500;

            if (str_contains($errorMessage, 'authentication') || str_contains($errorMessage, 'unauthorized') || str_contains($errorMessage, '401')) {
                return response()->json([
                    'success' => false,
                    'message' => 'Gagal autentikasi dengan Midtrans',
                    'error' => 'Konfigurasi Midtrans API key tidak valid atau kadaluarsa',
                    'debug' => config('app.debug') ? 'Check MIDTRANS_SERVER_KEY and MIDTRANS_CLIENT_KEY in .env' : null,
                ], 401);
            }

            if (str_contains($errorMessage, 'connection') || str_contains($errorMessage, 'timeout')) {
                return response()->json([
                    'success' => false,
                    'message' => 'Gagal terhubung ke Midtrans',
                    'error' => 'Server Midtrans sedang tidak merespons. Silakan coba lagi.',
                ], 503);
            }

            return response()->json([
                'success' => false,
                'message' => 'Gagal membuat transaksi pembayaran',
                'error' => $errorMessage,
                'debug' => config('app.debug') ? [
                    'exception_class' => get_class($e),
                    'file' => $e->getFile(),
                    'line' => $e->getLine(),
                ] : null,
            ], $statusCode);
        }
    }

    /**
     * Handle Midtrans payment notifications/callbacks
     */
    public function notification(Request $request)
    {
        $serverKey = (string) config('services.midtrans.server_key');
        if (empty($serverKey)) {
            return response()->json([
                'success' => false,
                'message' => 'MIDTRANS_SERVER_KEY not configured',
            ], 500);
        }

        $transactionStatus = $request->input('transaction_status');
        $orderId = $request->input('order_id');
        $signatureKey = $request->input('signature_key');

        if (!$orderId || !$transactionStatus) {
            return response()->json([
                'success' => false,
                'message' => 'Invalid notification payload',
            ], 422);
        }

        // Verify signature
        $grossAmount = $request->input('gross_amount');
        $expectedSignature = hash('sha512', $orderId . $transactionStatus . $grossAmount . $serverKey);

        if ($signatureKey !== $expectedSignature) {
            Log::warning('⚠️ Invalid Midtrans notification signature', [
                'order_id' => $orderId,
                'expected' => $expectedSignature,
                'received' => $signatureKey,
            ]);
            return response()->json([
                'success' => false,
                'message' => 'Invalid signature',
            ], 401);
        }

        // Find order
        $order = Transaction::where('midtrans_order_id', $orderId)->first();
        if (!$order) {
            Log::warning('⚠️ Midtrans notification for unknown order', [
                'order_id' => $orderId,
            ]);
            return response()->json([
                'success' => false,
                'message' => 'Order not found',
            ], 404);
        }

        // Update order payment status based on transaction status
        $paymentStatus = match ($transactionStatus) {
            'settlement' => 'PAID',
            'capture' => 'PAID',
            'pending' => 'PENDING',
            'deny' => 'FAILED',
            'cancel' => 'CANCELLED',
            'expire' => 'EXPIRED',
            'refund' => 'REFUND',
            default => 'UNKNOWN',
        };
        $wasCancelled = false;

        DB::transaction(function () use (&$order, &$wasCancelled, $orderId, $transactionStatus, $paymentStatus): void {
            // Kunci baris: notifikasi Midtrans bisa datang berurutan/paralel.
            $order = Transaction::whereKey($order->id)->lockForUpdate()->firstOrFail();
            $wasCancelled = $order->status === 'cancelled';

            // Notifikasi pending/gagal yang datang setelah pembatalan tidak
            // boleh menimpa status EXPIRED/CANCELLED yang sudah final.
            $paymentUpdate = ['midtrans_transaction_status' => $transactionStatus];
            $alreadyRefunded = strtoupper((string) $order->payment_status) === 'REFUNDED'
                || $order->refund_status === 'succeeded';
            if (!($wasCancelled && ($paymentStatus !== 'PAID' || $alreadyRefunded))) {
                $paymentUpdate['payment_status'] = $paymentStatus;
            }
            $order->update($paymentUpdate);

            // Pesanan yang sudah dibatalkan stoknya sudah dikembalikan.
            // Jangan kurangi stok lagi jika pembayaran telat masuk.
            if (!($wasCancelled && $paymentStatus === 'PAID')) {
                $this->syncStockForPaymentStatus($order, $paymentStatus);
            }

            if ($paymentStatus === 'PAID') {
                app(AuctionService::class)->markSoldForPaidOrder($order->fresh());
            }

            Log::info('✅ Midtrans notification processed', [
                'order_id' => $order->id,
                'midtrans_order_id' => $orderId,
                'transaction_status' => $transactionStatus,
                'payment_status' => $paymentStatus,
                'was_cancelled' => $wasCancelled,
            ]);
        });

        $order->refresh();

        // Dana yang masuk setelah pesanan dibatalkan harus dikembalikan otomatis.
        if ($wasCancelled && $paymentStatus === 'PAID' && !in_array($order->refund_status, ['succeeded', 'manual', 'processing'], true)) {
            $refund = app(PaymentRefundService::class)->refund($order->fresh());

            Notifier::send(
                (int) $order->user_id,
                'order_refunded',
                $refund['status'] === 'succeeded'
                    ? 'Dana Pesanan Dikembalikan'
                    : 'Refund Pesanan Sedang Diproses',
                $refund['status'] === 'succeeded'
                    ? 'Pembayaran untuk pesanan #' . $order->invoice_code . ' masuk setelah pesanan dibatalkan. Dana sudah direfund ke metode pembayaran asal.'
                    : 'Pembayaran untuk pesanan #' . $order->invoice_code . ' masuk setelah pesanan dibatalkan. Admin akan memproses pengembalian dana.',
                ['order_id' => $order->id, 'refund_status' => $refund['status']]
            );
        }

        return response()->json([
            'success' => true,
            'message' => 'Notification processed successfully',
        ]);
    }

    /**
     * Check payment status for a specific order
     */
    public function checkPaymentStatus(Request $request, int $orderId)
    {
        $order = Transaction::where('id', $orderId)
            ->where('user_id', $request->user()->id)
            ->first();

        if (!$order) {
            return response()->json([
                'success' => false,
                'message' => 'Order tidak ditemukan',
            ], 404);
        }

        if (!$order->midtrans_order_id) {
            return response()->json([
                'success' => false,
                'message' => 'Midtrans transaction belum dibuat untuk order ini',
            ], 422);
        }

        try {
            Config::$serverKey = config('services.midtrans.server_key');
            Config::$isProduction = config('services.midtrans.mode') === 'production';
            
            $status = MidtransTransaction::status($order->midtrans_order_id);
            $midtransStatus = (string) data_get($status, 'transaction_status', 'unknown');
            $paymentStatus = $this->mapMidtransStatus($midtransStatus);

            $wasCancelled = false;
            DB::transaction(function () use (&$order, &$wasCancelled, $paymentStatus, $midtransStatus): void {
                $order = Transaction::whereKey($order->id)->lockForUpdate()->firstOrFail();
                $wasCancelled = $order->status === 'cancelled';

                $paymentUpdate = ['midtrans_transaction_status' => $midtransStatus];
                $alreadyRefunded = strtoupper((string) $order->payment_status) === 'REFUNDED'
                    || $order->refund_status === 'succeeded';
                if (!($wasCancelled && ($paymentStatus !== 'PAID' || $alreadyRefunded))) {
                    $paymentUpdate['payment_status'] = $paymentStatus;
                }
                $order->update($paymentUpdate);

                if (!($wasCancelled && $paymentStatus === 'PAID')) {
                    $this->syncStockForPaymentStatus($order, $paymentStatus);
                }

                if ($paymentStatus === 'PAID') {
                    app(AuctionService::class)->markSoldForPaidOrder($order->fresh());
                }
            });

            $order->refresh();

            if ($wasCancelled && $paymentStatus === 'PAID' && !in_array($order->refund_status, ['succeeded', 'manual', 'processing'], true)) {
                $refund = app(PaymentRefundService::class)->refund($order);
                Notifier::send(
                    (int) $order->user_id,
                    'order_refunded',
                    $refund['status'] === 'succeeded'
                        ? 'Dana Pesanan Dikembalikan'
                        : 'Refund Pesanan Sedang Diproses',
                    $refund['status'] === 'succeeded'
                        ? 'Pembayaran untuk pesanan #' . $order->invoice_code . ' masuk setelah pesanan dibatalkan. Dana sudah direfund ke metode pembayaran asal.'
                        : 'Pembayaran untuk pesanan #' . $order->invoice_code . ' masuk setelah pesanan dibatalkan. Admin akan memproses pengembalian dana.',
                    ['order_id' => $order->id, 'refund_status' => $refund['status']]
                );
                $order->refresh();
            }

            $paymentStatus = (string) $order->payment_status;
            $order->load(['details.product', 'user']);
            
            return response()->json([
                'success' => true,
                'data' => [
                    'order' => $order,
                    'order_id' => $order->id,
                    'transaction_status' => $midtransStatus,
                    'payment_status' => $paymentStatus,
                    'gross_amount' => data_get($status, 'gross_amount', $order->total_price),
                    'invoice_status' => $paymentStatus,
                    'invoice_url' => $order->midtrans_redirect_url,
                ]
            ]);
        } catch (Exception $e) {
            // A Snap transaction may not exist in Core API until the payment page
            // has been opened. Treat that state as pending, not as a server error.
            if ((int) $e->getCode() === 404 || str_contains(strtolower($e->getMessage()), "transaction doesn't exist")) {
                if ($order->status !== 'cancelled') {
                    $order->update([
                        'payment_status' => 'PENDING',
                        'midtrans_transaction_status' => 'pending',
                    ]);
                }
                $order->refresh()->load(['details.product', 'user']);

                return response()->json([
                    'success' => true,
                    'message' => 'Pembayaran masih menunggu',
                    'data' => [
                        'order' => $order,
                        'order_id' => $order->id,
                        'transaction_status' => 'pending',
                        'payment_status' => (string) $order->payment_status,
                        'gross_amount' => (float) $order->total_price,
                        'invoice_status' => (string) $order->payment_status,
                        'invoice_url' => $order->midtrans_redirect_url,
                    ],
                ]);
            }

            Log::error('❌ Error checking Midtrans payment status', [
                'order_id' => $orderId,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Gagal memeriksa status pembayaran',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Map Midtrans transaction status to payment status
     */
    private function mapMidtransStatus(string $transactionStatus): string
    {
        return match ($transactionStatus) {
            'settlement', 'capture' => 'PAID',
            'pending' => 'PENDING',
            'deny' => 'FAILED',
            'cancel' => 'CANCELLED',
            'expire' => 'EXPIRED',
            'refund' => 'REFUND',
            default => 'UNKNOWN',
        };
    }

    private function syncStockForPaymentStatus(Transaction $order, string $paymentStatus): void
    {
        if ($paymentStatus === 'PAID') {
            $order->decrementStockForPayment();
            $this->redeemCoupon($order);
            $order->update(['paid_at' => now()]);
            return;
        }

        if ($paymentStatus === 'REFUND') {
            $order->restoreStockAfterRefund();
            return;
        }

        if (in_array($paymentStatus, ['FAILED', 'CANCELLED', 'EXPIRED'], true)) {
            // Jangan pernah membatalkan pesanan yang sudah pernah lunas
            // (notifikasi gagal yang datang terlambat).
            if ($order->paid_at !== null) {
                return;
            }

            if ($order->status === 'pending') {
                // Pembatalan penuh: stok, poin, kupon, offer, dan lelang.
                app(OrderCancellationService::class)->cancel(
                    $order,
                    'sistem',
                    ['pending'],
                    true
                );
            } else {
                $order->releaseStockReservation();
            }
        }
    }

    private function redeemCoupon(Transaction $order): void
    {
        if (!$order->coupon_code || $order->coupon_redeemed_at) {
            return;
        }

        // used_count sudah dinaikkan saat order dibuat (kuota dipesan), dan
        // CouponUsage juga sudah dibuat. Di sini cukup tandai redeemed agar
        // webhook PAID yang berulang tidak menaikkan kuota dua kali.
        $order->update(['coupon_redeemed_at' => now()]);
    }

    /**
     * URL notifikasi Midtrans yang dipakai sekarang.
     *
     * Prioritas: MIDTRANS_NOTIFICATION_URL (manual) -> TUNNEL_URL aktif
     * -> APP_URL. Semua menghasilkan endpoint /api/midtrans/notification.
     */
    protected function notificationUrl(): ?string
    {
        $manual = trim((string) config('services.midtrans.notification_url', ''));

        if ($manual !== '' && filter_var($manual, FILTER_VALIDATE_URL)) {
            return $manual;
        }

        return PublicUrl::absolute('/api/midtrans/notification');
    }
}