@extends('layouts.admin')

@section('title','Manajemen Pesanan')

@section('content')
<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div><p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Pesanan &amp; logistik</p><h1 class="text-3xl font-bold tracking-tight text-slate-900">Manajemen Pesanan</h1><p class="mt-2 text-sm text-slate-500">Pantau dan perbarui transaksi pelanggan.</p></div>
    <a href="{{ route('admin.orders.export', array_filter(['status' => request('status'), 'q' => $search])) }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-lg">download</span> Ekspor CSV</a>
</div>

<div class="mb-6 flex flex-wrap gap-2">
    @foreach([['Semua Pesanan',request('status')===null,$totalOrders,null],['Menunggu',request('status')==='pending',$pendingOrders,'pending'],['Diproses',request('status')==='processing',$processingOrders,'processing'],['Selesai',request('status')==='finished',$completedOrders,'finished'],['Dibatalkan',request('status')==='cancelled',$cancelledOrders,'cancelled']] as $tab)
    <a href="{{ route('admin.orders.index', array_filter(['status'=>$tab[3], 'q'=>$search])) }}" class="{{ $tab[1]?'border-slate-900 bg-slate-900 text-white':'border-slate-200 bg-white text-slate-700 hover:bg-slate-50' }} flex h-11 shrink-0 items-center gap-2 rounded-lg border px-4 text-sm font-semibold">{{ $tab[0] }} <span class="{{ $tab[1]?'bg-white/20 text-white':'bg-slate-100 text-slate-600' }} rounded px-1.5 py-0.5 text-xs">{{ $tab[2] }}</span></a>
    @endforeach
</div>

<form method="GET" action="{{ route('admin.orders.index') }}" class="mb-5 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
    @if(request('status'))<input type="hidden" name="status" value="{{ request('status') }}">@endif
    <div class="flex flex-col gap-3 sm:flex-row sm:items-end">
        <div class="min-w-0 flex-1">
            <label for="order-search" class="block text-xs font-semibold text-slate-600">Cari pesanan</label>
            <div class="relative mt-1.5">
                <span class="pointer-events-none absolute inset-y-0 left-3 flex items-center text-slate-400" aria-hidden="true"><span class="material-symbols-outlined text-lg">search</span></span>
                <input id="order-search" name="q" type="search" value="{{ $search }}" autocomplete="off" placeholder="Invoice, nama, atau email" class="h-11 w-full rounded-lg border border-slate-300 bg-white pl-10 pr-3 text-base text-slate-900 placeholder:text-slate-400 sm:text-sm focus:border-indigo-500 focus:ring-indigo-500">
            </div>
        </div>
        <div class="flex gap-2">
            <button type="submit" class="inline-flex h-11 flex-1 items-center justify-center gap-2 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800 sm:flex-none"><span class="material-symbols-outlined text-lg">search</span> Cari</button>
            @if($search !== '')
                <a href="{{ route('admin.orders.index', request('status') ? ['status' => request('status')] : []) }}" class="inline-flex h-11 flex-1 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50 sm:flex-none">Reset</a>
            @endif
        </div>
    </div>
    @if($search !== '')
        <p class="mt-2 text-xs text-slate-500">{{ $orders->total() }} pesanan cocok dengan pencarian &ldquo;{{ $search }}&rdquo;.</p>
    @endif
