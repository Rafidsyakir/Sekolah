<?php

namespace App\Console\Commands;

use App\Services\OrderExpiryService;
use Illuminate\Console\Command;

class ExpireUnpaidOrders extends Command
{
    protected $signature = 'orders:expire';

    protected $description = 'Batalkan pesanan reguler yang belum dibayar lebih dari 24 jam';

    public function handle(OrderExpiryService $service): int
    {
        $count = $service->expireUnpaidOrders();

        $this->info("{$count} pesanan kedaluwarsa dan stok/poin/kupon dikembalikan.");

        return self::SUCCESS;
    }
}
