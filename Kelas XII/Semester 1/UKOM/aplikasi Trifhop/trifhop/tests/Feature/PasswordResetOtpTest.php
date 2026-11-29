<?php

namespace Tests\Feature;

use App\Mail\PasswordResetOtpMail;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Mail;
use Tests\TestCase;

class PasswordResetOtpTest extends TestCase
{
    use RefreshDatabase;

    public function test_password_reset_request_and_reset_with_otp(): void
    {
        Mail::fake();

        $user = User::create([
            'name' => 'Forgot User',
            'email' => 'forgot@example.com',
            'password' => Hash::make('old-password'),
            'role' => 'customer',
        ]);

        $this->postJson('/api/forgot-password/request', ['email' => $user->email])
            ->assertOk()
            ->assertJsonPath('success', true);

        $code = null;
        Mail::assertSent(PasswordResetOtpMail::class, function (PasswordResetOtpMail $mail) use (&$code) {
            $code = $mail->code;
            return $mail->hasTo('forgot@example.com');
        });

        $this->assertNotNull($code);

        $this->postJson('/api/forgot-password/reset', [
            'email' => $user->email,
            'otp' => $code,
            'password' => 'new-password',
            'password_confirmation' => 'new-password',
        ])->assertOk()->assertJsonPath('success', true);

        $this->assertTrue(Hash::check('new-password', $user->refresh()->password));
    }

    public function test_password_reset_rejects_unknown_email(): void
    {
        $this->postJson('/api/forgot-password/request', ['email' => 'unknown@example.com'])
            ->assertStatus(404)
            ->assertJsonPath('success', false);
    }
}
