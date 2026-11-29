@extends('layouts.admin')

@section('title', 'Ringkasan Dasbor')

@section('content')
<div class="mb-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
    <div>
        <h1 class="text-3xl font-bold tracking-tight text-slate-900">Ringkasan Dasbor</h1>
        <p class="mt-2 text-sm text-slate-500">Selamat datang kembali. Berikut ringkasan toko Anda hari ini.</p>
    </div>
    <button onclick="location.reload()" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 shadow-sm hover:bg-slate-50">
        <span class="material-symbols-outlined text-lg">refresh</span> Segarkan
    </button>
</div>

<div class="mb-4 grid gap-4 sm:grid-cols-2">
    <a href="{{ route('admin.product-moderation.index') }}" class="flex items-center justify-between rounded-xl border border-slate-200 bg-white p-4 shadow-sm transition hover:border-indigo-200 hover:bg-indigo-50/30">
        <div class="flex items-center gap-3">
            <span class="flex h-10 w-10 items-center justify-center rounded-lg bg-amber-50 text-amber-700"><span class="material-symbols-outlined">rate_review</span></span>
            <div><p class="text-xs font-semibold text-slate-500">Menunggu moderasi</p><p class="text-lg font-bold text-slate-900">{{ number_format($pendingModeration) }} produk</p></div>
        </div>
        <span class="material-symbols-outlined text-slate-400">chevron_right</span>
    </a>
    <div class="flex items-center justify-between rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div class="flex items-center gap-3">
            <span class="flex h-10 w-10 items-center justify-center rounded-lg bg-violet-50 text-violet-700"><span class="material-symbols-outlined">stars</span></span>
            <div><p class="text-xs font-semibold text-slate-500">Poin beredar</p><p class="text-lg font-bold text-slate-900">{{ number_format((int) $pointsOutstanding) }} poin</p></div>
        </div>
    </div>
</div>

<div class="mb-8 grid grid-cols-2 gap-3 lg:grid-cols-4 lg:gap-4">
    @foreach([
        ['label' => 'Total Pendapatan', 'value' => 'Rp ' . number_format($totalRevenue, 0, ',', '.'), 'icon' => 'account_balance_wallet', 'tone' => 'indigo'],
        ['label' => 'Produk Terjual', 'value' => number_format($soldProducts), 'icon' => 'shopping_cart_checkout', 'tone' => 'emerald'],
        ['label' => 'Stok Tersedia', 'value' => number_format($availableStock), 'icon' => 'inventory', 'tone' => 'amber'],
        ['label' => 'Pesanan Menunggu', 'value' => number_format($pendingOrders), 'icon' => 'pending_actions', 'tone' => 'rose'],
    ] as $metric)
        <div class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm lg:p-5">
            <div class="flex items-start justify-between">
                <span class="flex h-10 w-10 items-center justify-center rounded-lg bg-{{ $metric['tone'] }}-50 text-{{ $metric['tone'] }}-700 lg:h-11 lg:w-11">
                    <span class="material-symbols-outlined text-xl">{{ $metric['icon'] }}</span>
                </span>
            </div>
            <p class="mt-4 text-[10px] font-semibold uppercase tracking-wider text-slate-500 lg:mt-5 lg:text-xs">{{ $metric['label'] }}</p>
            <h3 class="mt-1 break-words text-base font-bold text-slate-900 lg:text-2xl">{{ $metric['value'] }}</h3>
        </div>
    @endforeach
</div>

<div class="grid gap-6 xl:grid-cols-[minmax(0,1.35fr)_minmax(320px,.65fr)]">
    <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div class="flex items-center justify-between border-b border-slate-100 px-5 py-4">
            <div><h2 class="text-base font-bold text-slate-900">Analitik Penjualan</h2><p class="mt-1 text-xs text-slate-500">Pertumbuhan pendapatan dan performa bulanan</p></div>
            <span class="shrink-0 rounded-full bg-slate-100 px-2.5 py-1 text-[10px] font-semibold text-slate-500">6 bulan terakhir</span>
        </div>
        <div class="h-72 p-5"><canvas id="salesChart"></canvas></div>
    </section>

    <section class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-5 flex items-center justify-between"><h2 class="text-base font-bold text-slate-900">Aktivitas Terbaru</h2><a href="{{ route('admin.orders.index') }}" class="inline-flex min-h-11 items-center rounded-lg px-2 text-xs font-bold text-indigo-700 hover:bg-indigo-50">Lihat semua</a></div>
        <div class="space-y-5">
            @forelse($recentTransactions->take(4) as $transaction)
                <a href="{{ route('admin.orders.show', $transaction->id) }}" class="flex gap-3 rounded-lg p-1 -m-1 transition hover:bg-slate-50">
                    <span class="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-50 text-indigo-700"><span class="material-symbols-outlined text-lg">shopping_cart</span></span>
                    <div class="min-w-0 flex-1"><p class="truncate text-sm font-bold text-slate-900">Pesanan #{{ $transaction->invoice_code }}</p><p class="mt-0.5 text-xs text-slate-500">{{ $transaction->ordered_at->translatedFormat('d M Y') }}</p><p class="mt-1 text-xs font-bold text-slate-700">Rp {{ number_format($transaction->total_price, 0, ',', '.') }}</p></div>
                </a>
            @empty
                <p class="py-10 text-center text-sm text-slate-500">Belum ada aktivitas terbaru</p>
            @endforelse
        </div>
    </section>
