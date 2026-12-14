@extends('layouts.admin')

@section('title', 'Detail Lelang')

@section('content')
@php
    $statusTones = [
        'active' => 'bg-emerald-50 text-emerald-700',
        'pending_review' => 'bg-amber-50 text-amber-700',
        'ended' => 'bg-indigo-50 text-indigo-700',
        'sold' => 'bg-emerald-50 text-emerald-700',
        'unsold' => 'bg-slate-100 text-slate-600',
        'cancelled' => 'bg-rose-50 text-rose-700',
        'rejected' => 'bg-rose-50 text-rose-700',
    ];
    $bidTones = [
        'active' => 'bg-emerald-50 text-emerald-700',
        'outbid' => 'bg-slate-100 text-slate-600',
        'won' => 'bg-indigo-50 text-indigo-700',
        'expired' => 'bg-amber-50 text-amber-700',
        'cancelled' => 'bg-rose-50 text-rose-700',
    ];
    $bidLabels = [
        'active' => 'Tertinggi',
        'won' => 'Pemenang',
        'outbid' => 'Tersalip',
        'expired' => 'Kedaluwarsa',
        'cancelled' => 'Dibatalkan',
    ];
@endphp

<div class="mb-6 flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
    <a href="{{ route('admin.auctions.index') }}" class="inline-flex min-h-11 items-center gap-2 text-sm font-semibold text-slate-600 hover:text-indigo-700">
        <span class="material-symbols-outlined text-lg" aria-hidden="true">arrow_back</span>
        Kembali ke perlelangan
    </a>
    <a href="{{ route('admin.auctions.index', ['status' => 'pending_review']) }}" class="inline-flex min-h-11 items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
        <span class="material-symbols-outlined text-lg" aria-hidden="true">fact_check</span>
        Antrean moderasi
    </a>
</div>

