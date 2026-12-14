@extends('layouts.admin')

@section('title', 'Manajemen Katalog')

@section('content')
<div class="mb-6 flex items-end justify-between gap-3">
    <div>
        <p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Katalog produk</p>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">Manajemen Katalog</h1>
        <p class="mt-2 text-sm text-slate-500">Pantau produk jual langsung dan produk lelang dalam satu tempat.</p>
    </div>
    <a href="{{ route('admin.products.create') }}" aria-label="Tambah produk jual" class="inline-flex h-11 shrink-0 items-center justify-center gap-1.5 rounded-lg bg-indigo-600 px-3 text-sm font-bold text-white hover:bg-indigo-700 lg:hidden">
        <span class="material-symbols-outlined text-lg" aria-hidden="true">add</span>
        <span class="hidden sm:inline">Tambah</span>
    </a>
</div>

<form method="GET" action="{{ route('admin.products.index') }}" class="mb-4 grid grid-cols-2 gap-2 rounded-xl border border-slate-200 bg-white p-4 md:flex md:items-center md:gap-3">
    <input type="hidden" name="type" value="{{ $typeFilter }}">
    <input id="product-search" type="search" name="search" aria-label="Cari produk" value="{{ $search }}" placeholder="Cari nama, kategori, atau merek" class="col-span-2 h-11 min-w-0 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10 md:h-10 md:flex-1">
    <select name="stock" aria-label="Filter stok" class="col-span-2 h-11 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 md:h-10 md:w-44">
        <option value="all" @selected($stockFilter === 'all')>Semua stok ({{ $filteredTotal }})</option>
        <option value="in_stock" @selected($stockFilter === 'in_stock')>Tersedia ({{ $inStock }})</option>
        <option value="low_stock" @selected($stockFilter === 'low_stock')>Stok menipis ({{ $lowStock }})</option>
        <option value="out_of_stock" @selected($stockFilter === 'out_of_stock')>Habis ({{ $outOfStock }})</option>
    </select>
    <select name="sort" aria-label="Urutkan produk" class="h-11 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 md:h-10"><option value="created_at" @selected($sort === 'created_at')>Terbaru</option><option value="name" @selected($sort === 'name')>Nama</option><option value="price" @selected($sort === 'price')>Harga</option><option value="stock" @selected($sort === 'stock')>Stok</option></select>
    <select name="direction" aria-label="Arah pengurutan" class="h-11 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 md:h-10"><option value="desc" @selected($direction === 'desc')>Menurun</option><option value="asc" @selected($direction === 'asc')>Menaik</option></select>
    <button type="submit" class="col-span-2 h-11 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800 md:col-span-1 md:h-10">Terapkan</button>
</form>

