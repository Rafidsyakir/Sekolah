<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('products', function (Blueprint $table): void {
            if (!Schema::hasColumn('products', 'reserved_stock')) {
                $table->integer('reserved_stock')->default(0)->after('stock');
                $table->index('reserved_stock');
            }
        });

        Schema::table('transactions', function (Blueprint $table): void {
            if (!Schema::hasColumn('transactions', 'client_order_id')) {
                $table->string('client_order_id', 100)->nullable()->after('user_id');
                $table->unique(['user_id', 'client_order_id']);
            }
        });

        Schema::table('transaction_details', function (Blueprint $table): void {
            if (!Schema::hasColumn('transaction_details', 'stock_reserved')) {
                $table->boolean('stock_reserved')->default(false)->after('quantity');
            }

            if (!Schema::hasColumn('transaction_details', 'stock_decremented')) {
                $table->boolean('stock_decremented')->default(false)->after('stock_reserved');
            }
        });

        // Existing transactions used the old flow, which already reduced stock
        // during order creation. Prevent the new payment flow from reducing it again.
        DB::table('transaction_details')->update([
            'stock_reserved' => false,
            'stock_decremented' => true,
        ]);
    }

    public function down(): void
    {
        Schema::table('transaction_details', function (Blueprint $table): void {
            $table->dropColumn(['stock_reserved', 'stock_decremented']);
        });

        Schema::table('transactions', function (Blueprint $table): void {
            $table->dropUnique('transactions_user_id_client_order_id_unique');
            $table->dropColumn('client_order_id');
        });

        Schema::table('products', function (Blueprint $table): void {
            $table->dropIndex(['reserved_stock']);
            $table->dropColumn('reserved_stock');
        });
    }
};