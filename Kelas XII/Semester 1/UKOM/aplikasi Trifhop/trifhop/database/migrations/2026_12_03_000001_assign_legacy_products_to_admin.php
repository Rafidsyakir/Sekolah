<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        $adminId = DB::table('users')
            ->where('role', 'admin')
            ->orderBy('id')
            ->value('id');

        if (!$adminId) {
            return;
        }

        // Produk katalog lama dibuat oleh admin tanpa kolom user_id.
        // Setelah ini semuanya memiliki toko resmi yang bisa dikunjungi.
        DB::table('products')
            ->whereNull('user_id')
            ->update(['user_id' => $adminId]);
    }

    public function down(): void
    {
        // Backfill kepemilikan tidak dibalik agar produk tetap memiliki toko.
    }
};
