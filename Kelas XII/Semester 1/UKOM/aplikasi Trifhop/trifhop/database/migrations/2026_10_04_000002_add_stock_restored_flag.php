<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('transaction_details', function (Blueprint $table): void {
            if (!Schema::hasColumn('transaction_details', 'stock_restored')) {
                $table->boolean('stock_restored')->default(false)->after('stock_decremented');
            }
        });

        DB::table('transaction_details')->update(['stock_restored' => false]);
    }

    public function down(): void
    {
        Schema::table('transaction_details', function (Blueprint $table): void {
            $table->dropColumn('stock_restored');
        });
    }
};
