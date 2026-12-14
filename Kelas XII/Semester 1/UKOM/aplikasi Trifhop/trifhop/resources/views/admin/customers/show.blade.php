@extends('layouts.admin')

@section('title', 'Detail Pelanggan')

@section('content')
@php
    $statusTone = [
        'pending' => 'bg-amber-50 text-amber-700',
        'packed' => 'bg-sky-50 text-sky-700',
        'sent' => 'bg-indigo-50 text-indigo-700',
        'finished' => 'bg-emerald-50 text-emerald-700',
        'cancelled' => 'bg-rose-50 text-rose-700',
    ];
@endphp

<div class="mb-8 flex flex-wrap items-center justify-between gap-4">
    <div class="flex items-center gap-3">
        <a href="{{ route('admin.customers.index') }}" title="Kembali ke daftar pelanggan" aria-label="Kembali ke daftar pelanggan" class="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg border border-slate-300 bg-white text-slate-600 hover:bg-slate-50">
            <span class="material-symbols-outlined text-xl">arrow_back</span>
        </a>
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Profil pelanggan</p>
            <h1 class="mt-1 text-2xl font-bold text-slate-900">{{ $customer->name }}</h1>
            <p class="mt-1 text-sm text-slate-500">{{ $customer->email }} • {{ $customer->role === 'admin' ? 'Admin' : 'Pelanggan' }} • Bergabung {{ $customer->created_at?->translatedFormat('d M Y') }}</p>
        </div>
    </div>
    <button onclick="window.print()" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
        <span class="material-symbols-outlined text-lg">print</span> Cetak Data
    </button>
</div>

<div class="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4">
    @foreach([
        ['label' => 'Total pesanan', 'value' => number_format($totalOrders), 'icon' => 'shopping_bag', 'classes' => 'bg-indigo-50 text-indigo-700'],
        ['label' => 'Pesanan selesai', 'value' => number_format($finishedOrders), 'icon' => 'task_alt', 'classes' => 'bg-emerald-50 text-emerald-700'],
        ['label' => 'Total belanja', 'value' => 'Rp ' . number_format($totalSpent, 0, ',', '.'), 'icon' => 'payments', 'classes' => 'bg-violet-50 text-violet-700'],
        ['label' => 'Poin aktif', 'value' => number_format((int) $customer->points), 'icon' => 'stars', 'classes' => 'bg-amber-50 text-amber-700'],
    ] as $stat)
        <div class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm lg:p-5">
            <div class="flex items-start justify-between">
                <span class="flex h-9 w-9 items-center justify-center rounded-lg {{ $stat['classes'] }} lg:h-10 lg:w-10"><span class="material-symbols-outlined">{{ $stat['icon'] }}</span></span>
            </div>
            <p class="mt-3 text-[11px] font-semibold leading-snug text-slate-500 sm:text-xs">{{ $stat['label'] }}</p>
            <h3 class="mt-1 break-words text-lg font-bold text-slate-900 sm:text-2xl">{{ $stat['value'] }}</h3>
        </div>
    @endforeach
</div>

