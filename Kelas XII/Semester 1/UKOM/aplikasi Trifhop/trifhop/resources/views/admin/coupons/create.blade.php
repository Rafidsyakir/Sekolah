@extends('layouts.admin')

@section('title','Tambah Kupon')

@section('content')
<div class="mx-auto max-w-3xl">
    <div class="mb-8"><p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Promosi &amp; kampanye</p><h1 class="text-3xl font-bold tracking-tight text-slate-900">Tambah Kupon</h1><p class="mt-2 text-sm text-slate-500">Buat kode diskon untuk checkout pelanggan.</p></div>
    <form method="POST" action="{{ route('admin.coupons.store') }}" class="space-y-6 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">@csrf
        <div><label for="coupon-code" class="mb-2 block text-sm font-semibold text-slate-700">Kode Kupon</label><input id="coupon-code" name="code" value="{{ old('code') }}" required class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm uppercase text-slate-900" placeholder="WELCOME10">@error('code')<p class="mt-1 text-sm text-rose-700">{{ $message }}</p>@enderror</div>
        <div class="grid gap-5 md:grid-cols-2">
            <div><label for="coupon-type" class="mb-2 block text-sm font-semibold text-slate-700">Tipe</label><select id="coupon-type" name="type" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm text-slate-700"><option value="percentage">Persentase</option><option value="fixed">Nominal tetap</option></select></div>
            <div><label for="coupon-value" class="mb-2 block text-sm font-semibold text-slate-700">Nilai</label><input id="coupon-value" type="number" name="value" min="1" required class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label for="coupon-minimum" class="mb-2 block text-sm font-semibold text-slate-700">Minimal belanja</label><input id="coupon-minimum" type="number" name="minimum_purchase" min="0" value="0" required class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label for="coupon-maximum" class="mb-2 block text-sm font-semibold text-slate-700">Maksimal diskon</label><input id="coupon-maximum" type="number" name="maximum_discount" min="1" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label for="coupon-usage" class="mb-2 block text-sm font-semibold text-slate-700">Batas penggunaan</label><input id="coupon-usage" type="number" name="usage_limit" min="1" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label for="coupon-expires" class="mb-2 block text-sm font-semibold text-slate-700">Berlaku hingga</label><input id="coupon-expires" type="datetime-local" name="expires_at" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
        </div>
        <div class="flex justify-end gap-3"><a href="{{ route('admin.coupons.index') }}" class="inline-flex h-11 items-center rounded-lg border border-slate-300 bg-white px-5 text-sm font-semibold text-slate-700 hover:bg-slate-50">Batal</a><button type="submit" class="h-11 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white hover:bg-slate-800">Simpan Kupon</button></div>
    </form>
</div>
@endsection
