@extends('layouts.admin')

@section('title', 'Order Detail')

@section('content')
<div class="mb-8 flex flex-wrap items-center justify-between gap-4">
    <div class="flex items-center gap-3">
        <a href="{{ route('admin.orders.index') }}" class="flex h-10 w-10 items-center justify-center rounded-lg border border-slate-300 bg-white text-slate-600 hover:bg-slate-50">
            <span class="material-symbols-outlined text-xl">arrow_back</span>
        </a>
        <div>
            <p class="text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Transaction detail</p>
            <h1 class="mt-1 text-2xl font-bold text-slate-900">Order #{{ $order->invoice_code }}</h1>
        </div>
    </div>

    @if(!in_array($order->status, ['finished', 'cancelled']))
    <form action="{{ route('admin.orders.update-status', $order) }}" method="POST" class="flex items-center gap-2">
        @csrf
        <select name="status" class="h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm font-semibold text-slate-700">
            <option value="pending" @selected($order->status === 'pending')>Pending</option>
            <option value="packed" @selected($order->status === 'packed')>Packed</option>
            <option value="sent" @selected($order->status === 'sent')>Sent</option>
            <option value="finished" @selected($order->status === 'finished')>Finished</option>
        </select>
        <button type="submit" class="inline-flex h-10 items-center gap-2 rounded-lg bg-slate-900 px-4 text-sm font-bold text-white hover:bg-slate-800">
            <span class="material-symbols-outlined text-lg">sync</span> Update Status
        </button>
    </form>
    <form action="{{ route('admin.orders.cancel', $order) }}" method="POST" onsubmit="return confirm('Batalkan pesanan ini? Stok, poin, dan kuota kupon akan dikembalikan. Tindakan ini tidak dapat dibatalkan.');">
        @csrf
        <button type="submit" class="inline-flex h-10 items-center gap-2 rounded-lg border border-rose-200 bg-white px-4 text-sm font-bold text-rose-700 hover:bg-rose-50">
            <span class="material-symbols-outlined text-lg">cancel</span> Batalkan Pesanan
        </button>
    </form>
    @endif
</div>

