<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\TransactionDetail;
use Illuminate\Http\Request;
use Illuminate\Support\Carbon;
use Illuminate\Support\Facades\DB;
use Dompdf\Dompdf;
use Dompdf\Options;

class ReportController extends Controller
{
    public function index(Request $request)
    {
        return view('admin.reports.index', $this->buildReport($request));
    }

    /**
     * Unduh ringkasan laporan sebagai CSV agar dapat dibuka di Excel.
     */
    public function export(Request $request)
    {
        $report = $this->buildReport($request);
        $filename = 'laporan-trifhop-'
            . $report['startDate']->format('Ymd') . '-'
            . $report['endDate']->format('Ymd') . '.csv';

        return response()->streamDownload(function () use ($report): void {
            $output = fopen('php://output', 'w');
            fwrite($output, "\xEF\xBB\xBF");

            fputcsv($output, ['Laporan Trifhop']);
            fputcsv($output, [
                'Periode',
                $report['startDate']->translatedFormat('d M Y')
                    . ' - '
                    . $report['endDate']->translatedFormat('d M Y'),
            ]);
            fputcsv($output, ['Dibuat', now()->translatedFormat('d M Y H:i')]);
            fputcsv($output, []);

            fputcsv($output, ['Ringkasan']);
            fputcsv($output, ['Metrik', 'Nilai']);
            fputcsv($output, ['Total pendapatan', (int) $report['totalRevenue']]);
            fputcsv($output, ['Total pesanan', (int) $report['totalOrders']]);
            fputcsv($output, ['Pesanan selesai', (int) $report['completedOrders']]);
            fputcsv($output, ['Rata-rata pesanan', (int) round($report['averageOrder'])]);
            fputcsv($output, ['Produk terjual (unit)', (int) $report['productsSold']]);
            fputcsv($output, []);

            fputcsv($output, ['Penjualan Bulanan']);
            fputcsv($output, ['Bulan', 'Pesanan', 'Pendapatan']);
            foreach ($report['salesByMonth'] as $row) {
                fputcsv($output, [$row->label, (int) $row->orders, (int) $row->total]);
            }
            fputcsv($output, []);

            fputcsv($output, ['Penjualan per Kategori']);
            fputcsv($output, ['Kategori', 'Pendapatan']);
            foreach ($report['salesByCategory'] as $row) {
                fputcsv($output, [$row->name, (int) $row->total]);
            }
            fputcsv($output, []);

            fputcsv($output, ['Produk Terlaris']);
            fputcsv($output, ['Produk', 'Kategori', 'Unit terjual', 'Pendapatan']);
            foreach ($report['topProducts'] as $product) {
                fputcsv($output, [
                    $product->name,
                    $product->category?->name ?? '-',
                    (int) $product->total_sold,
                    (int) $product->revenue,
                ]);
            }

            fclose($output);
        }, $filename, ['Content-Type' => 'text/csv; charset=UTF-8']);
    }

    /**
     * Unduh laporan periode terpilih sebagai PDF.
     */
    public function pdf(Request $request)
    {
        $report = $this->buildReport($request);
        $filename = 'laporan-trifhop-'
            . $report['startDate']->format('Ymd') . '-'
            . $report['endDate']->format('Ymd') . '.pdf';

        $options = new Options();
        $options->set('defaultFont', 'DejaVu Sans');
        $options->set('isRemoteEnabled', false);
        $options->set('isHtml5ParserEnabled', true);

        $dompdf = new Dompdf($options);
        $dompdf->loadHtml(
            view('admin.reports.pdf', $report)->render(),
            'UTF-8'
        );
        $dompdf->setPaper('A4', 'portrait');
        $dompdf->render();

        return response($dompdf->output(), 200, [
            'Content-Type' => 'application/pdf',
            'Content-Disposition' => 'attachment; filename="' . $filename . '"',
        ]);
    }

