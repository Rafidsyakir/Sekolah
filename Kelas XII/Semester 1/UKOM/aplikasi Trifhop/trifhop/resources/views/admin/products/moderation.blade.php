@extends('layouts.admin')

@section('title', 'Moderasi produk')

@section('content')
<div class="space-y-6">
    <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Konsinyasi penjual</p>
            <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900">Moderasi produk</h1>
            <p class="mt-2 text-sm text-slate-500">Tinjau pengajuan barang konsinyasi sebelum tampil di katalog aplikasi.</p>
        </div>
        <form method="GET" action="{{ route('admin.product-moderation.index') }}" role="search" class="flex w-full max-w-md items-center gap-2">
            <input type="hidden" name="status" value="{{ $status }}">
            <div class="relative min-w-0 flex-1">
                <label for="moderation-search" class="sr-only">Cari produk atau penjual</label>
                <span class="material-symbols-outlined pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400" aria-hidden="true">search</span>
                <input id="moderation-search" name="search" value="{{ $search }}" placeholder="Cari produk atau penjual"
                       class="h-11 w-full rounded-lg border border-slate-200 bg-white pl-10 pr-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-600 focus:ring-4 focus:ring-indigo-600/10">
            </div>
            <button type="submit" class="h-11 shrink-0 rounded-lg bg-indigo-700 px-4 text-sm font-bold text-white transition hover:bg-indigo-800">Cari</button>
        </form>
    </div>

    <div class="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4">
        @foreach([
            ['label' => 'Menunggu tinjauan', 'value' => $stats['pending_review'], 'icon' => 'pending_actions', 'classes' => 'bg-amber-50 text-amber-700', 'hint' => 'Perlu ditinjau', 'hintTone' => 'bg-amber-50 text-amber-700'],
            ['label' => 'Disetujui', 'value' => $stats['approved'], 'icon' => 'verified', 'classes' => 'bg-emerald-50 text-emerald-700', 'hint' => 'Tampil di katalog', 'hintTone' => 'bg-emerald-50 text-emerald-700'],
            ['label' => 'Ditolak', 'value' => $stats['rejected'], 'icon' => 'block', 'classes' => 'bg-rose-50 text-rose-700', 'hint' => 'Tidak tampil', 'hintTone' => 'bg-rose-50 text-rose-700'],
            ['label' => 'Semua produk', 'value' => $stats['all'], 'icon' => 'inventory_2', 'classes' => 'bg-indigo-50 text-indigo-700', 'hint' => 'Total', 'hintTone' => 'bg-slate-100 text-slate-600'],
        ] as $card)
            <div class="rounded-xl border border-slate-200/80 bg-white p-4 shadow-sm sm:p-5">
                <div class="flex items-start justify-between gap-3">
                    <span class="flex h-10 w-10 items-center justify-center rounded-lg {{ $card['classes'] }}">
                        <span class="material-symbols-outlined" aria-hidden="true">{{ $card['icon'] }}</span>
                    </span>
                    <span class="hidden rounded-full px-2 py-1 text-[10px] font-bold sm:inline {{ $card['hintTone'] }}">{{ $card['hint'] }}</span>
                </div>
                <p class="mt-5 text-xs font-semibold text-slate-500">{{ $card['label'] }}</p>
                <p class="mt-1 text-2xl font-bold text-slate-900">{{ number_format($card['value']) }}</p>
            </div>
        @endforeach
    </div>

    <nav class="flex flex-wrap gap-2" aria-label="Filter status moderasi">
        @foreach([
            'pending_review' => 'Menunggu tinjauan',
            'approved' => 'Disetujui',
            'rejected' => 'Ditolak',
            'all' => 'Semua',
        ] as $key => $label)
            <a href="{{ route('admin.product-moderation.index', ['status' => $key, 'search' => $search]) }}"
               @if($status === $key) aria-current="page" @endif
               class="{{ $status === $key ? 'border-slate-900 bg-slate-900 text-white' : 'border-slate-200 bg-white text-slate-600 hover:border-indigo-200 hover:text-indigo-700' }} flex h-11 shrink-0 items-center rounded-lg border px-4 text-xs font-bold transition">
                {{ $label }}
                @if($key !== 'all')
                    <span class="ml-2 rounded-full px-1.5 py-0.5 text-[10px] {{ $status === $key ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600' }}">{{ $stats[$key] }}</span>
                @endif
            </a>
        @endforeach
    </nav>

    @if($search !== '')
        <div class="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-indigo-100 bg-indigo-50/60 px-4 py-3 text-xs text-indigo-900">
            <p>Hasil pencarian untuk <strong>{{ $search }}</strong>.</p>
            <a href="{{ route('admin.product-moderation.index', ['status' => $status]) }}" class="inline-flex min-h-11 items-center font-bold text-indigo-700 hover:underline">Hapus pencarian</a>
        </div>
    @endif

    <section class="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-sm xl:hidden">
        <div class="divide-y divide-slate-100">
            @forelse($products as $product)
                <article class="space-y-3 p-4">
                    <div class="flex items-start gap-3">
                        @if($product->image_url)
                            <img src="{{ filter_var($product->image_url, FILTER_VALIDATE_URL) ? $product->image_url : asset($product->image_url) }}"
                                 alt="" class="h-16 w-16 shrink-0 rounded-lg border border-slate-200 object-cover">
                        @else
                            <div class="flex h-16 w-16 shrink-0 items-center justify-center rounded-lg border border-slate-200 bg-slate-50 text-slate-400">
                                <span class="material-symbols-outlined" aria-hidden="true">image</span>
                            </div>
                        @endif
                        <div class="min-w-0 flex-1">
                            <div class="flex flex-wrap items-center gap-2">
                                @if($product->review_status === 'pending_review')
                                    <span class="rounded-full bg-amber-50 px-2.5 py-1 text-[10px] font-bold text-amber-700">Menunggu</span>
                                @elseif($product->review_status === 'approved')
                                    <span class="rounded-full bg-emerald-50 px-2.5 py-1 text-[10px] font-bold text-emerald-700">Disetujui</span>
                                @else
                                    <span class="rounded-full bg-rose-50 px-2.5 py-1 text-[10px] font-bold text-rose-700">Ditolak</span>
                                @endif
                            </div>
                            <h2 class="mt-2 line-clamp-2 text-sm font-bold text-slate-900">{{ $product->name }}</h2>
                            <p class="mt-1 truncate text-xs text-slate-500">{{ $product->seller->name ?? 'Admin / Toko' }} · {{ $product->category->name ?? 'Tanpa kategori' }}</p>
                        </div>
                    </div>
                    <div class="flex items-center justify-between gap-3 border-t border-slate-100 pt-3">
                        <div>
                            <p class="text-sm font-bold text-slate-900">{{ $product->formatted_price }}</p>
                            <p class="mt-0.5 text-[11px] text-slate-500">{{ $product->condition }} · Stok {{ $product->stock }}</p>
                        </div>
                        <div class="flex gap-2">
                            @if($product->review_status !== 'approved')
                                <button type="button" data-moderation-trigger="approve" data-action="{{ route('admin.product-moderation.approve', $product->id) }}" data-product="{{ $product->name }}" class="inline-flex min-h-11 items-center rounded-lg border border-emerald-200 bg-emerald-50 px-3 text-xs font-bold text-emerald-700 hover:bg-emerald-100">Setujui</button>
                            @endif
                            @if($product->review_status !== 'rejected')
                                <button type="button" data-moderation-trigger="reject" data-action="{{ route('admin.product-moderation.reject', $product->id) }}" data-product="{{ $product->name }}" class="inline-flex min-h-11 items-center rounded-lg border border-rose-200 bg-rose-50 px-3 text-xs font-bold text-rose-700 hover:bg-rose-100">Tolak</button>
                            @endif
                        </div>
                    </div>
                    @if($product->review_status === 'rejected' && $product->rejection_reason)
                        <p class="rounded-lg bg-rose-50 px-3 py-2 text-xs leading-relaxed text-rose-700">Alasan: {{ $product->rejection_reason }}</p>
                    @endif
                </article>
            @empty
                <div class="px-6 py-14 text-center">
                    <span class="material-symbols-outlined text-5xl text-slate-300" aria-hidden="true">inventory_2</span>
                    <p class="mt-3 text-sm font-bold text-slate-700">Tidak ada produk pada filter ini</p>
                    <p class="mt-1 text-xs text-slate-500">Coba ubah status atau kata kunci pencarian.</p>
                    @if($search !== '' || $status !== 'all')
                        <a href="{{ route('admin.product-moderation.index', ['status' => 'all']) }}" class="mt-4 inline-flex min-h-11 items-center rounded-lg bg-indigo-700 px-4 text-xs font-bold text-white">Tampilkan semua</a>
                    @endif
                </div>
            @endforelse
        </div>
    </section>

    <section class="hidden overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-sm xl:block">
        <div class="overflow-x-auto">
            <table class="w-full text-left">
                <caption class="sr-only">Daftar pengajuan produk konsinyasi</caption>
                <thead class="border-b border-slate-100 bg-slate-50/80">
                    <tr>
                        <th scope="col" class="px-4 py-4 text-xs font-bold uppercase tracking-wider text-slate-500">Produk</th>
                        <th scope="col" class="px-4 py-4 text-xs font-bold uppercase tracking-wider text-slate-500">Penjual</th>
                        <th scope="col" class="px-4 py-4 text-xs font-bold uppercase tracking-wider text-slate-500">Kategori</th>
                        <th scope="col" class="px-4 py-4 text-right text-xs font-bold uppercase tracking-wider text-slate-500">Harga</th>
                        <th scope="col" class="px-4 py-4 text-center text-xs font-bold uppercase tracking-wider text-slate-500">Status</th>
                        <th scope="col" class="px-4 py-4 text-right text-xs font-bold uppercase tracking-wider text-slate-500">Aksi</th>
                    </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                    @forelse($products as $product)
                        <tr class="align-top transition hover:bg-indigo-50/20">
                            <td class="px-4 py-4">
                                <div class="flex min-w-[260px] items-center gap-3">
                                    @if($product->image_url)
                                        <img src="{{ filter_var($product->image_url, FILTER_VALIDATE_URL) ? $product->image_url : asset($product->image_url) }}"
                                             alt="" class="h-14 w-14 shrink-0 rounded-lg border border-slate-200 object-cover">
                                    @else
                                        <div class="flex h-14 w-14 shrink-0 items-center justify-center rounded-lg border border-slate-200 bg-slate-50 text-slate-400">
                                            <span class="material-symbols-outlined" aria-hidden="true">image</span>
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
                            <td class="px-4 py-4 text-sm font-medium text-slate-700">{{ $product->seller->name ?? 'Admin / Toko' }}</td>
                            <td class="px-4 py-4 text-sm text-slate-600">{{ $product->category->name ?? '-' }}</td>
                            <td class="whitespace-nowrap px-4 py-4 text-right text-sm font-bold text-slate-900">{{ $product->formatted_price }}</td>
                            <td class="px-4 py-4 text-center">
                                @if($product->review_status === 'pending_review')
                                    <span class="inline-flex rounded-full bg-amber-50 px-3 py-1 text-xs font-bold text-amber-700">Menunggu</span>
                                @elseif($product->review_status === 'approved')
                                    <span class="inline-flex rounded-full bg-emerald-50 px-3 py-1 text-xs font-bold text-emerald-700">Disetujui</span>
                                @else
                                    <span class="inline-flex rounded-full bg-rose-50 px-3 py-1 text-xs font-bold text-rose-700">Ditolak</span>
                                @endif
                            </td>
                            <td class="px-4 py-4">
                                <div class="flex justify-end gap-2">
                                    @if($product->review_status !== 'approved')
                                        <button type="button" data-moderation-trigger="approve" data-action="{{ route('admin.product-moderation.approve', $product->id) }}" data-product="{{ $product->name }}" class="h-11 rounded-lg border border-emerald-200 bg-emerald-50 px-3 text-xs font-bold text-emerald-700 transition hover:bg-emerald-100">Setujui</button>
                                    @endif
                                    @if($product->review_status !== 'rejected')
                                        <button type="button" data-moderation-trigger="reject" data-action="{{ route('admin.product-moderation.reject', $product->id) }}" data-product="{{ $product->name }}" class="h-11 rounded-lg border border-rose-200 bg-rose-50 px-3 text-xs font-bold text-rose-700 transition hover:bg-rose-100">Tolak</button>
                                    @endif
                                </div>
                            </td>
                        </tr>
                    @empty
                        <tr>
                            <td colspan="6" class="px-6 py-16 text-center">
                                <span class="material-symbols-outlined text-5xl text-slate-300" aria-hidden="true">inventory_2</span>
                                <p class="mt-3 text-sm font-bold text-slate-700">Tidak ada produk pada filter ini</p>
                                <p class="mt-1 text-xs text-slate-500">Coba ubah status atau kata kunci pencarian.</p>
                            </td>
                        </tr>
                    @endforelse
                </tbody>
            </table>
        </div>
    </section>

    @if($products->hasPages())
        <div class="rounded-xl border border-slate-200 bg-white px-4 py-3">{{ $products->links() }}</div>
    @endif
