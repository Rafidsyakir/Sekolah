<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Auction;
use App\Services\AuctionService;
use App\Support\Notifier;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Log;
use Illuminate\Validation\ValidationException;

class AuctionController extends Controller
{
    public function index(Request $request, AuctionService $service)
    {
        // Jaring pengaman: pembayaran yang masuk sebelum notifikasi diproses
        // tetap langsung tampil sebagai lelang Terjual, bukan Menunggu bayar.
        // Pesanan pemenang yang sudah dibatalkan juga dilepas dari daftar ini.
        $service->syncCancelledAuctionOrders();
        $service->syncPaidAuctionStatuses();

        $status = (string) $request->query('status', 'pending_review');
        $search = trim((string) $request->query('search', ''));

        $query = Auction::with(['product.category', 'seller', 'currentWinner', 'winner', 'order'])
            ->withCount('watchers')
            ->latest();

        if ($status === 'unpaid' || $status === 'ended') {
            $this->applyUnpaidFilter($query);
        } elseif (in_array($status, ['pending_review', 'active', 'sold', 'unsold', 'cancelled', 'rejected'], true)) {
            $query->where('status', $status);
        }

        if ($search !== '') {
            $query->whereHas('product', fn ($q) => $q->where('name', 'like', "%{$search}%"));
        }

        $auctions = $query->paginate(20)->withQueryString();

        $unpaidQuery = Auction::query();
        $this->applyUnpaidFilter($unpaidQuery);

        $stats = [
            'pending_review' => Auction::where('status', 'pending_review')->count(),
            'active' => Auction::where('status', 'active')->count(),
            'unpaid' => $unpaidQuery->count(),
            'sold' => Auction::where('status', 'sold')->count(),
            'unsold' => Auction::where('status', 'unsold')->count(),
            'cancelled' => Auction::where('status', 'cancelled')->count(),
            'all' => Auction::count(),
        ];

        return view('admin.auctions.index', compact('auctions', 'stats', 'status', 'search'));
    }

    /**
     * "Menunggu bayar" hanya untuk lelang ended yang benar-benar punya
     * pesanan pemenang belum lunas dan belum dibatalkan.
     */
    private function applyUnpaidFilter(Builder $query): void
    {
        $query->where('status', 'ended')
            ->whereHas('order', function (Builder $order): void {
                $order->where('status', '!=', 'cancelled')
                    ->whereRaw("UPPER(payment_status) NOT IN ('PAID', 'SETTLEMENT', 'CAPTURE')");
            });
    }

    public function show(Auction $auction, AuctionService $service)
    {
        $service->syncCancelledAuctionOrders();
        $service->syncPaidAuctionStatuses();
        $auction->refresh();

        $auction->load([
            'product.category',
            'seller',
            'currentWinner',
            'winner',
            'order.details.product',
        ]);

        $bids = $auction->bids()
            ->where('round', $auction->round)
            ->with('user')
            ->latest()
            ->take(100)
            ->get();

        $watcherCount = $auction->watchers()->count();

        return view('admin.auctions.show', compact('auction', 'bids', 'watcherCount'));
    }

    public function approve(Auction $auction)
    {
        if (!in_array($auction->status, ['pending_review', 'rejected'], true)) {
            return back()->with('error', 'Lelang ini sudah diproses.');
        }

        $duration = max(1, (int) $auction->duration_days);
        $auction->update([
            'status' => 'active',
            'starts_at' => now(),
            'ends_at' => now()->copy()->addDays($duration),
            'original_ends_at' => now()->copy()->addDays($duration),
            'closed_at' => null,
            'rejection_reason' => null,
            'cancellation_reason' => null,
            'cancelled_at' => null,
        ]);
        $auction->product?->update([
            'review_status' => 'approved',
            'rejection_reason' => null,
            'status' => 'available',
        ]);

        Notifier::send(
            (int) $auction->seller_id,
            'auction_approved',
            'Lelang disetujui',
            'Lelang ' . ($auction->product?->name ?? 'barangmu') . ' sudah tayang dan bisa di-bid.',
            ['auction_id' => $auction->id]
        );

        Log::info('Lelang disetujui admin', ['auction_id' => $auction->id, 'admin_id' => auth()->id()]);

        return back()->with('success', 'Lelang berhasil disetujui dan langsung tayang.');
    }

    public function reject(Request $request, Auction $auction)
    {
        if (!in_array($auction->status, ['pending_review', 'rejected'], true)) {
            return back()->with('error', 'Hanya lelang yang belum tayang yang bisa ditolak.');
        }

        $validated = $request->validate([
            'rejection_reason' => 'required|string|max:1000',
        ]);

        $auction->update([
            'status' => 'rejected',
            'rejection_reason' => $validated['rejection_reason'],
            'cancellation_reason' => null,
            'cancelled_at' => null,
        ]);
        $auction->product?->update([
            'review_status' => 'rejected',
            'rejection_reason' => $validated['rejection_reason'],
            'status' => 'discontinued',
        ]);

        Notifier::send(
            (int) $auction->seller_id,
            'auction_rejected',
            'Lelang ditolak',
            $validated['rejection_reason'],
            ['auction_id' => $auction->id]
        );

        return back()->with('success', 'Lelang ditolak.');
    }

    public function close(Auction $auction, AuctionService $service)
    {
        if ($auction->status !== 'active') {
            return back()->with('error', 'Lelang ini tidak sedang aktif.');
        }

        $service->close($auction, true);

        return back()->with('success', 'Lelang dipaksa selesai. Pemenang dan pesanan sudah diproses.');
    }

    public function cancel(Request $request, Auction $auction, AuctionService $service)
    {
        $validated = $request->validate([
            'cancellation_reason' => 'required|string|max:1000',
        ]);

        try {
            $service->cancelByAdmin($auction, $validated['cancellation_reason']);
        } catch (ValidationException $e) {
            return back()->with('error', collect($e->errors())->flatten()->first() ?: 'Lelang tidak dapat dibatalkan.');
        }

        Log::info('Lelang dibatalkan admin', [
            'auction_id' => $auction->id,
            'admin_id' => auth()->id(),
            'reason' => $validated['cancellation_reason'],
        ]);

        return back()->with('success', 'Lelang dibatalkan dan alasan sudah dikirim ke penjual serta penawar.');
    }

    public function relist(Auction $auction, AuctionService $service)
    {
        try {
            $service->relist($auction, auth()->user(), true);
        } catch (ValidationException $e) {
            return back()->with('error', collect($e->errors())->flatten()->first() ?: 'Lelang tidak dapat ditayangkan ulang.');
        }

        Log::info('Lelang ditayangkan ulang admin', ['auction_id' => $auction->id, 'admin_id' => auth()->id()]);

        return back()->with('success', 'Lelang berhasil ditayangkan ulang dengan ronde baru.');
    }
}
