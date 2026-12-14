@extends('layouts.admin')

@section('title', 'Tambah Produk Jual')

@section('content')
<div class="mx-auto max-w-5xl space-y-6">
    <div>
        <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Inventaris</p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Tambah Produk Jual</h1>
        <p class="mt-2 text-sm text-slate-500">Tambahkan barang baru untuk dijual langsung ke katalog. Pengajuan lelang dikelola melalui menu Perlelangan.</p>
    </div>

    @if($errors->any())
        <div class="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
            <p class="font-bold">Periksa kembali data produk</p>
            <ul class="mt-2 list-disc pl-5">
                @foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach
            </ul>
        </div>
    @endif

    <form action="{{ route('admin.products.store') }}" method="POST" enctype="multipart/form-data"
          class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        @csrf
        <div class="border-b border-slate-100 px-6 py-5">
            <h2 class="text-base font-bold text-slate-900">Informasi Produk</h2>
            <p class="mt-1 text-xs text-slate-500">Lengkapi informasi inti, stok, dan foto produk.</p>
        </div>

        <div class="grid gap-6 p-6 lg:grid-cols-[minmax(0,1fr)_280px]">
            <div class="space-y-5">
                <div>
                    <label for="name" class="mb-2 block text-sm font-semibold text-slate-700">Nama Produk <span class="text-rose-600">*</span></label>
                    <input id="name" type="text" name="name" required value="{{ old('name') }}" placeholder="Contoh: Jaket Denim Vintage"
                           class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                    @error('name')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                </div>

                <div>
                    <label for="description" class="mb-2 block text-sm font-semibold text-slate-700">Deskripsi <span class="text-rose-600">*</span></label>
                    <textarea id="description" name="description" required rows="5" placeholder="Jelaskan kondisi dan detail produk..."
                              class="w-full resize-none rounded-lg border border-slate-300 bg-white px-3 py-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">{{ old('description') }}</textarea>
                    @error('description')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                </div>

                <div class="grid gap-5 sm:grid-cols-2">
                    <div>
                        <label for="category_id" class="mb-2 block text-sm font-semibold text-slate-700">Kategori <span class="text-rose-600">*</span></label>
                        <select id="category_id" name="category_id" required
                                class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                            <option value="">Pilih Kategori</option>
                            @foreach($categories as $category)
                                <option value="{{ $category->id }}" @selected(old('category_id') == $category->id)>{{ $category->name }}</option>
                            @endforeach
                        </select>
                        @error('category_id')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                    </div>
                    <div>
                        <label for="price" class="mb-2 block text-sm font-semibold text-slate-700">Harga (Rp) <span class="text-rose-600">*</span></label>
                        <input id="price" type="number" name="price" required min="0" step="1" value="{{ old('price') }}" placeholder="150000"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                        @error('price')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                    </div>
                </div>

                <div class="grid gap-5 sm:grid-cols-3">
                    <div>
                        <label for="stock" class="mb-2 block text-sm font-semibold text-slate-700">Stok <span class="text-rose-600">*</span></label>
                        <input id="stock" type="number" name="stock" required min="0" value="{{ old('stock', 1) }}"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="condition" class="mb-2 block text-sm font-semibold text-slate-700">Kondisi</label>
                        <input id="condition" type="text" name="condition" value="{{ old('condition', 'Seperti Baru') }}" placeholder="Baru / Seperti Baru / Bekas"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="size" class="mb-2 block text-sm font-semibold text-slate-700">Ukuran / Dimensi</label>
                        <input id="size" type="text" name="size" list="sizeOptions" value="{{ old('size') }}" placeholder="M, 42, 128 GB, 30x40 cm"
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
                </div>

                <div class="grid gap-5 sm:grid-cols-2">
                    <div>
                        <label for="brand" class="mb-2 block text-sm font-semibold text-slate-700">Merek / Model</label>
                        <input id="brand" type="text" name="brand" value="{{ old('brand') }}" placeholder="Contoh: Uniqlo, Samsung, atau merek lokal"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                        @error('brand')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                    </div>
                    <div>
                        <label for="color" class="mb-2 block text-sm font-semibold text-slate-700">Warna</label>
                        <input id="color" type="text" name="color" value="{{ old('color') }}" placeholder="Contoh: Hitam, Biru, atau warna lain"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                        @error('color')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                    </div>
                </div>
            </div>

            <aside>
                <label for="imageInput" class="mb-2 block text-sm font-semibold text-slate-700">Foto Produk <span class="text-rose-600">*</span></label>
                <div class="rounded-xl border border-dashed border-slate-300 bg-slate-50 p-3">
                    <div id="imagePreview" class="hidden">
                        <img id="previewImage" src="" alt="Pratinjau" class="aspect-square w-full rounded-lg border border-slate-200 object-cover">
                    </div>
                    <div id="imagePlaceholder" class="flex aspect-square w-full flex-col items-center justify-center text-slate-400">
                        <span class="material-symbols-outlined text-5xl">add_photo_alternate</span>
                        <p class="mt-2 text-xs font-medium">Pilih foto produk</p>
                    </div>
                </div>
                <div class="relative mt-3 rounded-lg focus-within:ring-4 focus-within:ring-indigo-600/10">
                    <input id="imageInput" type="file" name="image" accept="image/*" required aria-describedby="imageFileName imageHelp"
                           class="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0">
                    <span class="flex h-11 w-full items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-xs font-bold text-slate-700">
                        <span class="material-symbols-outlined text-base" aria-hidden="true">upload</span> Pilih Foto
                    </span>
                </div>
                <p id="imageFileName" class="mt-2 truncate text-xs text-slate-500">Belum ada file dipilih.</p>
                @error('image')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                <p id="imageHelp" class="mt-2 text-xs leading-relaxed text-slate-500">JPG, PNG, atau WebP. Maksimal 2 MB.</p>
            </aside>
        </div>

        <div class="flex items-center justify-between border-t border-slate-100 px-6 py-4">
            <a href="{{ route('admin.products.index') }}" class="inline-flex h-11 items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
                <span class="material-symbols-outlined text-lg">arrow_back</span> Kembali
            </a>
            <button type="submit" class="inline-flex h-11 items-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800">
                <span class="material-symbols-outlined text-lg">add_circle</span> Simpan Produk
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
        document.getElementById('previewImage').src = loadEvent.target.result;
        document.getElementById('imagePreview').classList.remove('hidden');
        document.getElementById('imagePlaceholder').classList.add('hidden');
    };
    reader.readAsDataURL(file);
});
</script>
@endpush