</div>

<dialog id="moderation-dialog" aria-labelledby="moderation-dialog-title" aria-describedby="moderation-dialog-description" class="m-auto w-[calc(100%-2rem)] max-w-md rounded-2xl border border-slate-200 bg-white p-0 text-left shadow-2xl backdrop:bg-slate-900/60" style="max-height:90dvh;overflow:auto">
    <form id="moderation-form" method="POST">
        @csrf
        <div class="p-6">
            <span class="flex h-11 w-11 items-center justify-center rounded-xl bg-slate-100 text-slate-700">
                <span class="material-symbols-outlined" aria-hidden="true">fact_check</span>
            </span>
            <h2 id="moderation-dialog-title" class="mt-4 text-lg font-bold text-slate-900">Setujui produk ini?</h2>
            <p id="moderation-dialog-description" class="mt-2 text-sm leading-relaxed text-slate-500"></p>
            <div id="moderation-reject-field" class="mt-4 hidden">
                <label for="rejection_reason" class="mb-2 block text-xs font-bold text-slate-700">Alasan penolakan</label>
                <textarea id="rejection_reason" name="rejection_reason" rows="4" maxlength="1000" aria-describedby="moderation-reason-error" class="w-full resize-none rounded-lg border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10" placeholder="Contoh: foto kurang jelas atau deskripsi tidak sesuai."></textarea>
                <p id="moderation-reason-error" class="mt-2 hidden text-xs font-semibold text-rose-700" role="alert">Tulis alasan penolakan minimal 3 karakter.</p>
                <p class="mt-2 text-xs text-slate-500">Alasan ini akan terlihat oleh penjual.</p>
            </div>
        </div>
        <div class="flex justify-end gap-2 border-t border-slate-100 bg-slate-50/60 px-4 py-4">
            <button type="button" data-moderation-close class="inline-flex min-h-11 items-center rounded-lg border border-slate-200 bg-white px-4 text-xs font-semibold text-slate-600 hover:bg-slate-50">Batal</button>
            <button id="moderation-submit" type="submit" class="inline-flex min-h-11 items-center gap-2 rounded-lg px-4 text-xs font-bold text-white shadow-sm">
                <span id="moderation-spinner" class="material-symbols-outlined animate-spin text-base" style="display: none" aria-hidden="true">progress_activity</span>
                <span id="moderation-submit-label">Ya, setujui</span>
            </button>
        </div>
    </form>