<div class="grid gap-5 xl:grid-cols-[minmax(0,1.35fr)_minmax(320px,.65fr)]">
    <div class="space-y-5">
        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="flex flex-col gap-5 p-5 sm:flex-row sm:items-start">
                <img src="{{ $auction->product?->image_url ? asset(ltrim($auction->product->image_url, '/')) : asset('images/logo.png') }}" alt="{{ $auction->product?->name ?? 'Produk lelang' }}" class="h-32 w-full shrink-0 rounded-xl bg-slate-100 object-cover sm:h-28 sm:w-28">
                <div class="min-w-0 flex-1">
                    <div class="flex flex-wrap items-start justify-between gap-2">
                        <div class="min-w-0">
                            <h1 class="break-words text-2xl font-bold tracking-tight text-slate-900">{{ $auction->product?->name ?? 'Produk dihapus' }}</h1>
                            <p class="mt-1 text-sm text-slate-500">Lelang #{{ $auction->id }} &middot; Ronde {{ $auction->round }} &middot; {{ $auction->product?->category?->name ?? 'Tanpa kategori' }}</p>
                        </div>
                        <div class="flex flex-wrap items-center gap-2">
                            <span class="rounded-full px-3 py-1 text-xs font-bold {{ $statusTones[$auction->status] ?? 'bg-slate-100 text-slate-600' }}">{{ $auction->status_label }}</span>
                            @php($isPaid = in_array(strtoupper((string) $auction->order?->payment_status), ['PAID', 'SETTLEMENT', 'CAPTURE'], true))
                            @php($isCancelledOrder = $auction->order?->status === 'cancelled')
                            @if($isCancelledOrder)
                                <span class="rounded-full bg-rose-50 px-3 py-1 text-xs font-bold text-rose-700">Pesanan dibatalkan</span>
                            @elseif($auction->status === 'ended' && !$isPaid)
                                <span class="rounded-full bg-amber-50 px-3 py-1 text-xs font-bold text-amber-700">Belum dibayar</span>
                            @elseif($auction->status === 'sold' || $isPaid)
                                <span class="rounded-full bg-emerald-50 px-3 py-1 text-xs font-bold text-emerald-700">Lunas</span>
                            @endif
                        </div>
                    </div>
                    <div class="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
                        <div class="rounded-lg bg-slate-50 p-3">
                            <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Harga saat ini</p>
                            <p class="mt-1 text-sm font-bold text-slate-900">Rp {{ number_format($auction->current_price, 0, ',', '.') }}</p>
                        </div>
                        <div class="rounded-lg bg-slate-50 p-3">
                            <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Bid</p>
                            <p class="mt-1 text-sm font-bold text-slate-900">{{ number_format($auction->bids_count) }}</p>
                        </div>
                        <div class="rounded-lg bg-slate-50 p-3">
                            <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Pemantau</p>
                            <p class="mt-1 text-sm font-bold text-slate-900">{{ number_format($watcherCount) }}</p>
                        </div>
                        <div class="rounded-lg bg-slate-50 p-3">
                            <p class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Dilihat</p>
                            <p class="mt-1 text-sm font-bold text-slate-900">{{ number_format((int) $auction->view_count) }}x</p>
                        </div>
                    </div>
                    <div class="mt-4 flex flex-wrap gap-2">
                        @if($auction->order_id)
                            <a href="{{ route('admin.orders.show', $auction->order_id) }}" class="inline-flex min-h-10 items-center gap-1.5 rounded-lg border border-indigo-200 bg-indigo-50 px-3 text-xs font-bold text-indigo-700 hover:bg-indigo-100">Pesanan pemenang</a>
                        @endif
                    </div>
                </div>
            </div>
            <div class="grid gap-4 border-t border-slate-100 p-5 sm:grid-cols-2">
                <div>
                    <h2 class="text-sm font-bold text-slate-900">Rincian lelang</h2>
                    <dl class="mt-3 space-y-2 text-sm">
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Harga awal</dt><dd class="font-semibold text-slate-900">Rp {{ number_format($auction->start_price, 0, ',', '.') }}</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Kelipatan bid</dt><dd class="font-semibold text-slate-900">Rp {{ number_format($auction->min_increment, 0, ',', '.') }}</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Beli langsung</dt><dd class="font-semibold text-slate-900">{{ $auction->buyout_price ? 'Rp ' . number_format($auction->buyout_price, 0, ',', '.') : 'Tidak tersedia' }}</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Durasi</dt><dd class="font-semibold text-slate-900">{{ $auction->duration_days }} hari</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Perpanjangan</dt><dd class="font-semibold text-slate-900">{{ $auction->extension_count }}x</dd></div>
                    </dl>
                </div>
                <div>
                    <h2 class="text-sm font-bold text-slate-900">Jadwal</h2>
                    <dl class="mt-3 space-y-2 text-sm">
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Mulai</dt><dd class="text-right font-semibold text-slate-900">{{ $auction->starts_at?->format('d/m/Y H:i') ?? '-' }}</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Berakhir</dt><dd class="text-right font-semibold text-slate-900">{{ $auction->ends_at?->format('d/m/Y H:i') ?? '-' }}</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Batas bayar</dt><dd class="text-right font-semibold text-slate-900">{{ $auction->payment_deadline?->format('d/m/Y H:i') ?? '-' }}</dd></div>
                        <div class="flex justify-between gap-4"><dt class="text-slate-500">Ditutup</dt><dd class="text-right font-semibold text-slate-900">{{ $auction->closed_at?->format('d/m/Y H:i') ?? '-' }}</dd></div>
                    </dl>
                </div>
            </div>
        </section>

        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="flex items-center justify-between gap-3 border-b border-slate-100 px-5 py-4">
                <div>
                    <h2 class="text-base font-bold text-slate-900">Riwayat bid</h2>
                    <p class="mt-1 text-xs text-slate-500">Maksimal 100 bid terbaru ditampilkan.</p>
                </div>
                <span class="rounded-full bg-slate-100 px-2.5 py-1 text-[10px] font-bold text-slate-600">{{ number_format($auction->bids_count) }} total</span>
            </div>
            <div class="divide-y divide-slate-100 sm:hidden">
                @forelse($bids as $bid)
                    <div class="p-4">
                        <div class="flex items-start justify-between gap-3">
                            <div class="min-w-0">
                                <p class="truncate text-sm font-bold text-slate-900">{{ $bid->user?->name ?? 'Pengguna dihapus' }}</p>
                                <p class="mt-0.5 text-xs text-slate-500">{{ $bid->created_at?->format('d/m/Y H:i:s') }}</p>
                            </div>
                            <p class="shrink-0 text-sm font-bold text-slate-900">Rp {{ number_format($bid->amount, 0, ',', '.') }}</p>
                        </div>
                        <div class="mt-2 flex flex-wrap gap-1.5">
                            <span class="rounded-full px-2 py-0.5 text-[10px] font-bold {{ $bidTones[$bid->status] ?? 'bg-slate-100 text-slate-600' }}">{{ $bidLabels[$bid->status] ?? ucfirst($bid->status) }}</span>
                            @if($bid->is_buyout)<span class="rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] font-bold text-indigo-700">Beli langsung</span>@endif
                        </div>
                    </div>
                @empty
                    <div class="px-4 py-10 text-center">
                        <span class="material-symbols-outlined text-3xl text-slate-300" aria-hidden="true">gavel</span>
                        <p class="mt-2 text-sm font-semibold text-slate-700">Belum ada bid</p>
                    </div>
                @endforelse
            </div>
            <div class="hidden overflow-x-auto sm:block">
                <table class="w-full text-left">
                    <thead class="border-b border-slate-200 bg-slate-100">
                        <tr>
                            <th class="px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Penawar</th>
                            <th class="px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Nominal</th>
                            <th class="px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Status</th>
                            <th class="px-5 py-3 text-xs font-semibold uppercase tracking-wider text-slate-700">Waktu</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-slate-100">
                    @forelse($bids as $bid)
                        <tr class="bg-white hover:bg-slate-50">
                            <td class="px-5 py-3">
                                <p class="text-sm font-semibold text-slate-900">{{ $bid->user?->name ?? 'Pengguna dihapus' }}</p>
                                <p class="mt-0.5 text-xs text-slate-500">{{ $bid->user?->email ?? '-' }}</p>
                            </td>
                            <td class="whitespace-nowrap px-5 py-3 text-sm font-bold text-slate-900">Rp {{ number_format($bid->amount, 0, ',', '.') }}</td>
                            <td class="px-5 py-3">
                                <span class="rounded-full px-2.5 py-1 text-xs font-bold {{ $bidTones[$bid->status] ?? 'bg-slate-100 text-slate-600' }}">{{ $bidLabels[$bid->status] ?? ucfirst($bid->status) }}</span>
                                @if($bid->is_buyout)<span class="ml-1 rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] font-bold text-indigo-700">BIN</span>@endif
                            </td>
                            <td class="whitespace-nowrap px-5 py-3 text-sm text-slate-600">{{ $bid->created_at?->format('d/m/Y H:i:s') }}</td>
                        </tr>
                    @empty
                        <tr><td colspan="4" class="px-5 py-10 text-center text-sm text-slate-500">Belum ada bid pada lelang ini.</td></tr>
                    @endforelse
                    </tbody>
                </table>
            </div>
        </section>
    </div>

    <div class="space-y-5">
        <section class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 class="text-base font-bold text-slate-900">Aksi admin</h2>
            <p class="mt-1 text-xs text-slate-500">Setujui, tolak dengan alasan, tutup lelang live, batalkan lelang aktif, atau tayangkan ulang lelang yang gagal.</p>
            <div class="mt-4 space-y-3">
                @if(in_array($auction->status, ['pending_review', 'rejected'], true))
                    <form method="POST" action="{{ route('admin.auctions.approve', $auction) }}">
                        @csrf
                        <button class="inline-flex min-h-11 w-full items-center justify-center gap-2 rounded-lg bg-emerald-600 px-4 text-sm font-bold text-white hover:bg-emerald-700">
                            <span class="material-symbols-outlined text-lg" aria-hidden="true">check_circle</span>
                            Setujui &amp; tayangkan
                        </button>
                    </form>
                @endif

                @if($auction->status === 'active')
                    <form method="POST" action="{{ route('admin.auctions.close', $auction) }}" onsubmit="return confirm('Tutup lelang sekarang dan proses pemenang?')">
                        @csrf
                        <button class="inline-flex min-h-11 w-full items-center justify-center gap-2 rounded-lg border border-amber-300 bg-amber-50 px-4 text-sm font-bold text-amber-700 hover:bg-amber-100">
                            <span class="material-symbols-outlined text-lg" aria-hidden="true">flag</span>
                            Tutup lelang sekarang
                        </button>
                    </form>
                    <details class="rounded-lg border border-rose-200 bg-rose-50/50 p-3">
                        <summary class="cursor-pointer text-xs font-bold text-rose-700">Batalkan lelang aktif</summary>
                        <form method="POST" action="{{ route('admin.auctions.cancel', $auction) }}" class="mt-3 space-y-2" onsubmit="return confirm('Batalkan lelang ini? Semua penawar akan mendapat notifikasi.')">
                            @csrf
                            <label for="cancellation_reason" class="block text-xs font-semibold text-slate-700">Alasan pembatalan</label>
                            <textarea id="cancellation_reason" name="cancellation_reason" rows="3" required class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900" placeholder="Contoh: barang rusak/tidak sesuai deskripsi">{{ old('cancellation_reason') }}</textarea>
                            @error('cancellation_reason')<p class="text-xs font-semibold text-rose-700">{{ $message }}</p>@enderror
                            <button class="inline-flex min-h-10 w-full items-center justify-center rounded-lg bg-rose-600 px-3 text-xs font-bold text-white hover:bg-rose-700">Batalkan lelang</button>
                        </form>
                    </details>
                @endif

                @if($auction->canBeRelisted())
                    <form method="POST" action="{{ route('admin.auctions.relist', $auction) }}" onsubmit="return confirm('Tayangkan ulang lelang ini dengan ronde baru?')">
                        @csrf
                        <button class="inline-flex min-h-11 w-full items-center justify-center gap-2 rounded-lg bg-indigo-700 px-4 text-sm font-bold text-white hover:bg-indigo-800">
                            <span class="material-symbols-outlined text-lg" aria-hidden="true">restart_alt</span>
                            Tayangkan ulang lelang
                        </button>
                    </form>
                @endif

                @if(in_array($auction->status, ['pending_review', 'rejected'], true))
                    <details class="rounded-lg border border-rose-200 bg-rose-50/50 p-3">
                        <summary class="cursor-pointer text-xs font-bold text-rose-700">Tolak lelang</summary>
                        <form method="POST" action="{{ route('admin.auctions.reject', $auction) }}" class="mt-3 space-y-2">
                            @csrf
                            <label for="rejection_reason" class="block text-xs font-semibold text-slate-700">Alasan penolakan</label>
                            <textarea id="rejection_reason" name="rejection_reason" rows="3" required class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900" placeholder="Jelaskan alasan agar penjual dapat memperbaiki">{{ old('rejection_reason', $auction->rejection_reason) }}</textarea>
                            @error('rejection_reason')<p class="text-xs font-semibold text-rose-700">{{ $message }}</p>@enderror
                            <button class="inline-flex min-h-10 w-full items-center justify-center rounded-lg bg-rose-600 px-3 text-xs font-bold text-white hover:bg-rose-700">Kirim penolakan</button>
                        </form>
                    </details>
                @endif

                @if(!in_array($auction->status, ['pending_review', 'rejected', 'active', 'unsold', 'cancelled'], true))
                    <div class="rounded-lg bg-slate-50 px-3 py-3 text-xs text-slate-500">Tidak ada aksi moderasi untuk status ini. Pantau pesanan pemenang melalui menu Pesanan.</div>
                @endif
            </div>
        </section>

        <section class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 class="text-base font-bold text-slate-900">Penjual</h2>
            <div class="mt-3 flex items-center gap-3">
                <div class="flex h-10 w-10 items-center justify-center rounded-full bg-indigo-100 text-sm font-bold text-indigo-700">{{ strtoupper(substr($auction->seller?->name ?? '?', 0, 2)) }}</div>
                <div class="min-w-0">
                    <p class="truncate text-sm font-bold text-slate-900">{{ $auction->seller?->name ?? 'Penjual dihapus' }}</p>
                    <p class="truncate text-xs text-slate-500">{{ $auction->seller?->email ?? '-' }}</p>
                </div>
            </div>
            @if($auction->seller)
                <a href="{{ route('admin.customers.show', $auction->seller_id) }}" class="mt-4 inline-flex min-h-10 w-full items-center justify-center rounded-lg border border-slate-300 text-xs font-bold text-slate-700 hover:bg-slate-50">Lihat profil penjual</a>
            @endif
        </section>

        <section class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 class="text-base font-bold text-slate-900">Pemenang &amp; pesanan</h2>
            @if($auction->winner)
                <div class="mt-3 rounded-lg bg-emerald-50 px-3 py-3">
                    <p class="text-xs font-semibold text-emerald-700">Pemenang</p>
                    <p class="mt-1 text-sm font-bold text-slate-900">{{ $auction->winner->name }}</p>
                    <p class="mt-0.5 text-xs text-slate-600">{{ $auction->winner->email }}</p>
                </div>
            @elseif($auction->currentWinner)
                <div class="mt-3 rounded-lg bg-amber-50 px-3 py-3">
                    <p class="text-xs font-semibold text-amber-700">Penawar tertinggi sementara</p>
                    <p class="mt-1 text-sm font-bold text-slate-900">{{ $auction->currentWinner->name }}</p>
                </div>
            @else
                <p class="mt-3 text-sm text-slate-500">Belum ada pemenang atau penawar.</p>
            @endif

            @if($auction->order)
                <dl class="mt-4 space-y-2 text-sm">
                    <div class="flex justify-between gap-4"><dt class="text-slate-500">Invoice</dt><dd class="font-semibold text-slate-900">{{ $auction->order->invoice_code }}</dd></div>
                    <div class="flex justify-between gap-4"><dt class="text-slate-500">Total</dt><dd class="font-semibold text-slate-900">Rp {{ number_format($auction->order->total_price, 0, ',', '.') }}</dd></div>
                    <div class="flex justify-between gap-4"><dt class="text-slate-500">Status</dt><dd class="font-semibold text-slate-900">{{ ucfirst($auction->order->status) }}</dd></div>
                    <div class="flex justify-between gap-4"><dt class="text-slate-500">Pembayaran</dt><dd class="font-semibold text-slate-900">{{ $auction->order->payment_status ?? '-' }}</dd></div>
                </dl>
                <a href="{{ route('admin.orders.show', $auction->order_id) }}" class="mt-4 inline-flex min-h-10 w-full items-center justify-center rounded-lg bg-indigo-700 text-xs font-bold text-white hover:bg-indigo-800">Buka pesanan</a>
            @else
                <p class="mt-3 text-xs text-slate-500">Pesanan otomatis dibuat saat lelang selesai dengan pemenang.</p>
            @endif
        </section>

        @if($auction->rejection_reason)
            <section class="rounded-xl border border-rose-200 bg-rose-50 p-5">
                <h2 class="text-sm font-bold text-rose-800">Alasan penolakan terakhir</h2>
                <p class="mt-2 text-sm text-rose-700">{{ $auction->rejection_reason }}</p>
            </section>
        @endif

        @if($auction->cancellation_reason)
            <section class="rounded-xl border border-rose-200 bg-rose-50 p-5">
                <h2 class="text-sm font-bold text-rose-800">Alasan pembatalan</h2>
                <p class="mt-2 text-sm text-rose-700">{{ $auction->cancellation_reason }}</p>
                @if($auction->cancelled_at)
                    <p class="mt-2 text-xs text-rose-600">Dibatalkan {{ $auction->cancelled_at->format('d/m/Y H:i') }}</p>
                @endif
            </section>
        @endif
    </div>
</div>
@endsection