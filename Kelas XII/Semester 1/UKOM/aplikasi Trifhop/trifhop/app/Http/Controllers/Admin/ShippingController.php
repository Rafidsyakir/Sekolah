<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Transaction;
use App\Support\Notifier;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Log;

/**
 * Pusat pemantauan pengiriman: pembayaran, pengemasan, kurir/resi,
 * milestone, keterlambatan 24 jam, dan status penyelesaian/refund.
 */
class ShippingController extends Controller
{
    public function index(Request $request)
    {
        $status = (string) $request->query('status', 'all');
        $search = trim((string) $request->query('q', ''));
        $courier = trim((string) $request->query('courier', ''));

        $orders = $this->query($status, $search, $courier)
            ->with(['user', 'details.product.seller'])
            ->latest('ordered_at')
            ->paginate(20)
            ->withQueryString();

        $totalShipments = Transaction::whereIn('status', ['pending', 'packed', 'sent', 'finished', 'cancelled'])->count();
        $awaitingPack = Transaction::where('status', 'pending')
            ->where($this->paidClause())
            ->count();
        $inTransit = Transaction::whereIn('status', ['packed', 'sent'])->count();
        $delivered = Transaction::where('status', 'finished')->count();
        $unpaid = Transaction::where('status', 'pending')
            ->where(function (Builder $q): void {
                $q->whereNull('paid_at')
                    ->whereRaw("UPPER(COALESCE(payment_status, '')) NOT IN ('PAID', 'SETTLEMENT', 'CAPTURE', 'SUCCESS', 'SETTLED')");
            })
            ->count();
        $issues = Transaction::where('status', 'cancelled')
            ->orWhereIn('payment_status', ['refunded', 'refund', 'chargeback'])
            ->count();

        $couriers = Transaction::whereNotNull('courier')
            ->where('courier', '<>', '')
            ->distinct()
            ->orderBy('courier')
            ->pluck('courier');

        return view('admin.shipping.index', compact(
            'orders',
            'status',
            'search',
            'courier',
            'couriers',
            'totalShipments',
            'awaitingPack',
            'inTransit',
            'delivered',
            'unpaid',
            'issues'
        ));
    }

    /**
     * Simpan kurir/resi atau ubah status pengemasan/pengiriman dari admin.
     */
    public function update(Request $request, Transaction $order)
    {
        $validated = $request->validate([
            'courier' => 'nullable|string|max:50',
            'courier_service' => 'nullable|string|max:50',
            'tracking_number' => 'nullable|string|max:100',
            'status' => 'required|in:packed,sent',
        ], [
            'status.required' => 'Pilih status pengiriman.',
            'status.in' => 'Status hanya boleh Dikemas atau Dikirim.',
        ]);

        if (in_array($order->status, ['finished', 'cancelled', 'expired'], true)) {
            return back()->with('error', 'Pesanan yang sudah selesai atau dibatalkan tidak dapat diubah pengirimannya.');
        }

        if (!$this->isPaid($order)) {
            return back()->with('error', 'Pesanan belum dibayar. Pengiriman belum dapat diproses.');
        }

        if ($validated['status'] === 'sent' && blank($validated['tracking_number'] ?? null)) {
            return back()->with('error', 'Nomor resi wajib diisi sebelum menandai pesanan dikirim.')->withInput();
        }

        if ($validated['status'] === 'sent' && blank($validated['courier'] ?? null)) {
            return back()->with('error', 'Nama kurir wajib diisi sebelum menandai pesanan dikirim.')->withInput();
        }

        $wasSent = $order->status === 'sent';
        $oldStatus = $order->status;

        $order->update([
            'courier' => $validated['courier'] ?? $order->courier,
            'courier_service' => $validated['courier_service'] ?? $order->courier_service,
            'tracking_number' => $validated['tracking_number'] ?? $order->tracking_number,
            'status' => $validated['status'],
            'packed_at' => $order->packed_at ?? ($validated['status'] === 'packed' ? now() : $order->packed_at),
            'sent_at' => $validated['status'] === 'sent' ? ($order->sent_at ?? now()) : $order->sent_at,
        ]);

        if ($validated['status'] === 'sent' && !$wasSent) {
            Notifier::send(
                (int) $order->user_id,
                'order_shipped',
                'Pesanan kamu sudah dikirim',
                "Pesanan {$order->invoice_code} dikirim via " . strtoupper((string) $order->courier)
                    . ' (' . $order->tracking_number . ').',
                [
                    'order_id' => $order->id,
                    'invoice_code' => $order->invoice_code,
                    'tracking_number' => $order->tracking_number,
                ]
            );
        }

        Log::info('Admin memperbarui pengiriman', [
            'order_id' => $order->id,
            'from' => $oldStatus,
            'to' => $validated['status'],
            'admin_id' => $request->user()?->id,
            'tracking_number' => $order->tracking_number,
        ]);

        return back()->with('success', "Pengiriman {$order->invoice_code} berhasil diperbarui.");
    }

    private function query(string $status, string $search, string $courier): Builder
    {
        $query = Transaction::query()
            ->whereIn('status', ['pending', 'packed', 'sent', 'finished', 'cancelled']);

        if ($status === 'to_pack') {
            $query->where('status', 'pending')->where($this->paidClause());
        } elseif ($status === 'in_transit') {
            $query->whereIn('status', ['packed', 'sent']);
        } elseif ($status === 'delivered') {
            $query->where('status', 'finished');
        } elseif ($status === 'unpaid') {
            $query->where('status', 'pending')->where(function (Builder $q): void {
                $q->whereNull('paid_at')
                    ->whereRaw("UPPER(COALESCE(payment_status, '')) NOT IN ('PAID', 'SETTLEMENT', 'CAPTURE', 'SUCCESS', 'SETTLED')");
            });
        } elseif ($status === 'problem') {
            $query->where(function (Builder $q): void {
                $q->where('status', 'cancelled')
                    ->orWhereIn('payment_status', ['refunded', 'refund', 'chargeback']);
            });
        }

        if ($search !== '') {
            $like = '%' . $search . '%';
            $query->where(function (Builder $q) use ($like): void {
                $q->where('invoice_code', 'like', $like)
                    ->orWhere('customer_name', 'like', $like)
                    ->orWhere('customer_phone', 'like', $like)
                    ->orWhere('tracking_number', 'like', $like)
                    ->orWhere('courier', 'like', $like)
                    ->orWhereHas('user', fn (Builder $u) => $u->where('name', 'like', $like)
                        ->orWhere('email', 'like', $like));
            });
        }

        if ($courier !== '') {
            $query->whereRaw('LOWER(courier) = ?', [strtolower($courier)]);
        }

        return $query;
    }

    private function paidClause(): \Closure
    {
        return function (Builder $query): void {
            $query->where(function (Builder $q): void {
                $q->whereNotNull('paid_at')
                    ->orWhereRaw("UPPER(COALESCE(payment_status, '')) IN ('PAID', 'SETTLEMENT', 'CAPTURE', 'SUCCESS', 'SETTLED')");
            });
        };
    }

    private function isPaid(Transaction $order): bool
    {
        return $order->paid_at !== null
            || in_array(strtolower((string) $order->payment_status), ['paid', 'settlement', 'capture', 'success', 'settled'], true);
    }
}
