@extends('layouts.admin')

@section('title', 'Perlelangan')

@section('content')
@php
    $tabs = [
        'pending_review' => ['label' => 'Menunggu review', 'icon' => 'pending_actions', 'classes' => 'bg-amber-50 text-amber-700'],
        'active' => ['label' => 'Sedang live', 'icon' => 'gavel', 'classes' => 'bg-emerald-50 text-emerald-700'],
        'unpaid' => ['label' => 'Menunggu bayar', 'icon' => 'schedule', 'classes' => 'bg-indigo-50 text-indigo-700'],
        'sold' => ['label' => 'Terjual', 'icon' => 'verified', 'classes' => 'bg-emerald-50 text-emerald-700'],
        'unsold' => ['label' => 'Tidak terjual', 'icon' => 'remove_circle', 'classes' => 'bg-slate-100 text-slate-600'],
        'cancelled' => ['label' => 'Dibatalkan', 'icon' => 'cancel', 'classes' => 'bg-rose-50 text-rose-700'],
        'all' => ['label' => 'Semua lelang', 'icon' => 'layers', 'classes' => 'bg-violet-50 text-violet-700'],
    ];
    $statusTones = [
        'active' => 'bg-emerald-50 text-emerald-700',
        'pending_review' => 'bg-amber-50 text-amber-700',
        'ended' => 'bg-indigo-50 text-indigo-700',
        'sold' => 'bg-emerald-50 text-emerald-700',
        'unsold' => 'bg-slate-100 text-slate-600',
        'cancelled' => 'bg-rose-50 text-rose-700',
        'rejected' => 'bg-rose-50 text-rose-700',
    ];
@endphp

<div class="mb-5 flex flex-wrap items-start justify-between gap-3">
    <div>
        <p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Lelang &amp; bidding</p>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">Perlelangan</h1>
        <p class="mt-1 text-sm text-slate-500">Kelola pengajuan, lelang aktif, dan pemenang.</p>
    </div>
    <a href="{{ route('admin.auctions.index', ['status' => 'pending_review']) }}" class="inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 text-xs font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50" title="Buka antrean moderasi lelang">
        <span class="material-symbols-outlined text-base" aria-hidden="true">fact_check</span>
        Antrean
        @if(($stats['pending_review'] ?? 0) > 0)
            <span class="rounded-full bg-amber-100 px-1.5 py-0.5 text-[10px] font-bold text-amber-700">{{ $stats['pending_review'] }}</span>
        @endif
    </a>
</div>

<section class="mb-4 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <nav class="flex gap-1.5 overflow-x-auto border-b border-slate-100 px-3 py-2.5" aria-label="Filter status lelang">
        @foreach($tabs as $key => $tab)
            <a href="{{ route('admin.auctions.index', ['status' => $key]) }}" class="inline-flex shrink-0 items-center gap-1.5 rounded-lg px-3 py-2 text-xs font-semibold transition {{ $status === $key ? 'bg-indigo-50 text-indigo-700 shadow-sm' : 'text-slate-500 hover:bg-slate-50 hover:text-slate-800' }}">
                {{ $tab['label'] }}
                <span class="rounded-full px-1.5 py-0.5 text-[10px] {{ $status === $key ? 'bg-indigo-100 text-indigo-700' : 'bg-slate-100 text-slate-500' }}">{{ number_format($stats[$key] ?? 0) }}</span>
            </a>
        @endforeach
    </nav>
    <div class="p-3">
        <form method="GET" action="{{ route('admin.auctions.index') }}" class="flex flex-col gap-2 sm:flex-row sm:items-center">
            <input type="hidden" name="status" value="{{ $status }}">
            <div class="relative min-w-0 flex-1">
                <span class="pointer-events-none absolute inset-y-0 left-3 flex items-center text-slate-400" aria-hidden="true"><span class="material-symbols-outlined text-lg">search</span></span>
                <input id="auction-search" name="search" type="search" value="{{ $search }}" autocomplete="off" aria-label="Cari barang lelang" placeholder="Cari nama produk lelang" class="h-10 w-full rounded-lg border border-slate-300 bg-white pl-9 pr-3 text-sm text-slate-900 placeholder:text-slate-400">
            </div>
            <div class="flex shrink-0 gap-2">
                <button type="submit" class="inline-flex h-10 items-center justify-center gap-1.5 rounded-lg bg-slate-900 px-4 text-xs font-semibold text-white hover:bg-slate-800"><span class="material-symbols-outlined text-base" aria-hidden="true">search</span> Cari</button>
                @if($search !== '')
                    <a href="{{ route('admin.auctions.index', ['status' => $status]) }}" class="inline-flex h-10 items-center justify-center rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">Reset</a>
                @endif
            </div>
        </form>
        <div class="mt-2 flex flex-wrap items-center justify-between gap-x-3 gap-y-1 text-[11px] text-slate-500">
            <span>{{ number_format($auctions->total()) }} lelang</span>
            @if($search !== '')
                <span class="truncate">Hasil untuk &ldquo;{{ $search }}&rdquo;</span>
            @endif
        </div>
    </div>
