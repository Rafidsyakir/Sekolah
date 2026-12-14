@extends('layouts.admin')

@section('title','Kupon & Voucher')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Promosi &amp; kampanye</p><h1 class="text-3xl font-bold tracking-tight text-slate-900">Kupon &amp; Voucher</h1><p class="mt-2 text-sm text-slate-500">Kelola diskon yang tersedia saat checkout.</p></div>
    <a href="{{ route('admin.coupons.create') }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800"><span class="material-symbols-outlined text-lg">add</span> Tambah Kupon</a>
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($coupons as $coupon)
            @php
                $couponStatus = !$coupon->is_active
                    ? ['Nonaktif', 'bg-slate-100 text-slate-600']
                    : ($coupon->expires_at?->isPast()
                        ? ['Kedaluwarsa', 'bg-rose-50 text-rose-700']
                        : (($coupon->usage_limit && $coupon->used_count >= $coupon->usage_limit)
                            ? ['Kuota habis', 'bg-amber-50 text-amber-700']
                            : (($coupon->starts_at?->isFuture())
                                ? ['Terjadwal', 'bg-sky-50 text-sky-700']
                                : ['Aktif', 'bg-emerald-50 text-emerald-700'])));
            @endphp
            <div class="p-4">
                <div class="flex items-start justify-between gap-3">
                    <div class="min-w-0">
                        <p class="truncate font-mono text-sm font-bold text-slate-900">{{ $coupon->code }}</p>
                        <p class="mt-1 text-sm text-slate-700">{{ $coupon->type==='percentage'?$coupon->value.'%':'Rp '.number_format($coupon->value,0,',','.') }}</p>
                    </div>
                    <span class="shrink-0 rounded-full px-2.5 py-1 text-[11px] font-bold {{ $couponStatus[1] }}">{{ $couponStatus[0] }}</span>
                </div>
                <p class="mt-2 text-xs text-slate-500">Dipakai {{ $coupon->used_count }} / {{ $coupon->usage_limit ?: 'Tanpa batas' }}</p>
                <p class="mt-1 text-xs text-slate-500">Berlaku hingga {{ $coupon->expires_at ? $coupon->expires_at->translatedFormat('d M Y') : 'tanpa batas' }}</p>
                <div class="mt-3 flex gap-2">
                    <form method="POST" action="{{ route('admin.coupons.toggle',$coupon) }}" class="flex-1">@csrf @method('PATCH')
                        <button type="submit" class="h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">{{ $coupon->is_active?'Nonaktifkan':'Aktifkan' }}</button>
                    </form>
                    <form method="POST" action="{{ route('admin.coupons.destroy',$coupon) }}" class="flex-1" onsubmit="return confirm('Hapus kupon ini?')">@csrf @method('DELETE')
                        <button type="submit" class="h-11 w-full rounded-lg border border-rose-200 bg-white px-3 text-xs font-semibold text-rose-700 hover:bg-rose-50">Hapus</button>
                    </form>
                </div>
            </div>
        @empty
            <div class="px-4 py-12 text-center">
                <span class="material-symbols-outlined text-4xl text-slate-300">local_offer</span>
                <p class="mt-2 text-sm font-semibold text-slate-700">Belum ada kupon</p>
            </div>
        @endforelse
    </div>

    <div class="hidden overflow-x-auto lg:block"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Kode</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Diskon</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Penggunaan</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Berlaku hingga</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Status</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase text-slate-700">Aksi</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
    @forelse($coupons as $coupon)
    @php
        $couponStatus = !$coupon->is_active
            ? ['Nonaktif', 'bg-slate-100 text-slate-600']
            : ($coupon->expires_at?->isPast()
                ? ['Kedaluwarsa', 'bg-rose-50 text-rose-700']
                : (($coupon->usage_limit && $coupon->used_count >= $coupon->usage_limit)
                    ? ['Kuota habis', 'bg-amber-50 text-amber-700']
                    : (($coupon->starts_at?->isFuture())
                        ? ['Terjadwal', 'bg-sky-50 text-sky-700']
                        : ['Aktif', 'bg-emerald-50 text-emerald-700'])));
    @endphp
    <tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4 text-sm font-bold text-slate-900">{{ $coupon->code }}</td><td class="px-6 py-4 text-sm text-slate-700">{{ $coupon->type==='percentage'?$coupon->value.'%':'Rp '.number_format($coupon->value,0,',','.') }}</td><td class="px-6 py-4 text-sm text-slate-600">{{ $coupon->used_count }} / {{ $coupon->usage_limit ?: 'Tanpa batas' }}</td><td class="whitespace-nowrap px-6 py-4 text-sm text-slate-600">{{ $coupon->expires_at ? $coupon->expires_at->translatedFormat('d M Y') : 'Tanpa batas' }}</td><td class="px-6 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $couponStatus[1] }}">{{ $couponStatus[0] }}</span></td><td class="px-6 py-4 text-right"><div class="flex justify-end gap-2"><form method="POST" action="{{ route('admin.coupons.toggle',$coupon) }}">@csrf @method('PATCH')<button type="submit" class="h-11 rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">{{ $coupon->is_active?'Nonaktifkan':'Aktifkan' }}</button></form><form method="POST" action="{{ route('admin.coupons.destroy',$coupon) }}" onsubmit="return confirm('Hapus kupon ini?')">@csrf @method('DELETE')<button type="submit" class="h-11 rounded-lg border border-rose-200 bg-white px-3 text-xs font-semibold text-rose-700 hover:bg-rose-50">Hapus</button></form></div></td></tr>
    @empty
    <tr><td colspan="6" class="px-6 py-12 text-center text-sm text-slate-500">Belum ada kupon.</td></tr>
    @endforelse
    </tbody></table></div>
    <div class="border-t border-slate-100 px-6 py-4">{{ $coupons->links() }}</div>
</section>
@endsection
