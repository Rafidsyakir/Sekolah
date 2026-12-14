@extends('layouts.admin')

@section('title', 'Poin Pelanggan')

@section('content')
@php
    $typeLabels = [
        'earn' => 'Poin belanja',
        'referral' => 'Bonus referral',
        'redeem' => 'Tukar poin',
        'refund' => 'Pengembalian poin',
    ];
    $typeTones = [
        'earn' => 'bg-emerald-50 text-emerald-700',
        'referral' => 'bg-indigo-50 text-indigo-700',
        'redeem' => 'bg-amber-50 text-amber-700',
        'refund' => 'bg-sky-50 text-sky-700',
    ];
    $maxTopPoints = max(1, (int) ($topCustomers->max('points') ?? 1));
@endphp

<div class="mb-5 flex flex-wrap items-start justify-between gap-3">
    <div>
        <p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Loyalitas pelanggan</p>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">Poin pelanggan</h1>
        <p class="mt-1 text-sm text-slate-500">Pantau poin beredar dan riwayat pemakaian.</p>
    </div>
    <button type="button" onclick="location.reload()" class="inline-flex h-9 items-center justify-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50">
        <span class="material-symbols-outlined text-base" aria-hidden="true">refresh</span> Segarkan
    </button>
</div>

<div class="mb-4 grid grid-cols-2 gap-2.5 md:grid-cols-4">
    @foreach([
        ['Poin beredar', number_format($pointsOutstanding) . ' poin', 'stars', 'bg-violet-50 text-violet-700'],
        ['Total diperoleh', number_format($pointsEarned) . ' poin', 'add_circle', 'bg-emerald-50 text-emerald-700'],
        ['Total ditukar', number_format($pointsRedeemed) . ' poin', 'redeem', 'bg-amber-50 text-amber-700'],
        ['Pelanggan berpoin', number_format($customersWithPoints) . ' orang', 'group', 'bg-indigo-50 text-indigo-700'],
    ] as $stat)
        <div class="flex min-w-0 items-center gap-2.5 rounded-xl border border-slate-200 bg-white p-3 shadow-sm">
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg {{ $stat[3] }}">
                <span class="material-symbols-outlined text-lg" aria-hidden="true">{{ $stat[2] }}</span>
            </span>
            <div class="min-w-0">
                <p class="truncate text-[10px] font-semibold uppercase tracking-wide text-slate-500">{{ $stat[0] }}</p>
                <p class="mt-0.5 truncate text-base font-bold text-slate-900">{{ $stat[1] }}</p>
            </div>
        </div>
    @endforeach
</div>

