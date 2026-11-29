<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        // ---------------------------------------------------------------
        // 1. Consignment fields on products
        // ---------------------------------------------------------------
        Schema::table('products', function (Blueprint $table): void {
            if (!Schema::hasColumn('products', 'user_id')) {
                $table->foreignId('user_id')
                    ->nullable()
                    ->after('id')
                    ->constrained('users')
                    ->nullOnDelete();
                $table->index('user_id');
            }

            if (!Schema::hasColumn('products', 'review_status')) {
                // Default pending_review for new submissions. Existing catalogue
                // items are backfilled to approved below so they stay visible.
                $table->enum('review_status', ['pending_review', 'approved', 'rejected'])
                    ->default('pending_review')
                    ->after('status');
                $table->index('review_status');
            }

            if (!Schema::hasColumn('products', 'rejection_reason')) {
                $table->text('rejection_reason')->nullable()->after('review_status');
            }
        });

        // Existing admin-created products must remain visible.
        DB::table('products')->update(['review_status' => 'approved']);

        // ---------------------------------------------------------------
        // 2. Wallets
        // ---------------------------------------------------------------
        if (!Schema::hasTable('wallets')) {
            Schema::create('wallets', function (Blueprint $table): void {
                $table->id();
                $table->foreignId('user_id')->unique()->constrained('users')->cascadeOnDelete();
                $table->decimal('balance', 15, 2)->default(0);
                $table->timestamps();
            });
        }

        // ---------------------------------------------------------------
        // 3. Wallet transactions (ledger)
        // ---------------------------------------------------------------
        if (!Schema::hasTable('wallet_transactions')) {
            Schema::create('wallet_transactions', function (Blueprint $table): void {
                $table->id();
                $table->foreignId('wallet_id')->constrained('wallets')->cascadeOnDelete();
                $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
                $table->enum('type', ['credit', 'debit']);
                $table->decimal('amount', 15, 2);
                $table->decimal('balance_after', 15, 2);
                $table->enum('status', ['pending', 'completed', 'failed'])->default('completed');
                $table->string('description')->nullable();
                $table->string('reference_type', 50)->nullable();
                $table->unsignedBigInteger('reference_id')->nullable();
                $table->timestamps();

                $table->index(['user_id', 'created_at']);
                $table->index(['reference_type', 'reference_id']);
                $table->unique(
                    ['reference_type', 'reference_id', 'type'],
                    'wallet_tx_reference_unique'
                );
            });
        }

        // ---------------------------------------------------------------
        // 4. Backfill an empty wallet for every existing user
        // ---------------------------------------------------------------
        $now = now();
        DB::table('users')->select('id')->orderBy('id')->chunk(200, function ($users) use ($now): void {
            $rows = [];
            foreach ($users as $user) {
                $rows[] = [
                    'user_id' => $user->id,
                    'balance' => 0,
                    'created_at' => $now,
                    'updated_at' => $now,
                ];
            }
            if ($rows !== []) {
                DB::table('wallets')->insertOrIgnore($rows);
            }
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('wallet_transactions');
        Schema::dropIfExists('wallets');

        Schema::table('products', function (Blueprint $table): void {
            if (Schema::hasColumn('products', 'rejection_reason')) {
                $table->dropColumn('rejection_reason');
            }
            if (Schema::hasColumn('products', 'review_status')) {
                $table->dropIndex(['review_status']);
                $table->dropColumn('review_status');
            }
            if (Schema::hasColumn('products', 'user_id')) {
                $table->dropForeign(['user_id']);
                $table->dropIndex(['user_id']);
                $table->dropColumn('user_id');
            }
        });
    }
};
