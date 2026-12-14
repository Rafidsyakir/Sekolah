<?php

namespace App\Services;

use App\Models\Address;
use App\Models\Auction;
use App\Models\AuctionBid;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\TransactionDetail;
use App\Models\User;
use App\Support\Notifier;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\ValidationException;

class AuctionService
{
    /**
     * Pasang bid manual. Semua validasi dan update dilakukan dalam satu
     * transaksi dengan row lock agar dua bid bersamaan tidak saling menimpa.
     */
    public function placeBid(Auction $auction, User $user, int $amount): Auction
    {
        $previousLeaderId = null;
        $auctionId = $auction->id;

        DB::transaction(function () use ($auctionId, $user, $amount, &$previousLeaderId): void {
            $locked = Auction::whereKey($auctionId)->lockForUpdate()->firstOrFail();
            $now = now();

            if ($locked->status !== 'active') {
                throw ValidationException::withMessages(['amount' => 'Lelang ini sedang tidak aktif.']);
            }

            if ($locked->starts_at && $now->lt($locked->starts_at)) {
                throw ValidationException::withMessages(['amount' => 'Lelang belum dimulai.']);
            }

            if (!$locked->ends_at || $now->gte($locked->ends_at)) {
                throw ValidationException::withMessages(['amount' => 'Waktu lelang sudah habis.']);
            }

            if ((int) $locked->seller_id === (int) $user->id) {
                throw ValidationException::withMessages(['amount' => 'Penjual tidak boleh memasang bid.']);
            }

            if ((int) $locked->current_winner_id === (int) $user->id) {
                throw ValidationException::withMessages(['amount' => 'Kamu sudah menjadi penawar tertinggi.']);
            }

            $minimum = (int) $locked->min_next_bid;
            if ($amount < $minimum) {
                throw ValidationException::withMessages([
                    'amount' => 'Bid minimal Rp ' . number_format($minimum, 0, ',', '.') . '.',
                ]);
            }

            if ($locked->buyout_price && $amount >= (int) $locked->buyout_price) {
                throw ValidationException::withMessages([
                    'amount' => 'Nilai bid sudah mencapai harga beli langsung. Gunakan tombol Beli Langsung.',
                ]);
            }

            $previousLeaderId = $locked->current_winner_id;

            AuctionBid::where('auction_id', $locked->id)
                ->where('round', $locked->round)
                ->where('status', 'active')
                ->update(['status' => 'outbid']);

            $bid = $locked->bids()->create([
                'user_id' => $user->id,
                'amount' => $amount,
                'status' => 'active',
                'round' => $locked->round,
                'is_buyout' => false,
                'ip_address' => request()->ip(),
                'user_agent' => substr((string) request()->userAgent(), 0, 1000),
            ]);

            $locked->current_price = $amount;
            $locked->bids_count = ((int) $locked->bids_count) + 1;
            $locked->current_bid_id = $bid->id;
            $locked->current_winner_id = $user->id;

            // Anti-sniping: bid di dua menit terakhir memperpanjang lelang.
            $secondsLeft = $locked->ends_at->getTimestamp() - $now->getTimestamp();
            if ($secondsLeft <= 120 && (int) $locked->extension_count < 5) {
                $original = $locked->original_ends_at ?? $locked->ends_at;
                $newEnd = $now->copy()->addSeconds(120);
                $maxEnd = $original->copy()->addMinutes(10);
                if ($newEnd->gt($maxEnd)) {
                    $newEnd = $maxEnd;
                }
                if ($newEnd->gt($locked->ends_at)) {
                    $locked->ends_at = $newEnd;
                    $locked->extension_count = ((int) $locked->extension_count) + 1;
                }
            }

            $locked->save();

            if ($previousLeaderId && (int) $previousLeaderId !== (int) $user->id) {
                Notifier::send(
                    (int) $previousLeaderId,
                    'auction_outbid',
                    'Bid kamu tersalip',
                    'Seseorang menawar lebih tinggi untuk ' . ($locked->product?->name ?? 'barang lelang') . '.',
                    ['auction_id' => $locked->id]
                );
            }

            $watcherIds = $locked->watchers()->pluck('user_id')->all();
            foreach ($watcherIds as $watcherId) {
                if ((int) $watcherId === (int) $user->id) {
                    continue;
                }
                Notifier::send(
                    (int) $watcherId,
                    'auction_bid',
                    'Ada bid baru',
                    'Harga lelang naik menjadi Rp ' . number_format($amount, 0, ',', '.') . '.',
                    ['auction_id' => $locked->id]
                );
            }
        });

        return $auction->fresh();
    }

