@extends('layouts.admin')

@section('title','Pengiriman & Lacak Pesanan')

@section('content')
@php
    $tabs = [
        ['Semua', 'all', $totalShipments],
        ['Perlu Dikemas', 'to_pack', $awaitingPack],
        ['Dalam Perjalanan', 'in_transit', $inTransit],
        ['Diterima', 'delivered', $delivered],
        ['Belum Dibayar', 'unpaid', $unpaid],
        ['Kendala/Refund', 'problem', $issues],
    ];
    $isPaid = fn ($order) => $order->paid_at !== null || in_array(strtolower((string) $order->payment_status), ['paid','settlement','capture','success','settled'], true);
@endphp

<div class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div>
        <p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Logistik &amp; lacak pesanan</p>
        <h1 class="text-3xl font-bold tracking-tight text-slate-900">Pengiriman</h1>
        <p class="mt-2 max-w-2xl text-sm text-slate-500">Pantau pembayaran 24 jam, pengemasan, kurir, nomor resi, milestone pengiriman, refund, dan sinkronisasi dengan aplikasi pembeli.</p>
    </div>
    <a href="{{ route('admin.orders.index') }}" class="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
        <span class="material-symbols-outlined text-lg">receipt_long</span> Semua Pesanan
    </a>
</div>

<div class="mb-6 grid grid-cols-2 gap-3 lg:grid-cols-6 lg:gap-4">
    @foreach([
        ['Total Pengiriman', $totalShipments, 'local_shipping', 'text-indigo-700 bg-indigo-50'],
        ['Perlu Dikemas', $awaitingPack, 'inventory_2', 'text-amber-700 bg-amber-50'],
        ['Dalam Perjalanan', $inTransit, 'route', 'text-sky-700 bg-sky-50'],
        ['Diterima', $delivered, 'task_alt', 'text-emerald-700 bg-emerald-50'],
        ['Belum Dibayar', $unpaid, 'schedule', 'text-rose-700 bg-rose-50'],
        ['Kendala/Refund', $issues, 'report', 'text-slate-700 bg-slate-100'],
    ] as $stat)
        <div class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
            <span class="material-symbols-outlined mb-3 inline-flex h-9 w-9 items-center justify-center rounded-lg {{ $stat[3] }} text-xl">{{ $stat[2] }}</span>
            <p class="text-xs font-semibold text-slate-500">{{ $stat[0] }}</p>
            <h3 class="mt-1 text-2xl font-bold tracking-tight text-slate-900">{{ $stat[1] }}</h3>
        </div>
    @endforeach
</div>

<div class="mb-6 flex flex-wrap gap-2">
    @foreach($tabs as $tab)
        <a href="{{ route('admin.shipping.index', array_filter(['status' => $tab[1] === 'all' ? null : $tab[1], 'q' => $search, 'courier' => $courier])) }}"
           class="{{ $status === $tab[1] ? 'border-slate-900 bg-slate-900 text-white' : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50' }} flex h-11 shrink-0 items-center gap-2 rounded-lg border px-4 text-sm font-semibold">
            {{ $tab[0] }}
            <span class="{{ $status === $tab[1] ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600' }} rounded px-1.5 py-0.5 text-xs">{{ $tab[2] }}</span>
        </a>
    @endforeach
</div>

