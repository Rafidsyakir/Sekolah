<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        if (!Schema::hasColumn('products', 'sale_type')) {
            Schema::table('products', function (Blueprint $table): void {
                $table->string('sale_type', 20)->default('fixed')->after('status')->index();
            });
        }

        Schema::create('auctions', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('product_id')->unique()->constrained('products')->cascadeOnDelete();
            $table->foreignId('seller_id')->constrained('users')->cascadeOnDelete();
            $table->unsignedInteger('start_price');
            $table->unsignedInteger('current_price');
            $table->unsignedInteger('min_increment')->default(5000);
            $table->unsignedInteger('buyout_price')->nullable();
            $table->unsignedInteger('duration_days')->default(3);
            $table->timestamp('starts_at')->nullable();
            $table->timestamp('ends_at')->nullable();
            $table->timestamp('original_ends_at')->nullable();
            $table->unsignedInteger('extension_count')->default(0);
            $table->string('status', 30)->default('pending_review')->index();
            $table->unsignedInteger('bids_count')->default(0);
            $table->unsignedBigInteger('current_bid_id')->nullable();
            $table->unsignedBigInteger('current_winner_id')->nullable();
            $table->unsignedBigInteger('winner_id')->nullable();
            $table->unsignedBigInteger('winning_bid_id')->nullable();
            $table->unsignedBigInteger('order_id')->nullable();
            $table->text('rejection_reason')->nullable();
            $table->timestamp('closed_at')->nullable();
            $table->timestamp('payment_deadline')->nullable();
            $table->unsignedInteger('view_count')->default(0);
            $table->timestamps();

            $table->index(['status', 'ends_at']);
            $table->index('seller_id');
        });

        Schema::create('auction_bids', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('auction_id')->constrained('auctions')->cascadeOnDelete();
            $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
            $table->unsignedInteger('amount');
            $table->string('status', 20)->default('active')->index();
            $table->boolean('is_buyout')->default(false);
            $table->string('ip_address', 45)->nullable();
            $table->text('user_agent')->nullable();
            $table->timestamps();

            $table->index(['auction_id', 'amount']);
            $table->index(['auction_id', 'user_id']);
        });

        Schema::create('auction_watchers', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('auction_id')->constrained('auctions')->cascadeOnDelete();
            $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
            $table->timestamps();
            $table->unique(['auction_id', 'user_id']);
        });

        if (!Schema::hasColumn('transactions', 'order_type')) {
            Schema::table('transactions', function (Blueprint $table): void {
                $table->string('order_type', 20)->default('fixed')->after('status');
            });
        }

        if (!Schema::hasColumn('transactions', 'auction_id')) {
            Schema::table('transactions', function (Blueprint $table): void {
                $table->unsignedBigInteger('auction_id')->nullable()->after('order_type')->index();
            });
        }
    }

    public function down(): void
    {
        if (Schema::hasColumn('transactions', 'auction_id')) {
            Schema::table('transactions', function (Blueprint $table): void {
                $table->dropColumn('auction_id');
            });
        }

        if (Schema::hasColumn('transactions', 'order_type')) {
            Schema::table('transactions', function (Blueprint $table): void {
                $table->dropColumn('order_type');
            });
        }

        Schema::dropIfExists('auction_watchers');
        Schema::dropIfExists('auction_bids');
        Schema::dropIfExists('auctions');

        if (Schema::hasColumn('products', 'sale_type')) {
            Schema::table('products', function (Blueprint $table): void {
                $table->dropColumn('sale_type');
            });
        }
    }
};