    /**
     * Beli langsung (buyout) dan tutup lelang seketika.
     */
    public function buyout(Auction $auction, User $user): Auction
    {
        DB::transaction(function () use ($auction, $user): void {
            $locked = Auction::whereKey($auction->id)->lockForUpdate()->firstOrFail();
            $now = now();

            if (!$locked->isActive()) {
                throw ValidationException::withMessages(['buyout' => 'Lelang sudah tidak aktif.']);
            }
            if (!$locked->buyout_price || (int) $locked->buyout_price <= 0) {
                throw ValidationException::withMessages(['buyout' => 'Lelang ini tidak menyediakan beli langsung.']);
            }
            if ((int) $locked->seller_id === (int) $user->id) {
                throw ValidationException::withMessages(['buyout' => 'Penjual tidak boleh membeli barangnya sendiri.']);
            }
            if ((int) $locked->buyout_price <= (int) $locked->current_price) {
                throw ValidationException::withMessages(['buyout' => 'Harga beli langsung sudah terlampaui. Pasang bid atau tunggu lelang selesai.']);
            }

            AuctionBid::where('auction_id', $locked->id)
                ->where('round', $locked->round)
                ->where('status', 'active')
                ->update(['status' => 'outbid']);

            $bid = $locked->bids()->create([
                'user_id' => $user->id,
                'amount' => (int) $locked->buyout_price,
                'status' => 'active',
                'round' => $locked->round,
                'is_buyout' => true,
                'ip_address' => request()->ip(),
                'user_agent' => substr((string) request()->userAgent(), 0, 1000),
            ]);

            $locked->current_price = (int) $locked->buyout_price;
            $locked->bids_count = ((int) $locked->bids_count) + 1;
            $locked->current_bid_id = $bid->id;
            $locked->current_winner_id = $user->id;
            $locked->ends_at = $now;
            $locked->save();

            $this->finalizeLocked($locked);
        });

        return $auction->fresh();
    }

    /**
     * Tutup lelang yang sudah melewati batas waktu.
     */
    public function close(Auction $auction, bool $force = false): Auction
    {
        DB::transaction(function () use ($auction, $force): void {
            $locked = Auction::whereKey($auction->id)->lockForUpdate()->firstOrFail();

            if ($locked->status !== 'active') {
                return;
            }
            if (!$force && $locked->ends_at && now()->lt($locked->ends_at)) {
                return;
            }

            $locked->ends_at = $locked->ends_at ?? now();
            $locked->save();
            $this->finalizeLocked($locked);
        });

        return $auction->fresh();
    }

    public function closeExpired(): int
    {
        $expired = Auction::where('status', 'active')
            ->whereNotNull('ends_at')
            ->where('ends_at', '<=', now())
            ->orderBy('ends_at')
            ->limit(50)
            ->get();

        foreach ($expired as $auction) {
            $this->close($auction);
        }

        return $expired->count();
    }

