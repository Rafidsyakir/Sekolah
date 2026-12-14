<?php

return [

    /*
    |--------------------------------------------------------------------------
    | Third Party Services
    |--------------------------------------------------------------------------
    |
    | This file is for storing the credentials for third party services such
    | as Mailgun, Postmark, AWS and more. This file provides the de facto
    | location for this type of information, allowing packages to have
    | a conventional file to locate the various service credentials.
    |
    */

    'postmark' => [
        'key' => env('POSTMARK_API_KEY'),
    ],

    'resend' => [
        'key' => env('RESEND_API_KEY'),
    ],

    'ses' => [
        'key' => env('AWS_ACCESS_KEY_ID'),
        'secret' => env('AWS_SECRET_ACCESS_KEY'),
        'region' => env('AWS_DEFAULT_REGION', 'us-east-1'),
    ],

    'midtrans' => [
        'merchant_id' => env('MIDTRANS_MERCHANT_ID'),
        'server_key' => env('MIDTRANS_SERVER_KEY'),
        'client_key' => env('MIDTRANS_CLIENT_KEY'),
        'mode' => env('MIDTRANS_MODE', 'sandbox'),
        'enable_3d_secure' => env('MIDTRANS_ENABLE_3D_SECURE', true),
        // Kosongkan untuk memakai {APP_URL}/api/midtrans/notification otomatis,
        // sehingga callback ikut menyesuaikan saat beralih ke URL ngrok.
        'notification_url' => env('MIDTRANS_NOTIFICATION_URL'),
        'success_redirect_url' => env('MIDTRANS_SUCCESS_REDIRECT_URL', 'https://checkout.trifhop/success'),
        'failure_redirect_url' => env('MIDTRANS_FAILURE_REDIRECT_URL', 'https://checkout.trifhop/failed'),
    ],

    /*
    |--------------------------------------------------------------------------
    | Tunnel Publik (ngrok / cloudflared)
    |--------------------------------------------------------------------------
    |
    | Isi url lewat helper `tunnel.ps1 -Set` setiap kali ngrok dijalankan.
    | Bila kosong, aplikasi otomatis kembali memakai APP_URL (LAN/lokal).
    |
    */
    'tunnel' => [
        'url' => env('TUNNEL_URL'),
        // Host yang boleh dianggap proxy terpercaya ("*" = semua, aman
        // karena Laravel hanya membaca header forward dari host ini).
        'trusted_proxies' => env('APP_TRUSTED_PROXIES', '*'),
    ],

    'captcha' => [
        // slider_puzzle | turnstile | hybrid. Bila kredensial Turnstile kosong,
        // aplikasi otomatis memakai slider_puzzle agar auth tidak terkunci.
        'mode' => env('CAPTCHA_MODE', 'hybrid'),

        'turnstile' => [
            'site_key' => env('TURNSTILE_SITE_KEY'),
            'secret_key' => env('TURNSTILE_SECRET_KEY'),
            'verify_url' => env('TURNSTILE_VERIFY_URL', 'https://challenges.cloudflare.com/turnstile/v0/siteverify'),
            'origin' => env('TURNSTILE_WEBVIEW_ORIGIN', 'https://trifhop.app'),
            'timeout' => (int) env('TURNSTILE_TIMEOUT', 8),
        ],
    ],

    'google' => [
        'client_id' => env('GOOGLE_WEB_CLIENT_ID'),
    ],

    'slack' => [
        'notifications' => [
            'bot_user_oauth_token' => env('SLACK_BOT_USER_OAUTH_TOKEN'),
            'channel' => env('SLACK_BOT_USER_DEFAULT_CHANNEL'),
        ],
    ],

];