</div>

<section class="mt-6 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="flex items-center justify-between border-b border-slate-100 px-5 py-4"><h2 class="text-base font-bold text-slate-900">Transaksi Terbaru</h2><a href="{{ route('admin.orders.index') }}" class="inline-flex min-h-11 items-center rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">Lihat semua</a></div>
    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($recentTransactions as $transaction)
            <a href="{{ route('admin.orders.show', $transaction->id) }}" class="flex items-start justify-between gap-3 p-4 transition hover:bg-slate-50">
                <div class="min-w-0">
                    <p class="truncate text-sm font-bold text-slate-900">#{{ $transaction->invoice_code }}</p>
                    <p class="mt-1 text-xs text-slate-500">{{ $transaction->ordered_at->translatedFormat('d M Y') }} · {{ $transaction->user->name ?? 'Tidak diketahui' }}</p>
                    <span class="mt-2 inline-block rounded-full px-2.5 py-1 text-[10px] font-bold {{ $transaction->status === 'finished' ? 'bg-emerald-50 text-emerald-700' : ($transaction->status === 'pending' ? 'bg-amber-50 text-amber-700' : 'bg-slate-100 text-slate-700') }}">{{ \App\Support\StatusLabel::label($transaction->status) }}</span>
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
    <div class="hidden overflow-x-auto lg:block">
        <table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">ID Transaksi</th><th class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Tanggal</th><th class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Customer</th><th class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Jumlah</th><th class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Status</th><th class="px-6 py-3 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Aksi</th></tr></thead>
        <tbody class="divide-y divide-slate-100">
            @forelse($recentTransactions as $transaction)
            <tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4 text-sm font-bold text-slate-900">#{{ $transaction->invoice_code }}</td><td class="px-6 py-4 text-sm text-slate-600">{{ $transaction->ordered_at->translatedFormat('d M Y') }}</td><td class="px-6 py-4 text-sm font-medium text-slate-700">{{ $transaction->user->name ?? 'Tidak diketahui' }}</td><td class="px-6 py-4 text-sm font-bold text-slate-900">Rp {{ number_format($transaction->total_price, 0, ',', '.') }}</td><td class="px-6 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $transaction->status === 'finished' ? 'bg-emerald-50 text-emerald-700' : ($transaction->status === 'pending' ? 'bg-amber-50 text-amber-700' : 'bg-slate-100 text-slate-700') }}">{{ \App\Support\StatusLabel::label($transaction->status) }}</span></td><td class="px-6 py-4 text-right"><a href="{{ route('admin.orders.show', $transaction->id) }}" class="text-slate-500 hover:text-indigo-700"><span class="material-symbols-outlined text-lg">visibility</span></a></td></tr>
            @empty
            <tr><td colspan="6" class="px-6 py-10 text-center text-sm text-slate-500">Belum ada transaksi</td></tr>
            @endforelse
        </tbody></table>
    </div>
</section>
@endsection

@push('scripts')
<script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
<script>document.addEventListener('DOMContentLoaded',()=>{const ctx=document.getElementById('salesChart');if(!ctx)return;const sales=@json($salesByMonth);new Chart(ctx,{type:'line',data:{labels:sales.map(i=>i.month),datasets:[{data:sales.map(i=>i.total),borderColor:'#4338ca',backgroundColor:'rgba(67,56,202,.10)',fill:true,tension:.35,borderWidth:2,pointRadius:3}]},options:{responsive:true,maintainAspectRatio:false,plugins:{legend:{display:false}},scales:{y:{beginAtZero:true,grid:{color:'#eef2ff'},ticks:{color:'#64748b'}},x:{grid:{display:false},ticks:{color:'#64748b'}}}}});});</script>
@endpush