    /**
     * Batalkan pesanan pemenang lelang yang tidak dibayar dalam 24 jam.
     */
    public function expireUnpaidWinners(): int
    {
        $deadlinePassed = Auction::where('status', 'ended')
            ->whereNotNull('payment_deadline')
            ->where('payment_deadline', '<=', now())
            ->whereNotNull('order_id')
            ->limit(50)
            ->get();

        $count = 0;

        foreach ($deadlinePassed as $auction) {
            $cancelled = DB::transaction(function () use ($auction): bool {
                // Kunci pesanan lebih dulu, baru lelang, agar urutannya sama
                // dengan webhook pembayaran (order -> auction) dan tidak deadlock.
                $order = Transaction::whereKey($auction->order_id)->lockForUpdate()->first();
                $locked = Auction::whereKey($auction->id)->lockForUpdate()->first();

                if (!$locked || !$order || (int) $locked->order_id !== (int) $order->id) {
                    return false;
                }
                if ($locked->status !== 'ended' || !$locked->payment_deadline || now()->lt($locked->payment_deadline)) {
                    return false;
                }

                $paymentStatus = strtoupper((string) $order->payment_status);
                if ($order->order_type !== 'auction' || !in_array($paymentStatus, ['UNPAID', 'PENDING'], true) || $order->status === 'cancelled') {
                    return false;
                }

                $order->update([
                    'status' => 'cancelled',
                    'payment_status' => 'EXPIRED',
                ]);

                // Stok produk lelang sudah dialihkan kembali ke stok tersedia
                // di bawah; catat juga di detail agar audit konsisten.
                $order->details()->update([
                    'stock_reserved' => false,
                    'stock_decremented' => false,
                    'stock_restored' => true,
                ]);

                if ($locked->winning_bid_id) {
                    AuctionBid::whereKey($locked->winning_bid_id)->update(['status' => 'expired']);
                }

                $locked->update([
                    'status' => 'unsold',
                    'winner_id' => null,
                    'winning_bid_id' => null,
                    'current_winner_id' => null,
                    'current_bid_id' => null,
                    'payment_deadline' => null,
                ]);
                $locked->product?->update(['status' => 'discontinued', 'stock' => 1]);

                Notifier::send(
                    (int) $order->user_id,
                    'auction_payment_expired',
                    'Batas pembayaran lelang terlewat',
                    'Pesanan lelang ' . ($locked->product?->name ?? 'barang') . ' dibatalkan karena belum dibayar dalam 24 jam.',
                    ['auction_id' => $locked->id, 'order_id' => $order->id]
                );

                Notifier::send(
                    (int) $locked->seller_id,
                    'auction_unsold',
                    'Pemenang lelang tidak membayar',
                    'Lelang ' . ($locked->product?->name ?? 'barangmu') . ' tidak dibayar. Kamu bisa menayangkan ulang lelang dari menu Lelang Saya.',
                    ['auction_id' => $locked->id]
                );

                return true;
            });

            if ($cancelled) {
                $count++;
            }
        }

        return $count;
    }

    /**
     * Admin membatalkan lelang aktif disertai alasan yang terlihat penjual
     * dan seluruh penawar.
     */
    public function cancelByAdmin(Auction $auction, string $reason): Auction
    {
        DB::transaction(function () use ($auction, $reason): void {
            $locked = Auction::whereKey($auction->id)->lockForUpdate()->firstOrFail();

            if ($locked->status !== 'active') {
                throw ValidationException::withMessages([
                    'cancellation_reason' => 'Hanya lelang aktif yang dapat dibatalkan dari menu ini.',
                ]);
            }

            if ($locked->order_id) {
                throw ValidationException::withMessages([
                    'cancellation_reason' => 'Lelang ini sudah memiliki pesanan pemenang dan tidak dapat dibatalkan.',
                ]);
            }

            $bidderIds = AuctionBid::where('auction_id', $locked->id)
                ->where('round', $locked->round)
                ->pluck('user_id')
                ->unique()
                ->all();

            AuctionBid::where('auction_id', $locked->id)
                ->where('round', $locked->round)
                ->where('status', 'active')
                ->update(['status' => 'cancelled']);

            $locked->update([
                'status' => 'cancelled',
                'cancellation_reason' => $reason,
                'cancelled_at' => now(),
                'closed_at' => now(),
                'current_winner_id' => null,
                'current_bid_id' => null,
                'winner_id' => null,
                'winning_bid_id' => null,
                'payment_deadline' => null,
            ]);

            $locked->product?->update(['status' => 'discontinued', 'stock' => 1]);

            Notifier::send(
                (int) $locked->seller_id,
                'auction_cancelled',
                'Lelang dibatalkan admin',
                'Lelang ' . ($locked->product?->name ?? 'barangmu') . ' dibatalkan. Alasan: ' . $reason,
                ['auction_id' => $locked->id]
            );

            foreach ($bidderIds as $bidderId) {
                Notifier::send(
                    (int) $bidderId,
                    'auction_cancelled',
                    'Lelang yang kamu ikuti dibatalkan',
                    'Lelang ' . ($locked->product?->name ?? 'barang') . ' dibatalkan admin. Alasan: ' . $reason,
                    ['auction_id' => $locked->id]
                );
            }
        });

        return $auction->fresh();
    }

