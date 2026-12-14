@extends('layouts.admin')

@section('title', 'Detail Produk')

@section('content')
<div class="mx-auto max-w-5xl space-y-6">
    <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Inventaris</p>
            <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Detail Produk</h1>
            <p class="mt-2 text-sm text-slate-500">Informasi lengkap produk dan status inventaris.</p>
        </div>
        <div class="flex gap-3">
            <a href="{{ route('admin.products.edit', $product->id) }}" class="inline-flex h-11 items-center gap-2 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800">
                <span class="material-symbols-outlined text-lg">edit</span> Ubah
            </a>
            <a href="{{ route('admin.products.index') }}" class="inline-flex h-11 items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
                <span class="material-symbols-outlined text-lg">arrow_back</span> Kembali
            </a>
        </div>
    </div>

    <div class="grid gap-6 lg:grid-cols-[280px_minmax(0,1fr)]">
        <section class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 class="text-sm font-bold text-slate-900">Foto Produk</h2>
            @php
                $productImageUrl = $product->image_url
                    ? (filter_var($product->image_url, FILTER_VALIDATE_URL) ? $product->image_url : asset($product->image_url))
                    : null;
            @endphp
            @if($productImageUrl)
                <img src="{{ $productImageUrl }}" alt="{{ $product->name }}" class="mt-4 aspect-square w-full rounded-lg border border-slate-200 object-cover">
            @else
                <div class="mt-4 flex aspect-square w-full items-center justify-center rounded-lg border border-dashed border-slate-300 bg-slate-50 text-slate-400">
                    <span class="material-symbols-outlined text-5xl">image</span>
                </div>
            @endif
            <div class="mt-4 flex flex-wrap justify-center gap-2">
                @if($product->status === 'available')
                    <span class="rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-bold text-emerald-700">Tersedia</span>
                @elseif(in_array($product->status, ['sold', 'sold_out'], true))
                    <span class="rounded-full bg-rose-50 px-3 py-1.5 text-xs font-bold text-rose-700">Habis</span>
                @else
                    <span class="rounded-full bg-slate-100 px-3 py-1.5 text-xs font-bold text-slate-700">{{ \App\Support\StatusLabel::label($product->status) }}</span>
                @endif
                @if($product->sale_type === 'auction')
                    <span class="rounded-full bg-amber-50 px-3 py-1.5 text-xs font-bold text-amber-700">Produk Lelang</span>
                @else
                    <span class="rounded-full bg-indigo-50 px-3 py-1.5 text-xs font-bold text-indigo-700">Produk Jual</span>
                @endif
            </div>
        </section>

        <div class="space-y-6">
            <section class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
                <h2 class="text-sm font-bold text-slate-900">Informasi Dasar</h2>
                <div class="mt-5 space-y-5">
                    <div><p class="text-xs font-bold uppercase tracking-wider text-slate-500">Nama Produk</p><p class="mt-1 text-lg font-bold text-slate-900">{{ $product->name }}</p></div>
                    <div><p class="text-xs font-bold uppercase tracking-wider text-slate-500">Deskripsi</p><p class="mt-1 text-sm leading-relaxed text-slate-700">{{ $product->description }}</p></div>
                    <div class="grid gap-5 sm:grid-cols-3">
                        <div><p class="text-xs font-bold uppercase tracking-wider text-slate-500">Kategori</p><p class="mt-1 text-sm font-semibold text-slate-900">{{ $product->category->name ?? 'Tanpa kategori' }}</p></div>
                        <div><p class="text-xs font-bold uppercase tracking-wider text-slate-500">Jenis</p><p class="mt-1 text-sm font-semibold text-slate-900">{{ $product->sale_type === 'auction' ? 'Lelang' : 'Jual langsung' }}</p></div>
                        <div><p class="text-xs font-bold uppercase tracking-wider text-slate-500">Harga</p><p class="mt-1 text-xl font-bold text-indigo-700">Rp {{ number_format($product->price, 0, ',', '.') }}</p></div>
                    </div>
                </div>
            </section>

            <section class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
                <h2 class="text-sm font-bold text-slate-900">Stok &amp; Detail</h2>
                <dl class="mt-5 grid grid-cols-2 gap-5 md:grid-cols-3">
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Stok</dt><dd class="mt-1 text-lg font-bold text-slate-900">{{ $product->stock }}</dd></div>
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Kondisi</dt><dd class="mt-1 text-sm font-semibold text-slate-900">{{ $product->condition ?? '-' }}</dd></div>
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Ukuran / Dimensi</dt><dd class="mt-1 text-sm font-semibold text-slate-900">{{ $product->size ?? '-' }}</dd></div>
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Merek / Model</dt><dd class="mt-1 text-sm font-semibold text-slate-900">{{ $product->brand ?? '-' }}</dd></div>
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Warna</dt><dd class="mt-1 text-sm font-semibold text-slate-900">{{ $product->color ?? '-' }}</dd></div>
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Dibuat</dt><dd class="mt-1 text-sm text-slate-700">{{ $product->created_at?->translatedFormat('d M Y') ?? '-' }}</dd></div>
                    <div><dt class="text-xs font-bold uppercase tracking-wider text-slate-500">Diperbarui</dt><dd class="mt-1 text-sm text-slate-700">{{ $product->updated_at?->translatedFormat('d M Y') ?? '-' }}</dd></div>
                </dl>
            </section>

            <section class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
                <h2 class="mb-4 text-sm font-bold text-slate-900">Tindakan</h2>
                <div class="flex flex-col gap-3 sm:flex-row">
                    <a href="{{ route('admin.products.edit', $product->id) }}" class="inline-flex h-11 flex-1 items-center justify-center gap-2 rounded-lg bg-slate-900 text-sm font-bold text-white hover:bg-slate-800">
                        <span class="material-symbols-outlined text-lg">edit</span> Ubah Produk
                    </a>
                    <form action="{{ route('admin.products.destroy', $product->id) }}" method="POST" class="flex-1" onsubmit="return confirm('Hapus produk ini? Tindakan ini tidak bisa dibatalkan.')">
                        @csrf @method('DELETE')
                        <button type="submit" class="flex h-11 w-full items-center justify-center gap-2 rounded-lg border border-rose-200 bg-rose-50 text-sm font-bold text-rose-700 hover:bg-rose-100">
                            <span class="material-symbols-outlined text-lg">delete</span> Hapus Produk
                        </button>
                    </form>
                </div>
            </section>
        </div>
    </div>
</div>
@endsection
