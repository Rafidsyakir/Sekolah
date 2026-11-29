@extends('layouts.admin')

@section('title','Add Coupon')

@section('content')
<div class="max-w-3xl">
    <div class="mb-8"><h1 class="text-3xl font-bold tracking-tight text-slate-900">Add Coupon</h1><p class="mt-2 text-sm text-slate-500">Create a discount code for customer checkout.</p></div>
    <form method="POST" action="{{ route('admin.coupons.store') }}" class="space-y-6 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">@csrf
        <div><label class="mb-2 block text-sm font-semibold text-slate-700">Code</label><input name="code" value="{{ old('code') }}" required class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm uppercase text-slate-900" placeholder="WELCOME10">@error('code')<p class="mt-1 text-sm text-rose-700">{{ $message }}</p>@enderror</div>
        <div class="grid gap-5 md:grid-cols-2">
            <div><label class="mb-2 block text-sm font-semibold text-slate-700">Type</label><select name="type" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm text-slate-700"><option value="percentage">Percentage</option><option value="fixed">Fixed amount</option></select></div>
            <div><label class="mb-2 block text-sm font-semibold text-slate-700">Value</label><input type="number" name="value" min="1" required class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label class="mb-2 block text-sm font-semibold text-slate-700">Minimum purchase</label><input type="number" name="minimum_purchase" min="0" value="0" required class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label class="mb-2 block text-sm font-semibold text-slate-700">Maximum discount</label><input type="number" name="maximum_discount" min="1" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label class="mb-2 block text-sm font-semibold text-slate-700">Usage limit</label><input type="number" name="usage_limit" min="1" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
            <div><label class="mb-2 block text-sm font-semibold text-slate-700">Expires at</label><input type="datetime-local" name="expires_at" class="h-11 w-full rounded-lg border border-slate-300 px-3 text-sm"></div>
        </div>
        <div class="flex justify-end gap-3"><a href="{{ route('admin.coupons.index') }}" class="inline-flex h-11 items-center rounded-lg border border-slate-300 bg-white px-5 text-sm font-semibold text-slate-700 hover:bg-slate-50">Cancel</a><button type="submit" class="h-11 rounded-lg bg-slate-900 px-5 text-sm font-bold text-white hover:bg-slate-800">Create Coupon</button></div>
    </form>
</div>
@endsection
