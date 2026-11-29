@extends('layouts.admin')

@section('title', 'Manajemen Katalog')

@section('content')
<div class="mb-8 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
    <div><h1 class="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">Manajemen Katalog</h1><p class="mt-2 text-sm text-slate-500">Pantau stok, harga, kategori, dan ketersediaan produk.</p></div>
    <a href="{{ route('admin.products.create') }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800"><span class="material-symbols-outlined text-lg">add</span> Tambah Produk</a>
</div>

<form method="GET" action="{{ route('admin.products.index') }}" class="mb-4 grid grid-cols-2 gap-2 rounded-xl border border-slate-200 bg-white p-4 md:flex md:items-center md:gap-3">
    <input type="hidden" name="stock" value="{{ $stockFilter }}">
    <input id="product-search" type="search" name="search" aria-label="Cari produk" value="{{ $search }}" placeholder="Cari nama, kategori, atau merek" class="col-span-2 h-11 min-w-0 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10 md:h-10 md:flex-1">
    <select name="sort" aria-label="Urutkan produk" class="h-11 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 md:h-10"><option value="created_at" @selected($sort === 'created_at')>Terbaru</option><option value="name" @selected($sort === 'name')>Nama</option><option value="price" @selected($sort === 'price')>Harga</option><option value="stock" @selected($sort === 'stock')>Stok</option></select>
    <select name="direction" aria-label="Arah pengurutan" class="h-11 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 md:h-10"><option value="desc" @selected($direction === 'desc')>Menurun</option><option value="asc" @selected($direction === 'asc')>Menaik</option></select>
    <button type="submit" class="h-11 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800 md:h-10">Terapkan</button>
    <a href="{{ route('admin.products.index') }}" class="flex h-11 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50 md:h-10">Atur ulang</a>
</form>