<form method="GET" action="{{ route('admin.shipping.index') }}" class="mb-5 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
    <input type="hidden" name="status" value="{{ $status }}">
    <div class="grid gap-3 sm:grid-cols-[1fr_200px_auto] sm:items-end">
        <div>
            <label for="ship-search" class="block text-xs font-semibold text-slate-600">Cari invoice, pembeli, kurir, atau resi</label>
            <div class="relative mt-1.5">
                <span class="pointer-events-none absolute inset-y-0 left-3 flex items-center text-slate-400"><span class="material-symbols-outlined text-lg">search</span></span>
                <input id="ship-search" name="q" type="search" value="{{ $search }}" autocomplete="off" placeholder="Contoh: TRF2026, Budi, JNE, JP123..." class="h-11 w-full rounded-lg border border-slate-300 bg-white pl-10 pr-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:ring-indigo-500">
            </div>
        </div>
        <div>
            <label for="courier-filter" class="block text-xs font-semibold text-slate-600">Kurir</label>
            <select id="courier-filter" name="courier" class="mt-1.5 h-11 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-900 focus:border-indigo-500 focus:ring-indigo-500">
                <option value="">Semua kurir</option>
                @foreach($couriers as $courierName)
                    <option value="{{ $courierName }}" @selected(strtolower($courier) === strtolower($courierName))>{{ strtoupper($courierName) }}</option>
                @endforeach
            </select>
        </div>
        <div class="flex gap-2">
            <button type="submit" class="inline-flex h-11 flex-1 items-center justify-center gap-2 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800 sm:flex-none"><span class="material-symbols-outlined text-lg">search</span> Cari</button>
            <a href="{{ route('admin.shipping.index') }}" class="inline-flex h-11 items-center justify-center rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">Reset</a>
        </div>
    </div>
</form>

