<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\ProductResource;
use App\Http\Resources\WalletTransactionResource;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\WalletTransaction;
use App\Support\Notifier;
use Illuminate\Http\Request;

class SellerController extends Controller
{
    /**
     * Statistik ringkas seller (overview dashboard).
     * GET /api/seller/stats
     */
    public function stats(Request $request)
    {
        $user = $request->user();

        $totalProducts = Product::where('user_id', $user->id)->count();
        $activeProducts = Product::where('user_id', $user->id)
            ->where('review_status', 'approved')
            ->where('status', 'available')
            ->count();
        $pendingProducts = Product::where('user_id', $user->id)
            ->where('review_status', 'pending_review')
            ->count();
        $rejectedProducts = Product::where('user_id', $user->id)
            ->where('review_status', 'rejected')
            ->count();

        // Pesanan nyata tersimpan di tabel transactions (checkout aplikasi)
        $orderIds = \App\Models\TransactionDetail::whereHas('product', function ($q) use ($user) {
            $q->where('user_id', $user->id);
        })->pluck('transaction_id')->unique();

        $totalOrders = Transaction::whereIn('id', $orderIds)->count();
        $pendingOrders = Transaction::whereIn('id', $orderIds)->where('status', 'pending')->count();
        $processingOrders = Transaction::whereIn('id', $orderIds)->whereIn('status', ['packed', 'sent'])->count();
        $completedOrders = Transaction::whereIn('id', $orderIds)->whereIn('status', ['finished', 'completed'])->count();

        $totalEarnings = WalletTransaction::where('user_id', $user->id)->where('type', 'credit')->sum('amount');
        $pendingEarnings = WalletTransaction::where('user_id', $user->id)->where('type', 'credit')->where('status', 'pending')->sum('amount');
        $availableBalance = (float) $user->wallet_balance;

        return response()->json([
            'success' => true,
            'data' => [
                'products' => [
                    'total' => $totalProducts,
                    'active' => $activeProducts,
                    'pending_review' => $pendingProducts,
                    'rejected' => $rejectedProducts,
                ],
                'orders' => [
                    'total' => $totalOrders,
                    'pending' => $pendingOrders,
                    'processing' => $processingOrders,
                    'completed' => $completedOrders,
                ],
                'earnings' => [
                    'total_earnings' => (float) $totalEarnings,
                    'pending_earnings' => (float) $pendingEarnings,
                    'available_balance' => $availableBalance,
                ],
            ],
        ]);
    }

    /**
     * Daftar produk seller dengan filter & pagination.
     * GET /api/seller/products
     */
    public function products(Request $request)
    {
        $query = Product::with('category')->where('user_id', $request->user()->id);

        if ($request->filled('status')) {
            $query->where('review_status', $request->query('status'));
        }

        if ($request->filled('search')) {
            $search = $request->query('search');
            $query->where(function ($q) use ($search) {
                $q->where('name', 'like', "%{$search}%")
                    ->orWhere('description', 'like', "%{$search}%");
            });
        }

        $products = $query->latest()->paginate(15)->withQueryString();

        return response()->json([
            'success' => true,
            'data' => ProductResource::collection($products->getCollection())->resolve($request),
            'pagination' => [
                'current_page' => $products->currentPage(),
                'last_page' => $products->lastPage(),
                'per_page' => $products->perPage(),
                'total' => $products->total(),
            ],
        ]);
    }

    /**
     * Daftar pesanan masuk untuk produk seller.
     * GET /api/seller/orders
     */
    public function orders(Request $request)
    {
        $user = $request->user();

        $query = Transaction::with(['details.product'])->whereHas('details.product', function ($q) use ($user) {
            $q->where('user_id', $user->id);
        });

        if ($request->filled('status')) {
            $query->where('status', $request->query('status'));
        }

        $orders = $query->latest()->paginate(15)->withQueryString();

        $orderData = $orders->getCollection()->map(function (Transaction $order) use ($user) {
            $sellerItems = $order->details->filter(function ($item) use ($user) {
                return $item->product !== null && $item->product->user_id === $user->id;
            });

            return [
                'id' => $order->id,
                'invoice_code' => $order->invoice_code,
                'status' => $order->status,
                'payment_status' => $order->payment_status,
                'customer_name' => $order->customer_name,
                'customer_phone' => $order->customer_phone,
                'shipping_address' => $order->shipping_address,
                'courier' => $order->courier,
                'courier_service' => $order->courier_service,
                'tracking_number' => $order->tracking_number,
                'shipping_weight' => $order->shipping_weight,
                'total_price' => (float) $order->total_price,
                'ordered_at' => $order->ordered_at,
                'packed_at' => $order->packed_at,
                'sent_at' => $order->sent_at,
                'items' => $sellerItems->map(function ($item) {
                    return [
                        'product_name' => $item->product->name,
                        'quantity' => $item->quantity,
                        'variant' => $item->variant,
                        'price_at_purchase' => (float) $item->price_at_purchase,
                        'subtotal' => (float) ($item->price_at_purchase * $item->quantity),
                    ];
                })->values()->all(),
                'seller_subtotal' => (float) $sellerItems->sum(fn ($i) => $i->price_at_purchase * $i->quantity),
            ];
        });

        return response()->json([
            'success' => true,
            'data' => $orderData,
            'pagination' => [
                'current_page' => $orders->currentPage(),
                'last_page' => $orders->lastPage(),
                'per_page' => $orders->perPage(),
                'total' => $orders->total(),
            ],
        ]);
    }

