<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('transactions', function (Blueprint $table) {
            $table->string('refund_status', 30)->nullable()->after('points_discount');
            $table->integer('refund_amount')->nullable()->after('refund_status');
            $table->string('refund_reference')->nullable()->after('refund_amount');
            $table->text('refund_failure_reason')->nullable()->after('refund_reference');
            $table->datetime('refunded_at')->nullable()->after('refund_failure_reason');
        });
    }

    public function down(): void
    {
        Schema::table('transactions', function (Blueprint $table) {
            $table->dropColumn([
                'refund_status',
                'refund_amount',
                'refund_reference',
                'refund_failure_reason',
                'refunded_at',
            ]);
        });
    }
};