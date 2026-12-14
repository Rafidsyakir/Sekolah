@extends('layouts.admin')

@section('title', 'Laporan & Analitik')


@section('content')
<div class="space-y-6">
    <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Wawasan bisnis</p>
            <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Laporan &amp; Analitik</h1>
            <p class="mt-2 text-sm text-slate-500">Pahami performa penjualan dan produk Trifhop dari satu halaman.</p>
        </div>
        <div class="no-print flex flex-col gap-2 sm:flex-row">
            <a href="{{ route('admin.reports.pdf', request()->only(['start_date', 'end_date'])) }}" title="Unduh laporan periode terpilih sebagai PDF" class="inline-flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-700 px-4 py-2.5 text-xs font-bold text-white shadow-sm transition hover:bg-indigo-800 sm:w-auto">
                <span class="material-symbols-outlined text-lg" aria-hidden="true">picture_as_pdf</span> Unduh PDF
            </a>
            <a href="{{ route('admin.reports.export', request()->only(['start_date', 'end_date'])) }}" title="Unduh laporan periode terpilih sebagai CSV" class="inline-flex w-full items-center justify-center gap-2 rounded-lg bg-slate-900 px-4 py-2.5 text-xs font-bold text-white shadow-sm transition hover:bg-slate-800 sm:w-auto">
                <span class="material-symbols-outlined text-lg" aria-hidden="true">download</span> Unduh CSV
            </a>
            <button type="button" onclick="window.print()" title="Cetak laporan periode terpilih" class="inline-flex w-full items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-xs font-semibold text-slate-700 shadow-sm transition hover:border-indigo-200 hover:bg-indigo-50 hover:text-indigo-700 sm:w-auto">
                <span class="material-symbols-outlined text-lg" aria-hidden="true">print</span> Cetak laporan
            </button>
        </div>
    </div>

    <form method="GET" action="{{ route('admin.reports.index') }}" class="no-print rounded-xl border border-slate-200/80 bg-white p-5 shadow-sm">
        <div class="flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
            <div>
                <h2 class="text-sm font-bold text-slate-900">Periode Laporan</h2>
                <p class="mt-1 text-xs text-slate-500">Pilih rentang tanggal untuk analisis laporan.</p>
            </div>
            <div class="flex flex-col gap-3 sm:flex-row sm:items-end">
                <label class="block w-full text-xs font-semibold text-slate-600 sm:w-auto">Dari<input type="date" name="start_date" value="{{ $startDate->format('Y-m-d') }}" class="mt-1 block h-11 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-xs focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10"></label>
                <label class="block w-full text-xs font-semibold text-slate-600 sm:w-auto">Sampai<input type="date" name="end_date" value="{{ $endDate->format('Y-m-d') }}" class="mt-1 block h-11 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-xs focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10"></label>
                <button type="submit" class="inline-flex h-11 w-full items-center justify-center gap-2 rounded-lg bg-indigo-700 px-5 text-xs font-bold text-white transition hover:bg-indigo-800 sm:w-auto"><span class="material-symbols-outlined text-base">filter_alt</span> Terapkan filter</button>
            </div>
        </div>
        @if ($errors->any())
            <p class="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-xs font-semibold text-rose-700">{{ $errors->first() }}</p>
        @endif
        <p class="mt-3 text-[11px] text-slate-400">Periode: {{ $startDate->translatedFormat('d M Y') }} &ndash; {{ $endDate->translatedFormat('d M Y') }}</p>
    </form>

    <div class="grid grid-cols-2 gap-3 lg:grid-cols-4 lg:gap-4">
        @foreach([
            ['label' => 'Total pendapatan', 'value' => 'Rp ' . number_format($totalRevenue, 0, ',', '.'), 'icon' => 'payments', 'classes' => 'bg-indigo-50 text-indigo-700', 'note' => 'Pesanan selesai'],
            ['label' => 'Total pesanan', 'value' => number_format($totalOrders), 'icon' => 'shopping_bag', 'classes' => 'bg-emerald-50 text-emerald-700', 'note' => 'Semua transaksi'],
            ['label' => 'Rata-rata pesanan', 'value' => 'Rp ' . number_format($averageOrder, 0, ',', '.'), 'icon' => 'trending_up', 'classes' => 'bg-violet-50 text-violet-700', 'note' => 'Per pesanan selesai'],
            ['label' => 'Produk terjual', 'value' => number_format($productsSold), 'icon' => 'inventory_2', 'classes' => 'bg-amber-50 text-amber-700', 'note' => 'Item dari pesanan selesai'],
        ] as $metric)
            <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-sm lg:p-5">
                <div class="flex items-start justify-between"><span class="flex h-10 w-10 items-center justify-center rounded-lg {{ $metric['classes'] }}"><span class="material-symbols-outlined">{{ $metric['icon'] }}</span></span></div>
                <p class="mt-4 text-xs font-semibold text-slate-500">{{ $metric['label'] }}</p>
                <p class="mt-1 truncate text-lg font-bold tracking-tight text-slate-900 lg:text-xl">{{ $metric['value'] }}</p>
                <p class="mt-2 text-[11px] text-slate-400">{{ $metric['note'] }}</p>
            </div>
        @endforeach
    </div>

    <div class="grid gap-6 xl:grid-cols-[minmax(0,1.35fr)_minmax(320px,.65fr)]">
        <section class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="text-sm font-bold text-slate-900">Tren penjualan</h2><p class="mt-1 text-xs text-slate-500">Pendapatan bulanan dari pesanan yang selesai.</p></div>
            <div class="h-72 p-5"><canvas id="salesChart" role="img" aria-label="Grafik tren pendapatan bulanan"></canvas></div>
        </section>
        <section class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="text-sm font-bold text-slate-900">Performa kategori</h2><p class="mt-1 text-xs text-slate-500">Distribusi penjualan berdasarkan kategori.</p></div>
            <div class="h-72 p-5"><canvas id="categoryChart" role="img" aria-label="Grafik distribusi penjualan per kategori"></canvas></div>
        </section>
    </div>

    <section class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-sm">
        <div class="border-b border-slate-100 px-5 py-4"><h2 class="text-sm font-bold text-slate-900">Produk terlaris</h2><p class="mt-1 text-xs text-slate-500">Produk dengan performa penjualan terbaik.</p></div>
        <div class="divide-y divide-slate-100">
            @forelse($topProducts as $index => $product)
                <div class="flex items-center justify-between gap-4 px-5 py-4 transition hover:bg-indigo-50/40">
                    <div class="flex min-w-0 items-center gap-3"><span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-indigo-50 text-xs font-bold text-indigo-700">#{{ $index + 1 }}</span><img src="{{ asset($product->image_url) }}" alt="{{ $product->name }}" class="h-11 w-11 shrink-0 rounded-lg border border-slate-200 object-cover"><div class="min-w-0"><p class="truncate text-sm font-semibold text-slate-900">{{ $product->name }}</p><p class="mt-0.5 text-xs text-slate-500">{{ $product->category->name ?? 'Tanpa kategori' }}</p></div></div>
                    <div class="shrink-0 text-right"><p class="text-sm font-bold text-slate-900">{{ $product->total_sold ?? 0 }} terjual</p><p class="mt-0.5 text-xs font-semibold text-emerald-700">Rp {{ number_format($product->revenue ?? 0, 0, ',', '.') }}</p></div>
                </div>
            @empty
                <div class="px-5 py-12 text-center text-sm text-slate-500">Belum ada data produk terjual.</div>
            @endforelse
        </div>
    </section>