    /**
     * Penjual menandai pesanan sudah dikemas.
     * POST /api/seller/orders/{id}/packed
     */
    public function markPacked(Request $request, int $id)
    {
        $transaction = Transaction::with('details.product')->find($id);

        if (!$transaction) {
            return response()->json(['success' => false, 'message' => 'Pesanan tidak ditemukan'], 404);
        }

        if (!$this->sellerOwnsOrder($transaction, $request->user()->id)) {
            return response()->json(['success' => false, 'message' => 'Pesanan ini bukan milik produk kamu'], 403);
        }

        if (in_array($transaction->status, ['finished', 'completed', 'cancelled'], true)) {
            return response()->json(['success' => false, 'message' => 'Pesanan sudah selesai'], 422);
        }

        if (!$this->isPaid($transaction)) {
            return response()->json(['success' => false, 'message' => 'Pesanan belum dibayar dan belum bisa dikemas.'], 422);
        }

        $transaction->update(['status' => 'packed', 'packed_at' => now()]);

        Notifier::send(
            (int) $transaction->user_id,
            'order_packed',
            'Pesanan sedang dikemas',
            "Pesanan {$transaction->invoice_code} sedang disiapkan penjual.",
            ['order_id' => $transaction->id, 'invoice_code' => $transaction->invoice_code]
        );

        return response()->json(['success' => true, 'message' => 'Pesanan ditandai sudah dikemas']);
    }

    /**
     * Penjual mengirim pesanan: simpan kurir + nomor resi.
     * POST /api/seller/orders/{id}/shipping
     */
    public function ship(Request $request, int $id)
    {
        $validated = $request->validate([
            'courier' => 'required|string|max:50',
            'courier_service' => 'nullable|string|max:50',
            'tracking_number' => 'required|string|max:100',
        ]);

        $transaction = Transaction::with('details.product')->find($id);

        if (!$transaction) {
            return response()->json(['success' => false, 'message' => 'Pesanan tidak ditemukan'], 404);
        }

        if (!$this->sellerOwnsOrder($transaction, $request->user()->id)) {
            return response()->json(['success' => false, 'message' => 'Pesanan ini bukan milik produk kamu'], 403);
        }

        if (in_array($transaction->status, ['finished', 'completed', 'cancelled'], true)) {
            return response()->json(['success' => false, 'message' => 'Pesanan sudah selesai'], 422);
        }

        if (!$this->isPaid($transaction)) {
            return response()->json(['success' => false, 'message' => 'Pesanan belum dibayar dan belum bisa dikirim.'], 422);
        }

        $transaction->update([
            'courier' => $validated['courier'],
            'courier_service' => $validated['courier_service'] ?? null,
            'tracking_number' => $validated['tracking_number'],
            'status' => 'sent',
            'sent_at' => now(),
        ]);

        Notifier::send(
            (int) $transaction->user_id,
            'order_shipped',
            'Pesanan kamu sudah dikirim',
            "Pesanan {$transaction->invoice_code} dikirim via {$validated['courier']} ({$validated['tracking_number']}).",
            ['order_id' => $transaction->id, 'invoice_code' => $transaction->invoice_code, 'tracking_number' => $validated['tracking_number']]
        );

        return response()->json([
            'success' => true,
            'message' => 'Nomor resi disimpan, pembeli sudah diberi tahu',
            'data' => [
                'courier' => $transaction->courier,
                'courier_service' => $transaction->courier_service,
                'tracking_number' => $transaction->tracking_number,
                'status' => $transaction->status,
            ],
        ]);
    }

    /**
     * Riwayat pendapatan / transaksi wallet.
     * GET /api/seller/earnings
     */
    public function earnings(Request $request)
    {
        $user = $request->user();

        $query = WalletTransaction::where('user_id', $user->id)->where('type', 'credit');

        if ($request->filled('status')) {
            $query->where('status', $request->query('status'));
        }

        $transactions = $query->latest()->paginate(20)->withQueryString();

        $totalCredited = WalletTransaction::where('user_id', $user->id)
            ->where('type', 'credit')
            ->where('status', 'completed')
            ->sum('amount');

        return response()->json([
            'success' => true,
            'data' => WalletTransactionResource::collection($transactions->items())->resolve($request),
            'pagination' => [
                'current_page' => $transactions->currentPage(),
                'last_page' => $transactions->lastPage(),
                'per_page' => $transactions->perPage(),
                'total' => $transactions->total(),
            ],
            'summary' => [
                'total_credited' => (float) $totalCredited,
                'available_balance' => (float) $user->wallet_balance,
            ],
        ]);
    }

    private function isPaid(Transaction $transaction): bool
    {
        return in_array(strtolower((string) $transaction->payment_status), ['paid', 'settlement', 'capture', 'success', 'settled'], true);
    }

    private function sellerOwnsOrder(Transaction $transaction, int $sellerId): bool
    {
        return $transaction->details->contains(function ($detail) use ($sellerId) {
            return $detail->product !== null && (int) $detail->product->user_id === $sellerId;
        });
    }
}