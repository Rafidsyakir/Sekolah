@extends('layouts.admin')

@section('title', 'Ringkasan dasbor')

@section('content')
@php
    $statusTone = [
        'pending' => 'bg-amber-50 text-amber-700 ring-amber-600/10',
        'packed' => 'bg-sky-50 text-sky-700 ring-sky-600/10',
        'sent' => 'bg-indigo-50 text-indigo-700 ring-indigo-600/10',
        'finished' => 'bg-emerald-50 text-emerald-700 ring-emerald-600/10',
        'cancelled' => 'bg-rose-50 text-rose-700 ring-rose-600/10',
    ];
@endphp

<div class="mb-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
    <div>
        <h1 class="text-3xl font-bold tracking-tight text-slate-900">Ringkasan dasbor</h1>
        <p class="mt-2 text-sm text-slate-500">Selamat datang kembali. Berikut ringkasan toko hari ini.</p>
    </div>
    <button type="button" onclick="location.reload()" class="inline-flex h-11 items-center justify-center gap-2 self-start rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50">
        <span class="material-symbols-outlined text-lg" aria-hidden="true">refresh</span> Segarkan
    </button>
</div>

<div class="mb-4 grid grid-cols-2 gap-3 xl:grid-cols-4">
    <a href="{{ route('admin.product-moderation.index') }}" class="quick-link group flex items-center justify-between gap-2.5 rounded-xl border border-slate-200 bg-white p-3 shadow-sm transition hover:border-amber-200 hover:bg-amber-50/30 sm:gap-3 sm:p-4">
        <div class="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-amber-50 text-amber-700 sm:h-10 sm:w-10"><span class="material-symbols-outlined text-lg sm:text-xl" aria-hidden="true">rate_review</span></span>
            <div class="min-w-0"><p class="text-[11px] font-semibold leading-tight text-slate-500 sm:text-xs">Menunggu moderasi</p><p class="truncate text-sm font-bold text-slate-900 sm:text-lg">{{ number_format($pendingModeration) }} produk</p></div>
        </div>
        <span class="material-symbols-outlined hidden text-slate-400 transition group-hover:translate-x-0.5 sm:inline" aria-hidden="true">chevron_right</span>
    </a>
    <a href="{{ route('admin.orders.index', ['status' => 'pending']) }}" class="quick-link group flex items-center justify-between gap-2.5 rounded-xl border border-slate-200 bg-white p-3 shadow-sm transition hover:border-rose-200 hover:bg-rose-50/30 sm:gap-3 sm:p-4">
        <div class="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-rose-50 text-rose-700 sm:h-10 sm:w-10"><span class="material-symbols-outlined text-lg sm:text-xl" aria-hidden="true">pending_actions</span></span>
            <div class="min-w-0"><p class="text-[11px] font-semibold leading-tight text-slate-500 sm:text-xs">Pesanan menunggu</p><p class="truncate text-sm font-bold text-slate-900 sm:text-lg">{{ number_format($pendingOrders) }} pesanan</p></div>
        </div>
        <span class="material-symbols-outlined hidden text-slate-400 transition group-hover:translate-x-0.5 sm:inline" aria-hidden="true">chevron_right</span>
    </a>
    <a href="{{ route('admin.customers.index') }}" class="quick-link group flex items-center justify-between gap-2.5 rounded-xl border border-slate-200 bg-white p-3 shadow-sm transition hover:border-indigo-200 hover:bg-indigo-50/30 sm:gap-3 sm:p-4">
        <div class="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-indigo-50 text-indigo-700 sm:h-10 sm:w-10"><span class="material-symbols-outlined text-lg sm:text-xl" aria-hidden="true">group</span></span>
            <div class="min-w-0"><p class="text-[11px] font-semibold leading-tight text-slate-500 sm:text-xs">Pelanggan</p><p class="truncate text-sm font-bold text-slate-900 sm:text-lg">{{ number_format($totalCustomers) }} orang</p></div>
        </div>
        <span class="material-symbols-outlined hidden text-slate-400 transition group-hover:translate-x-0.5 sm:inline" aria-hidden="true">chevron_right</span>
    </a>
    <a href="{{ route('admin.reports.index') }}" class="quick-link group flex items-center justify-between gap-2.5 rounded-xl border border-slate-200 bg-white p-3 shadow-sm transition hover:border-violet-200 hover:bg-violet-50/30 sm:gap-3 sm:p-4">
        <div class="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-violet-50 text-violet-700 sm:h-10 sm:w-10"><span class="material-symbols-outlined text-lg sm:text-xl" aria-hidden="true">stars</span></span>
            <div class="min-w-0"><p class="text-[11px] font-semibold leading-tight text-slate-500 sm:text-xs">Poin beredar</p><p class="truncate text-sm font-bold text-slate-900 sm:text-lg">{{ number_format((int) $pointsOutstanding) }} poin</p></div>
        </div>
        <span class="material-symbols-outlined hidden text-slate-400 transition group-hover:translate-x-0.5 sm:inline" aria-hidden="true">chevron_right</span>
    </a>
