<?php

return [

    /*
    |--------------------------------------------------------------------------
    | Pengaturan Kode OTP Registrasi
    |--------------------------------------------------------------------------
    |
    | Panjang kode, masa berlaku, batas percobaan salah, dan jeda pengiriman
    | ulang (detik) untuk verifikasi registrasi via OTP.
    |
    */

    'length' => (int) env('OTP_LENGTH', 6),

    'expires_in_minutes' => (int) env('OTP_EXPIRES_IN_MINUTES', 10),

    'max_attempts' => (int) env('OTP_MAX_ATTEMPTS', 5),

    'resend_cooldown_seconds' => (int) env('OTP_RESEND_COOLDOWN_SECONDS', 60),

];
