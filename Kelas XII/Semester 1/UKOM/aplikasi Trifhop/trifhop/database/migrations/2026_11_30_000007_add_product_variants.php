<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('product_variants', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('product_id')->constrained()->cascadeOnDelete();
            $table->string('label', 100);
            $table->timestamps();

            $table->unique(['product_id', 'label']);
        });

        Schema::table('cart_items', function (Blueprint $table): void {
            $table->string('variant', 100)->nullable()->after('quantity');
        });

        Schema::table('transaction_details', function (Blueprint $table): void {
            $table->string('variant', 100)->nullable()->after('quantity');
        });
    }

    public function down(): void
    {
        Schema::table('transaction_details', function (Blueprint $table): void {
            $table->dropColumn('variant');
        });

        Schema::table('cart_items', function (Blueprint $table): void {
            $table->dropColumn('variant');
        });

        Schema::dropIfExists('product_variants');
    }
};