    /**
     * Tayangkan ulang lelang yang tidak terjual atau dibatalkan. Ronde baru
     * dipakai agar riwayat bid lama tetap tersimpan tetapi tidak tercampur.
     */
    public function relist(Auction $auction, User $actor, bool $isAdmin = false): Auction
    {
        DB::transaction(function () use ($auction, $actor, $isAdmin): void {
            $locked = Auction::whereKey($auction->id)->lockForUpdate()->firstOrFail();

            if (!$isAdmin && (int) $locked->seller_id !== (int) $actor->id) {
                throw ValidationException::withMessages(['relist' => 'Hanya penjual yang dapat menayangkan ulang lelang ini.']);
            }

            if (!$locked->canBeRelisted()) {
                throw ValidationException::withMessages([
                    'relist' => 'Hanya lelang tidak terjual atau dibatalkan yang dapat ditayangkan ulang.',
                ]);
            }

            if ($locked->order_id) {
                $order = Transaction::whereKey($locked->order_id)->first();
                if ($order && !in_array($order->status, ['cancelled', 'expired'], true)) {
                    throw ValidationException::withMessages([
                        'relist' => 'Pesanan pemenang sebelumnya masih aktif. Selesaikan atau batalkan pesanan terlebih dahulu.',
                    ]);
                }
            }

            $product = $locked->product;
            if (!$product) {
                throw ValidationException::withMessages(['relist' => 'Produk lelang tidak ditemukan.']);
            }

            $duration = max(1, (int) $locked->duration_days);
            $start = now();
            $ends = $start->copy()->addDays($duration);

            $locked->update([
                'status' => 'active',
                'round' => ((int) $locked->round) + 1,
                'current_price' => (int) $locked->start_price,
                'bids_count' => 0,
                'extension_count' => 0,
                'current_bid_id' => null,
                'current_winner_id' => null,
                'winner_id' => null,
                'winning_bid_id' => null,
                'order_id' => null,
                'payment_deadline' => null,
                'closed_at' => null,
                'rejection_reason' => null,
                'cancellation_reason' => null,
                'cancelled_at' => null,
                'starts_at' => $start,
                'ends_at' => $ends,
                'original_ends_at' => $ends,
            ]);

            $product->update([
                'status' => 'available',
                'stock' => 1,
                'review_status' => 'approved',
                'rejection_reason' => null,
            ]);

            Notifier::send(
                (int) $locked->seller_id,
                'auction_relisted',
                'Lelang tayang kembali',
                'Lelang ' . $product->name . ' sudah dibuka lagi dan tayang selama ' . $duration . ' hari.',
                ['auction_id' => $locked->id]
            );

            $watcherIds = $locked->watchers()->pluck('user_id')->all();
            foreach ($watcherIds as $watcherId) {
                if ((int) $watcherId === (int) $locked->seller_id) {
                    continue;
                }
                Notifier::send(
                    (int) $watcherId,
                    'auction_relisted',
                    'Lelang yang kamu pantau dibuka lagi',
                    'Lelang ' . $product->name . ' kembali tayang. Cek sekarang sebelum kehabisan.',
                    ['auction_id' => $locked->id]
                );
            }
        });

        return $auction->fresh();
    }

    /**
     * Menyinkronkan lelang yang sudah dibayar tetapi statusnya masih ended.
     * Dipakai oleh scheduler dan halaman admin sebagai jaring pengaman bila
     * notifikasi pembayaran sempat terlewat.
     */
    public function syncPaidAuctionStatuses(): int
    {
        $updated = 0;

        Auction::query()
            ->where('status', 'ended')
            ->whereHas('order', fn ($query) => $query
                ->where('status', '!=', 'cancelled')
                ->whereRaw("UPPER(payment_status) = 'PAID'"))
            ->with('order')
            ->orderBy('id')
            ->chunkById(100, function ($auctions) use (&$updated): void {
                foreach ($auctions as $auction) {
                    if (!$auction->order) {
                        continue;
                    }

                    $this->markSoldForPaidOrder($auction->order);

                    if ($auction->fresh()?->status === 'sold') {
                        $updated++;
                    }
                }
            });

        return $updated;
    }

