<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('transactions', function (Blueprint $table): void {
            $table->string('courier', 50)->nullable()->after('shipping_address');
            $table->string('courier_service', 50)->nullable()->after('courier');
            $table->unsignedInteger('shipping_weight')->nullable()->after('courier_service');
            $table->string('tracking_number', 100)->nullable()->after('shipping_weight');
        });

        Schema::table('products', function (Blueprint $table): void {
            $table->unsignedInteger('weight')->default(500)->after('stock');
        });
    }

    public function down(): void
    {
        Schema::table('transactions', function (Blueprint $table): void {
            $table->dropColumn(['courier', 'courier_service', 'shipping_weight', 'tracking_number']);
        });

        Schema::table('products', function (Blueprint $table): void {
            $table->dropColumn('weight');
        });
    }
};