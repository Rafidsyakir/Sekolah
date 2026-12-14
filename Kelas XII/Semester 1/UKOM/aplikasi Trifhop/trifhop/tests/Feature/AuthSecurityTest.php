<?php

namespace Tests\Feature;

use App\Models\CaptchaChallenge;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Str;
use Tests\Support\SolvesCaptcha;
use Tests\TestCase;

class AuthSecurityTest extends TestCase
{
    use RefreshDatabase;
    use SolvesCaptcha;

    public function test_captcha_endpoint_never_exposes_target_ratio(): void
    {
        $response = $this->getJson('/api/auth/captcha')
            ->assertCreated()
            ->assertJsonPath('success', true)
            ->assertJsonStructure([
                'data' => [
                    'captcha_id', 'background', 'piece', 'piece_y',
                    'width', 'height', 'piece_size', 'expires_in_seconds',
                    'max_attempts', 'tolerance',
                ],
            ]);

        $data = $response->json('data');
        $this->assertArrayNotHasKey('target_ratio', $data);
        $this->assertStringStartsWith('data:image/png;base64,', $data['background']);
        $this->assertStringStartsWith('data:image/png;base64,', $data['piece']);

        $challenge = CaptchaChallenge::find($data['captcha_id']);
        $this->assertNotNull($challenge);
        $this->assertGreaterThanOrEqual(0.20, (float) $challenge->target_ratio);
        $this->assertLessThanOrEqual(0.80, (float) $challenge->target_ratio);
    }

    public function test_register_requires_captcha_and_strong_password(): void
    {
        $base = [
            'name' => 'Budi Santoso',
            'email' => 'captcha-required@example.com',
            'password' => 'Rahasia#123',
            'password_confirmation' => 'Rahasia#123',
        ];

        $this->postJson('/api/register', $base)
            ->assertStatus(422)
            ->assertJsonValidationErrors(['captcha_id', 'slider_ratio']);

        $this->postJson('/api/register', array_merge($base, $this->captchaPayload(), [
            'password' => 'rahasia123',
            'password_confirmation' => 'rahasia123',
        ]))->assertStatus(422)->assertJsonValidationErrors(['password']);

        $this->postJson('/api/register', array_merge($base, $this->captchaPayload(), [
            'name' => 'Budi123',
        ]))->assertStatus(422)->assertJsonValidationErrors(['name']);
    }

    public function test_captcha_is_single_use_and_wrong_slider_is_rejected(): void
    {
        $captcha = $this->captchaPayload(0.40);
        $payload = [
            'name' => 'Siti Aminah',
            'email' => 'siti@example.com',
            'password' => 'Rahasia#123',
            'password_confirmation' => 'Rahasia#123',
        ];

        $this->postJson('/api/register', array_merge($payload, $captcha, ['slider_ratio' => 0.80]))
            ->assertStatus(422)
            ->assertJsonValidationErrors(['captcha_id']);

        $this->assertSame(1, CaptchaChallenge::find($captcha['captcha_id'])->attempts);

        $this->postJson('/api/register', array_merge($payload, $captcha))
            ->assertOk()
            ->assertJsonPath('success', true);

        // Replay challenge yang sudah sukses harus ditolak.
        $this->postJson('/api/register', array_merge($payload, [
            'email' => 'other@example.com',
        ], $captcha))
            ->assertStatus(422)
            ->assertJsonValidationErrors(['captcha_id']);
    }

    public function test_expired_captcha_is_rejected(): void
    {
        $id = (string) Str::uuid();
        CaptchaChallenge::create([
            'id' => $id,
            'target_ratio' => 0.5,
            'piece_y' => 60,
            'attempts' => 0,
            'max_attempts' => 5,
            'expires_at' => now()->subMinute(),
        ]);

        $this->postJson('/api/register', [
            'name' => 'Andi Wijaya',
            'email' => 'andi@example.com',
            'password' => 'Rahasia#123',
            'password_confirmation' => 'Rahasia#123',
            'captcha_id' => $id,
            'slider_ratio' => 0.5,
        ])->assertStatus(422)->assertJsonValidationErrors(['captcha_id']);
    }

    public function test_login_is_rate_limited_after_five_failures(): void
    {
        $user = User::factory()->create([
            'email' => 'ratelimit@example.com',
            'password' => Hash::make('Rahasia#123'),
        ]);

        for ($i = 0; $i < 5; $i++) {
            $this->postJson('/api/login', [
                'email' => $user->email,
                'password' => 'Salah#123',
            ])->assertStatus(401);
        }

        $this->postJson('/api/login', [
            'email' => $user->email,
            'password' => 'Rahasia#123',
        ])->assertStatus(429)->assertJsonStructure(['retry_after']);
    }

    public function test_change_password_revokes_other_sessions(): void
    {
        $user = User::factory()->create([
            'password' => Hash::make('Old#Pass123'),
        ]);
        $current = $user->createToken('current')->plainTextToken;
        $user->createToken('other');

        $this->withHeader('Authorization', 'Bearer ' . $current)
            ->postJson('/api/user/change-password', [
                'current_password' => 'Old#Pass123',
                'new_password' => 'New#Pass123',
                'new_password_confirmation' => 'New#Pass123',
            ])->assertOk()->assertJsonPath('success', true);

        $this->assertSame(1, $user->tokens()->count());
        $this->assertTrue(Hash::check('New#Pass123', $user->refresh()->password));
    }
}
