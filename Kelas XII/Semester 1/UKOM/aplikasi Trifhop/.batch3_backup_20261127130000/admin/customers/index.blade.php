@extends('layouts.admin')

@section('title','Customer Management')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><h1 class="text-3xl font-bold tracking-tight text-slate-900">Customer Management</h1><p class="mt-2 text-sm text-slate-500">Monitor registered users and their activity.</p></div>
    <button onclick="window.print()" class="inline-flex h-10 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-lg">download</span> Export Data</button>
</div>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="overflow-x-auto"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Profile</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Name</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Email</th><th class="px-6 py-4 text-center text-xs font-semibold uppercase tracking-wider text-slate-700">Orders</th><th class="px-6 py-4 text-center text-xs font-semibold uppercase tracking-wider text-slate-700">Joined</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Actions</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
    @forelse($customers as $customer)
        <tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4"><div class="flex h-10 w-10 items-center justify-center rounded-full bg-indigo-100 text-sm font-bold text-indigo-700">{{ strtoupper(substr($customer->name,0,2)) }}</div></td><td class="px-6 py-4"><p class="text-sm font-bold text-slate-900">{{ $customer->name }}</p><p class="mt-1 text-xs text-slate-500">Joined {{ $customer->created_at->format('M Y') }}</p></td><td class="px-6 py-4 text-sm text-slate-700">{{ $customer->email }}</td><td class="px-6 py-4 text-center"><span class="rounded-full bg-indigo-50 px-3 py-1 text-xs font-bold text-indigo-700">{{ $customer->orders_count }}</span></td><td class="px-6 py-4 text-center text-sm text-slate-600">{{ $customer->created_at->diffForHumans() }}</td><td class="px-6 py-4 text-right"><a href="{{ route('admin.customers.show',$customer) }}" class="text-sm font-bold text-indigo-700 hover:text-indigo-800">View Details</a></td></tr>
    @empty
        <tr><td colspan="6" class="px-6 py-12 text-center text-sm text-slate-500">No customers yet</td></tr>
    @endforelse
    </tbody></table></div>
    @if($customers->hasPages())<div class="border-t border-slate-100 px-6 py-4">{{ $customers->links() }}</div>@endif
</section>

<div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
    @foreach([['Total Customers',$totalCustomers,'indigo'],['New Today',$activeToday,'emerald'],['New This Month',$newThisMonth,'indigo'],['Total Orders',$totalOrders,'amber']] as $stat)
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p><h3 class="mt-1 text-2xl font-bold text-slate-900">{{ number_format($stat[1]) }}</h3></div>
    @endforeach
</div>
@endsection
