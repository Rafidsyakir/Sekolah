@extends('layouts.admin')

@section('title', 'Ringkasan Dasbor')

@section('content')
@php
    $statusTone = [
        'pending' => 'is-amber',
        'packed' => 'is-lav',
        'sent' => 'is-cyan',
        'finished' => 'is-mint',
        'cancelled' => 'is-rose',
    ];
    $statCards = [
        ['label' => 'Total Pendapatan', 'value' => 'Rp ' . number_format($totalRevenue, 0, ',', '.'), 'note' => 'Selesai & lunas', 'icon' => 'account_balance_wallet', 'tone' => '', 'href' => route('admin.reports.index')],
        ['label' => 'Total Pesanan', 'value' => number_format($totalOrders, 0, ',', '.'), 'note' => number_format($pendingOrders, 0, ',', '.') . ' menunggu', 'icon' => 'receipt_long', 'tone' => 'is-amber', 'href' => route('admin.orders.index')],
        ['label' => 'Produk Terjual', 'value' => number_format($soldProducts, 0, ',', '.'), 'note' => 'Unit dari pesanan selesai', 'icon' => 'shopping_cart_checkout', 'tone' => '', 'href' => route('admin.products.index')],
        ['label' => 'Stok Tersedia', 'value' => number_format($availableStock, 0, ',', '.'), 'note' => 'Unit siap checkout', 'icon' => 'inventory_2', 'tone' => 'is-lav', 'href' => route('admin.products.index')],
        ['label' => 'Pelanggan', 'value' => number_format($totalCustomers, 0, ',', '.'), 'note' => 'Akun pembeli terdaftar', 'icon' => 'group', 'tone' => '', 'href' => route('admin.customers.index')],
        ['label' => 'Poin Beredar', 'value' => number_format($pointsOutstanding, 0, ',', '.'), 'note' => '1 poin = Rp 500', 'icon' => 'stars', 'tone' => 'is-lav', 'href' => route('admin.points.index')],
    ];
@endphp

<div class="dash-title-row">
    <div>
        <span class="dash-kicker"><span class="material-symbols-outlined">monitoring</span> Pusat kendali Trifhop</span>
        <h1>Ringkasan Dasbor</h1>
        <p class="mt-1 text-sm">Selamat datang kembali, {{ Auth::user()->name ?? 'Administrator' }}. Berikut kondisi toko hari ini.</p>
    </div>
    <div class="dash-actions">
        <button type="button" onclick="location.reload()" class="btn-top-ghost"><span class="material-symbols-outlined text-[17px]" aria-hidden="true">refresh</span> Segarkan</button>
        <a href="{{ route('admin.reports.index') }}" class="btn-top"><span class="material-symbols-outlined text-[17px]" aria-hidden="true">bar_chart</span> Lihat Laporan</a>
    </div>
</div>

<div class="dash-stat-grid" aria-label="Ringkasan metrik toko">
    @foreach($statCards as $card)
        <a href="{{ $card['href'] }}" class="dash-stat">
            <div class="dash-stat-top">
                <span class="dash-stat-label">{{ $card['label'] }}</span>
                <span class="dash-stat-icon"><span class="material-symbols-outlined" aria-hidden="true">{{ $card['icon'] }}</span></span>
            </div>
            <div class="dash-stat-value">{{ $card['value'] }}</div>
            <div class="dash-stat-note {{ $card['tone'] }}"><span class="dot"></span>{{ $card['note'] }}</div>
        </a>
    @endforeach
</div>

<div class="dash-quick-grid">
    <a href="{{ route('admin.product-moderation.index') }}" class="dash-quick">
        <span class="dash-quick-icon is-amber"><span class="material-symbols-outlined" aria-hidden="true">rate_review</span></span>
        <span class="dash-quick-copy"><span class="dash-quick-label">Menunggu moderasi</span><span class="dash-quick-value">{{ number_format($pendingModeration, 0, ',', '.') }} <small>produk</small></span></span>
        <span class="material-symbols-outlined dash-quick-arrow" aria-hidden="true">chevron_right</span>
    </a>
    <a href="{{ route('admin.orders.index', ['status' => 'pending']) }}" class="dash-quick">
        <span class="dash-quick-icon is-rose"><span class="material-symbols-outlined" aria-hidden="true">pending_actions</span></span>
        <span class="dash-quick-copy"><span class="dash-quick-label">Pesanan menunggu</span><span class="dash-quick-value">{{ number_format($pendingOrders, 0, ',', '.') }} <small>pesanan</small></span></span>
        <span class="material-symbols-outlined dash-quick-arrow" aria-hidden="true">chevron_right</span>
    </a>
    <a href="{{ route('admin.auctions.index', ['status' => 'active']) }}" class="dash-quick">
        <span class="dash-quick-icon is-mint"><span class="material-symbols-outlined" aria-hidden="true">gavel</span></span>
        <span class="dash-quick-copy"><span class="dash-quick-label">Lelang sedang live</span><span class="dash-quick-value">{{ number_format($activeAuctions, 0, ',', '.') }} <small>sesi aktif</small></span></span>
        <span class="material-symbols-outlined dash-quick-arrow" aria-hidden="true">chevron_right</span>
    </a>
