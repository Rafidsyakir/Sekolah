<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('transactions', function (Blueprint $table): void {
            if (!Schema::hasColumn('transactions', 'coupon_code')) {
                $table->string('coupon_code', 50)->nullable()->after('client_order_id');
            }
            if (!Schema::hasColumn('transactions', 'discount_amount')) {
                $table->unsignedInteger('discount_amount')->default(0)->after('total_price');
            }
            if (!Schema::hasColumn('transactions', 'coupon_redeemed_at')) {
                $table->timestamp('coupon_redeemed_at')->nullable()->after('paid_at');
            }
        });
    }

    public function down(): void
    {
        Schema::table('transactions', function (Blueprint $table): void {
            $table->dropColumn(['coupon_code', 'discount_amount', 'coupon_redeemed_at']);
        });
    }
};