</div>

<div class="mb-8 grid grid-cols-2 gap-3 lg:gap-4 xl:grid-cols-4">
    @foreach([
        ['label' => 'Total pendapatan', 'value' => 'Rp ' . number_format($totalRevenue, 0, ',', '.'), 'icon' => 'account_balance_wallet', 'tone' => 'indigo'],
        ['label' => 'Total pesanan', 'value' => number_format($totalOrders), 'icon' => 'receipt_long', 'tone' => 'sky'],
        ['label' => 'Produk terjual', 'value' => number_format($soldProducts), 'icon' => 'shopping_cart_checkout', 'tone' => 'emerald'],
        ['label' => 'Stok tersedia', 'value' => number_format($availableStock), 'icon' => 'inventory', 'tone' => 'amber'],
    ] as $metric)
        <div class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm lg:p-5">
            <span class="flex h-10 w-10 items-center justify-center rounded-lg bg-{{ $metric['tone'] }}-50 text-{{ $metric['tone'] }}-700">
                <span class="material-symbols-outlined text-xl" aria-hidden="true">{{ $metric['icon'] }}</span>
            </span>
            <h2 class="mt-4 text-[10px] font-semibold uppercase tracking-wider text-slate-500 lg:mt-5 lg:text-xs">{{ $metric['label'] }}</h2>
            <p class="mt-1 break-words text-base font-bold text-slate-900 lg:text-2xl">{{ $metric['value'] }}</p>
        </div>
    @endforeach
</div>

<div class="grid gap-6 xl:grid-cols-[minmax(0,1.35fr)_minmax(320px,.65fr)]">
    <section class="min-w-0 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div class="flex items-center justify-between gap-3 border-b border-slate-100 px-5 py-4">
            <div><h2 class="text-base font-bold text-slate-900">Analitik penjualan</h2><p class="mt-1 text-xs text-slate-500">Pertumbuhan pendapatan dan performa bulanan</p></div>
            <span class="shrink-0 rounded-full bg-slate-100 px-2.5 py-1 text-[10px] font-semibold text-slate-500">6 bulan terakhir</span>
        </div>
        @if($salesByMonth->isEmpty())
            <div class="flex h-64 flex-col items-center justify-center px-6 text-center sm:h-72">
                <span class="material-symbols-outlined text-4xl text-slate-300" aria-hidden="true">monitoring</span>
                <p class="mt-3 text-sm font-bold text-slate-700">Belum ada data penjualan</p>
                <p class="mt-1 max-w-xs text-xs text-slate-500">Grafik akan muncul setelah ada transaksi pada enam bulan terakhir.</p>
            </div>
        @else
            <div class="h-64 min-w-0 p-4 sm:h-72 sm:p-5">
                <canvas id="salesChart" role="img" aria-label="Grafik pendapatan penjualan enam bulan terakhir"></canvas>
            </div>
        @endif
    </section>

    <section class="min-w-0 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-5 flex items-center justify-between gap-3">
            <div><h2 class="text-base font-bold text-slate-900">Produk terlaris</h2><p class="mt-1 text-xs text-slate-500">Berdasarkan pesanan selesai</p></div>
            <a href="{{ route('admin.products.index') }}" class="inline-flex min-h-11 items-center rounded-lg px-2 text-xs font-bold text-indigo-700 hover:bg-indigo-50">Lihat katalog</a>
        </div>
        <div class="space-y-1">
            @forelse($topProducts->take(5) as $product)
                <a href="{{ route('admin.products.edit', $product->id) }}" class="flex items-center gap-3 rounded-lg px-1 py-2 transition hover:bg-slate-50">
                    <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-indigo-50 text-sm font-extrabold text-indigo-700">{{ $loop->iteration }}</span>
                    <div class="min-w-0 flex-1">
                        <p class="truncate text-sm font-bold text-slate-900" title="{{ $product->name }}">{{ $product->name }}</p>
                        <p class="mt-0.5 truncate text-xs text-slate-500">{{ $product->category->name ?? 'Tanpa kategori' }} · {{ $product->sales_count }} terjual</p>
                    </div>
                    <span class="shrink-0 text-xs font-bold text-slate-700">{{ $product->formatted_price }}</span>
                </a>
            @empty
                <div class="py-10 text-center">
                    <span class="material-symbols-outlined text-4xl text-slate-300" aria-hidden="true">leaderboard</span>
                    <p class="mt-3 text-sm font-bold text-slate-700">Belum ada produk terlaris</p>
                    <p class="mt-1 text-xs text-slate-500">Data muncul setelah pesanan berstatus selesai.</p>
                </div>
            @endforelse
        </div>
    </section>
