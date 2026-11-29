<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('users', function (Blueprint $table) {
            $table->string('referral_code', 12)->nullable()->unique()->after('role');
            $table->unsignedBigInteger('referred_by')->nullable()->after('referral_code');
            $table->unsignedInteger('points')->default(0)->after('referred_by');
            $table->foreign('referred_by')->references('id')->on('users')->nullOnDelete();
        });

        Schema::table('registration_otps', function (Blueprint $table) {
            $table->unsignedBigInteger('referred_by')->nullable()->after('address');
        });

        Schema::table('transactions', function (Blueprint $table) {
            $table->unsignedInteger('points_used')->default(0)->after('discount_amount');
            $table->unsignedInteger('points_discount')->default(0)->after('points_used');
        });

        Schema::create('points_ledger', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->integer('points');
            $table->string('type', 30);
            $table->string('description')->nullable();
            $table->foreignId('transaction_id')->nullable()->constrained()->nullOnDelete();
            $table->timestamps();
            $table->index(['user_id', 'created_at']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('points_ledger');

        Schema::table('transactions', function (Blueprint $table) {
            $table->dropColumn(['points_used', 'points_discount']);
        });

        Schema::table('registration_otps', function (Blueprint $table) {
            $table->dropColumn('referred_by');
        });

        Schema::table('users', function (Blueprint $table) {
            $table->dropForeign(['referred_by']);
            $table->dropColumn(['referral_code', 'referred_by', 'points']);
        });
    }
};