</dialog>
@endsection

@push('styles')
<style>
    #moderation-dialog::backdrop { background: rgba(15, 23, 42, .6); }
</style>
@endpush

@push('scripts')
<script>
document.addEventListener('DOMContentLoaded', () => {
    const dialog = document.getElementById('moderation-dialog');
    if (!dialog) return;
    const form = document.getElementById('moderation-form');
    const title = document.getElementById('moderation-dialog-title');
    const description = document.getElementById('moderation-dialog-description');
    const rejectField = document.getElementById('moderation-reject-field');
    const reason = document.getElementById('rejection_reason');
    const reasonError = document.getElementById('moderation-reason-error');
    const submit = document.getElementById('moderation-submit');
    const submitLabel = document.getElementById('moderation-submit-label');
    const spinner = document.getElementById('moderation-spinner');
    let mode = 'approve';

    function openDialog(button) {
        mode = button.dataset.moderationTrigger;
        const isReject = mode === 'reject';
        const name = button.dataset.product || 'produk ini';
        form.action = button.dataset.action;
        title.textContent = isReject ? 'Tolak produk ini?' : 'Setujui produk ini?';
        description.textContent = isReject
            ? 'Produk "' + name + '" tidak akan tampil di katalog. Tulis alasan agar penjual tahu apa yang perlu diperbaiki.'
            : 'Produk "' + name + '" akan tampil di katalog aplikasi jika stok tersedia.';
        rejectField.classList.toggle('hidden', !isReject);
        reason.required = isReject;
        reason.value = '';
        reasonError.classList.add('hidden');
        reason.removeAttribute('aria-invalid');
        submitLabel.textContent = isReject ? 'Kirim penolakan' : 'Ya, setujui';
        submit.className = 'inline-flex min-h-11 items-center gap-2 rounded-lg px-4 text-xs font-bold text-white shadow-sm ' + (isReject ? 'bg-rose-600 hover:bg-rose-700' : 'bg-emerald-600 hover:bg-emerald-700');
        dialog.showModal();
        window.setTimeout(() => (isReject ? reason : submit).focus(), 50);
    }

    document.querySelectorAll('[data-moderation-trigger]').forEach((button) => {
        button.addEventListener('click', () => openDialog(button));
    });

    document.querySelectorAll('[data-moderation-close]').forEach((button) => {
        button.addEventListener('click', () => dialog.close());
    });

    dialog.addEventListener('click', (event) => {
        if (event.target === dialog) dialog.close();
    });

    reason.addEventListener('input', () => {
        reasonError.classList.add('hidden');
        reason.removeAttribute('aria-invalid');
    });

    form.addEventListener('submit', (event) => {
        if (mode === 'reject' && reason.value.trim().length < 3) {
            event.preventDefault();
            reasonError.classList.remove('hidden');
            reason.setAttribute('aria-invalid', 'true');
            reason.focus();
            return;
        }
        submit.disabled = true;
        submit.classList.add('opacity-70');
        spinner.style.display = 'inline-block';
        submitLabel.textContent = 'Memproses...';
    });

    dialog.addEventListener('close', () => {
        submit.disabled = false;
        submit.classList.remove('opacity-70');
        spinner.style.display = 'none';
    });
});
</script>
@endpush