</div>

<section class="mt-6 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="flex items-center justify-between gap-3 border-b border-slate-100 px-5 py-4">
        <div><h2 class="text-base font-bold text-slate-900">Transaksi terbaru</h2><p class="mt-1 text-xs text-slate-500">Sepuluh pesanan terakhir</p></div>
        <a href="{{ route('admin.orders.index') }}" class="inline-flex min-h-11 items-center rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">Lihat semua</a>
    </div>
    <div class="divide-y divide-slate-100 xl:hidden">
        @forelse($recentTransactions as $transaction)
            @php($badge = $statusTone[$transaction->status] ?? 'bg-slate-100 text-slate-700 ring-slate-600/10')
            <a href="{{ route('admin.orders.show', $transaction->id) }}" class="flex items-start justify-between gap-3 p-4 transition hover:bg-slate-50">
                <div class="min-w-0">
                    <p class="truncate text-sm font-bold text-slate-900">#{{ $transaction->invoice_code }}</p>
                    <p class="mt-1 text-xs text-slate-500">{{ $transaction->ordered_at->translatedFormat('d M Y') }} · {{ $transaction->user->name ?? 'Tidak diketahui' }}</p>
                    <span class="mt-2 inline-block rounded-full px-2.5 py-1 text-[10px] font-bold ring-1 ring-inset {{ $badge }}">{{ \App\Support\StatusLabel::label($transaction->status) }}</span>
                </div>
                <div class="shrink-0 text-right">
                    <p class="text-sm font-bold text-slate-900">Rp {{ number_format($transaction->total_price, 0, ',', '.') }}</p>
                    <span class="mt-2 inline-flex min-h-11 items-center rounded-lg border border-slate-200 px-2 text-xs font-semibold text-indigo-700">Rincian</span>
                </div>
            </a>
        @empty
            <p class="px-5 py-10 text-center text-sm text-slate-500">Belum ada transaksi</p>
        @endforelse
    </div>
    <div class="hidden overflow-x-auto xl:block">
        <table class="w-full text-left">
            <caption class="sr-only">Sepuluh transaksi terbaru</caption>
            <thead class="border-b border-slate-200 bg-slate-100">
                <tr>
                    <th scope="col" class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">ID transaksi</th>
                    <th scope="col" class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Tanggal</th>
                    <th scope="col" class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Pelanggan</th>
                    <th scope="col" class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Jumlah</th>
                    <th scope="col" class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Status</th>
                    <th scope="col" class="px-6 py-3 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Aksi</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
                @forelse($recentTransactions as $transaction)
                    @php($badge = $statusTone[$transaction->status] ?? 'bg-slate-100 text-slate-700 ring-slate-600/10')
                    <tr class="bg-white hover:bg-slate-50">
                        <td class="px-6 py-4 text-sm font-bold text-slate-900">#{{ $transaction->invoice_code }}</td>
                        <td class="px-6 py-4 text-sm text-slate-600">{{ $transaction->ordered_at->translatedFormat('d M Y') }}</td>
                        <td class="px-6 py-4 text-sm font-medium text-slate-700">{{ $transaction->user->name ?? 'Tidak diketahui' }}</td>
                        <td class="px-6 py-4 text-sm font-bold text-slate-900">Rp {{ number_format($transaction->total_price, 0, ',', '.') }}</td>
                        <td class="px-6 py-4"><span class="inline-flex rounded-full px-3 py-1 text-xs font-bold ring-1 ring-inset {{ $badge }}">{{ \App\Support\StatusLabel::label($transaction->status) }}</span></td>
                        <td class="px-6 py-4 text-right"><a href="{{ route('admin.orders.show', $transaction->id) }}" aria-label="Lihat pesanan {{ $transaction->invoice_code }}" class="inline-flex h-11 w-11 items-center justify-center rounded-lg text-slate-500 hover:bg-indigo-50 hover:text-indigo-700"><span class="material-symbols-outlined text-lg" aria-hidden="true">visibility</span></a></td>
                    </tr>
                @empty
                    <tr><td colspan="6" class="px-6 py-10 text-center text-sm text-slate-500">Belum ada transaksi</td></tr>
                @endforelse
            </tbody>
        </table>
    </div>
