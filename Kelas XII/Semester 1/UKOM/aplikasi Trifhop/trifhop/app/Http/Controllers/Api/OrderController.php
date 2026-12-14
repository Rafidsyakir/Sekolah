<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Transaction;
use App\Models\Address;
use App\Support\Notifier;
use App\Models\Product;
use App\Models\Coupon;
use App\Models\Offer;
use App\Models\CouponUsage;
use App\Models\PointsLedger;
use App\Support\Points;
use App\Models\User;
use App\Services\OrderCancellationService;
use App\Services\OrderCompletionService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Validation\ValidationException;
use Illuminate\Support\Str;

class OrderController extends Controller
{
    /**
     * Create new order (checkout)
     * 🔧 DEEP SURGERY: Now returns SPECIFIC error messages, not generic "terjadi kesalahan di server"
     * 
     * REQUEST:
     * {
     *   "products": [{"id": 43, "quantity": 1}],
     *   "customer_name": "Rafid",
     *   "customer_phone": "081234567890",
     *   "shipping_address": "Jl. Test No. 1",
     *   "shipping_fee": 10000
     * }
     */
    public function store(Request $request)
    {
        // Catat metadata secukupnya; jangan pernah menulis token, alamat, atau data pribadi ke log.
        Log::info('Order create request received', [
            'user_id' => $request->user()?->id ?? null,
            'item_count' => count((array) $request->input('products', [])),
        ]);

        try {
            // === STEP 1: Validate authentication ===
            $user = $request->user();
            if (!$user) {
                Log::warning('Unauthenticated order creation attempt.');
                return response()->json([
                    'success' => false,
                    'message' => 'Unauthenticated',
                    'error' => 'Please login first',
                ], 401);
            }

            // === STEP 2: Validate input data ===
            $validated = $request->validate([
                'products'         => 'required|array|min:1',
                'products.*.id'    => 'required|integer|exists:products,id',
                'products.*.quantity' => 'required|integer|min:1',
                'products.*.variant'    => 'nullable|string|max:100',
                'address_id'       => 'nullable|integer|exists:addresses,id',
                'customer_name'    => 'required_without:address_id|nullable|string|max:255',
                'customer_phone'   => 'required_without:address_id|nullable|string|max:20',
                'shipping_address' => 'required_without:address_id|nullable|string|max:500',
                'shipping_fee'     => 'nullable|numeric|min:0',
                'courier'          => 'nullable|string|max:50',
                'courier_service'  => 'nullable|string|max:50',
                'shipping_weight'  => 'nullable|integer|min:1',
                'client_order_id'  => 'nullable|string|max:100',
                'coupon_code'     => 'nullable|string|max:50',
                'points_used'     => 'nullable|integer|min:0',
            ]);

            // Alamat tersimpan (alamat utama) menggantikan isian manual
            if (!empty($validated['address_id'])) {
                $address = Address::where('user_id', $user->id)->find((int) $validated['address_id']);

                if (!$address) {
                    return response()->json([
                        'success' => false,
                        'message' => 'Alamat pengiriman tidak ditemukan. Pilih alamat lain.',
                    ], 422);
                }

                $validated['customer_name'] = $address->recipient_name;
                $validated['customer_phone'] = $address->phone;
                $validated['shipping_address'] = $address->full_address;
            }

            $auctionProduct = Product::whereIn('id', collect($validated['products'])->pluck('id'))
                ->where('sale_type', 'auction')
                ->first();
            if ($auctionProduct) {
                return response()->json([
                    'success' => false,
                    'message' => 'Barang lelang tidak bisa dibeli lewat checkout biasa. Ikuti lelangnya dari halaman detail.',
                ], 422);
            }

            Log::info('Order validation passed', [
                'user_id' => $user->id,
                'item_count' => count($validated['products']),
            ]);

            $clientOrderId = $validated['client_order_id'] ?? (string) Str::uuid();
            $existingOrder = Transaction::with(['details.product', 'user'])
                ->where('user_id', $user->id)
                ->where('client_order_id', $clientOrderId)
                ->first();

            if ($existingOrder) {
                return response()->json([
                    'success' => true,
                    'message' => 'Order sebelumnya sudah dibuat',
                    'data' => $existingOrder,
                    'idempotent' => true,
                ], 200);
            }

            // === STEP 3: Begin transaction ===
            DB::beginTransaction();
            Log::info('Order database transaction started.');

            // === STEP 4: Validate and calculate product totals ===
            $productSubtotal = 0;
            $productsToUpdate = [];

            foreach ($validated['products'] as $item) {
                $product = Product::whereKey($item['id'])->lockForUpdate()->first();

                if (!$product) {
                    throw new \Exception("❌ Produk dengan ID {$item['id']} tidak ditemukan di database");
                }

                if (($product->sale_type ?? 'fixed') === 'auction') {
                    throw new \Exception("❌ Barang lelang '{$product->name}' tidak bisa dibeli lewat checkout biasa.");
                }

                $availableStock = (int) $product->stock - (int) $product->reserved_stock;
                if ($product->status !== 'available' || $availableStock <= 0) {
                    throw new \Exception("❌ Produk '{$product->name}' tidak tersedia (status: {$product->status})");
                }

                if ($availableStock < (int) $item['quantity']) {
                    throw new \Exception("❌ Stok '{$product->name}' tidak cukup. Tersedia: {$availableStock}, Diminta: {$item['quantity']}");
                }

                $acceptedOffer = Offer::where('buyer_id', (int) $user->id)
                    ->where('product_id', $product->id)
                    ->where('status', 'accepted')
                    ->latest('id')
                    ->lockForUpdate()
                    ->first();
                $unitPrice = $acceptedOffer ? (float) $acceptedOffer->amount : (float) $product->price;

                $productSubtotal += $unitPrice * $item['quantity'];
                $productsToUpdate[] = [
                    'product'  => $product,
                    'quantity' => $item['quantity'],
                    'variant'  => $item['variant'] ?? null,
                    'unit_price' => $unitPrice,
                    'offer' => $acceptedOffer,
                ];
            }

            Log::info('Order products validated.', [
                'products_count' => count($productsToUpdate),
                'subtotal' => $productSubtotal,
            ]);

            // === STEP 5: Calculate total with shipping ===
            $shippingFee = (int) ($validated['shipping_fee'] ?? 10000);
            $coupon = null;
            $discountAmount = 0;

            if (!empty($validated['coupon_code'])) {
                $coupon = Coupon::whereRaw('LOWER(code) = ?', [strtolower($validated['coupon_code'])])
                    ->lockForUpdate()
                    ->first();

                if (!$coupon || !$coupon->isValidFor($productSubtotal) || $coupon->userQuotaLeft((int) $user->id) < 1) {
                    throw new \Exception('Kupon tidak valid, sudah habis, atau tidak memenuhi syarat.');
                }

                $discountAmount = $coupon->calculateDiscount($productSubtotal);
            }

            $pointsRequested = (int) ($validated['points_used'] ?? 0);
            $pointsUsed = 0;
            $pointsDiscount = 0;

            if ($pointsRequested > 0) {
                $maxPoints = Points::maxRedeemable($productSubtotal, (int) $user->points);

                if ($pointsRequested > $maxPoints) {
                    throw new \Exception('Poin tidak cukup atau melebihi batas tukar 50% subtotal.');
                }

                $pointsUsed = $pointsRequested;
                $pointsDiscount = $pointsUsed * Points::RUPIAH_PER_POINT;
            }

            $totalPrice  = max(0, $productSubtotal + $shippingFee - $discountAmount - $pointsDiscount);

            Log::info('Order pricing calculated.', [
                'subtotal' => $productSubtotal,
                'shipping_fee' => $shippingFee,
                'total_price' => $totalPrice,
            ]);

            // === STEP 6: Create transaction in database ===
            $transaction = Transaction::create([
                'user_id'          => $user->id,
                'client_order_id'  => $clientOrderId,
                'invoice_code'     => Transaction::generateInvoiceCode(),
                'total_price'      => $totalPrice,
                'discount_amount'  => $discountAmount,
                'points_used'      => $pointsUsed,
                'points_discount'  => $pointsDiscount,
                'coupon_code'      => $coupon?->code,
                'status'           => 'pending',
                'payment_status'   => 'UNPAID',
                'customer_name'    => $validated['customer_name'],
                'customer_phone'   => $validated['customer_phone'],
                'shipping_address' => $validated['shipping_address'],
                'courier'          => $validated['courier'] ?? null,
                'courier_service'  => $validated['courier_service'] ?? null,
                'shipping_weight'  => $validated['shipping_weight'] ?? null,
                'ordered_at'       => now(),
            ]);

            Log::info('Order transaction created.', [
                'transaction_id' => $transaction->id,
                'invoice_code' => $transaction->invoice_code,
            ]);

            if ($pointsUsed > 0) {
                Points::spend($user, $pointsUsed, 'Tukar poin pesanan ' . $transaction->invoice_code, $transaction->id);
            }

            if ($coupon) {
                CouponUsage::create([
                    'coupon_id' => $coupon->id,
                    'user_id' => $user->id,
                    'transaction_id' => $transaction->id,
                ]);
                $coupon->increment('used_count');
            }

            // === STEP 7: Create transaction details and update stock ===
            foreach ($productsToUpdate as $item) {
                $product  = $item['product'];
                $quantity = $item['quantity'];

                $transaction->details()->create([
                    'product_id'         => $product->id,
                    'price_at_purchase'  => $item['unit_price'],
                    'quantity'           => $quantity,
                    'variant'            => $item['variant'] ?? null,
                    'stock_reserved'    => true,
                    'stock_decremented' => false,
                ]);

                if (!empty($item['offer'])) {
                    $item['offer']->update([
                        'status' => 'used',
                        'transaction_id' => $transaction->id,
                    ]);
                }

                $newReservedStock = (int) $product->reserved_stock + $quantity;
                $product->update([
                    'reserved_stock' => $newReservedStock,
                ]);

                Log::info('Product stock reserved for order.', [
                    'product_id' => $product->id,
                    'product_name' => $product->name,
                    'stock' => $product->stock,
                    'reserved_stock' => $newReservedStock,
                ]);
            }

            // === STEP 8: Commit transaction ===
            DB::commit();
            Log::info('Order database transaction committed.');

            // Notifikasi: beri tahu penjual produk yang dipesan
            $sellerIds = $transaction->details
                ->map(fn ($detail) => $detail->product?->user_id)
                ->filter()
                ->unique();

            foreach ($sellerIds as $sellerId) {
                Notifier::send(
                    (int) $sellerId,
                    'order_new',
                    'Pesanan baru masuk',
                    "Ada pesanan {$transaction->invoice_code} untuk produk kamu.",
                    ['order_id' => $transaction->id, 'invoice_code' => $transaction->invoice_code]
                );
            }

            Notifier::send(
                (int) $user->id,
                'order_created',
                'Pesanan berhasil dibuat',
                "Pesanan {$transaction->invoice_code} menunggu pembayaran.",
                ['order_id' => $transaction->id, 'invoice_code' => $transaction->invoice_code]
            );

            // === STEP 9: Load and return complete transaction data ===
            $transaction->load(['details.product', 'user']);

            Log::info('Order created successfully.', [
                'order_id' => $transaction->id,
                'user_id' => $user->id,
                'total_price' => $totalPrice,
            ]);

            return response()->json([
                'success' => true,
                'message' => 'Order created successfully',
                'data'    => $transaction,
            ], 201);

        } catch (ValidationException $e) {
            DB::rollBack();
            
            // 🔧 DEEP SURGERY: Extract specific validation errors with USER-FRIENDLY messages
            $validationErrors = $e->errors();
            $errorMessages = [];
            $userFriendlyMessage = '';
            
            foreach ($validationErrors as $field => $messages) {
                foreach ($messages as $message) {
                    $errorMessages[] = "[$field] $message";
                    
                    // Extract product ID from field if validation is about product
                    if (str_contains($field, 'products')) {
                        if (str_contains($message, 'invalid') || str_contains($message, 'selected')) {
                            $userFriendlyMessage = 'ID produk tidak valid atau produk tidak ditemukan. Silakan refresh daftar produk dan coba lagi.';
                        }
                    }
                }
            }
            
            Log::error('Order validation failed.', [
                'errors' => $errorMessages,
                'user_id' => $user->id,
                'item_count' => count((array) $request->input('products', [])),
            ]);
            
            return response()->json([
                'success' => false,
                'message' => $userFriendlyMessage ?: 'Validasi gagal',
                'error' => $userFriendlyMessage ?: implode(' | ', $errorMessages),
                'errors' => $validationErrors,
                'error_type' => 'VALIDATION',
            ], 422);

        } catch (\Exception $e) {
            DB::rollBack();

            if ($request->filled('client_order_id')) {
                $existingOrder = Transaction::with(['details.product', 'user'])
                    ->where('user_id', $request->user()?->id)
                    ->where('client_order_id', $request->input('client_order_id'))
                    ->first();

                if ($existingOrder) {
                    return response()->json([
                        'success' => true,
                        'message' => 'Order sebelumnya sudah dibuat',
                        'data' => $existingOrder,
                        'idempotent' => true,
                    ], 200);
                }
            }
            
            // Log konteks secukupnya; data alamat/telepon tidak boleh masuk log.
            Log::error('Order creation failed.', [
                'exception' => get_class($e),
                'error_message' => Str::limit($e->getMessage(), 500),
                'file' => $e->getFile(),
                'line' => $e->getLine(),
                'user_id' => $request->user()?->id,
                'item_count' => count((array) $request->input('products', [])),
            ]);

            // 🔧 DEEP SURGERY: Return SPECIFIC error message to Android, not generic "terjadi kesalahan di server"
            $errorMessage = $e->getMessage();
            
            // Extract meaningful error from exception
            $specificError = $this->extractSpecificError($errorMessage);
            
            return response()->json([
                'success' => false,
                'message' => $specificError['user_message'],
                'error'   => $errorMessage,  // Technical error for logs
                'error_type' => $specificError['type'],
                'debug' => config('app.debug') ? [
                    'exception_class' => get_class($e),
                    'code' => $e->getCode(),
                    'file' => $e->getFile(),
                    'line' => $e->getLine(),
                ] : null,
            ], 500);
        }
    }