<div class="mb-6 flex flex-wrap gap-2">
    @foreach([
        ['stock'=>'all','label'=>'Semua Produk','count'=>$totalProducts],
        ['stock'=>'in_stock','label'=>'Tersedia','count'=>$inStock],
        ['stock'=>'low_stock','label'=>'Stok Menipis','count'=>$lowStock],
        ['stock'=>'out_of_stock','label'=>'Habis','count'=>$outOfStock],
    ] as $tab)
        <a href="{{ route('admin.products.index', array_merge(request()->query(), ['stock'=>$tab['stock'],'page'=>1])) }}"
           class="{{ $stockFilter === $tab['stock'] ? 'border-slate-900 bg-slate-900 text-white' : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50' }} flex h-11 shrink-0 items-center gap-2 rounded-lg border px-4 text-sm font-semibold">
            {{ $tab['label'] }} <span class="{{ $stockFilter === $tab['stock'] ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600' }} rounded px-1.5 py-0.5 text-xs">{{ $tab['count'] }}</span>
        </a>
    @endforeach
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($products as $product)
            @php($stockBadge = $product->stock>5?'bg-emerald-50 text-emerald-700':($product->stock>0?'bg-amber-50 text-amber-700':'bg-rose-50 text-rose-700'))
            <div class="p-4">
                <div class="flex gap-3">
                    <div class="h-16 w-16 shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                        @if($product->image_url)
                            <img src="{{ filter_var($product->image_url,FILTER_VALIDATE_URL)?$product->image_url:asset($product->image_url) }}" alt="{{ $product->name }}" class="h-full w-full object-cover">
                        @else
                            <span class="material-symbols-outlined flex h-full items-center justify-center text-slate-400">image</span>
                        @endif
                    </div>
                    <div class="min-w-0 flex-1">
                        <p class="line-clamp-2 text-sm font-bold text-slate-900">{{ $product->name }}</p>
                        <p class="mt-1 text-[11px] text-slate-500">SKU-{{ str_pad($product->id,4,'0',STR_PAD_LEFT) }} &middot; {{ $product->category->name ?? 'Tanpa kategori' }}</p>
                        <div class="mt-2 flex flex-wrap items-center justify-between gap-2">
                            <p class="text-sm font-bold text-slate-900">Rp {{ number_format($product->price,0,',','.') }}</p>
                            <span class="rounded-full px-2.5 py-1 text-[11px] font-bold {{ $stockBadge }}">{{ $product->stock>5?'Tersedia':($product->stock>0?'Stok menipis':'Habis') }} &middot; {{ $product->stock }}</span>
                        </div>
                    </div>
                </div>
                <div class="mt-3 flex gap-2">
                    <a href="{{ route('admin.products.edit',$product) }}" class="flex h-11 flex-1 items-center justify-center gap-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-base">edit</span>Ubah</a>
                    <form action="{{ route('admin.products.destroy',$product) }}" method="POST" class="flex-1" onsubmit="return confirm('Hapus produk ini? Tindakan ini tidak bisa dibatalkan.');">
                        @csrf @method('DELETE')
                        <button type="submit" class="flex h-11 w-full items-center justify-center gap-1.5 rounded-lg border border-rose-200 text-xs font-semibold text-rose-700 hover:bg-rose-50"><span class="material-symbols-outlined text-base">delete</span>Hapus</button>
                    </form>
                </div>
            </div>
        @empty
            <div class="px-4 py-12 text-center text-sm font-semibold text-slate-700">Belum ada produk.</div>
        @endforelse
    </div>

    <div class="hidden overflow-x-auto lg:block"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-4 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Produk</th><th class="px-4 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">SKU</th><th class="px-4 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Kategori</th><th class="px-4 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Harga</th><th class="px-4 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Status Stok</th><th class="px-4 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Aksi</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
        @forelse($products as $product)
        <tr class="bg-white hover:bg-slate-50">
            <td class="px-4 py-4"><div class="flex min-w-[260px] items-center gap-3"><div class="h-14 w-14 shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-slate-50">@if($product->image_url)<img src="{{ filter_var($product->image_url,FILTER_VALIDATE_URL)?$product->image_url:asset($product->image_url) }}" alt="{{ $product->name }}" class="h-full w-full object-cover">@else<span class="material-symbols-outlined flex h-full items-center justify-center text-slate-400">image</span>@endif</div><div><p class="truncate text-sm font-bold text-slate-900">{{ $product->name }}</p><p class="mt-1 max-w-xs truncate text-xs text-slate-500">{{ $product->description }}</p></div></div></td>
            <td class="px-4 py-4 text-sm text-slate-600">SKU-{{ str_pad($product->id,4,'0',STR_PAD_LEFT) }}</td>
            <td class="px-4 py-4"><span class="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">{{ $product->category->name ?? 'Tanpa kategori' }}</span></td>
            <td class="px-4 py-4 text-sm font-bold text-slate-900">Rp {{ number_format($product->price,0,',','.') }}</td>
            <td class="px-4 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $product->stock>5?'bg-emerald-50 text-emerald-700':($product->stock>0?'bg-amber-50 text-amber-700':'bg-rose-50 text-rose-700') }}">{{ $product->stock>5?'Tersedia':($product->stock>0?'Stok menipis':'Habis') }} · {{ $product->stock }}</span></td>
            <td class="px-4 py-4 text-right"><div class="flex justify-end gap-2"><a href="{{ route('admin.products.edit',$product) }}" title="Ubah produk" aria-label="Ubah {{ $product->name }}" class="flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100 hover:text-indigo-700"><span class="material-symbols-outlined text-lg">edit</span></a><form action="{{ route('admin.products.destroy',$product) }}" method="POST" onsubmit="return confirm('Hapus produk ini? Tindakan ini tidak bisa dibatalkan.');">@csrf @method('DELETE')<button type="submit" title="Hapus produk" aria-label="Hapus {{ $product->name }}" class="flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:border-rose-200 hover:bg-rose-50 hover:text-rose-700"><span class="material-symbols-outlined text-lg">delete</span></button></form></div></td>
        </tr>
        @empty
        <tr><td colspan="6" class="px-6 py-12 text-center"><p class="text-sm font-semibold text-slate-700">Belum ada produk</p></td></tr>
        @endforelse
    </tbody></table></div>
    @if($products->hasPages())<div class="border-t border-slate-100 px-4 py-4">{{ $products->links() }}</div>@endif
</section>

<div class="mt-6 grid grid-cols-2 gap-3 lg:grid-cols-4 lg:gap-4">
    @foreach([['Total Produk',$totalProducts,'indigo'],['Tersedia',$inStock,'emerald'],['Stok Menipis',$lowStock,'amber'],['Habis',$outOfStock,'rose']] as $stat)
    <div class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm lg:p-5"><p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p><h3 class="mt-1 text-lg font-bold text-slate-900 lg:text-2xl">{{ number_format($stat[1]) }}</h3></div>
    @endforeach
</div>
@endsection