</section>
@endsection

@push('scripts')
<script>
document.addEventListener('DOMContentLoaded', () => {
    const canvas = document.getElementById('salesChart');
    if (!canvas) return;
    const sales = @json($salesByMonth);
    if (!sales.length) return;
    const compact = new Intl.NumberFormat('id-ID', { notation: 'compact', maximumFractionDigits: 1 });
    const rupiah = new Intl.NumberFormat('id-ID');
    const labels = sales.map((item) => {
        const [year, month] = item.month.split('-').map(Number);
        return new Date(year, month - 1, 1).toLocaleDateString('id-ID', { month: 'short' });
    });
    const themeColors = (dark = document.documentElement.classList.contains('dark')) => {
        return {
            line: dark ? '#a5b4fc' : '#4338ca',
            fill: dark ? 'rgba(165,180,252,.12)' : 'rgba(67,56,202,.10)',
            grid: dark ? '#1e293b' : '#eef2ff',
            tick: dark ? '#cbd5e1' : '#64748b'
        };
    };
    let colors = themeColors();
    const chart = new Chart(canvas, {
        type: 'line',
        data: {
            labels,
            datasets: [{
                data: sales.map((item) => Number(item.total)),
                borderColor: colors.line,
                backgroundColor: colors.fill,
                pointBackgroundColor: colors.line,
                pointBorderColor: colors.line,
                fill: true,
                tension: .35,
                borderWidth: 2,
                pointRadius: 3,
                pointHoverRadius: 5
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            layout: { padding: { left: 4, right: 4, top: 6 } },
            interaction: { mode: 'index', intersect: false },
            plugins: {
                legend: { display: false },
                tooltip: { callbacks: { label: (context) => 'Rp ' + rupiah.format(context.parsed.y) } }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    grace: '8%',
                    grid: { color: colors.grid },
                    ticks: { color: colors.tick, padding: 8, callback: (value) => 'Rp ' + compact.format(value) }
                },
                x: { grid: { display: false }, ticks: { color: colors.tick } }
            }
        }
    });

    const applyChartTheme = (dark) => {
        colors = themeColors(dark);
        const dataset = chart.data.datasets[0];
        dataset.borderColor = colors.line;
        dataset.backgroundColor = colors.fill;
        dataset.pointBackgroundColor = colors.line;
        dataset.pointBorderColor = colors.line;
        chart.options.scales.y.grid.color = colors.grid;
        chart.options.scales.y.ticks.color = colors.tick;
        chart.options.scales.x.ticks.color = colors.tick;
        chart.update('none');
    };

    window.addEventListener('themechange', () => applyChartTheme(document.documentElement.classList.contains('dark')));
    window.addEventListener('beforeprint', () => applyChartTheme(false));
    window.addEventListener('afterprint', () => applyChartTheme(document.documentElement.classList.contains('dark')));
});
</script>
@endpush
