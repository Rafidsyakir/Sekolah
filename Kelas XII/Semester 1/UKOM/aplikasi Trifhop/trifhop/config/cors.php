<?php

return [

    /*
    |--------------------------------------------------------------------------
    | Cross-Origin Resource Sharing (CORS) Configuration
    |--------------------------------------------------------------------------
    |
    | Here you may configure your settings for cross-origin resource sharing
    | or "CORS". This determines what cross-origin operations may execute
    | in web browsers. You are free to adjust these settings as needed.
    |
    | To learn more: https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS
    |
    */

    'paths' => ['api/*', 'sanctum/csrf-cookie'],

    'allowed_methods' => ['*'],

    /*
     * API dipakai aplikasi Android (bukan cookie-based SPA), jadi semua
     * origin diizinkan. Origin ngrok/lan yang aktif tetap terdaftar agar
     * panel admin yang dibuka lewat tunnel juga bisa memanggil API.
     */
    'allowed_origins' => ['*'],

    'allowed_origins_patterns' => [
        '#^https://[a-z0-9-]+\.ngrok-free\.(app|dev)$#',
        '#^https://[a-z0-9-]+\.ngrok\.(app|io)$#',
    ],

    'allowed_headers' => ['*'],

    'exposed_headers' => [],

    'max_age' => 3600,

    'supports_credentials' => false,

];
