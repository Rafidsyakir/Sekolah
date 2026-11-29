@extends('layouts.admin')

@section('title', 'Pengaturan')

@section('content')
@php($logoExists = $logoPath && \Illuminate\Support\Facades\Storage::disk('public')->exists($logoPath))
<div class="space-y-6">
    <div>
        <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Konfigurasi toko</p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Pengaturan</h1>
        <p class="mt-2 text-sm text-slate-500">Kelola identitas dan informasi yang ditampilkan di ekosistem Trifhop.</p>
    </div>

    @if ($errors->any())
        <div class="flex items-start gap-3 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800"><span class="material-symbols-outlined text-lg">error</span><div><p class="font-bold">Periksa kembali data Anda</p><ul class="mt-1 list-disc pl-5 text-xs">@foreach ($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul></div></div>
    @endif

    <div class="grid gap-6 lg:grid-cols-[minmax(0,1.45fr)_minmax(280px,.55fr)]">
        <form action="{{ route('admin.settings.update') }}" method="POST" enctype="multipart/form-data" class="rounded-xl border border-slate-200/80 bg-white shadow-sm">
            @csrf
            <div class="border-b border-slate-100 px-6 py-5"><h2 class="text-sm font-bold text-slate-900">Identitas aplikasi</h2><p class="mt-1 text-xs text-slate-500">Informasi dasar untuk branding aplikasi.</p></div>
            <div class="space-y-6 p-6">
                <div><label for="app_name" class="mb-2 block text-sm font-semibold text-slate-700">Nama aplikasi</label><input id="app_name" type="text" name="app_name" value="{{ old('app_name', $appName) }}" required class="h-11 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-sm focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10"><p class="mt-2 text-xs text-slate-500">Nama ini digunakan pada halaman admin dan aplikasi.</p></div>
                <div><label for="app_description" class="mb-2 block text-sm font-semibold text-slate-700">Deskripsi aplikasi</label><textarea id="app_description" name="app_description" rows="4" class="w-full resize-none rounded-lg border border-slate-200 bg-slate-50 px-3 py-3 text-sm focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10" placeholder="Masukkan deskripsi singkat aplikasi">{{ old('app_description', $appDescription) }}</textarea><p class="mt-2 text-xs text-slate-500">Deskripsi singkat yang menjelaskan marketplace Anda.</p></div>
                <div class="border-t border-slate-100 pt-6">
                    <div class="mb-3"><h3 class="text-sm font-bold text-slate-900">Logo aplikasi</h3><p class="mt-1 text-xs text-slate-500">Gunakan PNG atau JPG dengan ukuran maksimal 5 MB.</p></div>
                    <div class="flex flex-col gap-4 sm:flex-row sm:items-center">
                        <div class="flex h-28 w-28 items-center justify-center rounded-xl border border-slate-200 bg-slate-50 p-3">
                            @if($logoExists)<img src="{{ asset('storage/' . $logoPath) }}" alt="Logo aplikasi saat ini" class="max-h-full max-w-full object-contain">@else<span class="material-symbols-outlined text-4xl text-slate-300">image</span>@endif
                        </div>
                        <div class="flex-1"><label for="logoInput" class="mb-2 block text-xs font-semibold text-slate-600">Unggah logo baru</label>
                            <div class="relative rounded-lg focus-within:ring-4 focus-within:ring-indigo-600/10">
                                <input id="logoInput" type="file" name="app_logo" accept="image/*" aria-describedby="logoFileName" class="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0">
                                <span class="flex h-11 w-full items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-3 text-xs font-bold text-slate-700"><span class="material-symbols-outlined text-base" aria-hidden="true">upload</span> Pilih Logo</span>
                            </div>
                            <p id="logoFileName" class="mt-2 truncate text-xs text-slate-500">Belum ada file dipilih.</p>
                            <div id="logoPreview" class="mt-3 hidden"><p class="mb-1 text-xs font-semibold text-slate-500">Pratinjau</p><img id="previewImage" src="" alt="Pratinjau logo" class="h-16 w-16 rounded-lg border border-slate-200 object-contain"></div>
                        </div>
                    </div>
                    @if($logoPath)
                        <div class="mt-4"><button type="button" onclick="if (confirm('Yakin ingin menghapus logo?')) document.getElementById('delete-logo-form').submit();" class="inline-flex min-h-11 items-center gap-2 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-100"><span class="material-symbols-outlined text-base">delete</span> Hapus logo</button></div>
                    @endif
                </div>
            </div>
            <div class="flex justify-end gap-3 border-t border-slate-100 px-6 py-4"><a href="{{ route('admin.dashboard') }}" class="inline-flex min-h-11 items-center rounded-lg border border-slate-200 px-4 py-2.5 text-xs font-semibold text-slate-600 hover:bg-slate-50">Batal</a><button type="submit" class="inline-flex min-h-11 items-center gap-2 rounded-lg bg-indigo-700 px-5 py-2.5 text-xs font-bold text-white shadow-sm hover:bg-indigo-800"><span class="material-symbols-outlined text-base">save</span> Simpan perubahan</button></div>
        </form>
        @if($logoPath)
            <form id="delete-logo-form" action="{{ route('admin.settings.delete-logo') }}" method="POST" class="hidden">@csrf @method('DELETE')</form>
        @endif

        <aside class="space-y-4">
            <div class="rounded-xl border border-indigo-100 bg-indigo-50/70 p-5"><div class="flex items-center gap-2 text-indigo-800"><span class="material-symbols-outlined">lightbulb</span><h2 class="text-sm font-bold">Saran</h2></div><ul class="mt-4 space-y-3 text-xs leading-relaxed text-slate-600"><li class="flex gap-2"><span class="font-bold text-indigo-600">•</span><span>Gunakan logo dengan latar transparan untuk hasil terbaik.</span></li><li class="flex gap-2"><span class="font-bold text-indigo-600">•</span><span>Ukuran ideal logo adalah 512x512 piksel atau lebih.</span></li><li class="flex gap-2"><span class="font-bold text-indigo-600">•</span><span>Perubahan diterapkan setelah konfigurasi berhasil disimpan.</span></li></ul></div>
            <div class="rounded-xl border border-slate-200/80 bg-white p-5 shadow-sm"><div class="flex items-center gap-2 text-slate-800"><span class="material-symbols-outlined text-indigo-600">info</span><h2 class="text-sm font-bold">Status konfigurasi</h2></div><div class="mt-4 flex items-center gap-2 text-xs font-semibold text-emerald-700"><span class="h-2 w-2 rounded-full bg-emerald-500"></span> Konfigurasi sistem aktif</div><p class="mt-2 text-xs leading-relaxed text-slate-500">Identitas aplikasi akan digunakan oleh halaman admin dan fitur yang terhubung dengan backend.</p></div>
        </aside>
    </div>
</div>
<script>
    document.getElementById('logoInput')?.addEventListener('change', function (event) {
        const file = event.target.files[0];
        if (!file) return;
        const fileName = document.getElementById('logoFileName');
        if (fileName) fileName.textContent = file.name;
        const reader = new FileReader();
        reader.onload = function (loadEvent) {
            document.getElementById('previewImage').src = loadEvent.target.result;
            document.getElementById('logoPreview').classList.remove('hidden');
        };
        reader.readAsDataURL(file);
    });
</script>
@endsection
