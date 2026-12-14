<?php

namespace Tests\Feature;

use App\Mail\RegistrationOtpMail;
use App\Models\RegistrationOtp;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Mail;
use Tests\Support\SolvesCaptcha;
use Tests\TestCase;

class RegistrationOtpTest extends TestCase
{
    use RefreshDatabase;
    use SolvesCaptcha;

    private function registerPayload(array $overrides = []): array
    {
        return array_merge([
            'name' => 'Budi Santoso',
            'email' => 'budi@example.com',
            'password' => 'Rahasia#123',
            'password_confirmation' => 'Rahasia#123',
            'phone' => '08123456789',
            'address' => 'Jl. Contoh No. 1',
        ], $this->captchaPayload(), $overrides);
    }

    public function test_registration_sends_otp_email_and_does_not_create_user_yet(): void
    {
        Mail::fake();

        $response = $this->postJson('/api/register', $this->registerPayload());

        $response->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.email', 'budi@example.com')
            ->assertJsonPath('data.requires_verification', true);

        $this->assertDatabaseHas('registration_otps', ['email' => 'budi@example.com']);
        $this->assertDatabaseMissing('users', ['email' => 'budi@example.com']);

        Mail::assertSent(RegistrationOtpMail::class, function (RegistrationOtpMail $mail) {
            return $mail->hasTo('budi@example.com') && strlen($mail->code) === 6;
        });
    }

    public function test_registration_rejects_duplicate_email(): void
    {
        Mail::fake();

        User::create([
            'name' => 'Existing',
            'email' => 'existing@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);

        $this->postJson('/api/register', $this->registerPayload(['email' => 'existing@example.com']))
            ->assertStatus(422)
            ->assertJsonPath('success', false);
    }

    public function test_verify_otp_creates_user_and_returns_token(): void
    {
        Mail::fake();

        $this->postJson('/api/register', $this->registerPayload())->assertOk();

        $pending = RegistrationOtp::firstOrFail();

        // Ambil kode asli dari email yang "terkirim".
        $code = null;
        Mail::assertSent(RegistrationOtpMail::class, function (RegistrationOtpMail $mail) use (&$code) {
            $code = $mail->code;

            return true;
        });

        $this->assertNotNull($code);
        $this->assertTrue(Hash::check($code, $pending->otp_hash));

        $response = $this->postJson('/api/register/verify-otp', [
            'email' => 'budi@example.com',
            'otp' => $code,
        ]);

        $response->assertStatus(201)
            ->assertJsonPath('success', true)
            ->assertJsonStructure(['data' => ['user' => ['id', 'name', 'email'], 'token']]);

        $this->assertDatabaseHas('users', [
            'email' => 'budi@example.com',
            'role' => 'customer',
        ]);

        $this->assertNotNull(User::where('email', 'budi@example.com')->first()->email_verified_at);
        $this->assertDatabaseMissing('registration_otps', ['email' => 'budi@example.com']);

        // Token hasil verifikasi harus bisa dipakai untuk endpoint terproteksi.
        $this->withToken($response->json('data.token'))
            ->getJson('/api/me')
            ->assertOk()
            ->assertJsonPath('data.email', 'budi@example.com');
    }

    public function test_verify_otp_rejects_wrong_code(): void
    {
        Mail::fake();

        $this->postJson('/api/register', $this->registerPayload())->assertOk();

        $code = null;
        Mail::assertSent(RegistrationOtpMail::class, function (RegistrationOtpMail $mail) use (&$code) {
            $code = $mail->code;

            return true;
        });

        $wrongCode = str_pad((string) (((int) $code + 1) % 1000000), 6, '0', STR_PAD_LEFT);

        $response = $this->postJson('/api/register/verify-otp', [
            'email' => 'budi@example.com',
            'otp' => $wrongCode,
        ]);

        $response->assertStatus(422)
            ->assertJsonPath('success', false)
            ->assertJsonPath('remaining_attempts', 4);

        $this->assertDatabaseMissing('users', ['email' => 'budi@example.com']);
        $this->assertSame(1, RegistrationOtp::firstOrFail()->attempts);
    }

    public function test_verify_otp_rejects_expired_code(): void
    {
        Mail::fake();

        $this->postJson('/api/register', $this->registerPayload())->assertOk();

        RegistrationOtp::firstOrFail()->forceFill([
            'expires_at' => now()->subMinute(),
        ])->save();

        $this->postJson('/api/register/verify-otp', [
            'email' => 'budi@example.com',
            'otp' => '123456',
        ])->assertStatus(422)
            ->assertJsonPath('success', false);

        $this->assertDatabaseMissing('registration_otps', ['email' => 'budi@example.com']);
    }

    public function test_resend_otp_regenerates_code_after_cooldown(): void
    {
        Mail::fake();

        $this->postJson('/api/register', $this->registerPayload())->assertOk();

        // Saat masih dalam cooldown, harus ditolak.
        $this->postJson('/api/register/resend-otp', ['email' => 'budi@example.com'])
            ->assertStatus(429)
            ->assertJsonPath('success', false);

        RegistrationOtp::firstOrFail()->forceFill([
            'last_sent_at' => now()->subMinutes(2),
        ])->save();

        $oldHash = RegistrationOtp::firstOrFail()->otp_hash;

        $this->postJson('/api/register/resend-otp', ['email' => 'budi@example.com'])
            ->assertOk()
            ->assertJsonPath('success', true);

        Mail::assertSent(RegistrationOtpMail::class, 2);
        $this->assertNotSame($oldHash, RegistrationOtp::firstOrFail()->otp_hash);
    }

    public function test_existing_user_can_still_login_normally(): void
    {
        $user = User::create([
            'name' => 'Login User',
            'email' => 'login@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);

        $this->postJson('/api/login', [
            'email' => 'login@example.com',
            'password' => 'rahasia123',
        ])
            ->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.user.email', 'login@example.com');
    }
}