<section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
    <div class="overflow-x-auto">
        <table class="min-w-[1080px] w-full text-left text-sm">
            <thead class="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                    <th class="px-5 py-3 font-semibold">Pesanan</th>
                    <th class="px-4 py-3 font-semibold">Pembeli / Penjual</th>
                    <th class="px-4 py-3 font-semibold">Pembayaran</th>
                    <th class="px-4 py-3 font-semibold">Kurir &amp; Resi</th>
                    <th class="px-4 py-3 font-semibold">Milestone</th>
                    <th class="px-4 py-3 font-semibold">Status</th>
                    <th class="px-5 py-3 text-right font-semibold">Aksi</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
                @forelse($orders as $order)
                    @php
                        $paid = $isPaid($order);
                        $deadline = $order->payment_deadline ? \Carbon\Carbon::parse($order->payment_deadline) : null;
                        $sellerNames = $order->details->map(fn ($detail) => $detail->product?->seller?->name)->filter()->unique()->take(2)->implode(', ');
                        $statusClass = match ($order->status) {
                            'finished' => 'bg-emerald-50 text-emerald-700 border-emerald-200',
                            'sent' => 'bg-sky-50 text-sky-700 border-sky-200',
                            'packed' => 'bg-amber-50 text-amber-700 border-amber-200',
                            'cancelled' => 'bg-rose-50 text-rose-700 border-rose-200',
                            default => 'bg-slate-100 text-slate-700 border-slate-200',
                        };
                    @endphp
                    <tr class="align-top hover:bg-slate-50/60">
                        <td class="px-5 py-4">
                            <p class="font-mono text-xs font-bold text-indigo-700">{{ $order->invoice_code }}</p>
                            <p class="mt-1 text-xs text-slate-500">{{ $order->ordered_at?->format('d M Y H:i') ?? $order->created_at?->format('d M Y H:i') }}</p>
                            <p class="mt-1 text-xs font-semibold text-slate-700">Rp {{ number_format((float) $order->total_price, 0, ',', '.') }}</p>
                            <p class="mt-1 text-[11px] text-slate-400">{{ $order->details->sum('quantity') }} item</p>
                        </td>
                        <td class="px-4 py-4">
                            <p class="font-semibold text-slate-800">{{ $order->customer_name ?? $order->user?->name ?? '-' }}</p>
                            <p class="mt-0.5 text-xs text-slate-500">{{ $order->customer_phone ?? $order->user?->phone ?? '-' }}</p>
                            <p class="mt-1 max-w-[210px] text-[11px] leading-relaxed text-slate-400">{{ \Illuminate\Support\Str::limit($order->shipping_address ?? '-', 95) }}</p>
                            @if($sellerNames)
                                <p class="mt-1 text-[11px] text-slate-500">Penjual: {{ $sellerNames }}</p>
                            @endif
                        </td>
                        <td class="px-4 py-4">
                            <span class="inline-flex rounded-full border px-2 py-1 text-[11px] font-bold {{ $paid ? 'border-emerald-200 bg-emerald-50 text-emerald-700' : 'border-rose-200 bg-rose-50 text-rose-700' }}">
                                {{ $paid ? 'LUNAS' : 'BELUM BAYAR' }}
                            </span>
                            <p class="mt-2 text-[11px] text-slate-500">{{ \App\Support\StatusLabel::label($order->payment_status ?? 'pending') }}</p>
                            @if(!$paid && $order->status === 'pending')
                                @if($deadline)
                                    <p class="mt-1 text-[11px] font-semibold {{ $deadline->isPast() ? 'text-rose-600' : 'text-amber-600' }}">
                                        {{ $deadline->isPast() ? 'Batas bayar terlewat' : 'Bayar sebelum ' . $deadline->format('d M H:i') }}
                                    </p>
                                @endif
                            @endif
                        </td>
                        <td class="px-4 py-4">
                            @if($order->courier)
                                <p class="font-bold text-slate-800">{{ strtoupper($order->courier) }}</p>
                                @if($order->courier_service)<p class="text-xs text-slate-500">{{ $order->courier_service }}</p>@endif
                            @else
                                <p class="text-xs text-slate-400">Kurir belum dipilih</p>
                            @endif
                            @if($order->tracking_number)
                                <div class="mt-1 flex items-center gap-1.5">
                                    <span class="max-w-[150px] truncate font-mono text-xs font-bold text-indigo-700">{{ $order->tracking_number }}</span>
                                    <button type="button" onclick="copyResi(this)" data-resi="{{ $order->tracking_number }}" class="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700" title="Salin resi">
                                        <span class="material-symbols-outlined text-base">content_copy</span>
                                    </button>
                                </div>
                            @else
                                <p class="mt-1 text-xs text-slate-400">Resi belum ada</p>
                            @endif
                        </td>
                        <td class="px-4 py-4">
                            <div class="flex items-center gap-1">
                                @foreach([['P', $order->ordered_at, 'Pesan'], ['K', $order->packed_at, 'Kemas'], ['S', $order->sent_at, 'Kirim'], ['D', $order->finished_at, 'Terima']] as $milestone)
                                    <span class="inline-flex h-6 w-6 items-center justify-center rounded-full text-[10px] font-bold {{ $milestone[1] ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-400' }}" title="{{ $milestone[2] }}{{ $milestone[1] ? ': ' . $milestone[1]->format('d M H:i') : ' belum' }}">{{ $milestone[0] }}</span>
                                    @if(!$loop->last)<span class="h-px w-3 bg-slate-200"></span>@endif
                                @endforeach
                            </div>
                            <p class="mt-2 text-[11px] text-slate-500">
                                {{ match (true) {
                                    $order->status === 'finished' => 'Paket diterima pembeli',
                                    $order->status === 'sent' => 'Sedang menuju pembeli',
                                    $order->status === 'packed' => 'Siap diserahkan ke kurir',
                                    $order->status === 'cancelled' => 'Dibatalkan / dikembalikan',
                                    $paid => 'Menunggu penjual mengemas',
                                    default => 'Menunggu pembayaran',
                                } }}
                            </p>
                        </td>
                        <td class="px-4 py-4">
                            <span class="inline-flex rounded-full border px-2 py-1 text-[11px] font-bold {{ $statusClass }}">{{ \App\Support\StatusLabel::label($order->status) }}</span>
                            @if(in_array(strtolower((string) $order->payment_status), ['refunded','refund','chargeback'], true) || $order->status === 'cancelled')
                                <p class="mt-2 text-[11px] font-semibold text-rose-600">Perlu tindak lanjut refund</p>
                            @endif
                        </td>
                        <td class="px-5 py-4 text-right">
                            <a href="{{ route('admin.orders.show', $order->id) }}" class="inline-flex items-center gap-1 rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50">
                                <span class="material-symbols-outlined text-base">visibility</span> Detail
                            </a>
                            @if($paid && !in_array($order->status, ['finished','cancelled','expired'], true))
                                <details class="mt-2 text-left">
                                    <summary class="cursor-pointer list-none rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-2 text-xs font-semibold text-indigo-700 hover:bg-indigo-100">Atur kirim</summary>
                                    <form method="POST" action="{{ route('admin.orders.shipping', $order) }}" class="mt-2 w-56 rounded-lg border border-slate-200 bg-white p-3 shadow-lg">
                                        @csrf
                                        <label class="block text-[11px] font-semibold text-slate-600">Kurir</label>
                                        <input name="courier" value="{{ old('courier', $order->courier) }}" placeholder="JNE / J&T / SiCepat" class="mt-1 h-9 w-full rounded-md border border-slate-300 px-2 text-xs">
                                        <label class="mt-2 block text-[11px] font-semibold text-slate-600">Layanan</label>
                                        <input name="courier_service" value="{{ old('courier_service', $order->courier_service) }}" placeholder="REG / YES" class="mt-1 h-9 w-full rounded-md border border-slate-300 px-2 text-xs">
                                        <label class="mt-2 block text-[11px] font-semibold text-slate-600">No. resi</label>
                                        <input name="tracking_number" value="{{ old('tracking_number', $order->tracking_number) }}" placeholder="Nomor resi" class="mt-1 h-9 w-full rounded-md border border-slate-300 px-2 text-xs">
                                        <label class="mt-2 block text-[11px] font-semibold text-slate-600">Status</label>
                                        <select name="status" class="mt-1 h-9 w-full rounded-md border border-slate-300 px-2 text-xs">
                                            <option value="packed" @selected($order->status === 'packed')>Dikemas</option>
                                            <option value="sent" @selected($order->status === 'sent')>Dikirim</option>
                                        </select>
                                        <button type="submit" class="mt-3 inline-flex h-9 w-full items-center justify-center rounded-md bg-slate-900 text-xs font-bold text-white hover:bg-slate-800">Simpan</button>
                                        <p class="mt-2 text-[10px] leading-relaxed text-slate-400">Status Dikirim mewajibkan kurir dan resi. Pembeli otomatis mendapat notifikasi.</p>
                                    </form>
                                </details>
                            @endif
                        </td>
                    </tr>
                @empty
                    <tr>
                        <td colspan="7" class="px-6 py-14 text-center">
                            <span class="material-symbols-outlined text-4xl text-slate-300">local_shipping</span>
                            <p class="mt-3 text-sm font-semibold text-slate-700">Belum ada pengiriman pada filter ini.</p>
                            <p class="mt-1 text-xs text-slate-500">Coba ganti tab, kurir, atau kata pencarian.</p>
                        </td>
                    </tr>
                @endforelse
            </tbody>
        </table>
    </div>
    @if($orders->hasPages())
        <div class="border-t border-slate-100 px-6 py-4">{{ $orders->links() }}</div>
    @endif