</section>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($auctions as $auction)
            <article class="p-3">
                <div class="flex items-start gap-2.5">
                    <img src="{{ $auction->product?->image_url ? asset(ltrim($auction->product->image_url, '/')) : asset('images/logo.png') }}" alt="" class="h-12 w-12 shrink-0 rounded-lg bg-slate-100 object-cover">
                    <div class="min-w-0 flex-1">
                        <div class="flex items-start justify-between gap-2">
                            <a href="{{ route('admin.auctions.show', $auction) }}" class="truncate text-xs font-bold text-slate-900 hover:text-indigo-700">{{ $auction->product?->name ?? 'Produk dihapus' }}</a>
                            <span class="shrink-0 rounded-full px-1.5 py-0.5 text-[10px] font-bold {{ $statusTones[$auction->status] ?? 'bg-slate-100 text-slate-600' }}">{{ $auction->status_label }}</span>
                        </div>
                        @php($isPaid = in_array(strtoupper((string) $auction->order?->payment_status), ['PAID', 'SETTLEMENT', 'CAPTURE'], true))
                        @php($isCancelledOrder = $auction->order?->status === 'cancelled')
                        @if($isCancelledOrder)
                            <span class="mt-1 inline-flex rounded-full bg-rose-50 px-1.5 py-0.5 text-[10px] font-bold text-rose-700">Pesanan dibatalkan</span>
                        @elseif($auction->status === 'ended' && !$isPaid)
                            <span class="mt-1 inline-flex rounded-full bg-amber-50 px-1.5 py-0.5 text-[10px] font-bold text-amber-700">Belum bayar</span>
                        @elseif($auction->status === 'sold' || $isPaid)
                            <span class="mt-1 inline-flex rounded-full bg-emerald-50 px-1.5 py-0.5 text-[10px] font-bold text-emerald-700">Lunas</span>
                        @endif
                        <p class="mt-0.5 truncate text-[11px] text-slate-500">{{ $auction->product?->category?->name ?? 'Tanpa kategori' }} &middot; {{ $auction->seller?->name ?? 'Penjual dihapus' }}</p>
                        <div class="mt-1 flex flex-wrap items-center gap-x-2.5 gap-y-0.5 text-[11px]">
                            <span class="font-bold text-slate-900">Rp {{ number_format($auction->current_price, 0, ',', '.') }}</span>
                            <span class="text-slate-500">{{ $auction->bids_count }} bid</span>
                            <span class="text-slate-500">{{ $auction->watchers_count ?? 0 }} pantau</span>
                        </div>
                    </div>
                </div>
                <div class="mt-2 flex items-center justify-between gap-2">
                    <p class="text-[10px] text-slate-400">Berakhir {{ $auction->ends_at?->format('d/m/Y H:i') ?? '-' }}</p>
                    <div class="flex shrink-0 gap-1.5">
                        <a href="{{ route('admin.auctions.show', $auction) }}" class="inline-flex h-8 items-center justify-center rounded-lg border border-slate-300 px-2.5 text-[11px] font-semibold text-slate-700 hover:bg-slate-50">Kelola</a>
                        @if(in_array($auction->status, ['pending_review', 'rejected'], true))
                            <form method="POST" action="{{ route('admin.auctions.approve', $auction) }}">@csrf<button class="inline-flex h-8 items-center justify-center rounded-lg bg-emerald-600 px-2.5 text-[11px] font-semibold text-white hover:bg-emerald-700">Setujui</button></form>
                        @elseif($auction->status === 'active')
                            <form method="POST" action="{{ route('admin.auctions.close', $auction) }}" onsubmit="return confirm('Tutup lelang sekarang dan proses pemenang?')">@csrf<button class="inline-flex h-8 items-center justify-center rounded-lg border border-amber-200 px-2.5 text-[11px] font-semibold text-amber-700 hover:bg-amber-50">Tutup</button></form>
                        @endif
                    </div>
                </div>
            </article>
        @empty
            <div class="px-4 py-10 text-center">
                <span class="material-symbols-outlined text-3xl text-slate-300" aria-hidden="true">gavel</span>
                <p class="mt-2 text-sm font-semibold text-slate-700">Belum ada lelang pada filter ini</p>
                <p class="mt-1 text-xs text-slate-500">Pengajuan lelang akan muncul di sini.</p>
            </div>
        @endforelse
    </div>

    <div class="hidden overflow-x-auto lg:block">
        <table class="w-full text-left">
            <thead class="border-b border-slate-200 bg-slate-50">
                <tr>
                    <th class="px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Barang</th>
                    <th class="px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Penjual</th>
                    <th class="px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Harga</th>
                    <th class="px-3 py-2.5 text-center text-[11px] font-semibold uppercase tracking-wide text-slate-500">Bid</th>
                    <th class="px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Status</th>
                    <th class="px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Berakhir</th>
                    <th class="px-3 py-2.5 text-right text-[11px] font-semibold uppercase tracking-wide text-slate-500">Aksi</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
            @forelse($auctions as $auction)
                <tr class="bg-white align-middle hover:bg-slate-50">
                    <td class="px-3 py-2.5">
                        <div class="flex items-center gap-2.5">
                            <img src="{{ $auction->product?->image_url ? asset(ltrim($auction->product->image_url, '/')) : asset('images/logo.png') }}" alt="" class="h-10 w-10 shrink-0 rounded-lg bg-slate-100 object-cover">
                            <div class="min-w-0">
                                <a href="{{ route('admin.auctions.show', $auction) }}" class="block max-w-52 truncate text-xs font-semibold text-slate-900 hover:text-indigo-700">{{ $auction->product?->name ?? 'Produk dihapus' }}</a>
                                <p class="mt-0.5 truncate text-[11px] text-slate-500">{{ $auction->product?->category?->name ?? 'Tanpa kategori' }} &middot; {{ $auction->watchers_count ?? 0 }} pemantau</p>
                            </div>
                        </div>
                    </td>
                    <td class="px-3 py-2.5">
                        <p class="max-w-28 truncate text-xs font-medium text-slate-700">{{ $auction->seller?->name ?? '-' }}</p>
                    </td>
                    <td class="whitespace-nowrap px-3 py-2.5">
                        <p class="text-xs font-bold text-slate-900">Rp {{ number_format($auction->current_price, 0, ',', '.') }}</p>
                        <p class="mt-0.5 text-[10px] text-slate-500">Awal Rp {{ number_format($auction->start_price, 0, ',', '.') }}</p>
                    </td>
                    <td class="px-3 py-2.5 text-center">
                        <p class="text-xs font-bold text-slate-900">{{ $auction->bids_count }}</p>
                        @if($auction->currentWinner)
                            <p class="mt-0.5 max-w-24 truncate text-[10px] text-slate-500">{{ $auction->currentWinner->name }}</p>
                        @else
                            <p class="mt-0.5 text-[10px] text-slate-400">Belum ada</p>
                        @endif
                    </td>
                    <td class="px-3 py-2.5">
                        <span class="inline-flex whitespace-nowrap rounded-full px-2 py-0.5 text-[10px] font-bold {{ $statusTones[$auction->status] ?? 'bg-slate-100 text-slate-600' }}">{{ $auction->status_label }}</span>
                        @php($isPaid = in_array(strtoupper((string) $auction->order?->payment_status), ['PAID', 'SETTLEMENT', 'CAPTURE'], true))
                        @php($isCancelledOrder = $auction->order?->status === 'cancelled')
                        @if($isCancelledOrder)
                            <span class="ml-1 inline-flex whitespace-nowrap rounded-full bg-rose-50 px-2 py-0.5 text-[10px] font-bold text-rose-700">Pesanan dibatalkan</span>
                        @elseif($auction->status === 'ended' && !$isPaid)
                            <span class="ml-1 inline-flex whitespace-nowrap rounded-full bg-amber-50 px-2 py-0.5 text-[10px] font-bold text-amber-700">Belum bayar</span>
                        @elseif($auction->status === 'sold' || $isPaid)
                            <span class="ml-1 inline-flex whitespace-nowrap rounded-full bg-emerald-50 px-2 py-0.5 text-[10px] font-bold text-emerald-700">Lunas</span>
                        @endif
                        @if($auction->winner)
                            <p class="mt-1 max-w-28 truncate text-[10px] text-emerald-700">Pemenang: {{ $auction->winner->name }}</p>
                        @endif
                        @if($auction->order_id)
                            <a href="{{ route('admin.orders.show', $auction->order_id) }}" class="mt-0.5 inline-flex text-[10px] font-semibold text-indigo-700 hover:underline">Pesanan #{{ $auction->order_id }}</a>
                        @endif
                    </td>
                    <td class="whitespace-nowrap px-3 py-2.5 text-[11px] text-slate-600">
                        <p>{{ $auction->ends_at?->format('d/m/Y H:i') ?? '-' }}</p>
                        <p class="mt-0.5 text-[10px] text-slate-400">{{ $auction->duration_days }} hari</p>
                    </td>
                    <td class="px-3 py-2.5 text-right">
                        <div class="flex items-center justify-end gap-1.5">
                            <a href="{{ route('admin.auctions.show', $auction) }}" class="inline-flex h-8 items-center rounded-lg border border-slate-300 px-2.5 text-[11px] font-semibold text-slate-700 hover:bg-slate-50">Kelola</a>
                            @if(in_array($auction->status, ['pending_review', 'rejected'], true))
                                <form method="POST" action="{{ route('admin.auctions.approve', $auction) }}">@csrf<button class="inline-flex h-8 items-center rounded-lg bg-emerald-600 px-2.5 text-[11px] font-semibold text-white hover:bg-emerald-700">Setujui</button></form>
                            @elseif($auction->status === 'active')
                                <form method="POST" action="{{ route('admin.auctions.close', $auction) }}" onsubmit="return confirm('Tutup lelang sekarang dan proses pemenang?')">@csrf<button class="inline-flex h-8 items-center rounded-lg border border-amber-200 px-2.5 text-[11px] font-semibold text-amber-700 hover:bg-amber-50">Tutup</button></form>
                            @endif
                        </div>
                    </td>
                </tr>
            @empty
                <tr>
                    <td colspan="7" class="px-4 py-10 text-center">
                        <span class="material-symbols-outlined text-3xl text-slate-300" aria-hidden="true">gavel</span>
                        <p class="mt-2 text-sm font-semibold text-slate-700">Belum ada lelang pada filter ini</p>
                        <p class="mt-1 text-xs text-slate-500">Pengajuan lelang akan muncul di sini.</p>
                    </td>
                </tr>
            @endforelse
            </tbody>
        </table>
    </div>

    @if($auctions->hasPages())
        <div class="border-t border-slate-100 px-4 py-3">{{ $auctions->links() }}</div>
    @endif
</section>
@endsection