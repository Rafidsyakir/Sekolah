<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Conversation;
use App\Models\PointsLedger;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\User;
use App\Models\Wallet;
use Illuminate\Http\Request;

class CustomerController extends Controller
{
    public function index(Request $request)
    {
        $search = trim((string) $request->query('q', ''));

        $customers = User::where('role', 'customer')
            ->withCount(['transactions as orders_count'])
            ->when($search !== '', function ($query) use ($search): void {
                $like = '%' . $search . '%';
                $query->where(function ($query) use ($like): void {
                    $query->where('name', 'like', $like)
                        ->orWhere('email', 'like', $like)
                        ->orWhere('phone', 'like', $like);
                });
            })
            ->latest()
            ->paginate(20)
            ->withQueryString();

        // Stats untuk dashboard customers
        $totalCustomers = User::where('role', 'customer')->count();
        $activeToday = User::where('role', 'customer')
            ->whereDate('created_at', today())
            ->count();
        $newThisMonth = User::where('role', 'customer')
            ->whereMonth('created_at', now()->month)
            ->whereYear('created_at', now()->year)
            ->count();
        $totalOrders = \App\Models\Transaction::count();

        return view('admin.customers.index', compact('customers', 'search', 'totalCustomers', 'activeToday', 'newThisMonth', 'totalOrders'));
    }

    public function show($id)
    {
        $customer = User::with('referrer')->findOrFail($id);

        $orders = Transaction::with(['details.product'])
            ->where('user_id', $id)
            ->latest()
            ->paginate(10);

        $totalOrders = Transaction::where('user_id', $id)->count();
        $finishedOrders = Transaction::where('user_id', $id)
            ->where('status', 'finished')
            ->paid()
            ->count();
        $totalSpent = Transaction::where('user_id', $id)
            ->where('status', 'finished')
            ->paid()
            ->sum('total_price');

        $ledger = PointsLedger::where('user_id', $id)
            ->latest()
            ->take(8)
            ->get();

        $referralCount = User::where('referred_by', $id)->count();
        $productsListed = Product::where('user_id', $id)->count();
        $conversationCount = Conversation::where('buyer_id', $id)
            ->orWhere('seller_id', $id)
            ->count();
        $wallet = Wallet::where('user_id', $id)->first();

        return view('admin.customers.show', compact(
            'customer',
            'orders',
            'totalOrders',
            'finishedOrders',
            'totalSpent',
            'ledger',
            'referralCount',
            'productsListed',
            'conversationCount',
            'wallet'
        ));
    }
}