    /**
     * Query laporan dipakai bersama oleh halaman dan unduhan CSV.
     */
    private function buildReport(Request $request): array
    {
        $validated = $request->validate([
            'start_date' => ['nullable', 'date'],
            'end_date' => ['nullable', 'date', 'after_or_equal:start_date'],
        ]);

        $startDate = isset($validated['start_date'])
            ? Carbon::parse($validated['start_date'])->startOfDay()
            : now()->subMonths(11)->startOfMonth();
        $endDate = isset($validated['end_date'])
            ? Carbon::parse($validated['end_date'])->endOfDay()
            : now()->endOfDay();
        $dateRange = [$startDate, $endDate];

        // Total Revenue (finished orders dalam periode)
        $totalRevenue = Transaction::where('status', 'finished')
            ->paid()
            ->whereBetween('ordered_at', $dateRange)
            ->sum('total_price');

        // Total Orders dalam periode
        $totalOrders = Transaction::whereBetween('ordered_at', $dateRange)->count();

        $completedOrders = Transaction::where('status', 'finished')
            ->paid()
            ->whereBetween('ordered_at', $dateRange)
            ->count();

        // Total Products Sold
        $productsSold = TransactionDetail::whereHas('transaction', function ($query) use ($dateRange) {
            $query->where('status', 'finished')->paid()->whereBetween('ordered_at', $dateRange);
        })->sum('quantity');

        // Average Order Value dihitung dari order selesai, bukan semua status.
        $averageOrder = $completedOrders > 0 ? $totalRevenue / $completedOrders : 0;

        // Monthly Sales Trend dalam periode terpilih - SQLite compatible
        $salesByMonth = Transaction::select(
                DB::raw("strftime('%Y-%m', ordered_at) as month"),
                DB::raw('SUM(total_price) as total'),
                DB::raw('COUNT(*) as orders')
            )
            ->whereBetween('ordered_at', $dateRange)
            ->where('status', 'finished')
            ->paid()
            ->groupBy('month')
            ->orderBy('month', 'asc')
            ->get();

        $salesByMonth->each(function ($row): void {
            $row->label = Carbon::parse($row->month . '-01')->translatedFormat('M Y');
        });

        // Sales by Category
        $salesByCategory = DB::table('categories')
            ->join('products', 'categories.id', '=', 'products.category_id')
            ->join('transaction_details', 'products.id', '=', 'transaction_details.product_id')
            ->join('transactions', 'transaction_details.transaction_id', '=', 'transactions.id')
            ->where('transactions.status', 'finished')
            ->whereRaw("UPPER(transactions.payment_status) IN ('PAID', 'SETTLEMENT', 'CAPTURE')")
            ->whereBetween('transactions.ordered_at', $dateRange)
            ->select('categories.name', DB::raw('SUM(transaction_details.price_at_purchase * transaction_details.quantity) as total'))
            ->groupBy('categories.id', 'categories.name')
            ->get();

        // Top Selling Products with category
        $topProducts = Product::with('category')
            ->select('products.*',
                DB::raw('COALESCE(SUM(transaction_details.quantity), 0) as sales_count'),
                DB::raw('COALESCE(SUM(transaction_details.quantity), 0) as total_sold'),
                DB::raw('COALESCE(SUM(transaction_details.price_at_purchase * transaction_details.quantity), 0) as revenue')
            )
            ->join('transaction_details', 'products.id', '=', 'transaction_details.product_id')
            ->join('transactions', 'transaction_details.transaction_id', '=', 'transactions.id')
            ->where('transactions.status', 'finished')
            ->whereRaw("UPPER(transactions.payment_status) IN ('PAID', 'SETTLEMENT', 'CAPTURE')")
            ->whereBetween('transactions.ordered_at', $dateRange)
            ->groupBy('products.id')
            ->orderBy('sales_count', 'desc')
            ->take(10)
            ->get();

        return compact(
            'totalRevenue',
            'totalOrders',
            'completedOrders',
            'averageOrder',
            'productsSold',
            'salesByMonth',
            'salesByCategory',
            'topProducts',
            'startDate',
            'endDate'
        );
    }
}