@extends('layouts.admin')

@section('title', 'Laporan & Analitik')

@section('styles')
<script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
@endsection

@section('content')
<div class="space-y-6">
    <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Wawasan bisnis</p>
            <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Laporan &amp; Analitik</h1>
            <p class="mt-2 text-sm text-slate-500">Pahami performa penjualan dan produk Trifhop dari satu halaman.</p>
        </div>
        <button type="button" onclick="window.print()" title="Cetak laporan periode terpilih" class="no-print inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-xs font-semibold text-slate-700 shadow-sm transition hover:border-indigo-200 hover:bg-indigo-50 hover:text-indigo-700">
            <span class="material-symbols-outlined text-lg">print</span> Cetak laporan
        </button>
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
            ['label' => 'Total pendapatan', 'value' => 'Rp ' . number_format($totalRevenue, 0, ',', '.'), 'icon' => 'payments', 'tone' => 'indigo', 'note' => 'Pesanan selesai'],
            ['label' => 'Total pesanan', 'value' => number_format($totalOrders), 'icon' => 'shopping_bag', 'tone' => 'emerald', 'note' => 'Semua transaksi'],
            ['label' => 'Rata-rata pesanan', 'value' => 'Rp ' . number_format($averageOrder, 0, ',', '.'), 'icon' => 'trending_up', 'tone' => 'violet', 'note' => 'Per pesanan selesai'],
            ['label' => 'Produk terjual', 'value' => number_format($productsSold), 'icon' => 'inventory_2', 'tone' => 'amber', 'note' => 'Item dari pesanan selesai'],
        ] as $metric)
            <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-sm lg:p-5">
                <div class="flex items-start justify-between"><span class="flex h-10 w-10 items-center justify-center rounded-lg bg-{{ $metric['tone'] }}-50 text-{{ $metric['tone'] }}-700"><span class="material-symbols-outlined">{{ $metric['icon'] }}</span></span></div>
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
                    <div class="shrink-0 text-right"><p class="text-sm font-bold text-slate-900">{{ $product->total_sold ?? 0 }} terjual</p><p class="mt-0.5 text-xs font-semibold text-emerald-700">Rp {{ number_format($product->price * ($product->total_sold ?? 0), 0, ',', '.') }}</p></div>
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
    const salesElement = document.getElementById('salesChart');
    const categoryElement = document.getElementById('categoryChart');
    if (salesElement) new Chart(salesElement, {
        type: 'line',
        data: { labels: {!! json_encode($salesByMonth->pluck('label')) !!}, datasets: [{ data: {!! json_encode($salesByMonth->pluck('total')) !!}, borderColor: '#4338ca', backgroundColor: 'rgba(67,56,202,.10)', fill: true, tension: .35, borderWidth: 2, pointRadius: 3, pointBackgroundColor: '#4338ca' }] },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, grid: { color: '#eef2ff' }, ticks: { color: '#64748b', font: { size: 10 } } }, x: { grid: { display: false }, ticks: { color: '#64748b', font: { size: 10 } } } } }
    });
    if (categoryElement) new Chart(categoryElement, {
        type: 'doughnut',
        data: { labels: {!! json_encode($salesByCategory->pluck('name')) !!}, datasets: [{ data: {!! json_encode($salesByCategory->pluck('total')) !!}, backgroundColor: ['#4338ca','#6366f1','#10b981','#f59e0b','#8b5cf6','#06b6d4','#ec4899'], borderColor: '#fff', borderWidth: 3 }] },
        options: { responsive: true, maintainAspectRatio: false, cutout: '65%', plugins: { legend: { position: 'bottom', labels: { color: '#475569', padding: 12, font: { size: 10 } } } } }
    });
</script>
@endsection
