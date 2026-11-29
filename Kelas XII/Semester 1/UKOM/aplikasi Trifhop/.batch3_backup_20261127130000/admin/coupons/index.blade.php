@extends('layouts.admin')

@section('title','Coupons & Vouchers')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><h1 class="text-3xl font-bold tracking-tight text-slate-900">Coupons &amp; Vouchers</h1><p class="mt-2 text-sm text-slate-500">Manage discounts available at checkout.</p></div>
    <a href="{{ route('admin.coupons.create') }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white shadow-sm hover:bg-slate-800"><span class="material-symbols-outlined text-lg">add</span> Add Coupon</a>
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm"><div class="overflow-x-auto"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Code</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Discount</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Usage</th><th class="px-6 py-4 text-xs font-semibold uppercase text-slate-700">Status</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase text-slate-700">Actions</th></tr></thead>
<tbody class="divide-y divide-slate-100">
@forelse($coupons as $coupon)
<tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4 text-sm font-bold text-slate-900">{{ $coupon->code }}</td><td class="px-6 py-4 text-sm text-slate-700">{{ $coupon->type==='percentage'?$coupon->value.'%':'Rp '.number_format($coupon->value,0,',','.') }}</td><td class="px-6 py-4 text-sm text-slate-600">{{ $coupon->used_count }} / {{ $coupon->usage_limit ?: 'Unlimited' }}</td><td class="px-6 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $coupon->is_active?'bg-emerald-50 text-emerald-700':'bg-slate-100 text-slate-600' }}">{{ $coupon->is_active?'Active':'Inactive' }}</span></td><td class="px-6 py-4 text-right"><div class="flex justify-end gap-2"><form method="POST" action="{{ route('admin.coupons.toggle',$coupon) }}">@csrf @method('PATCH')<button type="submit" class="h-9 rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 hover:bg-slate-50">Toggle</button></form><form method="POST" action="{{ route('admin.coupons.destroy',$coupon) }}" onsubmit="return confirm('Delete this coupon?')">@csrf @method('DELETE')<button type="submit" class="h-9 rounded-lg border border-rose-200 bg-white px-3 text-xs font-semibold text-rose-700 hover:bg-rose-50">Delete</button></form></div></td></tr>
@empty
<tr><td colspan="5" class="px-6 py-12 text-center text-sm text-slate-500">No coupons yet.</td></tr>
@endforelse
</tbody></table></div><div class="border-t border-slate-100 px-6 py-4">{{ $coupons->links() }}</div></section>
@endsection