    /**
     * Menyinkronkan lelang yang pesanan pemenangnya sudah dibatalkan.
     * Tanpa ini lelang tetap berstatus ended dan terus muncul di tab
     * "Menunggu bayar" walaupun pesanannya sudah dibatalkan.
     */
    public function syncCancelledAuctionOrders(): int
    {
        $updated = 0;

        Auction::query()
            ->whereIn('status', ['ended', 'sold'])
            ->whereNotNull('order_id')
            ->whereHas('order', fn ($query) => $query->where('status', 'cancelled'))
            ->with('order')
            ->orderBy('id')
            ->chunkById(100, function ($auctions) use (&$updated): void {
                foreach ($auctions as $auction) {
                    if ($auction->order && $this->releaseCancelledAuctionOrder($auction->order)) {
                        $updated++;
                    }
                }
            });

        return $updated;
    }

    /**
     * Lepaskan lelang dari pesanan pemenang yang sudah dibatalkan.
     * Pesanan yang belum dibayar menjadi "Tidak terjual"; pesanan yang
     * sudah dibayar lalu dibatalkan/refund menjadi "Dibatalkan".
     */
    public function releaseCancelledAuctionOrder(Transaction $order): bool
    {
        return DB::transaction(function () use ($order): bool {
            $lockedOrder = Transaction::whereKey($order->id)->lockForUpdate()->first();

            if (!$lockedOrder || $lockedOrder->status !== 'cancelled' || $lockedOrder->order_type !== 'auction') {
                return false;
            }

            $auction = Auction::where('order_id', $lockedOrder->id)->lockForUpdate()->first();

            if (!$auction || !in_array($auction->status, ['ended', 'sold'], true)) {
                return false;
            }

            $paid = in_array(strtoupper((string) $lockedOrder->payment_status), ['PAID', 'SETTLEMENT', 'CAPTURE'], true);

            if ($auction->winning_bid_id) {
                AuctionBid::whereKey($auction->winning_bid_id)->update([
                    'status' => $paid ? 'cancelled' : 'expired',
                ]);
            }

            $auction->update([
                'status' => $paid ? 'cancelled' : 'unsold',
                'cancellation_reason' => $paid
                    ? 'Pesanan pemenang dibatalkan setelah pembayaran; dana dikembalikan.'
                    : 'Pesanan pemenang dibatalkan sebelum dibayar.',
                'cancelled_at' => $paid ? now() : null,
                'closed_at' => $auction->closed_at ?? now(),
                'winner_id' => null,
                'winning_bid_id' => null,
                'current_winner_id' => null,
                'current_bid_id' => null,
                'payment_deadline' => null,
            ]);

            // Stok biasanya sudah dikembalikan oleh OrderCancellationService.
            // Normalisasi ini hanya jaring pengaman untuk data lama yang
            // terlanjur dibatalkan sebelum sinkronisasi lelang ada.
            $product = $auction->product;
            if ($product && ((int) $product->stock <= 0 || $product->status === 'sold_out')) {
                $product->update(['stock' => 1, 'status' => 'available']);
            }

            return true;
        });
    }

    /**
     * Dipanggil saat pembayaran pesanan lelang berubah menjadi PAID.
     * Status lelang berpindah dari ended menjadi sold (Terjual).
     */
    public function markSoldForPaidOrder(Transaction $order): void
    {
        if ($order->order_type !== 'auction' || !$order->auction_id) {
            return;
        }

        // Pesanan yang sudah dibatalkan tidak boleh mengubah lelang menjadi terjual.
        if ($order->status === 'cancelled') {
            return;
        }

        if (strtoupper((string) $order->payment_status) !== 'PAID') {
            return;
        }

        DB::transaction(function () use ($order): void {
            $auction = Auction::whereKey($order->auction_id)->lockForUpdate()->first();
            if (!$auction || $auction->status !== 'ended') {
                return;
            }
            if ((int) $auction->order_id !== (int) $order->id) {
                return;
            }
            if ((int) $auction->winner_id !== (int) $order->user_id) {
                return;
            }

            $auction->update(['status' => 'sold']);

            // Baru hitung sebagai penjualan setelah pembayaran diterima.
            $auction->product?->increment('purchase_count');

            Notifier::send(
                (int) $auction->seller_id,
                'auction_paid',
                'Pembayaran lelang diterima',
                'Pemenang sudah membayar ' . ($auction->product?->name ?? 'barang lelang') . '. Pesanan siap diproses.',
                ['auction_id' => $auction->id, 'order_id' => $order->id]
            );
        });
    }