</div>

<div class="dash-main-grid">
    <section class="dash-panel">
        <div class="dash-panel-head">
            <div>
                <h2 class="dash-panel-title">Kinerja Penjualan</h2>
                <p class="dash-panel-sub">Pendapatan dari pesanan selesai dan lunas.</p>
            </div>
            <span class="dash-chip"><span class="dot"></span> 6 bulan terakhir</span>
        </div>
        @if($salesByMonth->isEmpty())
            <div class="dash-empty">
                <div>
                    <span class="material-symbols-outlined" aria-hidden="true">monitoring</span>
                    <p>Grafik muncul setelah ada transaksi selesai.</p>
                </div>
            </div>
        @else
            <div class="chart-box"><canvas id="salesChart" role="img" aria-label="Grafik pendapatan enam bulan terakhir"></canvas></div>
        @endif
    </section>

    <section class="dash-panel">
        <div class="dash-panel-head">
            <div>
                <h2 class="dash-panel-title">Produk Terlaris</h2>
                <p class="dash-panel-sub">Berdasarkan pesanan selesai.</p>
            </div>
            <a href="{{ route('admin.products.index') }}" class="dash-chip">Katalog</a>
        </div>
        <div class="dash-top-list">
            @forelse($topProducts->take(5) as $product)
                <a href="{{ route('admin.products.edit', $product->id) }}" class="dash-top-item">
                    <span class="dash-top-rank">{{ str_pad($loop->iteration, 2, '0', STR_PAD_LEFT) }}</span>
                    <span class="dash-top-thumb">
                        @if($product->image_url)
                            <img src="{{ filter_var($product->image_url, FILTER_VALIDATE_URL) ? $product->image_url : asset($product->image_url) }}" alt="{{ $product->name }}" loading="lazy">
                        @else
                            <span class="material-symbols-outlined grid h-full place-items-center text-[17px] text-[#5d7590]">image</span>
                        @endif
                    </span>
                    <span class="dash-top-copy">
                        <span class="dash-top-name" title="{{ $product->name }}">{{ $product->name }}</span>
                        <span class="dash-top-meta">{{ $product->sales_count }} terjual · {{ $product->category->name ?? 'Tanpa kategori' }}</span>
                    </span>
                    <span class="dash-top-price">{{ $product->formatted_price }}</span>
                </a>
            @empty
                <div class="dash-empty"><div><span class="material-symbols-outlined">leaderboard</span><p>Belum ada produk terlaris.</p></div></div>
            @endforelse
        </div>
    </section>
</div>

@if($liveAuctions->isNotEmpty())
<section class="dash-panel mb-4">
    <div class="dash-panel-head">
        <div>
            <h2 class="dash-panel-title">Lelang Sedang Berlangsung</h2>
            <p class="dash-panel-sub">Sesi aktif dan waktu berakhir terdekat.</p>
        </div>
        <a href="{{ route('admin.auctions.index', ['status' => 'active']) }}" class="dash-chip">Semua lelang <span class="material-symbols-outlined text-[13px]">arrow_forward</span></a>
    </div>
    <div class="dash-live-strip">
        @foreach($liveAuctions as $auction)
            <a href="{{ route('admin.auctions.show', $auction) }}" class="dash-live-card">
                <span class="dash-live-thumb">
                    @if($auction->product?->image_url)
                        <img src="{{ filter_var($auction->product->image_url, FILTER_VALIDATE_URL) ? $auction->product->image_url : asset($auction->product->image_url) }}" alt="{{ $auction->product->name }}" loading="lazy">
                    @else
                        <span class="material-symbols-outlined grid h-full place-items-center text-[17px] text-[#5d7590]">gavel</span>
                    @endif
                </span>
                <span class="min-w-0 flex-1">
                    <span class="dash-live-name">{{ $auction->product->name ?? 'Lelang #' . $auction->id }}</span>
                    <span class="dash-live-meta">Rp {{ number_format($auction->current_price, 0, ',', '.') }} · {{ $auction->bids_count }} bid</span>
                    <span class="dash-live-time">Berakhir {{ $auction->ends_at?->diffForHumans() }}</span>
                </span>
                <span class="dash-status is-mint">Live</span>
            </a>
        @endforeach
    </div>
