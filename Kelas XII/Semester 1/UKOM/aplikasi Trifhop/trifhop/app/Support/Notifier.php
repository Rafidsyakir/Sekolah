<?php

namespace App\Support;

use App\Models\Notification;
use Illuminate\Support\Facades\Log;

class Notifier
{
    /**
     * Kirim notifikasi in-app ke seorang user.
     */
    public static function send(int $userId, string $type, string $title, ?string $body = null, array $data = []): void
    {
        try {
            Notification::create([
                'user_id' => $userId,
                'type' => $type,
                'title' => $title,
                'body' => $body,
                'data' => $data,
            ]);
        } catch (\Throwable $e) {
            Log::warning('Gagal membuat notifikasi', ['user_id' => $userId, 'error' => $e->getMessage()]);
        }
    }
}