</form>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="divide-y divide-slate-100 lg:hidden">
        @forelse($orders as $order)
            @php($badgeClass = $order->status==='finished'?'bg-emerald-50 text-emerald-700':($order->status==='pending'?'bg-amber-50 text-amber-700':($order->status==='cancelled'?'bg-rose-50 text-rose-700':'bg-slate-100 text-slate-700')))
            <div class="p-4">
                <div class="flex items-start justify-between gap-3">
                    <div class="min-w-0">
                        <p class="truncate text-xs font-semibold text-slate-500">#{{ $order->invoice_code }}</p>
                        <p class="mt-1 truncate text-sm font-bold text-slate-900">{{ $order->customer_name ?? $order->user->name ?? 'Tidak diketahui' }}</p>
                    </div>
                    <span class="shrink-0 rounded-full px-2.5 py-1 text-[11px] font-bold {{ $badgeClass }}">{{ \App\Support\StatusLabel::label($order->status) }}</span>
                </div>
                <div class="mt-3 flex items-end justify-between gap-3">
                    <div class="min-w-0">
                        <p class="truncate text-xs text-slate-500">{{ Str::limit($order->shipping_address ?? 'Alamat belum diisi', 60) }}</p>
                        <p class="mt-1 text-[11px] text-slate-400">{{ \Carbon\Carbon::parse($order->ordered_at ?? $order->created_at)->translatedFormat('d M Y') }}</p>
                    </div>
                    <p class="shrink-0 text-sm font-bold text-slate-900">Rp {{ number_format($order->total_price,0,',','.') }}</p>
                </div>
                <div class="mt-3 flex items-center gap-2">
                    <a href="{{ route('admin.orders.show',$order) }}" class="flex h-11 flex-1 items-center justify-center gap-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50"><span class="material-symbols-outlined text-base">visibility</span>Lihat</a>
                    @if($order->status==='pending')
                        <form action="{{ route('admin.orders.update-status',$order) }}" method="POST" class="flex-1" onsubmit="return confirm('Tandai pesanan #{{ $order->invoice_code }} sebagai selesai? Dana akan diteruskan ke penjual dan pesanan tidak bisa dikembalikan ke status sebelumnya.');">
                            @csrf
                            <input type="hidden" name="status" value="finished">
                            <button type="submit" class="flex h-11 w-full items-center justify-center gap-1.5 rounded-lg border border-emerald-200 text-xs font-semibold text-emerald-700 hover:bg-emerald-50"><span class="material-symbols-outlined text-base">check_circle</span>Selesai</button>
                        </form>
                    @endif
                    @if(in_array($order->status,['pending','packed','sent']))
                        <form action="{{ route('admin.orders.cancel',$order) }}" method="POST" onsubmit="return confirm('Batalkan pesanan #{{ $order->invoice_code }}? Stok, poin, dan kuota kupon akan dikembalikan.');">
                            @csrf
                            <button type="submit" title="Batalkan pesanan" aria-label="Batalkan pesanan #{{ $order->invoice_code }}" class="flex h-11 w-11 items-center justify-center rounded-lg border border-rose-200 text-rose-700 hover:bg-rose-50"><span class="material-symbols-outlined text-lg">cancel</span></button>
                        </form>
                    @endif
                </div>
            </div>
        @empty
            <div class="px-4 py-12 text-center">
                <span class="material-symbols-outlined text-4xl text-slate-300" aria-hidden="true">search_off</span>
                <p class="mt-2 text-sm font-semibold text-slate-700">{{ $search !== '' ? 'Pesanan tidak ditemukan' : 'Belum ada pesanan' }}</p>
                <p class="mt-1 text-xs text-slate-500">{{ $search !== '' ? 'Coba kata kunci lain atau hapus pencarian.' : 'Pesanan baru akan muncul di sini.' }}</p>
                @if($search !== '')
                    <a href="{{ route('admin.orders.index', request('status') ? ['status' => request('status')] : []) }}" class="mt-4 inline-flex h-11 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-xs font-semibold text-slate-700 hover:bg-slate-50">Hapus pencarian</a>
                @endif
            </div>
        @endforelse
    </div>

    <div class="hidden overflow-x-auto lg:block"><table class="w-full text-left"><thead class="border-b border-slate-200 bg-slate-100"><tr><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">No. Invoice</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Tanggal</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Pelanggan</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Alamat Pengiriman</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Jumlah</th><th class="px-6 py-4 text-xs font-semibold uppercase tracking-wider text-slate-700">Status</th><th class="px-6 py-4 text-right text-xs font-semibold uppercase tracking-wider text-slate-700">Aksi</th></tr></thead>
    <tbody class="divide-y divide-slate-100">
    @forelse($orders as $order)
        <tr class="bg-white hover:bg-slate-50"><td class="px-6 py-4 text-sm font-bold text-slate-900">#{{ $order->invoice_code }}</td><td class="whitespace-nowrap px-6 py-4 text-sm text-slate-600">{{ \Carbon\Carbon::parse($order->ordered_at ?? $order->created_at)->translatedFormat('d M Y') }}</td><td class="px-6 py-4"><span class="text-sm font-semibold text-slate-800">{{ $order->customer_name ?? $order->user->name ?? 'Tidak diketahui' }}</span></td><td class="px-6 py-4 text-sm text-slate-600">{{ Str::limit($order->shipping_address ?? 'Alamat belum diisi',40) }}</td><td class="whitespace-nowrap px-6 py-4 text-right text-sm font-bold text-slate-900">Rp {{ number_format($order->total_price,0,',','.') }}</td><td class="px-6 py-4"><span class="rounded-full px-3 py-1 text-xs font-bold {{ $order->status==='finished'?'bg-emerald-50 text-emerald-700':($order->status==='pending'?'bg-amber-50 text-amber-700':($order->status==='cancelled'?'bg-rose-50 text-rose-700':'bg-slate-100 text-slate-700')) }}">{{ \App\Support\StatusLabel::label($order->status) }}</span></td><td class="px-6 py-4 text-right"><div class="flex justify-end gap-2"><a href="{{ route('admin.orders.show',$order) }}" title="Lihat detail" aria-label="Lihat detail pesanan #{{ $order->invoice_code }}" class="flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100 hover:text-indigo-700"><span class="material-symbols-outlined text-lg">visibility</span></a>@if($order->status==='pending')<form action="{{ route('admin.orders.update-status',$order) }}" method="POST" onsubmit="return confirm('Tandai pesanan #{{ $order->invoice_code }} sebagai selesai? Dana akan diteruskan ke penjual dan pesanan tidak bisa dikembalikan ke status sebelumnya.');">@csrf<input type="hidden" name="status" value="finished"><button type="submit" title="Tandai selesai" aria-label="Tandai pesanan #{{ $order->invoice_code }} selesai" class="flex h-11 w-11 items-center justify-center rounded-lg border border-emerald-200 text-emerald-700 hover:bg-emerald-50"><span class="material-symbols-outlined text-lg">check_circle</span></button></form>@endif
