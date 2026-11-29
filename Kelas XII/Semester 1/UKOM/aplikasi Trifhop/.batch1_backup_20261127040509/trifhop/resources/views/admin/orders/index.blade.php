@extends('layouts.admin')

@section('title','Orders Management')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><h1 class="text-3xl font-bold tracking-tight text-slate-900">Orders Management</h1><p class="mt-2 text-sm text-slate-500">Track and update customer transactions.</p></div>
    <button onclick="window.print()" class="inline-flex h-10 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-lg">download</span> Export CSV</button>
</div>

<div class="mb-6 flex gap-2 overflow-x-auto pb-1">
    @foreach([['All Orders',request('status')===null,$totalOrders,null],['Pending',request('status')==='pending',$pendingOrders,'pending'],['Completed',request('status')==='finished',$completedOrders,'finished'],['Cancelled',request('status')==='cancelled',$cancelledOrders,'cancelled']] as $tab)
    <a href="{{ route('admin.orders.index', $tab[3]?['status'=>$tab[3]]:[]) }}" class="{{ $tab[1]?'border-slate-900 bg-slate-900 text-white':'border-slate-200 bg-white text-slate-700 hover:bg-slate-50' }} flex h-9 shrink-0 items-center gap-2 rounded-lg border px-4 text-sm font-semibold">{{ $tab[0] }} <span class="{{ $tab[1]?'bg-white/20 text-white':'bg-slate-100 text-slate-600' }} rounded px-1.5 py-0.5 text-xs">{{ $tab[2] }}</span></a>
    @endforeach
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="overflow-x-auto"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Invoice ID</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Customer</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Shipping Address</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Amount</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Status</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Actions</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
    @forelse($orders as $order)
        <tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4 text-sm font-bold text-slate-900">#{{ $order->invoice_code }}</td><td class="px-6 py-4"><span class="text-sm font-semibold text-slate-800">{{ $order->user->name ?? 'Unknown' }}</span></td><td class="px-6 py-4 text-sm text-slate-600">{{ Str::limit($order->shipping_address ?? 'No address',40) }}</td><td class="px-6 py-4 text-sm font-bold text-slate-900">Rp {{ number_format($order->total_price,0,',','.') }}</td><td class="px-6 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $order->status==='finished'?'bg-emerald-50 text-emerald-700':($order->status==='pending'?'bg-amber-50 text-amber-700':($order->status==='cancelled'?'bg-rose-50 text-rose-700':'bg-slate-100 text-slate-700')) }}">{{ ucfirst($order->status) }}</span></td><td class="px-6 py-4 text-right"><div class="flex justify-end gap-2"><a href="{{ route('admin.orders.show',$order) }}" class="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100 hover:text-indigo-700"><span class="material-symbols-outlined text-lg">visibility</span></a>@if($order->status==='pending')<form action="{{ route('admin.orders.update-status',$order) }}" method="POST">@csrf<input type="hidden" name="status" value="finished"><button type="submit" class="flex h-9 w-9 items-center justify-center rounded-lg border border-emerald-200 text-emerald-700 hover:bg-emerald-50"><span class="material-symbols-outlined text-lg">check_circle</span></button></form>@endif
@if(in_array($order->status,['pending','packed','sent']))<form action="{{ route('admin.orders.cancel',$order) }}" method="POST" onsubmit="return confirm('Batalkan pesanan #{{ $order->invoice_code }}? Stok, poin, dan kuota kupon akan dikembalikan.');">@csrf<button type="submit" class="flex h-9 w-9 items-center justify-center rounded-lg border border-rose-200 text-rose-700 hover:bg-rose-50"><span class="material-symbols-outlined text-lg">cancel</span></button></form>@endif</div></td></tr>
    @empty
        <tr><td colspan="6" class="px-6 py-12 text-center text-sm text-slate-500">No orders found</td></tr>
    @endforelse
    </tbody></table></div>
    @if($orders->hasPages())<div class="border-t border-slate-100 px-6 py-4">{{ $orders->links() }}</div>@endif
</section>

<div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
    @foreach([['Total Orders',$totalOrders,'indigo'],['Pending',$pendingOrders,'amber'],['Completed',$completedOrders,'emerald'],['Total Revenue','Rp '.number_format($totalRevenue??0,0,',','.'),'indigo']] as $stat)
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p><h3 class="mt-1 text-xl font-bold text-slate-900">{{ $stat[1] }}</h3></div>
    @endforeach
</div>
@endsection