<div class="mb-4 flex flex-wrap gap-2">
    @foreach([
        ['type'=>'all','label'=>'Semua Jenis','count'=>$totalProducts],
        ['type'=>'fixed','label'=>'Produk Jual','count'=>$fixedProducts],
        ['type'=>'auction','label'=>'Produk Lelang','count'=>$auctionProducts],
    ] as $tab)
        <a href="{{ route('admin.products.index', array_merge(request()->query(), ['type'=>$tab['type'],'page'=>1])) }}"
           class="{{ $typeFilter === $tab['type'] ? 'border-indigo-600 bg-indigo-600 text-white' : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50' }} flex h-11 shrink-0 items-center gap-2 rounded-lg border px-4 text-sm font-semibold">
            @if($tab['type'] === 'auction')<span class="material-symbols-outlined text-base">gavel</span>@endif
            {{ $tab['label'] }} <span class="{{ $typeFilter === $tab['type'] ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600' }} rounded px-1.5 py-0.5 text-xs">{{ $tab['count'] }}</span>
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
                        <div class="mt-1.5 flex flex-wrap items-center gap-1.5">
                            @if($product->sale_type === 'auction')
                                <span class="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2 py-0.5 text-[10px] font-bold text-amber-700"><span class="material-symbols-outlined text-xs">gavel</span>Produk Lelang</span>
                                @if($product->auction)<span class="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-semibold text-slate-600">{{ $product->auction->status_label }}</span>@endif
                            @else
                                <span class="rounded-full bg-emerald-50 px-2 py-0.5 text-[10px] font-bold text-emerald-700">Produk Jual</span>
                            @endif
                        </div>
                        <div class="mt-2 flex flex-wrap items-center justify-between gap-2">
                            <div>
                                <p class="text-sm font-bold text-slate-900">Rp {{ number_format($product->sale_type === 'auction' && $product->auction ? $product->auction->current_price : $product->price,0,',','.') }}</p>
                                @if($product->sale_type === 'auction' && $product->auction)
                                    <p class="text-[10px] text-slate-500">Harga awal Rp {{ number_format($product->auction->start_price,0,',','.') }}</p>
                                @endif
                            </div>
                            @if($product->sale_type !== 'auction')
                                <span class="rounded-full px-2.5 py-1 text-[11px] font-bold {{ $stockBadge }}">{{ $product->stock>5?'Tersedia':($product->stock>0?'Stok menipis':'Habis') }} &middot; {{ $product->stock }}</span>
                            @endif
                        </div>
                    </div>
                </div>
                <div class="mt-3 flex items-center justify-end gap-1 border-t border-slate-100 pt-2">
                    @if($product->sale_type === 'auction')
                        <a href="{{ $product->auction ? route('admin.auctions.show',$product->auction) : route('admin.auctions.index') }}" class="inline-flex h-10 items-center gap-1 rounded-lg px-3 text-xs font-semibold text-amber-700 hover:bg-amber-50"><span class="material-symbols-outlined text-base">gavel</span>Kelola Lelang</a>
                    @else
                        <a href="{{ route('admin.products.edit',$product) }}" class="inline-flex h-10 items-center gap-1 rounded-lg px-3 text-xs font-semibold text-slate-600 hover:bg-indigo-50 hover:text-indigo-700"><span class="material-symbols-outlined text-base">edit</span>Ubah</a>
                        <form action="{{ route('admin.products.destroy',$product) }}" method="POST" onsubmit="return confirm('Hapus produk ini? Tindakan ini tidak bisa dibatalkan.');">
                            @csrf @method('DELETE')
                            <button type="submit" class="inline-flex h-10 items-center gap-1 rounded-lg px-3 text-xs font-semibold text-rose-700 hover:bg-rose-50"><span class="material-symbols-outlined text-base">delete</span>Hapus</button>
                        </form>
                    @endif
                </div>
            </div>
        @empty
            <div class="px-4 py-12 text-center text-sm font-semibold text-slate-700">Belum ada produk.</div>
        @endforelse
    </div>

    <div class="hidden lg:block">
        <table class="w-full table-fixed text-left">
            <thead class="border-b border-slate-200 bg-slate-100">
                <tr>
                    <th class="w-[46%] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Produk</th>
                    <th class="w-[19%] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Harga</th>
                    <th class="w-[21%] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Status</th>
                    <th class="w-[14%] px-5 py-3 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Aksi</th>
                </tr>
            </thead>
    <tbody class="divide-y divide-slate-100">
        @forelse($products as $product)
        <tr class="bg-white hover:bg-slate-50">
            <td class="px-5 py-4">
                <div class="flex min-w-0 items-center gap-3">
                    <div class="h-12 w-12 shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                        @if($product->image_url)
                            <img src="{{ filter_var($product->image_url,FILTER_VALIDATE_URL)?$product->image_url:asset($product->image_url) }}" alt="{{ $product->name }}" class="h-full w-full object-cover">
                        @else
                            <span class="material-symbols-outlined flex h-full items-center justify-center text-slate-400">image</span>
                        @endif
                    </div>
                    <div class="min-w-0">
                        <p class="truncate text-sm font-bold text-slate-900" title="{{ $product->name }}">{{ $product->name }}</p>
                        <p class="mt-1 truncate text-xs text-slate-500">SKU-{{ str_pad($product->id,4,'0',STR_PAD_LEFT) }} &middot; {{ $product->category->name ?? 'Tanpa kategori' }}</p>
                    </div>
                </div>
            </td>
            <td class="px-5 py-4">
                <p class="whitespace-nowrap text-sm font-bold text-slate-900">Rp {{ number_format($product->sale_type === 'auction' && $product->auction ? $product->auction->current_price : $product->price,0,',','.') }}</p>
                @if($product->sale_type === 'auction' && $product->auction)
                    <p class="mt-0.5 whitespace-nowrap text-[10px] text-slate-500">Awal Rp {{ number_format($product->auction->start_price,0,',','.') }}</p>
                @endif
            </td>
            <td class="px-5 py-4">
                <div class="flex flex-col items-start gap-1">
                    @if($product->sale_type === 'auction')
                        <span class="inline-flex items-center gap-1 whitespace-nowrap rounded-full bg-amber-50 px-2.5 py-1 text-[11px] font-bold text-amber-700"><span class="material-symbols-outlined text-sm">gavel</span>Lelang</span>
                        @if($product->auction)
                            <span class="whitespace-nowrap text-[11px] text-slate-500">{{ $product->auction->status_label }}</span>
                        @endif
                    @else
                        <span class="whitespace-nowrap rounded-full bg-emerald-50 px-2.5 py-1 text-[11px] font-bold text-emerald-700">Jual langsung</span>
                        <span class="whitespace-nowrap text-[11px] {{ $product->stock > 5 ? 'text-emerald-700' : ($product->stock > 0 ? 'text-amber-700' : 'text-rose-700') }}">{{ $product->stock>5?'Tersedia':($product->stock>0?'Stok menipis':'Habis') }} &middot; {{ $product->stock }}</span>
                    @endif
                </div>
            </td>
            <td class="px-5 py-4 text-right">
                <div class="flex items-center justify-end gap-1">
                    @if($product->sale_type === 'auction')
                        <a href="{{ $product->auction ? route('admin.auctions.show',$product->auction) : route('admin.auctions.index') }}" title="Kelola lelang" aria-label="Kelola lelang {{ $product->name }}" class="inline-flex h-9 items-center gap-1 rounded-lg px-2.5 text-xs font-semibold text-amber-700 hover:bg-amber-50"><span class="material-symbols-outlined text-base">gavel</span>Kelola</a>
                    @else
                        <a href="{{ route('admin.products.edit',$product) }}" title="Ubah produk" aria-label="Ubah {{ $product->name }}" class="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 hover:bg-indigo-50 hover:text-indigo-700"><span class="material-symbols-outlined text-lg">edit</span></a>
                        <form action="{{ route('admin.products.destroy',$product) }}" method="POST" onsubmit="return confirm('Hapus produk ini? Tindakan ini tidak bisa dibatalkan.');">@csrf @method('DELETE')<button type="submit" title="Hapus produk" aria-label="Hapus {{ $product->name }}" class="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 hover:bg-rose-50 hover:text-rose-700"><span class="material-symbols-outlined text-lg">delete</span></button></form>
                    @endif
                </div>
            </td>
        </tr>
        @empty
        <tr><td colspan="4" class="px-6 py-12 text-center"><p class="text-sm font-semibold text-slate-700">Belum ada produk pada filter ini</p></td></tr>
        @endforelse
    </tbody></table></div>
    @if($products->hasPages())<div class="border-t border-slate-100 px-4 py-4">{{ $products->links() }}</div>@endif
</section>

@endsection