    /**
     * Finalisasi wajib dipanggil di dalam transaksi yang sudah mengunci auction.
     */
    private function finalizeLocked(Auction $auction): void
    {
        if ($auction->status !== 'active') {
            return;
        }

        $auction->closed_at = now();
        $winnerId = $auction->current_winner_id;

        if (!$winnerId) {
            $auction->status = 'unsold';
            $auction->save();

            if ($auction->product) {
                $auction->product->update(['status' => 'available', 'stock' => 1]);
            }

            Notifier::send(
                (int) $auction->seller_id,
                'auction_unsold',
                'Lelang belum terjual',
                'Tidak ada bid untuk ' . ($auction->product?->name ?? 'barangmu') . '.',
                ['auction_id' => $auction->id]
            );

            return;
        }

        $auction->winner_id = $winnerId;
        $auction->winning_bid_id = $auction->current_bid_id;
        $auction->status = 'ended';
        $auction->payment_deadline = now()->addDay();
        $auction->save();

        AuctionBid::where('auction_id', $auction->id)
            ->where('round', $auction->round)
            ->where('status', 'active')
            ->update(['status' => 'won']);
        AuctionBid::where('auction_id', $auction->id)
            ->where('round', $auction->round)
            ->where('id', '!=', $auction->winning_bid_id)
            ->where('status', '!=', 'won')
            ->update(['status' => 'outbid']);

        $auction->loadMissing(['product', 'winner']);
        $product = $auction->product;
        $winner = $auction->winner;

        if (!$product || !$winner) {
            return;
        }

        $product->update(['status' => 'sold_out', 'stock' => 0]);

        $address = Address::where('user_id', $winner->id)
            ->orderByDesc('is_default')
            ->first();

        $shippingAddress = $address?->full_address
            ?: ($winner->address ?: 'Alamat akan dikonfirmasi setelah pembayaran');
        $customerName = $address?->recipient_name ?: $winner->name;
        $customerPhone = $address?->phone ?: ($winner->phone ?? '-');

        $total = (int) $auction->current_price + Auction::SHIPPING_ESTIMATE;
        $clientOrderId = 'auction-' . $auction->id . '-r' . (int) $auction->round;

        $order = Transaction::where('user_id', $winner->id)
            ->where('client_order_id', $clientOrderId)
            ->first();

        if (!$order) {
            $order = Transaction::create([
                'user_id' => $winner->id,
                'client_order_id' => $clientOrderId,
                'invoice_code' => Transaction::generateInvoiceCode(),
                'total_price' => $total,
                'discount_amount' => 0,
                'points_used' => 0,
                'points_discount' => 0,
                'status' => 'pending',
                'order_type' => 'auction',
                'auction_id' => $auction->id,
                'payment_status' => 'UNPAID',
                'customer_name' => $customerName,
                'customer_phone' => $customerPhone,
                'shipping_address' => $shippingAddress,
                'shipping_weight' => 1000,
                'ordered_at' => now(),
            ]);

            TransactionDetail::create([
                'transaction_id' => $order->id,
                'product_id' => $product->id,
                'price_at_purchase' => (int) $auction->current_price,
                'quantity' => 1,
                'variant' => null,
                'stock_reserved' => false,
                'stock_decremented' => true,
                'stock_restored' => false,
            ]);
        }

        $auction->order_id = $order->id;
        $auction->save();

        Notifier::send(
            (int) $winnerId,
            'auction_won',
            'Selamat, kamu memenangkan lelang!',
            'Bayar pesanan sebelum ' . $auction->payment_deadline->format('d/m/Y H:i') . '.',
            ['auction_id' => $auction->id, 'order_id' => $order->id]
        );

        Notifier::send(
            (int) $auction->seller_id,
            'auction_sold',
            'Lelangmu terjual',
            'Pemenang: ' . $winner->name . '. Menunggu pembayaran pembeli.',
            ['auction_id' => $auction->id, 'order_id' => $order->id]
        );
    }
}