@if(in_array($order->status,['pending','packed','sent']))<form action="{{ route('admin.orders.cancel',$order) }}" method="POST" onsubmit="return confirm('Batalkan pesanan #{{ $order->invoice_code }}? Stok, poin, dan kuota kupon akan dikembalikan.');">@csrf<button type="submit" title="Batalkan pesanan" aria-label="Batalkan pesanan #{{ $order->invoice_code }}" class="flex h-11 w-11 items-center justify-center rounded-lg border border-rose-200 text-rose-700 hover:bg-rose-50"><span class="material-symbols-outlined text-lg">cancel</span></button></form>@endif</div></td></tr>
    @empty
        <tr><td colspan="7" class="px-6 py-12 text-center">
            <span class="material-symbols-outlined text-4xl text-slate-300" aria-hidden="true">search_off</span>
            <p class="mt-2 text-sm font-semibold text-slate-700">{{ $search !== '' ? 'Pesanan tidak ditemukan' : 'Belum ada pesanan' }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ $search !== '' ? 'Coba kata kunci lain atau hapus pencarian.' : 'Pesanan baru akan muncul di sini.' }}</p>
            @if($search !== '')
                <a href="{{ route('admin.orders.index', request('status') ? ['status' => request('status')] : []) }}" class="mt-4 inline-flex h-11 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-xs font-semibold text-slate-700 hover:bg-slate-50">Hapus pencarian</a>
            @endif
        </td></tr>
    @endforelse
    </tbody></table></div>
    @if($orders->hasPages())<div class="border-t border-slate-100 px-6 py-4">{{ $orders->links() }}</div>@endif
</section>

<div class="mt-6 grid grid-cols-2 gap-3 lg:grid-cols-4 lg:gap-4">
    @foreach([['Total Pesanan',$totalOrders,'indigo'],['Menunggu',$pendingOrders,'amber'],['Selesai',$completedOrders,'emerald'],['Total Pendapatan','Rp '.number_format($totalRevenue??0,0,',','.'),'indigo']] as $stat)
    <div class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm lg:p-5"><p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p><h3 class="mt-1 break-words text-base font-bold text-slate-900 lg:text-xl">{{ $stat[1] }}</h3></div>
    @endforeach
</div>
@endsection