<div class="mb-4 grid gap-3 lg:grid-cols-2">
    <section class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div class="flex items-center justify-between gap-3">
            <h2 class="text-sm font-bold text-slate-900">Saldo poin teratas</h2>
            <a href="{{ route('admin.customers.index') }}" class="text-[11px] font-semibold text-indigo-700 hover:underline">Semua pelanggan</a>
        </div>
        <div class="mt-3 space-y-2">
            @forelse($topCustomers as $customer)
                <a href="{{ route('admin.customers.show', $customer) }}" class="flex items-center gap-2.5 rounded-lg px-1 py-1 transition hover:bg-slate-50">
                    <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-[10px] font-bold text-indigo-700">{{ strtoupper(substr($customer->name, 0, 2)) }}</div>
                    <div class="min-w-0 flex-1">
                        <div class="flex items-center justify-between gap-2">
                            <p class="truncate text-xs font-semibold text-slate-900">{{ $customer->name }}</p>
                            <span class="shrink-0 text-xs font-bold text-violet-700">{{ number_format((int) $customer->points) }}</span>
                        </div>
                        <div class="mt-1 h-1 overflow-hidden rounded-full bg-slate-100">
                            <div class="h-full rounded-full bg-violet-500" style="width: {{ max(4, round(((int) $customer->points / $maxTopPoints) * 100)) }}%"></div>
                        </div>
                    </div>
                </a>
            @empty
                <div class="rounded-lg border border-dashed border-slate-200 px-3 py-5 text-center">
                    <span class="material-symbols-outlined text-2xl text-slate-300" aria-hidden="true">stars</span>
                    <p class="mt-1 text-xs font-semibold text-slate-700">Belum ada saldo poin</p>
                    <p class="mt-0.5 text-[11px] text-slate-500">Poin muncul setelah pesanan selesai.</p>
                </div>
            @endforelse
        </div>
    </section>

    <section class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <h2 class="text-sm font-bold text-slate-900">Aturan poin</h2>
        <div class="mt-3 space-y-2 text-xs text-slate-600">
            <div class="flex gap-2"><span class="material-symbols-outlined text-base text-emerald-600">shopping_bag</span><p><span class="font-semibold text-slate-900">Belanja selesai:</span> 1 poin per Rp 10.000.</p></div>
            <div class="flex gap-2"><span class="material-symbols-outlined text-base text-indigo-600">group_add</span><p><span class="font-semibold text-slate-900">Referral:</span> 50 poin saat undangan menyelesaikan pesanan pertama.</p></div>
            <div class="flex gap-2"><span class="material-symbols-outlined text-base text-amber-600">redeem</span><p><span class="font-semibold text-slate-900">Tukar poin:</span> 1 poin = Rp 500, maksimal 50% subtotal produk.</p></div>
        </div>
        <p class="mt-3 rounded-lg bg-violet-50 px-3 py-2 text-[11px] text-violet-800">Poin dikembalikan otomatis jika pesanan dibatalkan atau refund disetujui.</p>
    </section>
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="border-b border-slate-100 p-3">
        <div class="flex flex-wrap items-center justify-between gap-2">
            <h2 class="text-sm font-bold text-slate-900">Riwayat poin</h2>
            <span class="text-[11px] text-slate-500">{{ number_format($ledger->total()) }} transaksi</span>
        </div>
        <form method="GET" action="{{ route('admin.points.index') }}" class="mt-2 flex flex-col gap-2 sm:flex-row">
            <div class="relative min-w-0 flex-1">
                <span class="pointer-events-none absolute inset-y-0 left-3 flex items-center text-slate-400" aria-hidden="true"><span class="material-symbols-outlined text-lg">search</span></span>
                <input id="points-search" name="q" type="search" value="{{ $search }}" autocomplete="off" aria-label="Cari nama pelanggan, email, atau keterangan" placeholder="Cari nama, email, atau keterangan" class="h-10 w-full rounded-lg border border-slate-300 bg-white pl-9 pr-3 text-sm text-slate-900 placeholder:text-slate-400">
            </div>
            <select id="points-type" name="type" aria-label="Filter jenis transaksi" class="h-10 w-full rounded-lg border border-slate-300 bg-white px-2.5 text-xs text-slate-900 sm:w-40">
                <option value="">Semua jenis</option>
                @foreach($typeLabels as $value => $label)
                    <option value="{{ $value }}" @selected($type === $value)>{{ $label }}</option>
                @endforeach
            </select>
            <div class="flex shrink-0 gap-2">
                <button type="submit" class="inline-flex h-10 items-center justify-center gap-1.5 rounded-lg bg-slate-900 px-3.5 text-xs font-semibold text-white hover:bg-slate-800"><span class="material-symbols-outlined text-base" aria-hidden="true">search</span> Cari</button>
                @if($search !== '' || $type !== '')
                    <a href="{{ route('admin.points.index') }}" class="inline-flex h-10 items-center justify-center rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">Reset</a>
                @endif
            </div>
        </form>
        @if($search !== '' || $type !== '')
            <p class="mt-2 text-[11px] text-slate-500">Menampilkan {{ number_format($ledger->total()) }} transaksi sesuai filter.</p>
        @endif
    </div>

    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($ledger as $entry)
            <div class="p-3">
                <div class="flex items-start justify-between gap-2">
                    <div class="min-w-0">
                        <a href="{{ $entry->user ? route('admin.customers.show', $entry->user) : '#' }}" class="block truncate text-xs font-semibold text-slate-900 hover:text-indigo-700">{{ $entry->user?->name ?? 'Pengguna dihapus' }}</a>
                        <p class="mt-0.5 text-[10px] text-slate-500">{{ $entry->created_at?->format('d/m/Y H:i') }}</p>
                    </div>
                    <span class="shrink-0 text-xs font-bold {{ $entry->points >= 0 ? 'text-emerald-700' : 'text-rose-700' }}">{{ $entry->points > 0 ? '+' : '' }}{{ number_format((int) $entry->points) }}</span>
                </div>
                <p class="mt-1 line-clamp-2 text-[11px] text-slate-600">{{ $entry->description ?: '-' }}</p>
                <div class="mt-1.5 flex flex-wrap items-center gap-1.5">
                    <span class="rounded-full px-1.5 py-0.5 text-[10px] font-bold {{ $typeTones[$entry->type] ?? 'bg-slate-100 text-slate-600' }}">{{ $typeLabels[$entry->type] ?? ucfirst($entry->type) }}</span>
                    @if($entry->transaction)
                        <a href="{{ route('admin.orders.show', $entry->transaction_id) }}" class="text-[10px] font-semibold text-indigo-700 hover:underline">#{{ $entry->transaction->invoice_code }}</a>
                    @endif
                </div>
            </div>
        @empty
            <div class="px-4 py-10 text-center">
                <span class="material-symbols-outlined text-3xl text-slate-300" aria-hidden="true">stars</span>
                <p class="mt-2 text-sm font-semibold text-slate-700">Belum ada riwayat poin</p>
                <p class="mt-1 text-xs text-slate-500">Riwayat muncul setelah ada pesanan atau penukaran.</p>
            </div>
        @endforelse
    </div>

    <div class="hidden overflow-x-auto lg:block">
        <table class="w-full table-fixed text-left">
            <thead class="border-b border-slate-200 bg-slate-50">
                <tr>
                    <th class="w-32 px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Waktu</th>
                    <th class="w-52 px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Pelanggan</th>
                    <th class="w-36 px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Jenis</th>
                    <th class="px-3 py-2.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Keterangan</th>
                    <th class="w-20 px-3 py-2.5 text-right text-[11px] font-semibold uppercase tracking-wide text-slate-500">Poin</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
            @forelse($ledger as $entry)
                <tr class="bg-white hover:bg-slate-50">
                    <td class="whitespace-nowrap px-3 py-2.5 text-[11px] text-slate-600">{{ $entry->created_at?->format('d/m/Y H:i') ?? '-' }}</td>
                    <td class="px-3 py-2.5">
                        @if($entry->user)
                            <a href="{{ route('admin.customers.show', $entry->user) }}" class="block truncate text-xs font-semibold text-slate-900 hover:text-indigo-700">{{ $entry->user->name }}</a>
                            <p class="mt-0.5 truncate text-[10px] text-slate-500">{{ $entry->user->email }}</p>
                        @else
                            <span class="text-xs text-slate-500">Pengguna dihapus</span>
                        @endif
                    </td>
                    <td class="px-3 py-2.5">
                        <span class="inline-flex whitespace-nowrap rounded-full px-2 py-0.5 text-[10px] font-bold {{ $typeTones[$entry->type] ?? 'bg-slate-100 text-slate-600' }}">{{ $typeLabels[$entry->type] ?? ucfirst($entry->type) }}</span>
                    </td>
                    <td class="px-3 py-2.5">
                        <p class="truncate text-xs text-slate-600" title="{{ $entry->description ?: '-' }}">{{ $entry->description ?: '-' }}</p>
                        @if($entry->transaction)
                            <a href="{{ route('admin.orders.show', $entry->transaction_id) }}" class="mt-0.5 inline-flex text-[10px] font-semibold text-indigo-700 hover:underline">#{{ $entry->transaction->invoice_code }}</a>
                        @endif
                    </td>
                    <td class="whitespace-nowrap px-3 py-2.5 text-right text-xs font-bold {{ $entry->points >= 0 ? 'text-emerald-700' : 'text-rose-700' }}">{{ $entry->points > 0 ? '+' : '' }}{{ number_format((int) $entry->points) }}</td>
                </tr>
            @empty
                <tr>
                    <td colspan="5" class="px-4 py-10 text-center">
                        <span class="material-symbols-outlined text-3xl text-slate-300" aria-hidden="true">stars</span>
                        <p class="mt-2 text-sm font-semibold text-slate-700">Belum ada riwayat poin</p>
                        <p class="mt-1 text-xs text-slate-500">Riwayat muncul setelah ada pesanan atau penukaran.</p>
                    </td>
                </tr>
            @endforelse
            </tbody>
        </table>
    </div>

    @if($ledger->hasPages())
        <div class="border-t border-slate-100 px-4 py-3">{{ $ledger->links() }}</div>
    @endif
</section>
@endsection