</section>

<div class="mt-5 rounded-xl border border-indigo-100 bg-indigo-50/60 p-4 text-xs leading-relaxed text-indigo-900">
    <strong>Sinkronisasi:</strong> resi dan status yang disimpan di sini langsung terlihat pada detail pesanan, riwayat, dan pelacakan di aplikasi Android. Pembeli tetap harus menekan <em>Konfirmasi Barang Diterima</em> (atau admin menyelesaikan pesanan) sebelum saldo escrow penjual dirilis dan poin diberikan.
</div>

<script>
    function copyResi(button) {
        const value = button.dataset.resi || '';
        const done = () => {
            const original = button.innerHTML;
            button.innerHTML = '<span class="material-symbols-outlined text-base">check</span>';
            setTimeout(() => { button.innerHTML = original; }, 1200);
        };
        if (navigator.clipboard && window.isSecureContext) {
            navigator.clipboard.writeText(value).then(done).catch(() => fallbackCopy(value, done));
        } else {
            fallbackCopy(value, done);
        }
    }
    function fallbackCopy(value, done) {
        const area = document.createElement('textarea');
        area.value = value;
        area.style.position = 'fixed';
        area.style.opacity = '0';
        document.body.appendChild(area);
        area.select();
        try { document.execCommand('copy'); done(); } catch (e) { alert('Resi: ' + value); }
        document.body.removeChild(area);
    }
</script>
@endsection
