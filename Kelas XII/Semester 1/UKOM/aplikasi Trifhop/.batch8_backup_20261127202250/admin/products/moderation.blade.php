@extends('layouts.admin')

@section('title', 'Moderasi Konsinyasi')

@section('content')
<div class="space-y-6">
    <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Konsinyasi penjual</p>
            <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Moderasi Produk</h1>
            <p class="mt-2 text-sm text-slate-500">Tinjau pengajuan barang konsinyasi sebelum tampil di katalog aplikasi.</p>
        </div>
        <form method="GET" action="{{ route('admin.product-moderation.index') }}" class="flex w-full max-w-md items-center gap-2">
            <input type="hidden" name="status" value="{{ $status }}">
            <label class="relative flex-1">
                <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">search</span>
                <input name="search" value="{{ $search }}" placeholder="Cari produk atau penjual"
                       class="h-11 w-full rounded-lg border border-slate-200 bg-white pl-10 pr-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
            </label>
            <button type="submit" class="h-11 rounded-lg bg-indigo-700 px-4 text-sm font-bold text-white transition hover:bg-indigo-800">Cari</button>
        </form>
    </div>

    <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        @foreach([
            ['label' => 'Menunggu tinjauan', 'value' => $stats['pending_review'], 'icon' => 'pending_actions', 'tone' => 'amber'],
            ['label' => 'Disetujui', 'value' => $stats['approved'], 'icon' => 'verified', 'tone' => 'emerald'],
            ['label' => 'Ditolak', 'value' => $stats['rejected'], 'icon' => 'block', 'tone' => 'rose'],
            ['label' => 'Semua produk', 'value' => $stats['all'], 'icon' => 'inventory_2', 'tone' => 'indigo'],
        ] as $card)
            <div class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-sm">
                <div class="flex items-start justify-between">
                    <span class="flex h-10 w-10 items-center justify-center rounded-lg bg-{{ $card['tone'] }}-50 text-{{ $card['tone'] }}-700">
                        <span class="material-symbols-outlined">{{ $card['icon'] }}</span>
                    </span>
                    <span class="rounded-full bg-slate-50 px-2 py-1 text-[10px] font-bold text-slate-500">Aktif</span>
                </div>
                <p class="mt-5 text-xs font-semibold text-slate-500">{{ $card['label'] }}</p>
                <p class="mt-1 text-2xl font-bold text-slate-900">{{ number_format($card['value']) }}</p>
            </div>
        @endforeach
    </div>

    <div class="flex gap-2 overflow-x-auto pb-1">
        @foreach([
            'pending_review' => 'Menunggu tinjauan',
            'approved' => 'Disetujui',
            'rejected' => 'Ditolak',
            'all' => 'Semua',
        ] as $key => $label)
            <a href="{{ route('admin.product-moderation.index', ['status' => $key, 'search' => $search]) }}"
               class="{{ $status === $key ? 'border-indigo-700 bg-indigo-700 text-white' : 'border-slate-200 bg-white text-slate-600 hover:border-indigo-200 hover:text-indigo-700' }} flex h-11 shrink-0 items-center rounded-lg border px-4 text-xs font-bold transition">
                {{ $label }}
                @if($key !== 'all')
                    <span class="ml-2 rounded-full bg-white/20 px-1.5 py-0.5 text-[10px]">{{ $stats[$key] }}</span>
                @endif
            </a>
        @endforeach
    </div>

    <section class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-sm">
        <div class="overflow-x-auto">
            <table class="w-full text-left">
                <thead class="border-b border-slate-100 bg-slate-50/80">
                    <tr>
                        <th class="px-6 py-4 text-xs font-bold uppercase tracking-wider text-slate-500">Produk</th>
                        <th class="px-6 py-4 text-xs font-bold uppercase tracking-wider text-slate-500">Penjual</th>
                        <th class="px-6 py-4 text-xs font-bold uppercase tracking-wider text-slate-500">Kategori</th>
                        <th class="px-6 py-4 text-right text-xs font-bold uppercase tracking-wider text-slate-500">Harga</th>
                        <th class="px-6 py-4 text-center text-xs font-bold uppercase tracking-wider text-slate-500">Status</th>
                        <th class="px-6 py-4 text-right text-xs font-bold uppercase tracking-wider text-slate-500">Aksi</th>
                    </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                    @forelse($products as $product)
                        <tr class="align-top transition hover:bg-indigo-50/20">
                            <td class="px-6 py-4">
                                <div class="flex min-w-[260px] items-center gap-3">
                                    @if($product->image_url)
                                        <img src="{{ filter_var($product->image_url, FILTER_VALIDATE_URL) ? $product->image_url : asset($product->image_url) }}"
                                             alt="{{ $product->name }}" class="h-14 w-14 shrink-0 rounded-lg border border-slate-200 object-cover">
                                    @else
                                        <div class="flex h-14 w-14 shrink-0 items-center justify-center rounded-lg border border-slate-200 bg-slate-50 text-slate-400">
                                            <span class="material-symbols-outlined">image</span>
                                        </div>
                                    @endif
                                    <div class="min-w-0">
                                        <p class="truncate text-sm font-bold text-slate-900">{{ $product->name }}</p>
                                        <p class="mt-1 text-xs text-slate-500">{{ $product->condition }} · Stok {{ $product->stock }}</p>
                                        @if($product->review_status === 'rejected' && $product->rejection_reason)
                                            <p class="mt-1 max-w-xs truncate text-xs text-rose-700">Alasan: {{ $product->rejection_reason }}</p>
                                        @endif
                                    </div>
                                </div>
                            </td>
                            <td class="px-6 py-4 text-sm font-medium text-slate-700">{{ $product->seller->name ?? 'Admin / Toko' }}</td>
                            <td class="px-6 py-4 text-sm text-slate-600">{{ $product->category->name ?? '-' }}</td>
                            <td class="px-6 py-4 text-right text-sm font-bold text-slate-900">{{ $product->formatted_price }}</td>
                            <td class="px-6 py-4 text-center">
                                @if($product->review_status === 'pending_review')
                                    <span class="inline-flex rounded-full bg-amber-50 px-3 py-1 text-xs font-bold text-amber-700">Menunggu</span>
                                @elseif($product->review_status === 'approved')
                                    <span class="inline-flex rounded-full bg-emerald-50 px-3 py-1 text-xs font-bold text-emerald-700">Disetujui</span>
                                @else
                                    <span class="inline-flex rounded-full bg-rose-50 px-3 py-1 text-xs font-bold text-rose-700">Ditolak</span>
                                @endif
                            </td>
                            <td class="px-6 py-4">
                                <div class="flex min-w-[150px] justify-end gap-2">
                                    @if($product->review_status !== 'approved')
                                        <form action="{{ route('admin.product-moderation.approve', $product->id) }}" method="POST">
                                            @csrf
                                            <button type="submit" class="h-11 rounded-lg border border-emerald-200 bg-emerald-50 px-3 text-xs font-bold text-emerald-700 transition hover:bg-emerald-100">Setujui</button>
                                        </form>
                                    @endif
                                    @if($product->review_status !== 'rejected')
                                        <details class="relative">
                                            <summary class="flex h-11 cursor-pointer list-none items-center rounded-lg border border-rose-200 bg-rose-50 px-3 text-xs font-bold text-rose-700 transition hover:bg-rose-100">Tolak</summary>
                                            <form action="{{ route('admin.product-moderation.reject', $product->id) }}" method="POST"
                                                  class="absolute right-0 top-11 z-20 w-72 rounded-xl border border-slate-200 bg-white p-4 shadow-xl">
                                                @csrf
                                                <label class="mb-2 block text-xs font-bold text-slate-700">Alasan penolakan</label>
                                                <textarea name="rejection_reason" rows="3" required
                                                          class="w-full rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-xs text-slate-900 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10"></textarea>
                                                <button type="submit" class="mt-3 h-11 w-full rounded-lg bg-rose-600 text-xs font-bold text-white hover:bg-rose-700">Kirim penolakan</button>
                                            </form>
                                        </details>
                                    @endif
                                </div>
                            </td>
                        </tr>
                    @empty
                        <tr>
                            <td colspan="6" class="px-6 py-16 text-center">
                                <span class="material-symbols-outlined text-5xl text-slate-300">inventory_2</span>
                                <p class="mt-3 text-sm font-bold text-slate-700">Tidak ada produk pada filter ini</p>
                            </td>
                        </tr>
                    @endforelse
                </tbody>
            </table>
        </div>
        @if($products->hasPages())
            <div class="border-t border-slate-100 px-6 py-4">{{ $products->links() }}</div>
        @endif
    </section>
</div>
@endsection
