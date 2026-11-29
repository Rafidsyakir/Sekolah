<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

/**
 * Registrasi yang menunggu verifikasi OTP.
 *
 * User baru tidak dibuat di tabel `users` sebelum kode OTP diverifikasi,
 * sehingga user lama dan alur login tetap berjalan seperti biasa.
 */
class RegistrationOtp extends Model
{
    protected $fillable = [
        'name',
        'email',
        'password',
        'phone',
        'address',
        'referred_by',
        'otp_hash',
        'attempts',
        'expires_at',
        'last_sent_at',
    ];

    protected $hidden = [
        'password',
        'otp_hash',
    ];

    protected $casts = [
        'attempts' => 'integer',
        'referred_by' => 'integer',
        'expires_at' => 'datetime',
        'last_sent_at' => 'datetime',
    ];
}
