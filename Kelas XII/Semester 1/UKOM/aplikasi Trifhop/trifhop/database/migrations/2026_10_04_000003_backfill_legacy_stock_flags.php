<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        DB::table('transaction_details')
            ->where('stock_reserved', false)
            ->where('stock_decremented', false)
            ->update(['stock_decremented' => true]);
    }

    public function down(): void
    {
        // Legacy rows must remain marked as already decremented.
    }
};