</div>
@endsection

@section('scripts')
<script>
document.addEventListener('DOMContentLoaded', () => {
    const salesElement = document.getElementById('salesChart');
    const categoryElement = document.getElementById('categoryChart');
    const themeColors = (dark = document.documentElement.classList.contains('dark')) => {
        return {
            line: dark ? '#a5b4fc' : '#4338ca',
            fill: dark ? 'rgba(165,180,252,.12)' : 'rgba(67,56,202,.10)',
            grid: dark ? '#1e293b' : '#eef2ff',
            tick: dark ? '#a9bdd2' : '#64748b',
            border: dark ? '#0f172a' : '#ffffff',
            legend: dark ? '#e2e8f0' : '#475569',
            palette: dark
                ? ['#818cf8','#34d399','#fbbf24','#f472b6','#22d3ee','#c4b5fd','#fb7185']
                : ['#4338ca','#10b981','#f59e0b','#ec4899','#06b6d4','#8b5cf6','#f43f5e']
        };
    };
    let colors = themeColors();
    const salesChart = salesElement ? new Chart(salesElement, {
        type: 'line',
        data: { labels: {!! json_encode($salesByMonth->pluck('label')) !!}, datasets: [{ data: {!! json_encode($salesByMonth->pluck('total')) !!}, borderColor: colors.line, backgroundColor: colors.fill, fill: true, tension: .35, borderWidth: 2, pointRadius: 3, pointBackgroundColor: colors.line }] },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, grid: { color: colors.grid }, ticks: { color: colors.tick, font: { size: 10 } } }, x: { grid: { display: false }, ticks: { color: colors.tick, font: { size: 10 } } } } }
    }) : null;
    const categoryChart = categoryElement ? new Chart(categoryElement, {
        type: 'doughnut',
        data: { labels: {!! json_encode($salesByCategory->pluck('name')) !!}, datasets: [{ data: {!! json_encode($salesByCategory->pluck('total')) !!}, backgroundColor: colors.palette, borderColor: colors.border, borderWidth: 3 }] },
        options: { responsive: true, maintainAspectRatio: false, cutout: '65%', plugins: { legend: { position: 'bottom', labels: { color: colors.legend, padding: 12, font: { size: 10 } } } } }
    }) : null;

    const applyChartTheme = (dark) => {
        colors = themeColors(dark);
        if (salesChart) {
            salesChart.data.datasets[0].borderColor = colors.line;
            salesChart.data.datasets[0].backgroundColor = colors.fill;
            salesChart.data.datasets[0].pointBackgroundColor = colors.line;
            salesChart.options.scales.y.grid.color = colors.grid;
            salesChart.options.scales.y.ticks.color = colors.tick;
            salesChart.options.scales.x.ticks.color = colors.tick;
            salesChart.update('none');
        }
        if (categoryChart) {
            categoryChart.data.datasets[0].backgroundColor = colors.palette;
            categoryChart.data.datasets[0].borderColor = colors.border;
            categoryChart.options.plugins.legend.labels.color = colors.legend;
            categoryChart.update('none');
        }
    };

    window.addEventListener('themechange', () => applyChartTheme(document.documentElement.classList.contains('dark')));
    window.addEventListener('beforeprint', () => applyChartTheme(false));
    window.addEventListener('afterprint', () => applyChartTheme(document.documentElement.classList.contains('dark')));
});
</script>
@endsection
