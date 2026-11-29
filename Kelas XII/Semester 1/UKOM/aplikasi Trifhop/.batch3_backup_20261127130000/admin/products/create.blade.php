@extends('layouts.admin')

@section('title', 'Add Product')

@section('content')
<div class="mx-auto max-w-5xl space-y-6">
    <div>
        <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Inventory</p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Add New Product</h1>
        <p class="mt-2 text-sm text-slate-500">Tambahkan barang baru ke katalog marketplace.</p>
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
            <h2 class="text-base font-bold text-slate-900">Product Information</h2>
            <p class="mt-1 text-xs text-slate-500">Lengkapi informasi inti, stok, dan foto produk.</p>
        </div>

        <div class="grid gap-6 p-6 lg:grid-cols-[minmax(0,1fr)_280px]">
            <div class="space-y-5">
                <div>
                    <label for="name" class="mb-2 block text-sm font-semibold text-slate-700">Product Name <span class="text-rose-600">*</span></label>
                    <input id="name" type="text" name="name" required value="{{ old('name') }}" placeholder="e.g. Vintage Denim Jacket"
                           class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                    @error('name')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                </div>

                <div>
                    <label for="description" class="mb-2 block text-sm font-semibold text-slate-700">Description <span class="text-rose-600">*</span></label>
                    <textarea id="description" name="description" required rows="5" placeholder="Describe the product..."
                              class="w-full resize-none rounded-lg border border-slate-300 bg-white px-3 py-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">{{ old('description') }}</textarea>
                    @error('description')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                </div>

                <div class="grid gap-5 sm:grid-cols-2">
                    <div>
                        <label for="category_id" class="mb-2 block text-sm font-semibold text-slate-700">Category <span class="text-rose-600">*</span></label>
                        <select id="category_id" name="category_id" required
                                class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                            <option value="">Select Category</option>
                            @foreach($categories as $category)
                                <option value="{{ $category->id }}" @selected(old('category_id') == $category->id)>{{ $category->name }}</option>
                            @endforeach
                        </select>
                        @error('category_id')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                    </div>
                    <div>
                        <label for="price" class="mb-2 block text-sm font-semibold text-slate-700">Price (Rp) <span class="text-rose-600">*</span></label>
                        <input id="price" type="number" name="price" required min="0" step="1" value="{{ old('price') }}" placeholder="150000"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
                        @error('price')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                    </div>
                </div>

                <div class="grid gap-5 sm:grid-cols-3">
                    <div>
                        <label for="stock" class="mb-2 block text-sm font-semibold text-slate-700">Stock <span class="text-rose-600">*</span></label>
                        <input id="stock" type="number" name="stock" required min="0" value="{{ old('stock', 1) }}"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="condition" class="mb-2 block text-sm font-semibold text-slate-700">Condition</label>
                        <input id="condition" type="text" name="condition" value="{{ old('condition', 'Like New') }}" placeholder="Like New"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                    <div>
                        <label for="size" class="mb-2 block text-sm font-semibold text-slate-700">Size</label>
                        <input id="size" type="text" name="size" value="{{ old('size') }}" placeholder="M / L / XL"
                               class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900">
                    </div>
                </div>
            </div>

            <aside>
                <label for="imageInput" class="mb-2 block text-sm font-semibold text-slate-700">Product Image <span class="text-rose-600">*</span></label>
                <div class="rounded-xl border border-dashed border-slate-300 bg-slate-50 p-3">
                    <div id="imagePreview" class="hidden">
                        <img id="previewImage" src="" alt="Preview" class="aspect-square w-full rounded-lg border border-slate-200 object-cover">
                    </div>
                    <div id="imagePlaceholder" class="flex aspect-square w-full flex-col items-center justify-center text-slate-400">
                        <span class="material-symbols-outlined text-5xl">add_photo_alternate</span>
                        <p class="mt-2 text-xs font-medium">Pilih foto produk</p>
                    </div>
                </div>
                <input id="imageInput" type="file" name="image" accept="image/*" required
                       class="mt-3 block w-full rounded-lg border border-slate-300 bg-white text-xs text-slate-600 file:mr-3 file:border-0 file:bg-indigo-50 file:px-3 file:py-2 file:text-xs file:font-bold file:text-indigo-700">
                @error('image')<p class="mt-1 text-xs font-medium text-rose-700">{{ $message }}</p>@enderror
                <p class="mt-2 text-xs leading-relaxed text-slate-500">JPG, PNG, atau WebP. Maksimal 2 MB.</p>
            </aside>
        </div>

        <div class="flex items-center justify-between border-t border-slate-100 px-6 py-4">
            <a href="{{ route('admin.products.index') }}" class="inline-flex h-10 items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
                <span class="material-symbols-outlined text-lg">arrow_back</span> Back
            </a>
            <button type="submit" class="inline-flex h-10 items-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800">
                <span class="material-symbols-outlined text-lg">add_circle</span> Create Product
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
