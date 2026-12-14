<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Auction;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\TransactionDetail;
use App\Models\User;
use Illuminate\Support\Facades\DB;

class DashboardController extends Controller
{
    public function index()
    {
        // Total Revenue dari finished transactions
        $totalRevenue = Transaction::where('status', 'finished')
            ->paid()
            ->sum('total_price');

        // Total Orders (semua transaksi)
        $totalOrders = Transaction::count();

        // Jumlah unit terjual dari pesanan yang sudah selesai.
        // Menghitung unit, bukan status produk, agar konsisten dengan laporan.
        $soldProducts = TransactionDetail::whereHas('transaction', function ($query): void {
            $query->where('status', 'finished')->paid();
        })->sum('quantity');

        // Total stok pakaian yang masih available
        $availableStock = Product::where('status', 'available')->sum('stock');

        // Total Customers
        $totalCustomers = User::where('role', 'customer')->count();

        // Pending orders
        $pendingOrders = Transaction::where('status', 'pending')->count();

        // Poin beredar & moderasi produk
        $pointsOutstanding = (int) User::where('role', 'customer')->sum('points');
        $pendingModeration = Product::where('review_status', 'pending_review')->count();
        $pendingAuctions = Auction::where('status', 'pending_review')->count();
        $activeAuctions = Auction::where('status', 'active')->where('ends_at', '>', now())->count();

        // Lelang aktif untuk papan live di dasbor.
        $liveAuctions = Auction::with(['product', 'seller'])
            ->where('status', 'active')
            ->where('ends_at', '>', now())
            ->orderBy('ends_at')
            ->take(4)
            ->get();

        // Sales Analytics - Monthly untuk 6 bulan terakhir (SQLite compatible)
        $salesByMonth = Transaction::select(
                DB::raw("strftime('%Y-%m', ordered_at) as month"),
                DB::raw('SUM(total_price) as total'),
                DB::raw('COUNT(*) as count')
            )
            ->where('status', 'finished')
            ->paid()
            ->where('ordered_at', '>=', now()->subMonths(6))
            ->groupBy('month')
            ->orderBy('month', 'asc')
            ->get();

        // Recent Transactions (10 terakhir)
        $recentTransactions = Transaction::with(['user', 'details.product'])
            ->latest()
            ->take(10)
            ->get();

        // Top Selling Products
        $topProducts = Product::with('category')
            ->select('products.*', DB::raw('COALESCE(SUM(transaction_details.quantity), 0) as sales_count'))
            ->join('transaction_details', 'products.id', '=', 'transaction_details.product_id')
            ->join('transactions', 'transaction_details.transaction_id', '=', 'transactions.id')
            ->where('transactions.status', 'finished')
            ->whereRaw("UPPER(transactions.payment_status) IN ('PAID', 'SETTLEMENT', 'CAPTURE')")
            ->groupBy('products.id')
            ->orderBy('sales_count', 'desc')
            ->take(5)
            ->get();

        return view('admin.dashboard', compact(
            'totalRevenue',
            'totalOrders',
            'soldProducts',
            'availableStock',
            'totalCustomers',
            'pendingOrders',
            'pointsOutstanding',
            'pendingModeration',
            'pendingAuctions',
            'activeAuctions',
            'liveAuctions',
            'salesByMonth',
            'recentTransactions',
            'topProducts'
        ));
    }
}