<div class="grid gap-6 lg:grid-cols-[minmax(0,1.6fr)_minmax(280px,.7fr)]">
    <div class="space-y-6">
        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="flex items-center justify-between border-b border-slate-100 px-6 py-4">
                <h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">shopping_bag</span>Order Items</h2>
                <span class="rounded-full bg-slate-100 px-2 py-1 text-xs font-bold text-slate-600">{{ $order->details->count() }} item(s)</span>
            </div>
            <div class="divide-y divide-slate-100">
                @forelse($order->details as $detail)
                <div class="flex items-center gap-4 px-6 py-4">
                    <div class="h-16 w-16 shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                        @if($detail->product && $detail->product->image_url)
                            @php
                                $orderImageUrl = filter_var($detail->product->image_url, FILTER_VALIDATE_URL)
                                    ? $detail->product->image_url
                                    : asset($detail->product->image_url);
                            @endphp
                            <img src="{{ $orderImageUrl }}" alt="{{ $detail->product->name }}" class="h-full w-full object-cover">
                        @else
                            <div class="flex h-full items-center justify-center text-slate-400"><span class="material-symbols-outlined">checkroom</span></div>
                        @endif
                    </div>
                    <div class="min-w-0 flex-1">
                        <p class="truncate text-sm font-bold text-slate-900">{{ $detail->product->name ?? 'Product Deleted' }}</p>
                        <p class="mt-1 text-xs text-slate-500">Qty: {{ $detail->quantity }}</p>
                        @if($detail->variant)<p class="mt-1 text-xs font-medium text-indigo-700">Varian: {{ $detail->variant }}</p>@endif
                        <p class="mt-1 text-xs text-slate-600">Rp {{ number_format($detail->price_at_purchase, 0, ',', '.') }} / item</p>
                    </div>
                    <p class="shrink-0 text-sm font-bold text-slate-900">Rp {{ number_format($detail->subtotal, 0, ',', '.') }}</p>
                </div>
                @empty
                <div class="px-6 py-12 text-center text-sm text-slate-500">No items found</div>
                @endforelse
            </div>
            <div class="flex items-center justify-between border-t border-slate-100 bg-slate-50 px-6 py-4">
                <span class="text-sm font-semibold text-slate-600">Total Order</span>
                <span class="text-lg font-bold text-slate-900">Rp {{ number_format($order->total_price, 0, ',', '.') }}</span>
            </div>
        </section>

        <section class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">timeline</span>Order Timeline</h2>
            @php
                $steps = [
                    ['label' => 'Order Placed', 'icon' => 'receipt', 'time' => $order->ordered_at ?? $order->created_at],
                    ['label' => 'Packed', 'icon' => 'inventory_2', 'time' => $order->packed_at],
                    ['label' => 'Shipped', 'icon' => 'local_shipping', 'time' => $order->sent_at],
                    ['label' => 'Delivered', 'icon' => 'verified', 'time' => $order->finished_at],
                ];
                $statusOrder = ['pending' => 0, 'packed' => 1, 'sent' => 2, 'finished' => 3];
                $currentStep = $statusOrder[$order->status] ?? 0;
            @endphp
            <div class="mt-5 flex flex-col gap-4">
                @foreach($steps as $i => $step)
                <div class="flex items-start gap-4">
                    <div class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full border {{ $i <= $currentStep ? 'border-indigo-200 bg-indigo-50 text-indigo-700' : 'border-slate-200 bg-slate-50 text-slate-400' }}">
                        <span class="material-symbols-outlined text-base">{{ $step['icon'] }}</span>
                    </div>
                    <div class="pt-0.5">
                        <p class="text-sm font-bold {{ $i <= $currentStep ? 'text-slate-900' : 'text-slate-500' }}">{{ $step['label'] }}</p>
                        <p class="mt-0.5 text-xs text-slate-500">{{ $step['time'] ? \Carbon\Carbon::parse($step['time'])->format('d M Y, H:i') : '-' }}</p>
                    </div>
                </div>
                @endforeach
            </div>
        </section>
    </div>

    <div class="space-y-6">
        <section class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p class="text-xs font-bold uppercase tracking-wider text-slate-500">Current Status</p>
            <div class="mt-3">
                @if($order->status === 'finished')
                    <span class="rounded-full bg-emerald-50 px-3 py-1.5 text-sm font-bold text-emerald-700">Completed</span>
                @elseif($order->status === 'pending')
                    <span class="rounded-full bg-amber-50 px-3 py-1.5 text-sm font-bold text-amber-700">Pending</span>
                @elseif($order->status === 'sent')
                    <span class="rounded-full bg-indigo-50 px-3 py-1.5 text-sm font-bold text-indigo-700">Shipped</span>
                @elseif($order->status === 'cancelled')
                    <span class="rounded-full bg-rose-50 px-3 py-1.5 text-sm font-bold text-rose-700">Cancelled</span>
                @else
                    <span class="rounded-full bg-slate-100 px-3 py-1.5 text-sm font-bold text-slate-700">{{ ucfirst($order->status) }}</span>
                @endif
            </div>
        </section>

        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">person</span>Customer</h2></div>
            <div class="space-y-3 px-5 py-5">
                <p class="text-sm font-bold text-slate-900">{{ $order->customer_name ?? $order->user->name ?? 'Unknown' }}</p>
                <p class="text-xs text-slate-500">{{ $order->user->email ?? '-' }}</p>
                @if($order->customer_phone)<p class="text-sm text-slate-700">{{ $order->customer_phone }}</p>@endif
                @if($order->shipping_address)<p class="text-sm leading-relaxed text-slate-700">{{ $order->shipping_address }}</p>@endif
            </div>
        </section>

        <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div class="border-b border-slate-100 px-5 py-4"><h2 class="flex items-center gap-2 text-sm font-bold text-slate-900"><span class="material-symbols-outlined text-indigo-700">info</span>Order Info</h2></div>
            <dl class="divide-y divide-slate-100">
                <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Invoice</dt><dd class="text-sm font-bold text-indigo-700">#{{ $order->invoice_code }}</dd></div>
                <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Date</dt><dd class="text-sm text-slate-700">{{ \Carbon\Carbon::parse($order->ordered_at ?? $order->created_at)->format('d M Y') }}</dd></div>
                <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Items</dt><dd class="text-sm font-bold text-slate-900">{{ $order->details->count() }}</dd></div>
                @php $orderSubtotal = $order->details->sum(fn ($detail) => (float) $detail->price_at_purchase * (int) $detail->quantity); @endphp
                <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Subtotal produk</dt><dd class="text-sm text-slate-700">Rp {{ number_format($orderSubtotal, 0, ',', '.') }}</dd></div>
                @if($order->discount_amount > 0)
                    <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Diskon kupon{{ $order->coupon_code ? ' (' . $order->coupon_code . ')' : '' }}</dt><dd class="text-sm font-semibold text-emerald-700">-Rp {{ number_format($order->discount_amount, 0, ',', '.') }}</dd></div>
                @endif
                @if($order->points_discount > 0)
                    <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Tukar poin ({{ (int) $order->points_used }} poin)</dt><dd class="text-sm font-semibold text-emerald-700">-Rp {{ number_format($order->points_discount, 0, ',', '.') }}</dd></div>
                @endif
                <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Total</dt><dd class="text-sm font-bold text-slate-900">Rp {{ number_format($order->total_price, 0, ',', '.') }}</dd></div>
                <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Pembayaran</dt><dd class="text-sm font-semibold text-slate-700">{{ ucfirst($order->payment_status ?? 'pending') }}</dd></div>
                @if($order->refund_status)
                    @php
                        $refundBadge = match ($order->refund_status) {
                            'succeeded' => 'bg-emerald-50 text-emerald-700',
                            'failed' => 'bg-rose-50 text-rose-700',
                            'processing' => 'bg-sky-50 text-sky-700',
                            default => 'bg-amber-50 text-amber-700',
                        };
                        $refundLabel = match ($order->refund_status) {
                            'succeeded' => 'Refund selesai',
                            'failed' => 'Refund gagal',
                            'processing' => 'Refund diproses',
                            default => 'Refund manual',
                        };
                    @endphp
                    <div class="flex items-center justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Refund</dt><dd><span class="rounded-full px-3 py-1 text-xs font-bold {{ $refundBadge }}">{{ $refundLabel }}</span></dd></div>
                    @if($order->refund_amount)
                        <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Nominal refund</dt><dd class="text-sm font-semibold text-slate-700">Rp {{ number_format($order->refund_amount, 0, ',', '.') }}</dd></div>
                    @endif
                    @if($order->refunded_at)
                        <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Waktu refund</dt><dd class="text-sm text-slate-700">{{ \Carbon\Carbon::parse($order->refunded_at)->format('d M Y H:i') }}</dd></div>
                    @endif
                    @if($order->refund_reference)
                        <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Referensi</dt><dd class="font-mono text-xs text-slate-600">{{ $order->refund_reference }}</dd></div>
                    @endif
                    @if($order->refund_failure_reason)
                        <div class="px-5 py-3"><p class="text-xs font-semibold text-rose-700">Catatan refund</p><p class="mt-1 text-xs leading-relaxed text-slate-600">{{ $order->refund_failure_reason }}</p></div>
                    @endif
                    @if(in_array($order->refund_status, ['manual', 'failed'], true) && in_array(strtoupper((string) $order->payment_status), ['PAID', 'SETTLEMENT', 'CAPTURE', 'SUCCESS', 'SETTLED'], true))
                        <div class="px-5 py-3">
                            <form action="{{ route('admin.orders.mark-refunded', $order) }}" method="POST" onsubmit="return confirm('Tandai refund manual untuk pesanan ini sudah selesai? Pastikan dana benar-benar sudah dikembalikan ke pembeli.');">
                                @csrf
                                <button type="submit" class="inline-flex h-9 items-center gap-2 rounded-lg border border-emerald-200 bg-white px-3 text-xs font-bold text-emerald-700 hover:bg-emerald-50"><span class="material-symbols-outlined text-base">price_check</span>Tandai Refund Selesai</button>
                            </form>
                        </div>
                    @endif
                @endif
                @if($order->courier)
                    <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">Kurir</dt><dd class="text-sm text-slate-700">{{ strtoupper($order->courier) }}{{ $order->courier_service ? ' • ' . $order->courier_service : '' }}</dd></div>
                @endif
                @if($order->tracking_number)
                    <div class="flex justify-between gap-4 px-5 py-3"><dt class="text-xs font-semibold text-slate-500">No. resi</dt><dd class="font-mono text-sm font-bold text-indigo-700">{{ $order->tracking_number }}</dd></div>
                @endif
            </dl>
        </section>
    </div>
</div>
@endsection
