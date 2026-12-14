<?php

namespace App\Console\Commands;

use App\Services\AuctionService;
use Illuminate\Console\Command;

class CloseAuctions extends Command
{
    protected $signature = 'auctions:close';
    protected $description = 'Tutup lelang yang waktunya sudah habis dan buat pesanan pemenang';

    public function handle(AuctionService $service): int
    {
        $count = $service->closeExpired();
        $expired = $service->expireUnpaidWinners();
        $released = $service->syncCancelledAuctionOrders();
        $synced = $service->syncPaidAuctionStatuses();
        $this->info("{$count} lelang ditutup, {$expired} pesanan pemenang kedaluwarsa, {$synced} status lunas disinkronkan, {$released} lelang dari pesanan batal dilepas.");

        return self::SUCCESS;
    }
}
