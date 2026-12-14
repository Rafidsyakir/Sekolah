<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('auctions', function (Blueprint $table) {
            $table->text('cancellation_reason')->nullable()->after('rejection_reason');
            $table->timestamp('cancelled_at')->nullable()->after('cancellation_reason');
            $table->unsignedInteger('round')->default(1)->after('status');
        });

        Schema::table('auction_bids', function (Blueprint $table) {
            $table->unsignedInteger('round')->default(1)->after('status');
            $table->index(['auction_id', 'round']);
        });
    }

    public function down(): void
    {
        Schema::table('auction_bids', function (Blueprint $table) {
            $table->dropIndex(['auction_id', 'round']);
            $table->dropColumn('round');
        });

        Schema::table('auctions', function (Blueprint $table) {
            $table->dropColumn(['cancellation_reason', 'cancelled_at', 'round']);
        });
    }
};
