<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Transaction;
use App\Support\Notifier;
use App\Support\StatusLabel;
use App\Services\OrderCancellationService;
use App\Services\OrderCompletionService;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Support\Facades\DB;
use Illuminate\Http\Request;

class OrderController extends Controller
{
    public function index(Request $request)
    {
        $search = trim((string) $request->query('q', ''));
        $orders = $this->filteredQuery($request)
            ->with(['user', 'details.product'])
            ->latest()
            ->paginate(20)
            ->withQueryString();

        // Stats untuk dashboard orders
        $totalOrders = Transaction::count();
        $pendingOrders = Transaction::where('status', 'pending')->count();
        $processingOrders = Transaction::whereIn('status', ['packed', 'sent'])->count();
        $completedOrders = Transaction::where('status', 'finished')->paid()->count();
        $cancelledOrders = Transaction::where('status', 'cancelled')->count();
        // Pendapatan hanya dari pesanan selesai, bukan seluruh nilai pesanan.
        $totalRevenue = Transaction::where('status', 'finished')->paid()->sum('total_price');

        return view('admin.orders.index', compact(
            'orders',
            'search',
            'totalOrders',
            'pendingOrders',
            'processingOrders',
            'completedOrders',
            'cancelledOrders',
            'totalRevenue'
        ));
    }

    /**
     * Terapkan filter status dan pencarian yang sama pada daftar dan ekspor.
     */
    private function filteredQuery(Request $request): Builder
    {
        $query = Transaction::query();
        $status = (string) $request->query('status', '');
        $search = trim((string) $request->query('q', ''));

        if ($status === 'processing') {
            $query->whereIn('status', ['packed', 'sent']);
        } elseif ($status !== '' && $status !== 'all') {
            $query->where('status', $status);
        }

        if ($search !== '') {
            $like = '%' . $search . '%';

            $query->where(function (Builder $query) use ($like): void {
                $query->where('invoice_code', 'like', $like)
                    ->orWhere('customer_name', 'like', $like)
                    ->orWhere('customer_phone', 'like', $like)
                    ->orWhereHas('user', function (Builder $userQuery) use ($like): void {
                        $userQuery->where('name', 'like', $like)
                            ->orWhere('email', 'like', $like);
                    });
            });
        }

        return $query;
    }

    /**
     * Unduh daftar pesanan sesuai filter status yang sedang aktif.
     */
    public function export(Request $request)
    {
        $orders = $this->filteredQuery($request)->with('user')->latest()->get();
        $filename = 'orders-' . now()->format('Ymd-His') . '.csv';

        return response()->streamDownload(function () use ($orders): void {
            $handle = fopen('php://output', 'w');

            // BOM agar Excel membaca UTF-8 dengan benar.
            fwrite($handle, "\xEF\xBB\xBF");
            fputcsv($handle, ['Invoice', 'Tanggal', 'Pelanggan', 'Alamat', 'Total', 'Status', 'Pembayaran'], ',', '"', '');

            foreach ($orders as $order) {
                $customer = $order->customer_name ?? $order->user->name ?? '-';
                $address = $order->shipping_address ?? '-';

                // Cegah formula injection saat CSV dibuka di spreadsheet.
                $customer = preg_match('/^[=+\-@]/', (string) $customer) ? "'" . $customer : $customer;
                $address = preg_match('/^[=+\-@]/', (string) $address) ? "'" . $address : $address;

                fputcsv($handle, [
                    $order->invoice_code,
                    \Carbon\Carbon::parse($order->ordered_at ?? $order->created_at)->format('d-m-Y H:i'),
                    $customer,
                    $address,
                    (float) $order->total_price,
                    StatusLabel::label($order->status),
                    $order->payment_status ? StatusLabel::label($order->payment_status) : '-',
                ], ',', '"', '');
            }

            fclose($handle);
        }, $filename, [
            'Content-Type' => 'text/csv; charset=UTF-8',
        ]);
    }

    public function show($id)
    {
        $order = Transaction::with(['user', 'details.product'])->findOrFail($id);
        return view('admin.orders.show', compact('order'));
    }

    public function updateStatus(Request $request, $id)
    {
        $order = Transaction::with(['details.product.seller'])->findOrFail($id);

        $validated = $request->validate([
            'status' => 'required|in:pending,packed,sent,finished',
        ]);

        $paid = in_array(strtolower((string) $order->payment_status), ['paid', 'settlement', 'capture', 'success', 'settled'], true);
        if (!$paid && in_array($validated['status'], ['packed', 'sent'], true)) {
            return back()->with('error', 'Pesanan belum dibayar. Status hanya bisa diubah ke pending atau dibatalkan.');
        }

        try {
            DB::transaction(function () use ($order, $validated): void {
                if ($validated['status'] === 'finished') {
                    app(OrderCompletionService::class)->complete($order);
                    return;
                }

                $order->updateStatus($validated['status']);
            });
        } catch (\RuntimeException $e) {
            return back()->with('error', $e->getMessage());
        }

        return redirect()->route('admin.orders.show', $id)
            ->with('success', 'Status pesanan berhasil diperbarui.');
    }

    public function cancel($id)
    {
        $order = Transaction::findOrFail($id);

        try {
            $result = app(OrderCancellationService::class)->cancel($order, 'admin');
        } catch (\RuntimeException $e) {
            return back()->with('error', $e->getMessage());
        }

        if ($result['already_cancelled']) {
            return back()->with('success', 'Pesanan ini sudah dibatalkan sebelumnya.');
        }

        $message = 'Pesanan dibatalkan. Stok dan kuota kupon dikembalikan.';
        if ($result['points_refunded'] > 0) {
            $message .= ' ' . $result['points_refunded'] . ' poin dikembalikan ke pembeli.';
        }
        $refundStatus = $result['refund']['status'] ?? 'not_paid';
        $message .= match ($refundStatus) {
            'succeeded' => ' Dana berhasil direfund otomatis ke metode pembayaran asal.',
            'manual' => ' Refund perlu diproses manual oleh admin.',
            'failed' => ' Refund otomatis gagal — proses refund manual.',
            default => '',
        };

        return redirect()->route('admin.orders.show', $id)->with('success', $message);
    }

    public function markRefunded($id)
    {
        $order = Transaction::findOrFail($id);
        $paid = in_array(strtolower((string) $order->payment_status), ['paid', 'settlement', 'capture', 'success', 'settled'], true);

        if (!$paid && $order->refund_status !== 'manual' && $order->refund_status !== 'failed') {
            return back()->with('error', 'Pesanan ini belum dibayar, tidak ada dana yang perlu direfund.');
        }

        if ($order->refund_status === 'succeeded') {
            return back()->with('success', 'Refund pesanan ini sudah tercatat selesai.');
        }

        $order->update([
            'payment_status' => 'REFUNDED',
            'refund_status' => 'succeeded',
            'refund_amount' => $order->refund_amount ?: (int) round((float) $order->total_price),
            'refund_reference' => 'manual-admin',
            'refund_failure_reason' => null,
            'refunded_at' => now(),
        ]);

        Notifier::send(
            (int) $order->user_id,
            'order_refunded',
            'Refund pesanan selesai',
            "Dana untuk pesanan {$order->invoice_code} telah dikembalikan oleh admin.",
            ['order_id' => $order->id, 'invoice_code' => $order->invoice_code]
        );

        return back()->with('success', 'Refund manual ditandai selesai dan pembeli telah diberi notifikasi.');
    }
}
