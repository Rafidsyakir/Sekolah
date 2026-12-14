@extends('layouts.admin')

@section('title','Kategori produk')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Taksonomi katalog</p><h1 class="text-3xl font-bold tracking-tight text-slate-900">Kategori produk</h1><p class="mt-2 text-sm text-slate-500">Kelola dan rapikan hierarki produk toko.</p><p class="mt-1 text-xs text-slate-400">Kategori yang masih memiliki produk tidak dapat dihapus.</p></div>
    <div class="flex flex-wrap gap-3">
        <button type="button" onclick="window.print()" title="Cetak daftar kategori" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-5 text-sm font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-lg" aria-hidden="true">print</span> Cetak</button>
        <a href="{{ route('admin.categories.create') }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white hover:bg-slate-800"><span class="material-symbols-outlined text-lg" aria-hidden="true">add</span> Tambah kategori</a>
    </div>
</div>

@if($categories->isEmpty())
<section class="rounded-xl border border-slate-200 bg-white p-12 text-center shadow-sm">
    <span class="material-symbols-outlined text-5xl text-slate-300" aria-hidden="true">category</span>
    <h2 class="mt-3 text-xl font-bold text-slate-900">Belum ada kategori</h2>
    <p class="mt-2 text-sm text-slate-500">Mulai kelola produk dengan membuat kategori pertama.</p>
    <a href="{{ route('admin.categories.create') }}" class="mt-6 inline-flex h-11 items-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white"><span class="material-symbols-outlined text-lg" aria-hidden="true">add</span>Tambah kategori pertama</a>
</section>
@else
<div class="grid gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
    @foreach($categories as $category)
    <article class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-indigo-200 hover:shadow-md">
        <div class="mb-5 flex items-start justify-between gap-3">
            <div class="category-icon flex h-12 w-12 items-center justify-center rounded-lg bg-indigo-50 text-indigo-700">
                @if($category->icon_url)<img src="{{ $category->icon_url }}" alt="{{ $category->name }}" class="h-8 w-8 object-contain">@else<span class="material-symbols-outlined" aria-hidden="true">category</span>@endif
            </div>
            <div class="flex gap-1">
                <a href="{{ route('admin.categories.edit',$category) }}" title="Ubah kategori" aria-label="Ubah kategori {{ $category->name }}" class="flex h-11 w-11 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100 hover:text-indigo-700"><span class="material-symbols-outlined text-lg" aria-hidden="true">edit</span></a>
                @if($category->products_count === 0)
                    <form action="{{ route('admin.categories.destroy',$category) }}" method="POST" onsubmit="return confirm('Hapus kategori ini? Tindakan ini tidak dapat dibatalkan.')">@csrf @method('DELETE')<button type="submit" title="Hapus kategori" aria-label="Hapus kategori {{ $category->name }}" class="flex h-11 w-11 items-center justify-center rounded-lg text-slate-500 hover:bg-rose-50 hover:text-rose-700"><span class="material-symbols-outlined text-lg" aria-hidden="true">delete</span></button></form>
                @else
                    <button type="button" disabled title="Tidak bisa dihapus karena masih memiliki {{ $category->products_count }} produk" aria-label="Kategori {{ $category->name }} tidak bisa dihapus karena masih memiliki produk" class="flex h-11 w-11 cursor-not-allowed items-center justify-center rounded-lg text-slate-300" style="opacity:.4"><span class="material-symbols-outlined text-lg" aria-hidden="true">delete</span></button>
                @endif
            </div>
        </div>
        <h2 class="text-base font-bold text-slate-900">{{ $category->name }}</h2>
        <div class="mt-2 flex items-center gap-2">
            <span class="rounded-full bg-indigo-50 px-2.5 py-1 text-xs font-bold text-indigo-700">{{ $category->products_count }} produk</span>
            <span class="text-[10px] font-medium text-slate-500">ID: {{ $category->id }}</span>
        </div>
        @if($category->description)<p class="mt-3 text-xs leading-relaxed text-slate-500">{{ Str::limit($category->description,80) }}</p>@endif
        <div class="mt-5 flex flex-wrap gap-2 border-t border-slate-100 pt-4">
            <a href="{{ route('admin.products.index',['category'=>$category->id]) }}" class="flex min-h-11 flex-1 items-center justify-center rounded-lg border border-slate-200 bg-white px-3 text-center text-xs font-semibold text-slate-700 hover:bg-slate-50">Lihat produk</a>
            <a href="{{ route('admin.categories.edit',$category) }}" class="flex min-h-11 items-center justify-center rounded-lg bg-indigo-50 px-4 text-center text-xs font-semibold text-indigo-700 hover:bg-indigo-100">Ubah</a>
        </div>
    </article>
    @endforeach
</div>

<div class="mt-8 grid gap-4 sm:grid-cols-3">
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><h2 class="text-xs font-semibold text-slate-500">Total kategori</h2><p class="mt-1 text-2xl font-bold text-slate-900">{{ $categories->count() }}</p></div>
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><h2 class="text-xs font-semibold text-slate-500">Total produk</h2><p class="mt-1 text-2xl font-bold text-slate-900">{{ $categories->sum('products_count') }}</p></div>
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><h2 class="text-xs font-semibold text-slate-500">Rata-rata produk/kategori</h2><p class="mt-1 text-2xl font-bold text-slate-900">{{ $categories->count()>0?number_format($categories->sum('products_count')/$categories->count(),1):0 }}</p></div>
</div>
@endif
@endsection
