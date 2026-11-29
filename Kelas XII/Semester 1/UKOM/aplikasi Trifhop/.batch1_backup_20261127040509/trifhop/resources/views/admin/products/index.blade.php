@extends('layouts.admin')

@section('title', 'Inventory Management')

@section('content')
<div class="mb-8 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
    <div><h1 class="text-3xl font-bold tracking-tight text-slate-900">Inventory Management</h1><p class="mt-2 text-sm text-slate-500">Monitor stock, prices, categories, and product availability.</p></div>
    <a href="{{ route('admin.products.create') }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800"><span class="material-symbols-outlined text-lg">add</span> Add New Product</a>
</div>

<form method="GET" action="{{ route('admin.products.index') }}" class="mb-4 flex flex-col gap-3 rounded-xl border border-slate-200 bg-white p-4 md:flex-row md:items-center">
    <input type="hidden" name="stock" value="{{ $stockFilter }}">
    <input id="product-search" type="search" name="search" value="{{ $search }}" placeholder="Search name, category, or brand" class="h-10 min-w-0 flex-1 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
    <select name="sort" class="h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"><option value="created_at" @selected($sort === 'created_at')>Newest</option><option value="name" @selected($sort === 'name')>Name</option><option value="price" @selected($sort === 'price')>Price</option><option value="stock" @selected($sort === 'stock')>Stock</option></select>
    <select name="direction" class="h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"><option value="desc" @selected($direction === 'desc')>Descending</option><option value="asc" @selected($direction === 'asc')>Ascending</option></select>
    <button type="submit" class="h-10 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800">Apply</button>
    <a href="{{ route('admin.products.index') }}" class="flex h-10 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">Reset</a>
</form>

<div class="mb-6 flex gap-2 overflow-x-auto pb-1">
    @foreach([
        ['stock'=>'all','label'=>'All Products','count'=>$totalProducts],
        ['stock'=>'in_stock','label'=>'In Stock','count'=>$inStock],
        ['stock'=>'low_stock','label'=>'Low Stock','count'=>$lowStock],
        ['stock'=>'out_of_stock','label'=>'Out of Stock','count'=>$outOfStock],
    ] as $tab)
        <a href="{{ route('admin.products.index', array_merge(request()->query(), ['stock'=>$tab['stock'],'page'=>1])) }}"
           class="{{ $stockFilter === $tab['stock'] ? 'border-slate-900 bg-slate-900 text-white' : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50' }} flex h-9 shrink-0 items-center gap-2 rounded-lg border px-4 text-sm font-semibold">
            {{ $tab['label'] }} <span class="{{ $stockFilter === $tab['stock'] ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600' }} rounded px-1.5 py-0.5 text-xs">{{ $tab['count'] }}</span>
        </a>
    @endforeach
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="overflow-x-auto"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Product</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">SKU</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Category</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Price</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Stock Status</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Actions</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
        @forelse($products as $product)
        <tr class="bg-white hover:bg-slate-50">
            <td class="px-6 py-4"><div class="flex min-w-[260px] items-center gap-3"><div class="h-14 w-14 shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-slate-50">@if($product->image_url)<img src="{{ filter_var($product->image_url,FILTER_VALIDATE_URL)?$product->image_url:asset($product->image_url) }}" alt="{{ $product->name }}" class="h-full w-full object-cover">@else<span class="material-symbols-outlined flex h-full items-center justify-center text-slate-400">image</span>@endif</div><div><p class="truncate text-sm font-bold text-slate-900">{{ $product->name }}</p><p class="mt-1 max-w-xs truncate text-xs text-slate-500">{{ $product->description }}</p></div></div></td>
            <td class="px-6 py-4 text-sm text-slate-600">SKU-{{ str_pad($product->id,4,'0',STR_PAD_LEFT) }}</td>
            <td class="px-6 py-4"><span class="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">{{ $product->category->name ?? 'Uncategorized' }}</span></td>
            <td class="px-6 py-4 text-sm font-bold text-slate-900">Rp {{ number_format($product->price,0,',','.') }}</td>
            <td class="px-6 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $product->stock>5?'bg-emerald-50 text-emerald-700':($product->stock>0?'bg-amber-50 text-amber-700':'bg-rose-50 text-rose-700') }}">{{ $product->stock>5?'In Stock':($product->stock>0?'Low Stock':'Out of Stock') }} · {{ $product->stock }}</span></td>
            <td class="px-6 py-4 text-right"><div class="flex justify-end gap-2"><a href="{{ route('admin.products.edit',$product) }}" class="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100 hover:text-indigo-700"><span class="material-symbols-outlined text-lg">edit</span></a><form action="{{ route('admin.products.destroy',$product) }}" method="POST" onsubmit="return confirm('Delete this product?')">@csrf @method('DELETE')<button type="submit" class="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:border-rose-200 hover:bg-rose-50 hover:text-rose-700"><span class="material-symbols-outlined text-lg">delete</span></button></form></div></td>
        </tr>
        @empty
        <tr><td colspan="6" class="px-6 py-12 text-center"><p class="text-sm font-semibold text-slate-700">No products found</p></td></tr>
        @endforelse
    </tbody></table></div>
    @if($products->hasPages())<div class="border-t border-slate-100 px-6 py-4">{{ $products->links() }}</div>@endif
</section>

<div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
    @foreach([['Total Products',$totalProducts,'indigo'],['In Stock',$inStock,'emerald'],['Low Stock Alert',$lowStock,'amber'],['Out of Stock',$outOfStock,'rose']] as $stat)
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p><h3 class="mt-1 text-2xl font-bold text-slate-900">{{ number_format($stat[1]) }}</h3></div>
    @endforeach
</div>
@endsection