<div class="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1.6fr)_minmax(280px,.7fr)]">
    <div class="space-y-6">
        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="flex items-center justify-between border-b border-slate-100 px-6 py-4">
                <h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">receipt_long</span>Pesanan Terbaru</h2>
                <span class="rounded-full bg-slate-100 px-2 py-1 text-xs font-bold text-slate-600">{{ $totalOrders }} pesanan</span>
            </div>
            <div class="divide-y divide-slate-100 lg:hidden">
                @forelse($orders as $order)
                    <a href="{{ route('admin.orders.show', $order) }}" class="block p-4 transition hover:bg-slate-50">
                        <div class="flex items-start justify-between gap-3">
                            <div class="min-w-0">
                                <p class="truncate text-sm font-bold text-indigo-700">#{{ $order->invoice_code }}</p>
                                <p class="mt-0.5 text-[11px] text-slate-500">{{ \Carbon\Carbon::parse($order->ordered_at ?? $order->created_at)->translatedFormat('d M Y') }} &middot; {{ $order->details->count() }} item</p>
                            </div>
                            <span class="shrink-0 rounded-full px-2.5 py-1 text-[11px] font-bold {{ $statusTone[$order->status] ?? 'bg-slate-100 text-slate-700' }}">{{ \App\Support\StatusLabel::label($order->status) }}</span>
                        </div>
                        <div class="mt-2 flex items-center justify-between gap-3">
                            <span class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Total</span>
                            <span class="text-sm font-bold text-slate-900">Rp {{ number_format($order->total_price, 0, ',', '.') }}</span>
                        </div>
                    </a>
                @empty
                    <p class="px-4 py-10 text-center text-sm text-slate-500">Belum ada pesanan.</p>
                @endforelse
            </div>
            <div class="hidden overflow-x-auto lg:block">
                <table class="w-full text-left">
                    <thead class="border-b border-slate-200 bg-slate-50">
                        <tr>
                            <th class="px-6 py-3 text-xs font-semibold uppercase tracking-wider text-slate-500">Invoice</th>
                            <th class="px-4 py-3 text-xs font-semibold uppercase tracking-wider text-slate-500">Tanggal</th>
                            <th class="px-4 py-3 text-center text-xs font-semibold uppercase tracking-wider text-slate-500">Item</th>
                            <th class="px-4 py-3 text-right text-xs font-semibold uppercase tracking-wider text-slate-500">Total</th>
                            <th class="px-4 py-3 text-center text-xs font-semibold uppercase tracking-wider text-slate-500">Status</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-slate-100">
                    @forelse($orders as $order)
                        <tr class="hover:bg-slate-50">
                            <td class="px-6 py-3"><a href="{{ route('admin.orders.show', $order) }}" class="text-sm font-bold text-indigo-700 hover:text-indigo-800">#{{ $order->invoice_code }}</a></td>
                            <td class="px-4 py-3 text-xs text-slate-600">{{ \Carbon\Carbon::parse($order->ordered_at ?? $order->created_at)->translatedFormat('d M Y') }}</td>
                            <td class="px-4 py-3 text-center text-sm text-slate-700">{{ $order->details->count() }}</td>
                            <td class="px-4 py-3 text-right text-sm font-semibold text-slate-900">Rp {{ number_format($order->total_price, 0, ',', '.') }}</td>
                            <td class="px-4 py-3 text-center"><span class="rounded-full px-2.5 py-1 text-[11px] font-bold {{ $statusTone[$order->status] ?? 'bg-slate-100 text-slate-700' }}">{{ \App\Support\StatusLabel::label($order->status) }}</span></td>
                        </tr>
                    @empty
                        <tr><td colspan="5" class="px-6 py-10 text-center text-sm text-slate-500">Belum ada pesanan.</td></tr>
                    @endforelse
                    </tbody>
                </table>
            </div>
            @if($orders->hasPages())<div class="border-t border-slate-100 px-6 py-4">{{ $orders->links() }}</div>@endif
        </section>

        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="flex items-center justify-between border-b border-slate-100 px-6 py-4">
                <h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">stars</span>Riwayat Poin</h2>
                <a href="{{ route('admin.reports.index') }}" class="inline-flex min-h-11 items-center px-2 text-xs font-bold text-indigo-700 hover:text-indigo-800">Lihat laporan</a>
            </div>
            <div class="divide-y divide-slate-100">
                @forelse($ledger as $entry)
                    <div class="flex items-center justify-between gap-4 px-6 py-3">
                        <div class="min-w-0">
                            <p class="truncate text-sm font-semibold text-slate-800">{{ $entry->description }}</p>
                            <p class="mt-0.5 text-[11px] text-slate-500">{{ $entry->type === 'earn' ? 'Mendapat' : ($entry->type === 'redeem' ? 'Ditukar' : ucfirst($entry->type)) }} • {{ $entry->created_at?->translatedFormat('d M Y H:i') }}</p>
                        </div>
                        <span class="shrink-0 text-sm font-bold {{ $entry->points >= 0 ? 'text-emerald-600' : 'text-rose-600' }}">{{ $entry->points > 0 ? '+' : '' }}{{ $entry->points }}</span>
                    </div>
                @empty
                    <div class="px-6 py-10 text-center text-sm text-slate-500">Belum ada riwayat poin.</div>
                @endforelse
            </div>
        </section>
    </div>

    <div class="space-y-6">
        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">call</span>Kontak</h2></div>
            <div class="space-y-2 px-5 py-5 text-sm text-slate-700">
                <p class="font-semibold text-slate-900">{{ $customer->name }}</p>
                <p class="break-all text-xs text-slate-500">{{ $customer->email }}</p>
                <p>{{ $customer->phone ?: 'Nomor telepon belum diisi' }}</p>
                <p class="text-xs leading-relaxed text-slate-500">{{ $customer->address ?: 'Alamat belum diisi' }}</p>
                <p class="pt-2 text-[11px] text-slate-400">User ID #{{ $customer->id }}</p>
            </div>
        </section>

        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">share</span>Referensi</h2></div>
            <dl class="divide-y divide-slate-100">
                <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Kode</dt><dd class="font-mono text-sm font-bold text-slate-900">{{ $customer->referral_code ?: '—' }}</dd></div>
                <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Diundang oleh</dt><dd class="text-sm text-slate-700">{{ $customer->referrer?->name ?? '—' }}</dd></div>
                <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Teman bergabung</dt><dd class="text-sm font-bold text-slate-900">{{ $referralCount }}</dd></div>
                <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Poin saat ini</dt><dd class="text-sm font-bold text-amber-700">{{ number_format((int) $customer->points) }}</dd></div>
            </dl>
        </section>

        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">insights</span>Aktivitas</h2></div>
            <dl class="divide-y divide-slate-100">
                <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Percakapan</dt><dd class="text-sm font-bold text-slate-900">{{ $conversationCount }}</dd></div>
                <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Produk dijual</dt><dd class="text-sm font-bold text-slate-900">{{ $productsListed }}</dd></div>
                @if($wallet)
                    <div class="flex justify-between gap-3 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Saldo dompet</dt><dd class="text-sm font-bold text-emerald-700">Rp {{ number_format($wallet->balance, 0, ',', '.') }}</dd></div>
                @endif
            </dl>
        </section>
    </div>
</div>
@endsection