    /**
     * 🔧 DEEP SURGERY: Extract specific error message from exception
     */
    private function extractSpecificError($errorMessage): array
    {
        // Product not found
        if (str_contains($errorMessage, 'tidak ditemukan')) {
            return [
                'type' => 'PRODUCT_NOT_FOUND',
                'user_message' => 'Produk tidak ditemukan: ' . $errorMessage,
            ];
        }
        
        // Product not available
        if (str_contains($errorMessage, 'tidak tersedia')) {
            return [
                'type' => 'PRODUCT_UNAVAILABLE',
                'user_message' => 'Produk tidak tersedia: ' . $errorMessage,
            ];
        }
        
        // Insufficient stock
        if (str_contains($errorMessage, 'Stok') || str_contains($errorMessage, 'stock')) {
            return [
                'type' => 'INSUFFICIENT_STOCK',
                'user_message' => 'Stok tidak cukup: ' . $errorMessage,
            ];
        }
        
        // Database error
        if (str_contains($errorMessage, 'Database') || str_contains($errorMessage, 'database')) {
            return [
                'type' => 'DATABASE_ERROR',
                'user_message' => 'Gagal menyimpan pesanan ke database. Silakan coba lagi.',
            ];
        }
        
        // Default: return error message as-is
        return [
            'type' => 'UNKNOWN_ERROR',
            'user_message' => $errorMessage,
        ];
    }

