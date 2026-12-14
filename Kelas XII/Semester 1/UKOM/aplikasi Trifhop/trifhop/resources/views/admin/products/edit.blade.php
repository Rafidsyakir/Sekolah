@extends('layouts.admin')

@section('title', 'Ubah Produk Jual')

@section('content')
<div class="mx-auto max-w-5xl space-y-6">
    <div>
        <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Inventaris</p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Ubah Produk Jual</h1>
        <p class="mt-2 text-sm text-slate-500">Perbarui informasi, stok, status, dan foto produk jual langsung.</p>
    </div>

    @if($errors->any())
        <div class="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
            <p class="font-bold">Periksa kembali data produk</p>
            <ul class="mt-2 list-disc pl-5">@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
        </div>
    @endif

    <form action="{{ route('admin.products.update', $product->id) }}" method="POST" enctype="multipart/form-data"
          class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        @csrf
        @method('PUT')
        <div class="border-b border-slate-100 px-6 py-5">
            <h2 class="text-base font-bold text-slate-900">Informasi Produk</h2>
            <p class="mt-1 text-xs text-slate-500">Perubahan akan langsung tersimpan ke data inventory.</p>
        </div>

        <div class="grid gap-6 p-6 lg:grid-cols-[minmax(0,1fr)_280px]">
            <div class="space-y-5">
                <div>
                    <label for="name" class="mb-2 block text-sm font-semibold text-slate-700">Nama Produk <span class="text-rose-600">*</span></label>
                    <input id="name" type="text" name="name" required value="{{ old('name', $product->name) }}"
                           class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                    @error('name')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                </div>

                <div>
                    <label for="description" class="mb-2 block text-sm font-semibold text-slate-700">Deskripsi <span class="text-rose-600">*</span></label>
                    <textarea id="description" name="description" required rows="5"
                              class="w-full resize-none rounded-lg border border-slate-300 bg-white px-3 py-3 text-sm text-slate-900 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">{{ old('description', $product->description) }}</textarea>
                    @error('description')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                </div>

                <div class="grid gap-5 sm:grid-cols-2">
                    <div>
                        <label for="category_id" class="mb-2 block text-sm font-semibold text-slate-700">Kategori <span class="text-rose-600">*</span></label>
                        <select id="category_id" name="category_id" required
                                class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                            @foreach($categories as $category)
                                <option value="{{ $category->id }}" @selected(old('category_id', $product->category_id) == $category->id)>{{ $category->name }}</option>
                            @endforeach
                        </select>
                    </div>
                    <div>
                        <label for="price" class="mb-2 block text-sm font-semibold text-slate-700">Harga (Rp) <span class="text-rose-600">*</span></label>
                        <input id="price" type="number" name="price" required min="0" step="1" value="{{ old('price', $product->price) }}"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                </div>

                <div class="grid gap-5 sm:grid-cols-2">
                    <div>
                        <label for="stock" class="mb-2 block text-sm font-semibold text-slate-700">Stok <span class="text-rose-600">*</span></label>
                        <input id="stock" type="number" name="stock" required min="0" value="{{ old('stock', $product->stock) }}"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="status" class="mb-2 block text-sm font-semibold text-slate-700">Status</label>
                        <select id="status" name="status"
                                class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                            <option value="available" @selected(old('status', $product->status) === 'available')>Tersedia</option>
                            <option value="sold_out" @selected(old('status', $product->status) === 'sold_out')>Habis</option>
                            <option value="discontinued" @selected(old('status', $product->status) === 'discontinued')>Tidak dijual</option>
                        </select>
                    </div>
                </div>

                <div class="grid gap-5 sm:grid-cols-2">
                    <div>
                        <label for="condition" class="mb-2 block text-sm font-semibold text-slate-700">Kondisi</label>
                        <input id="condition" type="text" name="condition" value="{{ old('condition', $product->condition) }}" placeholder="Baru / Seperti Baru / Bekas"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="brand" class="mb-2 block text-sm font-semibold text-slate-700">Merek / Model</label>
                        <input id="brand" type="text" name="brand" value="{{ old('brand', $product->brand) }}" placeholder="Contoh: Uniqlo, Samsung, atau merek lokal"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="size" class="mb-2 block text-sm font-semibold text-slate-700">Ukuran / Dimensi</label>
                        <input id="size" type="text" name="size" list="sizeOptions" value="{{ old('size', $product->size) }}" placeholder="M, 42, 128 GB, 30x40 cm"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                        <datalist id="sizeOptions">
                            <option value="S"></option><option value="M"></option><option value="L"></option><option value="XL"></option><option value="XXL"></option><option value="All Size"></option>
                            <option value="36"></option><option value="38"></option><option value="40"></option><option value="42"></option><option value="44"></option>
                            <option value="64 GB"></option><option value="128 GB"></option><option value="256 GB"></option><option value="512 GB"></option>
                            <option value="14 inci"></option><option value="15 inci"></option><option value="A4"></option><option value="A5"></option>
                            <option value="Kecil"></option><option value="Sedang"></option><option value="Besar"></option>
                        </datalist>
                        <p class="mt-1.5 text-xs leading-relaxed text-slate-500">Bebas untuk semua kategori. Boleh dikosongkan jika barang tidak punya ukuran.</p>
                    </div>
                    <div>
                        <label for="color" class="mb-2 block text-sm font-semibold text-slate-700">Warna</label>
                        <input id="color" type="text" name="color" value="{{ old('color', $product->color) }}" placeholder="Contoh: Hitam, Biru, atau warna lain"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                </div>
            </div>

            <aside>
                <label class="mb-2 block text-sm font-semibold text-slate-700">Foto Saat Ini / Foto Baru</label>
                <div class="rounded-xl border border-slate-200 bg-slate-50 p-3">
                    @php
                        $currentImageUrl = $product->image_url
                            ? (filter_var($product->image_url, FILTER_VALIDATE_URL) ? $product->image_url : asset($product->image_url))
                            : null;
                    @endphp
                    @if($currentImageUrl)
                        <img id="previewImage" src="{{ $currentImageUrl }}" alt="{{ $product->name }}"
                             class="aspect-square w-full rounded-lg border border-slate-200 object-cover">
                    @else
                        <div id="previewImage" class="flex aspect-square w-full items-center justify-center rounded-lg border border-dashed border-slate-300 text-slate-400">
                            <span class="material-symbols-outlined text-5xl">image</span>
                        </div>
                    @endif
                </div>
                <label for="imageInput" class="mt-3 mb-2 block text-xs font-semibold text-slate-600">Perbarui foto <span class="font-normal text-slate-500">(opsional)</span></label>
                <div class="relative rounded-lg focus-within:ring-4 focus-within:ring-indigo-600/10">
                    <input id="imageInput" type="file" name="image" accept="image/*" aria-describedby="imageFileName"
                           class="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0">
                    <span class="flex h-11 w-full items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-xs font-bold text-slate-700">
                        <span class="material-symbols-outlined text-base" aria-hidden="true">upload</span> Pilih Foto Baru
                    </span>
                </div>
                <p id="imageFileName" class="mt-2 truncate text-xs text-slate-500">Belum ada file dipilih.</p>
                @error('image')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
            </aside>
        </div>

        <div class="flex items-center justify-between border-t border-slate-100 px-6 py-4">
            <a href="{{ route('admin.products.index') }}" class="inline-flex h-11 items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
                <span class="material-symbols-outlined text-lg">arrow_back</span> Kembali
            </a>
            <button type="submit" class="inline-flex h-11 items-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800">
                <span class="material-symbols-outlined text-lg">save</span> <span class="sm:hidden">Simpan</span><span class="hidden sm:inline">Simpan Perubahan</span>
            </button>
        </div>
    </form>
</div>
@endsection

@push('scripts')
<script>
document.getElementById('imageInput')?.addEventListener('change', function (event) {
    const file = event.target.files[0];
    if (!file) return;
    const fileName = document.getElementById('imageFileName');
    if (fileName) fileName.textContent = file.name;
    const reader = new FileReader();
    reader.onload = function (loadEvent) {
        const preview = document.getElementById('previewImage');
        if (preview) {
            preview.tagName === 'IMG'
                ? preview.src = loadEvent.target.result
                : preview.outerHTML = '<img id="previewImage" src="' + loadEvent.target.result + '" alt="Pratinjau" class="aspect-square w-full rounded-lg border border-slate-200 object-cover">';
        }
    };
    reader.readAsDataURL(file);
});
</script>
@endpush