</section>
@endif

<section class="dash-panel">
    <div class="dash-panel-head" style="padding-bottom:14px">
        <div>
            <h2 class="dash-panel-title">10 Transaksi Terbaru</h2>
            <p class="dash-panel-sub">Pantauan pesanan dan status pembayaran terakhir.</p>
        </div>
        <div class="flex items-center gap-2">
            <span class="dash-chip"><span class="dot"></span> Data langsung</span>
            <a href="{{ route('admin.orders.index') }}" class="dash-chip">Semua pesanan <span class="material-symbols-outlined text-[13px]">arrow_forward</span></a>
        </div>
    </div>

    <div class="dash-mobile-orders">
        @forelse($recentTransactions as $transaction)
            <a href="{{ route('admin.orders.show', $transaction) }}" class="flex items-start justify-between gap-3 border-t border-[rgba(148,163,184,0.08)] p-4">
                <span class="min-w-0">
                    <span class="block truncate font-mono text-[10px] font-bold text-[#cebdff]">#{{ $transaction->invoice_code }}</span>
                    <span class="mt-1 block truncate text-xs font-bold text-[#e7f1ff]">{{ $transaction->user->name ?? 'Tidak diketahui' }}</span>
                    <span class="mt-1 block text-[9px] text-[#8096af]">{{ $transaction->ordered_at->translatedFormat('d M Y') }}</span>
                </span>
                <span class="shrink-0 text-right">
                    <span class="block text-[11px] font-bold text-[#edf6ff]">Rp {{ number_format($transaction->total_price, 0, ',', '.') }}</span>
                    <span class="dash-status {{ $statusTone[$transaction->status] ?? 'is-lav' }} mt-2">{{ \App\Support\StatusLabel::label($transaction->status) }}</span>
                </span>
            </a>
        @empty
            <p class="p-8 text-center text-xs">Belum ada transaksi.</p>
        @endforelse
    </div>

    <div class="dash-table-wrap dash-desktop-orders">
        <table class="dash-table">
            <caption class="sr-only">Sepuluh transaksi terbaru</caption>
            <thead>
                <tr>
                    <th scope="col">No. Invoice</th>
                    <th scope="col">Pelanggan</th>
                    <th scope="col">Tanggal</th>
                    <th scope="col" class="text-right">Total</th>
                    <th scope="col" class="text-center">Status</th>
                    <th scope="col" class="text-right">Aksi</th>
                </tr>
            </thead>
            <tbody>
                @forelse($recentTransactions as $transaction)
                    <tr>
                        <td><span class="font-mono font-bold text-[#cebdff]">#{{ $transaction->invoice_code }}</span></td>
                        <td><span class="block font-bold text-[#e8f2ff]">{{ $transaction->user->name ?? 'Tidak diketahui' }}</span><span class="mt-0.5 block text-[8px] text-[#7890aa]">{{ $transaction->user->email ?? '-' }}</span></td>
                        <td><span class="text-[#9db2ca]">{{ $transaction->ordered_at->translatedFormat('d M Y') }}</span></td>
                        <td class="text-right"><span class="font-bold text-[#edf6ff]">Rp {{ number_format($transaction->total_price, 0, ',', '.') }}</span></td>
                        <td class="text-center"><span class="dash-status {{ $statusTone[$transaction->status] ?? 'is-lav' }}">{{ \App\Support\StatusLabel::label($transaction->status) }}</span></td>
                        <td class="text-right"><a href="{{ route('admin.orders.show', $transaction) }}" class="dash-action" aria-label="Lihat pesanan {{ $transaction->invoice_code }}"><span class="material-symbols-outlined" aria-hidden="true">visibility</span></a></td>
                    </tr>
                @empty
                    <tr><td colspan="6" class="py-10 text-center text-xs">Belum ada transaksi.</td></tr>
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
    const themePalette = () => document.documentElement.classList.contains('light')
        ? { theme: 'light', line: '#6d4aff', pointBorder: '#ffffff', grid: 'rgba(15, 23, 42, 0.07)', tick: '#667085', tooltipBg: '#ffffff', tooltipBorder: 'rgba(109, 74, 255, 0.22)', tooltipTitle: '#5b3df0', tooltipBody: '#101828', fillTop: 'rgba(109, 74, 255, 0.18)', fillBottom: 'rgba(109, 74, 255, 0.01)' }
        : { theme: 'dark', line: '#cebdff', pointBorder: '#0b1a2a', grid: 'rgba(148, 163, 184, 0.08)', tick: '#9db2c9', tooltipBg: '#122131', tooltipBorder: 'rgba(206, 189, 255, 0.25)', tooltipTitle: '#cebdff', tooltipBody: '#e8f2ff', fillTop: 'rgba(206, 189, 255, 0.32)', fillBottom: 'rgba(206, 189, 255, 0.01)' };
    const makeFill = (colors) => {
        const gradient = canvas.getContext('2d').createLinearGradient(0, 0, 0, 280);
        gradient.addColorStop(0, colors.fillTop);
        gradient.addColorStop(1, colors.fillBottom);
        return gradient;
    };
    let colors = themePalette();
    const compact = new Intl.NumberFormat('id-ID', { notation: 'compact', maximumFractionDigits: 1 });
    const rupiah = new Intl.NumberFormat('id-ID');
    const labels = sales.map((item) => {
        const [year, month] = item.month.split('-').map(Number);
        return new Date(year, month - 1, 1).toLocaleDateString('id-ID', { month: 'short' });
    });
    const chart = new Chart(canvas, {
        type: 'line',
        data: {
            labels,
            datasets: [{
                data: sales.map((item) => Number(item.total)),
                borderColor: colors.line,
                backgroundColor: makeFill(colors),
                pointBackgroundColor: colors.line,
                pointBorderColor: colors.pointBorder,
                pointBorderWidth: 2,
                fill: true,
                tension: 0.4,
                borderWidth: 3,
                pointRadius: 3.5,
                pointHoverRadius: 6.5,
                pointHoverBorderWidth: 3
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            layout: { padding: { left: 2, right: 6, top: 8 } },
            interaction: { mode: 'index', intersect: false },
            animation: { duration: 950, easing: 'easeOutQuart' },
            plugins: {
                legend: { display: false },
                tooltip: {
                    backgroundColor: colors.tooltipBg,
                    borderColor: colors.tooltipBorder,
                    borderWidth: 1,
                    titleColor: colors.tooltipTitle,
                    bodyColor: colors.tooltipBody,
                    padding: 12,
                    cornerRadius: 10,
                    caretSize: 5,
                    displayColors: false,
                    callbacks: { label: (item) => 'Rp ' + rupiah.format(item.parsed.y) }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    grace: '10%',
                    border: { display: false },
                    grid: { color: colors.grid },
                    ticks: { color: colors.tick, padding: 9, font: { family: 'Plus Jakarta Sans', size: 9 }, callback: (value) => 'Rp ' + compact.format(value) }
                },
                x: {
                    border: { display: false },
                    grid: { display: false },
                    ticks: { color: colors.tick, padding: 8, font: { family: 'Plus Jakarta Sans', size: 9 } }
                }
            }
        }
    });

    const applyChartTheme = () => {
        colors = themePalette();
        chart.data.datasets[0].borderColor = colors.line;
        chart.data.datasets[0].backgroundColor = makeFill(colors);
        chart.data.datasets[0].pointBackgroundColor = colors.line;
        chart.data.datasets[0].pointBorderColor = colors.pointBorder;
        chart.options.plugins.tooltip.backgroundColor = colors.tooltipBg;
        chart.options.plugins.tooltip.borderColor = colors.tooltipBorder;
        chart.options.plugins.tooltip.titleColor = colors.tooltipTitle;
        chart.options.plugins.tooltip.bodyColor = colors.tooltipBody;
        chart.options.scales.y.grid.color = colors.grid;
        chart.options.scales.y.ticks.color = colors.tick;
        chart.options.scales.x.ticks.color = colors.tick;
        chart.update('none');
    };

    window.addEventListener('themechange', applyChartTheme);
});
</script>
@endpush