    /**
     * Get one order owned by the authenticated user.
     */
    public function show(Request $request, int $id)
    {
        try {
            $order = Transaction::with(['details.product', 'user'])
                ->where('user_id', $request->user()->id)
                ->find($id);

            if (!$order) {
                return response()->json([
                    'success' => false,
                    'message' => 'Pesanan tidak ditemukan',
                ], 404);
            }

            return response()->json([
                'success' => true,
                'message' => 'Detail pesanan berhasil diambil',
                'data' => $order,
            ]);
        } catch (\Exception $e) {
            Log::error('Failed to fetch order detail', [
                'error' => $e->getMessage(),
                'user_id' => $request->user()?->id,
                'order_id' => $id,
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Gagal mengambil detail pesanan',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Get current orders (pending, packed, sent)
     */
    public function current(Request $request)
    {
        try {
            $orders = Transaction::with(['details.product'])
                ->where('user_id', $request->user()->id)
                ->whereIn('status', ['pending', 'packed', 'sent'])
                ->latest()
                ->get();

            return response()->json([
                'success' => true,
                'message' => 'Current orders retrieved successfully',
                'data' => $orders,
            ]);
        } catch (\Exception $e) {
            // 🔧 DEEP SURGERY: Return specific error message
            Log::error('Failed to fetch current orders', [
                'error' => $e->getMessage(),
                'user_id' => $request->user()?->id,
            ]);
            
            return response()->json([
                'success' => false,
                'message' => 'Gagal mengambil pesanan aktif',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Get past orders (finished)
     */
    public function past(Request $request)
    {
        try {
            $orders = Transaction::with(['details.product'])
                ->where('user_id', $request->user()->id)
                ->where('status', 'finished')
                ->latest()
                ->get();

            return response()->json([
                'success' => true,
                'message' => 'Past orders retrieved successfully',
                'data' => $orders,
            ]);
        } catch (\Exception $e) {
            // 🔧 DEEP SURGERY: Return specific error message
            Log::error('Failed to fetch past orders', [
                'error' => $e->getMessage(),
                'user_id' => $request->user()?->id,
            ]);
            
            return response()->json([
                'success' => false,
                'message' => 'Gagal mengambil pesanan selesai',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Pembeli mengonfirmasi pesanan diterima.
     * Seller menerima nilai jual setiap item miliknya.
     */
    public function confirmReceived(Request $request, int $id, OrderCompletionService $completionService)
    {
        try {
            $order = DB::transaction(function () use ($request, $id, $completionService) {
                $order = Transaction::with(['details.product.seller'])
                    ->where('user_id', $request->user()->id)
                    ->lockForUpdate()
                    ->findOrFail($id);

                if ($order->status === 'finished') {
                    return ['order' => $order, 'already_confirmed' => true, 'credited_total' => 0.0];
                }

                if ($order->status !== 'sent') {
                    throw new \RuntimeException('Pesanan belum dikirim, jadi belum bisa dikonfirmasi diterima.');
                }

                $creditedTotal = $completionService->complete($order)['credited_total'];

                return [
                    'order' => $order->fresh(['details.product']),
                    'already_confirmed' => false,
                    'credited_total' => $creditedTotal,
                ];
            });

            return response()->json([
                'success' => true,
                'message' => $order['already_confirmed']
                    ? 'Pesanan sudah dikonfirmasi sebelumnya.'
                    : 'Pesanan diterima dan saldo seller telah dikreditkan.',
                'data' => $order['order'],
                'already_confirmed' => $order['already_confirmed'],
                'credited_total' => $order['credited_total'],
            ]);
        } catch (\Illuminate\Database\Eloquent\ModelNotFoundException) {
            return response()->json([
                'success' => false,
                'message' => 'Pesanan tidak ditemukan.',
            ], 404);
        } catch (\RuntimeException $e) {
            return response()->json([
                'success' => false,
                'message' => $e->getMessage(),
            ], 422);
        } catch (\Throwable $e) {
            Log::error('Gagal konfirmasi pesanan diterima', [
                'order_id' => $id,
                'user_id' => $request->user()?->id,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Gagal mengonfirmasi pesanan.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }

    /**
     * Pembeli membatalkan pesanan yang belum diproses (status pending).
     */
    public function cancel(Request $request, int $id, OrderCancellationService $cancellationService)
    {
        try {
            $order = Transaction::where('user_id', $request->user()->id)->findOrFail($id);

            if ($order->status === 'cancelled') {
                return response()->json([
                    'success' => true,
                    'message' => 'Pesanan sudah dibatalkan sebelumnya.',
                    'data' => $order->fresh(),
                ]);
            }

            if ($order->status !== 'pending') {
                return response()->json([
                    'success' => false,
                    'message' => 'Pesanan sudah diproses dan tidak dapat dibatalkan. Hubungi penjual atau admin.',
                ], 422);
            }

            $result = $cancellationService->cancel($order, 'pembeli', ['pending']);

            $message = 'Pesanan berhasil dibatalkan.';
            if ($result['points_refunded'] > 0) {
                $message .= ' ' . $result['points_refunded'] . ' poin dikembalikan.';
            }
            $message .= match ($result['refund']['status'] ?? 'not_paid') {
                'succeeded' => ' Dana telah dikembalikan ke metode pembayaran asal.',
                'manual' => ' Pembayaran akan diproses refund manual oleh admin.',
                'failed' => ' Refund otomatis gagal; admin akan memproses refund manual.',
                default => '',
            };

            return response()->json([
                'success' => true,
                'message' => $message,
                'data' => $order->fresh(['details.product']),
            ]);
        } catch (\Illuminate\Database\Eloquent\ModelNotFoundException) {
            return response()->json([
                'success' => false,
                'message' => 'Pesanan tidak ditemukan.',
            ], 404);
        } catch (\RuntimeException $e) {
            return response()->json([
                'success' => false,
                'message' => $e->getMessage(),
            ], 422);
        } catch (\Throwable $e) {
            Log::error('Gagal membatalkan pesanan', [
                'order_id' => $id,
                'user_id' => $request->user()?->id,
                'error' => $e->getMessage(),
            ]);

            return response()->json([
                'success' => false,
                'message' => 'Gagal membatalkan pesanan.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }
}
