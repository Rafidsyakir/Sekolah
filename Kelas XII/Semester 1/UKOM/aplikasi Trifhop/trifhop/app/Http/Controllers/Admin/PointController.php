<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\PointsLedger;
use App\Models\User;
use Illuminate\Http\Request;

class PointController extends Controller
{
    public function index(Request $request)
    {
        $search = trim((string) $request->query('q', ''));
        $type = (string) $request->query('type', '');
        $allowedTypes = ['earn', 'referral', 'redeem', 'refund'];

        $pointsOutstanding = (int) User::where('role', 'customer')->sum('points');
        $pointsEarned = (int) PointsLedger::where('points', '>', 0)->sum('points');
        $pointsRedeemed = abs((int) PointsLedger::where('points', '<', 0)->sum('points'));
        $customersWithPoints = User::where('role', 'customer')->where('points', '>', 0)->count();

        $topCustomers = User::where('role', 'customer')
            ->where('points', '>', 0)
            ->orderByDesc('points')
            ->take(5)
            ->get();

        $ledgerQuery = PointsLedger::with(['user', 'transaction'])->latest('id');

        if ($search !== '') {
            $ledgerQuery->where(function ($query) use ($search): void {
                $query->where('description', 'like', '%' . $search . '%')
                    ->orWhereHas('user', function ($userQuery) use ($search): void {
                        $userQuery->where('name', 'like', '%' . $search . '%')
                            ->orWhere('email', 'like', '%' . $search . '%');
                    });
            });
        }

        if (in_array($type, $allowedTypes, true)) {
            $ledgerQuery->where('type', $type);
        }

        $ledger = $ledgerQuery->paginate(20)->withQueryString();

        return view('admin.points.index', compact(
            'pointsOutstanding',
            'pointsEarned',
            'pointsRedeemed',
            'customersWithPoints',
            'topCustomers',
            'ledger',
            'search',
            'type'
        ));
    }
}
