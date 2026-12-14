<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Mail;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use App\Mail\RegistrationOtpMail;
use App\Models\RegistrationOtp;
use App\Mail\PasswordResetOtpMail;
use App\Rules\PersonName;
use App\Services\CaptchaService;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Validation\Rule;
use Illuminate\Validation\Rules\Password;

class AuthController extends Controller
{
    /**
     * Google Sign-In / Social Login
     */
    public function googleLogin(Request $request)
    {
        $validated = $request->validate([
            'id_token' => 'required|string',
        ]);

        $expectedAudience = (string) config('services.google.client_id');
        if ($expectedAudience === '') {
            return response()->json([
                'success' => false,
                'message' => 'Konfigurasi Google Login belum lengkap',
            ], 500);
        }

        // Verifikasi token ke Google tokeninfo endpoint tanpa mencatat token.
        $googleResponse = Http::timeout(10)->get('https://oauth2.googleapis.com/tokeninfo', [
            'id_token' => $validated['id_token'],
        ]);

        $payload = $googleResponse->json();
        $issuer = (string) ($payload['iss'] ?? '');
        $audience = (string) ($payload['aud'] ?? '');
        $expiresAt = (int) ($payload['exp'] ?? 0);
        $emailVerified = filter_var($payload['email_verified'] ?? false, FILTER_VALIDATE_BOOLEAN);

        if (
            !$googleResponse->ok()
            || empty($payload['email'])
            || !hash_equals($expectedAudience, $audience)
            || !in_array($issuer, ['accounts.google.com', 'https://accounts.google.com'], true)
            || $expiresAt <= now()->timestamp
            || !$emailVerified
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Token Google tidak valid',
            ], 401);
        }

        $email   = $payload['email'];
        $name    = $payload['name'] ?? explode('@', $email)[0];

        // Temukan atau buat user
        $user = User::firstOrCreate(
            ['email' => $email],
            [
                'name'              => $name,
                'password'          => Hash::make(Str::random(32)),
                'role'              => 'customer',
                'email_verified_at' => now(),
            ]
        );

        $token = $user->createToken('google_auth')->plainTextToken;

        return response()->json([
            'success' => true,
            'message' => 'Login Google berhasil',
            'data'    => [
                'user'  => $user,
                'token' => $token,
            ],
        ]);
    }

    /**
     * Register new user (customer)
     */
    public function register(Request $request, CaptchaService $captchaService)
    {
        try {
            $request->merge([
                'name' => trim((string) $request->input('name')),
                'email' => strtolower(trim((string) $request->input('email'))),
            ]);

            $needsSlider = $captchaService->needsSlider();
            $needsTurnstile = $captchaService->needsTurnstile();

            $validated = $request->validate([
                'name' => ['required', 'string', 'min:2', 'max:255', new PersonName()],
                'email' => ['required', 'string', 'email:rfc', 'regex:/^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$/', 'max:255', Rule::unique('users', 'email')],
                'password' => [
                    'required',
                    'string',
                    'confirmed',
                    Password::min(8)->letters()->numbers()->symbols(),
                ],
                'phone' => 'nullable|string|max:20',
                'address' => 'nullable|string',
                'referral_code' => 'nullable|string|max:20',
                'captcha_id' => ['required', 'uuid'],
                'slider_ratio' => [$needsSlider ? 'required' : 'nullable', 'numeric', 'between:0,1'],
                'turnstile_token' => [$needsTurnstile ? 'required' : 'nullable', 'string', 'max:4096'],
            ], $this->authValidationMessages());

            $captchaService->verifyRequest($request, $validated);
            $email = $validated['email'];

            if (User::where('email', $email)->exists()) {
                return response()->json([
                    'success' => false,
                    'message' => 'Email sudah terdaftar.',
                ], 422);
            }

            $referrerId = null;
            if (!empty($validated['referral_code'])) {
                $referrer = User::whereRaw('UPPER(referral_code) = ?', [strtoupper(trim($validated['referral_code']))])->first();

                if (!$referrer) {
                    return response()->json([
                        'success' => false,
                        'message' => 'Kode referral tidak ditemukan.',
                    ], 422);
                }

                $referrerId = $referrer->id;
            }

            $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
            RegistrationOtp::updateOrCreate(
                ['email' => $email],
                [
                    'name' => $validated['name'],
                    'email' => $email,
                    'password' => Hash::make($validated['password']),
                    'phone' => $validated['phone'] ?? null,
                    'address' => $validated['address'] ?? null,
                    'referred_by' => $referrerId,
                    'otp_hash' => Hash::make($code),
                    'attempts' => 0,
                    'expires_at' => now()->addMinutes((int) config('otp.expires_in_minutes', 10)),
                    'last_sent_at' => now(),
                ]
            );

            $delivery = $this->deliverOtp($email, new RegistrationOtpMail(
                $validated['name'],
                $code,
                (int) config('otp.expires_in_minutes', 10)
            ), $code);

            return response()->json([
                'success' => true,
                'message' => $this->otpMessage($delivery),
                'data' => [
                    'email' => $email,
                    'requires_verification' => true,
                    'expires_in_seconds' => (int) config('otp.expires_in_minutes', 10) * 60,
                    'resend_cooldown_seconds' => (int) config('otp.resend_cooldown_seconds', 60),
                    'email_delivered' => $delivery['delivered'],
                    'otp_debug' => $delivery['otp_debug'],
                ],
            ]);

        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Validation failed',
                'errors' => $e->errors(),
            ], 422);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Registration failed',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    public function verifyRegistrationOtp(Request $request)
    {
        $validated = $request->validate([
            'email' => 'required|email',
            'otp' => 'required|string|size:6',
        ]);

        $email = strtolower(trim($validated['email']));
        $pending = RegistrationOtp::where('email', $email)->first();

        if (!$pending) {
            return response()->json([
                'success' => false,
                'message' => 'Permintaan registrasi tidak ditemukan atau sudah kedaluwarsa.',
            ], 422);
        }

        if ($pending->expires_at->isPast()) {
            $pending->delete();
            return response()->json(['success' => false, 'message' => 'Kode OTP sudah kedaluwarsa.'], 422);
        }

        if (!Hash::check($validated['otp'], $pending->otp_hash)) {
            $pending->increment('attempts');
            $remaining = max(0, (int) config('otp.max_attempts', 5) - (int) $pending->attempts);
            if ($remaining === 0) {
                $pending->delete();
            }
            return response()->json([
                'success' => false,
                'message' => 'Kode OTP tidak valid.',
                'remaining_attempts' => $remaining,
            ], 422);
        }

        $user = User::create([
            'name' => $pending->name,
            'email' => $pending->email,
            'password' => $pending->password,
            'role' => 'customer',
            'phone' => $pending->phone,
            'address' => $pending->address,
            'email_verified_at' => now(),
            'referral_code' => User::generateReferralCode(),
            'referred_by' => $pending->referred_by,
            'points' => 0,
        ]);

        $token = $user->createToken('auth_token')->plainTextToken;
        $pending->delete();

        return response()->json([
            'success' => true,
            'message' => 'Registrasi berhasil.',
            'data' => ['user' => $user, 'token' => $token],
        ], 201);
    }

    public function resendRegistrationOtp(Request $request)
    {
        $validated = $request->validate(['email' => 'required|email']);
        $email = strtolower(trim($validated['email']));
        $pending = RegistrationOtp::where('email', $email)->first();

        if (!$pending) {
            return response()->json(['success' => false, 'message' => 'Permintaan registrasi tidak ditemukan.'], 404);
        }

        $cooldown = (int) config('otp.resend_cooldown_seconds', 60);
        $retryAfter = $pending->last_sent_at
            ? max(0, $cooldown - (int) $pending->last_sent_at->diffInSeconds(now()))
            : 0;

        if ($retryAfter > 0) {
            return response()->json([
                'success' => false,
                'message' => 'Kode OTP baru belum dapat dikirim.',
            ], 429, ['Retry-After' => (string) $retryAfter]);
        }

        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        $pending->update([
            'otp_hash' => Hash::make($code),
            'attempts' => 0,
            'expires_at' => now()->addMinutes((int) config('otp.expires_in_minutes', 10)),
            'last_sent_at' => now(),
        ]);
        $delivery = $this->deliverOtp($email, new RegistrationOtpMail(
            $pending->name,
            $code,
            (int) config('otp.expires_in_minutes', 10)
        ), $code);

        return response()->json([
            'success' => true,
            'message' => $this->otpMessage($delivery),
            'data' => [
                'email' => $email,
                'requires_verification' => true,
                'expires_in_seconds' => (int) config('otp.expires_in_minutes', 10) * 60,
                'resend_cooldown_seconds' => $cooldown,
                'email_delivered' => $delivery['delivered'],
                'otp_debug' => $delivery['otp_debug'],
            ],
        ]);
    }

    /**
     * Login user
     */
    public function login(Request $request)
    {
        try {
            $request->merge(['email' => strtolower(trim((string) $request->input('email')))]);

            $validated = $request->validate([
                'email' => ['required', 'string', 'email:rfc', 'regex:/^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$/', 'max:255'],
                'password' => ['required', 'string'],
            ], $this->authValidationMessages());

            $throttleKey = 'login:' . sha1($validated['email'] . '|' . $request->ip());

            if (RateLimiter::tooManyAttempts($throttleKey, 5)) {
                $retryAfter = RateLimiter::availableIn($throttleKey);

                return response()->json([
                    'success' => false,
                    'message' => 'Terlalu banyak percobaan login. Coba lagi dalam ' . $retryAfter . ' detik.',
                    'retry_after' => $retryAfter,
                ], 429, ['Retry-After' => (string) $retryAfter]);
            }

            $user = User::where('email', $validated['email'])->first();

            if (!$user || !Hash::check($validated['password'], $user->password)) {
                RateLimiter::hit($throttleKey, 60);

                return response()->json([
                    'success' => false,
                    'message' => 'Email atau kata sandi tidak sesuai.',
                ], 401);
            }

            RateLimiter::clear($throttleKey);
            $token = $user->createToken('auth_token')->plainTextToken;

            return response()->json([
                'success' => true,
                'message' => 'Login successful',
                'data' => [
                    'user' => $user,
                    'token' => $token,
                ],
            ]);

        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Validation failed',
                'errors' => $e->errors(),
            ], 422);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Login failed',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Kirim OTP untuk reset password.
     */
    public function requestPasswordResetOtp(Request $request, CaptchaService $captchaService)
    {
        $request->merge(['email' => strtolower(trim((string) $request->input('email')))]);

        $needsSlider = $captchaService->needsSlider();
        $needsTurnstile = $captchaService->needsTurnstile();

        $validated = $request->validate([
            'email' => ['required', 'string', 'email:rfc', 'regex:/^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$/', 'max:255'],
            'captcha_id' => ['required', 'uuid'],
            'slider_ratio' => [$needsSlider ? 'required' : 'nullable', 'numeric', 'between:0,1'],
            'turnstile_token' => [$needsTurnstile ? 'required' : 'nullable', 'string', 'max:4096'],
        ], $this->authValidationMessages());

        $captchaService->verifyRequest($request, $validated);
        $email = $validated['email'];
        $user = User::where('email', $email)->first();

        if (!$user) {
            return response()->json([
                'success' => false,
                'message' => 'Email tidak terdaftar.',
            ], 404);
        }

        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        $expiresAt = now()->addMinutes((int) config('otp.expires_in_minutes', 10));
        DB::table('password_reset_tokens')->updateOrInsert(
            ['email' => $email],
            [
                'token' => json_encode([
                    'otp_hash' => Hash::make($code),
                    'attempts' => 0,
                    'expires_at' => $expiresAt->toISOString(),
                ]),
                'created_at' => now(),
            ]
        );

        $delivery = $this->deliverOtp($email, new PasswordResetOtpMail(
            $user->name,
            $code,
            (int) config('otp.expires_in_minutes', 10)
        ), $code);

        return response()->json([
            'success' => true,
            'message' => $this->otpMessage($delivery),
            'data' => [
                'email' => $email,
                'expires_in_seconds' => (int) config('otp.expires_in_minutes', 10) * 60,
                'resend_cooldown_seconds' => (int) config('otp.resend_cooldown_seconds', 60),
                'email_delivered' => $delivery['delivered'],
                'otp_debug' => $delivery['otp_debug'],
            ],
        ]);
    }

    public function resendPasswordResetOtp(Request $request)
    {
        $validated = $request->validate(['email' => 'required|email']);
        $email = strtolower(trim($validated['email']));
        $record = DB::table('password_reset_tokens')->where('email', $email)->first();
        $user = User::where('email', $email)->first();

        if (!$user || !$record) {
            return response()->json(['success' => false, 'message' => 'Permintaan reset password tidak ditemukan.'], 404);
        }

        $cooldown = (int) config('otp.resend_cooldown_seconds', 60);
        $createdAt = \Carbon\Carbon::parse($record->created_at);
        $retryAfter = max(0, $cooldown - (int) $createdAt->diffInSeconds(now()));
        if ($retryAfter > 0) {
            return response()->json([
                'success' => false,
                'message' => 'Tunggu sebelum mengirim ulang kode OTP.',
                'retry_after_seconds' => $retryAfter,
            ], 429);
        }

        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        $expiresAt = now()->addMinutes((int) config('otp.expires_in_minutes', 10));
        DB::table('password_reset_tokens')->where('email', $email)->update([
            'token' => json_encode([
                'otp_hash' => Hash::make($code),
                'attempts' => 0,
                'expires_at' => $expiresAt->toISOString(),
            ]),
            'created_at' => now(),
        ]);
        $delivery = $this->deliverOtp($email, new PasswordResetOtpMail(
            $user->name,
            $code,
            (int) config('otp.expires_in_minutes', 10)
        ), $code);

        return response()->json([
            'success' => true,
            'message' => $this->otpMessage($delivery),
            'data' => [
                'email' => $email,
                'expires_in_seconds' => (int) config('otp.expires_in_minutes', 10) * 60,
                'resend_cooldown_seconds' => $cooldown,
                'email_delivered' => $delivery['delivered'],
                'otp_debug' => $delivery['otp_debug'],
            ],
        ]);
    }

    public function resetPasswordWithOtp(Request $request)
    {
        $request->merge(['email' => strtolower(trim((string) $request->input('email')))]);

        $validated = $request->validate([
            'email' => ['required', 'string', 'email:rfc', 'regex:/^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$/', 'max:255'],
            'otp' => 'required|string|size:6',
            'password' => [
                'required',
                'string',
                'confirmed',
                Password::min(8)->letters()->numbers()->symbols(),
            ],
        ], $this->authValidationMessages());

        $email = strtolower(trim($validated['email']));
        $record = DB::table('password_reset_tokens')->where('email', $email)->first();
        if (!$record) {
            return response()->json(['success' => false, 'message' => 'Permintaan reset password tidak ditemukan.'], 422);
        }

        $payload = json_decode((string) $record->token, true);
        if (!is_array($payload) || !isset($payload['otp_hash'], $payload['expires_at'])) {
            DB::table('password_reset_tokens')->where('email', $email)->delete();
            return response()->json(['success' => false, 'message' => 'Kode OTP tidak valid.'], 422);
        }

        if (\Carbon\Carbon::parse($payload['expires_at'])->isPast()) {
            DB::table('password_reset_tokens')->where('email', $email)->delete();
            return response()->json(['success' => false, 'message' => 'Kode OTP sudah kedaluwarsa.'], 422);
        }

        if (!Hash::check($validated['otp'], $payload['otp_hash'])) {
            $attempts = (int) ($payload['attempts'] ?? 0) + 1;
            $remaining = max(0, 5 - $attempts);
            if ($remaining === 0) {
                DB::table('password_reset_tokens')->where('email', $email)->delete();
            } else {
                $payload['attempts'] = $attempts;
                DB::table('password_reset_tokens')->where('email', $email)->update(['token' => json_encode($payload)]);
            }
            return response()->json([
                'success' => false,
                'message' => 'Kode OTP tidak valid.',
                'remaining_attempts' => $remaining,
            ], 422);
        }

        $user = User::where('email', $email)->first();
        if (!$user) {
            DB::table('password_reset_tokens')->where('email', $email)->delete();
            return response()->json(['success' => false, 'message' => 'Pengguna tidak ditemukan.'], 404);
        }

        $user->update(['password' => Hash::make($validated['password'])]);
        $user->tokens()->delete();
        DB::table('password_reset_tokens')->where('email', $email)->delete();

        return response()->json([
            'success' => true,
            'message' => 'Password berhasil diperbarui. Silakan login kembali.',
        ]);
    }

    /**
     * Logout user
     */
    public function logout(Request $request)
    {
        try {
            $request->user()->currentAccessToken()->delete();

            return response()->json([
                'success' => true,
                'message' => 'Logout successful',
            ]);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Logout failed',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Get current user
     */
    public function me(Request $request)
    {
        return response()->json([
            'success' => true,
            'data' => $request->user(),
        ]);
    }

    /**
     * Pesan validasi auth dalam Bahasa Indonesia agar konsisten dengan Android.
     */
    private function authValidationMessages(): array
    {
        return [
            'name.required' => 'Nama wajib diisi.',
            'name.min' => 'Nama minimal 2 karakter.',
            'name.max' => 'Nama maksimal 255 karakter.',
            'name.regex' => 'Nama hanya boleh berisi huruf, spasi, tanda hubung, dan apostrof.',
            'email.required' => 'Email wajib diisi.',
            'email.email' => 'Format email tidak valid.',
            'email.regex' => 'Format email tidak valid.',
            'email.unique' => 'Email sudah terdaftar.',
            'email.max' => 'Email maksimal 255 karakter.',
            'password.required' => 'Kata sandi wajib diisi.',
            'password.confirmed' => 'Konfirmasi kata sandi tidak cocok.',
            'password.min' => 'Kata sandi minimal 8 karakter.',
            'password.letters' => 'Kata sandi harus mengandung huruf.',
            'password.numbers' => 'Kata sandi harus mengandung angka.',
            'password.symbols' => 'Kata sandi harus mengandung simbol.',
            'captcha_id.required' => 'Selesaikan captcha terlebih dahulu.',
            'captcha_id.uuid' => 'Sesi captcha tidak valid. Muat ulang captcha.',
            'slider_ratio.required' => 'Geser puzzle captcha terlebih dahulu.',
            'slider_ratio.numeric' => 'Posisi puzzle captcha tidak valid.',
            'slider_ratio.between' => 'Posisi puzzle captcha harus antara 0 dan 1.',
            'turnstile_token.required' => 'Selesaikan verifikasi Turnstile terlebih dahulu.',
            'turnstile_token.string' => 'Token Turnstile tidak valid.',
            'turnstile_token.max' => 'Token Turnstile terlalu panjang.',
            'slider_ratio.between' => 'Posisi puzzle captcha tidak valid.',
        ];
    }

    /**
     * Pesan respons untuk hasil pengiriman OTP.
     */
    private function otpMessage(array $delivery): string
    {
        if ($delivery['delivered']) {
            return 'Kode OTP telah dikirim ke email.';
        }

        if ($delivery['otp_debug'] !== null) {
            return 'Email server belum aktif. Gunakan kode OTP yang tampil di aplikasi.';
        }

        return 'Kode OTP dibuat, tetapi email gagal dikirim. Silakan kirim ulang.';
    }

    /**
     * Kirim email OTP tanpa membuat request gagal bila SMTP belum dikonfigurasi.
     * Di environment local/testing, kode OTP dikembalikan agar bisa dipakai saat MAIL_MAILER=log.
     */
    private function deliverOtp(string $email, $mailable, string $code): array
    {
        $mailer = (string) config('mail.default');
        $delivered = false;
        $error = null;

        try {
            Mail::to($email)->send($mailable);
            $delivered = true;
        } catch (\Throwable $e) {
            $error = $e->getMessage();
            Log::error('Gagal mengirim OTP', [
                'email' => $email,
                'mailer' => $mailer,
                'error' => $error,
            ]);
        }

        if (!$delivered) {
            Log::warning('OTP tidak terkirim lewat email', [
                'email' => $email,
                'otp' => $code,
                'mailer' => $mailer,
            ]);
        }

        $isDevelopment = app()->environment(['local', 'testing']);
        $showCode = $isDevelopment && ($mailer === 'log' || !$delivered);

        return [
            'delivered' => $delivered,
            'mailer' => $mailer,
            'otp_debug' => $showCode ? $code : null,
            'error' => $isDevelopment ? $error : null,
        ];
    }
}
