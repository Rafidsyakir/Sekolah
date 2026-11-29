@extends('layouts.admin')

@section('title','Manajemen Pelanggan')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><h1 class="text-3xl font-bold tracking-tight text-slate-900">Manajemen Pelanggan</h1><p class="mt-2 text-sm text-slate-500">Pantau pengguna terdaftar dan aktivitasnya.</p></div>
    <button onclick="window.print()" title="Cetak daftar pelanggan" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-lg">print</span> Cetak Data</button>
</div>

<form method="GET" action="{{ route('admin.customers.index') }}" class="no-print mb-5 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
    <div class="flex flex-col gap-3 sm:flex-row sm:items-end">
        <div class="min-w-0 flex-1">
            <label for="customer-search" class="block text-xs font-semibold text-slate-600">Cari pelanggan</label>
            <div class="relative mt-1.5">
                <span class="pointer-events-none absolute inset-y-0 left-3 flex items-center text-slate-400" aria-hidden="true"><span class="material-symbols-outlined text-lg">search</span></span>
                <input id="customer-search" name="q" type="search" value="{{ $search }}" autocomplete="off" placeholder="Nama, email, atau telepon" class="h-11 w-full rounded-lg border border-slate-300 bg-white pl-10 pr-3 text-base text-slate-900 placeholder:text-slate-400 sm:text-sm focus:border-indigo-500 focus:ring-indigo-500">
            </div>
        </div>
        <div class="flex gap-2">
            <button type="submit" class="inline-flex h-11 flex-1 items-center justify-center gap-2 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800 sm:flex-none"><span class="material-symbols-outlined text-lg">search</span> Cari</button>
            @if($search !== '')
                <a href="{{ route('admin.customers.index') }}" class="inline-flex h-11 flex-1 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50 sm:flex-none">Reset</a>
            @endif
        </div>
    </div>
    @if($search !== '')
        <p class="mt-2 text-xs text-slate-500">{{ $customers->total() }} pelanggan cocok dengan pencarian &ldquo;{{ $search }}&rdquo;.</p>
    @endif
</form>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($customers as $customer)
            <a href="{{ route('admin.customers.show',$customer) }}" class="block p-4 transition hover:bg-slate-50">
                <div class="flex items-start gap-3">
                    <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-sm font-bold text-indigo-700">{{ strtoupper(substr($customer->name,0,2)) }}</div>
                    <div class="min-w-0 flex-1">
                        <p class="truncate text-sm font-bold text-slate-900">{{ $customer->name }}</p>
                        <p class="mt-0.5 truncate text-xs text-slate-500">{{ $customer->email }}</p>
                        <p class="mt-1 text-[11px] text-slate-500">Bergabung {{ $customer->created_at->format('d/m/Y') }} &middot; {{ $customer->orders_count }} pesanan</p>
                    </div>
                    <span class="material-symbols-outlined shrink-0 text-slate-400" aria-hidden="true">chevron_right</span>
                </div>
                <span class="mt-3 flex h-11 items-center justify-center gap-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700">Lihat detail</span>
            </a>
        @empty
            <div class="px-4 py-12 text-center">
                <span class="material-symbols-outlined text-4xl text-slate-300" aria-hidden="true">{{ $search !== '' ? 'search_off' : 'group' }}</span>
                <p class="mt-2 text-sm font-semibold text-slate-700">{{ $search !== '' ? 'Pelanggan tidak ditemukan' : 'Belum ada pelanggan' }}</p>
                <p class="mt-1 text-xs text-slate-500">{{ $search !== '' ? 'Coba kata kunci lain atau hapus pencarian.' : 'Pelanggan yang mendaftar akan muncul di sini.' }}</p>
                @if($search !== '')
                    <a href="{{ route('admin.customers.index') }}" class="mt-4 inline-flex h-11 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-xs font-semibold text-slate-700 hover:bg-slate-50">Hapus pencarian</a>
                @endif
            </div>
        @endforelse
    </div>

    <div class="hidden overflow-x-auto lg:block"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Profil</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Nama</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Email</th><th class="px-6 py-4 text-center text-xs font-semibold uppercase tracking-wider text-slate-700">Pesanan</th><th class="px-6 py-4 text-center text-xs font-semibold uppercase tracking-wider text-slate-700">Bergabung</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Aksi</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
    @forelse($customers as $customer)
        <tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4"><div class="flex h-10 w-10 items-center justify-center rounded-full bg-indigo-100 text-sm font-bold text-indigo-700">{{ strtoupper(substr($customer->name,0,2)) }}</div></td><td class="px-6 py-4"><p class="text-sm font-bold text-slate-900">{{ $customer->name }}</p><p class="mt-1 text-xs text-slate-500">Bergabung {{ $customer->created_at->translatedFormat('M Y') }}</p></td><td class="px-6 py-4 text-sm text-slate-700">{{ $customer->email }}</td><td class="px-6 py-4 text-center"><span class="rounded-full bg-indigo-50 px-3 py-1 text-xs font-bold text-indigo-700">{{ $customer->orders_count }}</span></td><td class="px-6 py-4 text-center text-sm text-slate-600">{{ $customer->created_at->translatedFormat('d M Y') }}</td><td class="px-6 py-4 text-right"><a href="{{ route('admin.customers.show',$customer) }}" class="inline-flex min-h-11 items-center text-sm font-bold text-indigo-700 hover:text-indigo-800">Lihat Detail</a></td></tr>
    @empty
        <tr><td colspan="6" class="px-6 py-12 text-center">
            <span class="material-symbols-outlined text-4xl text-slate-300" aria-hidden="true">{{ $search !== '' ? 'search_off' : 'group' }}</span>
            <p class="mt-2 text-sm font-semibold text-slate-700">{{ $search !== '' ? 'Pelanggan tidak ditemukan' : 'Belum ada pelanggan' }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ $search !== '' ? 'Coba kata kunci lain atau hapus pencarian.' : 'Pelanggan yang mendaftar akan muncul di sini.' }}</p>
            @if($search !== '')
                <a href="{{ route('admin.customers.index') }}" class="mt-4 inline-flex h-11 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-xs font-semibold text-slate-700 hover:bg-slate-50">Hapus pencarian</a>
            @endif
        </td></tr>
    @endforelse
    </tbody></table></div>
    @if($customers->hasPages())<div class="border-t border-slate-100 px-6 py-4">{{ $customers->links() }}</div>@endif
</section>

<div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
    @foreach([['Total Pelanggan',$totalCustomers,'indigo'],['Baru Hari Ini',$activeToday,'emerald'],['Baru Bulan Ini',$newThisMonth,'indigo'],['Total Pesanan',$totalOrders,'amber']] as $stat)
    <div class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p><h3 class="mt-1 text-2xl font-bold text-slate-900">{{ number_format($stat[1]) }}</h3></div>
    @endforeach
</div>
@endsection
