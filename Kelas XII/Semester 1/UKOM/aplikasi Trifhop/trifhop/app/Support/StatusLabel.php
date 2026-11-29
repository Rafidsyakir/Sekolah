<?php

namespace App\Support;

class StatusLabel
{
    /**
     * Label status yang konsisten untuk seluruh halaman admin.
     */
    public static function label(?string $status): string
    {
        $value = strtolower(trim((string) $status));

        if ($value === '') {
            return '-';
        }

        $labels = [
            'pending' => 'Menunggu',
            'pending_review' => 'Menunggu tinjauan',
            'packed' => 'Dikemas',
            'sent' => 'Dikirim',
            'shipped' => 'Dikirim',
            'finished' => 'Selesai',
            'completed' => 'Selesai',
            'cancelled' => 'Dibatalkan',
            'canceled' => 'Dibatalkan',
            'available' => 'Tersedia',
            'sold' => 'Terjual',
            'sold_out' => 'Habis',
            'discontinued' => 'Tidak dijual',
            'unpaid' => 'Belum dibayar',
            'paid' => 'Dibayar',
            'settlement' => 'Selesai',
            'settled' => 'Selesai',
            'capture' => 'Dibayar',
            'success' => 'Berhasil',
            'expired' => 'Kedaluwarsa',
            'failed' => 'Gagal',
            'refunded' => 'Dana dikembalikan',
            'approved' => 'Disetujui',
            'rejected' => 'Ditolak',
            'active' => 'Aktif',
            'inactive' => 'Tidak aktif',
            'manual' => 'Manual',
            'processing' => 'Diproses',
            'succeeded' => 'Berhasil',
        ];

        return $labels[$value] ?? ucfirst(str_replace('_', ' ', $value));
    }
}
