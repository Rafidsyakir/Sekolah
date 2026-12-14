<?php

namespace Tests\Feature;

use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Http;
use Tests\Support\SolvesCaptcha;
use Tests\TestCase;

class DualCaptchaTest extends TestCase
{
    use RefreshDatabase;
    use SolvesCaptcha;

    private function configureTurnstile(string $mode = 'hybrid'): void
    {
        config()->set('services.captcha.mode', $mode);
        config()->set('services.captcha.turnstile.site_key', 'test-site-key');
        config()->set('services.captcha.turnstile.secret_key', 'test-secret-key');
        config()->set('services.captcha.turnstile.verify_url', 'https://turnstile.test/siteverify');
    }

    private function registrationPayload(array $captcha, string $email = 'hybrid@example.com'): array
    {
        return array_merge([
            'name' => 'Budi Santoso',
            'email' => $email,
            'password' => 'Rahasia#123',
            'password_confirmation' => 'Rahasia#123',
        ], $captcha);
    }

    public function test_captcha_endpoint_exposes_mode_and_site_key_without_secret_ratio(): void
    {
        $this->configureTurnstile('hybrid');
        Http::fake();

        $this->getJson('/api/auth/captcha')
            ->assertCreated()
            ->assertJsonPath('data.mode', 'hybrid')
            ->assertJsonPath('data.provider', 'hybrid')
            ->assertJsonPath('data.turnstile_site_key', 'test-site-key')
            ->assertJsonPath('data.turnstile_enabled', true)
            ->assertJsonPath('data.slider_enabled', true)
            ->assertJsonMissingPath('data.target_ratio');
    }

    public function test_turnstile_credentials_fall_back_to_slider_when_missing(): void
    {
        config()->set('services.captcha.mode', 'hybrid');
        config()->set('services.captcha.turnstile.site_key', null);
        config()->set('services.captcha.turnstile.secret_key', null);

        $this->getJson('/api/auth/captcha')
            ->assertCreated()
            ->assertJsonPath('data.mode', 'slider_puzzle')
            ->assertJsonPath('data.turnstile_enabled', false);
    }

    public function test_hybrid_registration_requires_turnstile_and_validates_it_server_side(): void
    {
        $this->configureTurnstile('hybrid');
        Http::fake([
            'https://turnstile.test/siteverify' => Http::response(['success' => true]),
        ]);

        $captcha = $this->captchaPayload(0.5);

        $this->postJson('/api/register', $this->registrationPayload($captcha))
            ->assertStatus(422)
            ->assertJsonValidationErrors(['turnstile_token']);

        $this->postJson('/api/register', $this->registrationPayload($captcha, 'ok@example.com') + [
            'turnstile_token' => 'valid-token',
        ])->assertOk()->assertJsonPath('success', true);

        Http::assertSent(fn ($request) => $request->url() === 'https://turnstile.test/siteverify'
            && $request['response'] === 'valid-token'
            && $request['secret'] === 'test-secret-key');
    }

    public function test_rejected_turnstile_token_does_not_create_registration(): void
    {
        $this->configureTurnstile('turnstile');
        Http::fake([
            'https://turnstile.test/siteverify' => Http::response([
                'success' => false,
                'error-codes' => ['invalid-input-response'],
            ]),
        ]);

        $this->postJson('/api/register', $this->registrationPayload($this->captchaPayload(), 'bad@example.com') + [
            'turnstile_token' => 'expired-token',
        ])->assertStatus(422)->assertJsonValidationErrors(['turnstile_token']);

        $this->assertDatabaseMissing('registration_otps', ['email' => 'bad@example.com']);
    }

    public function test_turnstile_mode_does_not_require_slider_but_consumes_nonce_once(): void
    {
        $this->configureTurnstile('turnstile');
        Http::fake([
            'https://turnstile.test/siteverify' => Http::response(['success' => true]),
        ]);

        $captcha = $this->captchaPayload(0.5);
        $payload = $this->registrationPayload($captcha) + ['turnstile_token' => 'first-token'];

        $this->postJson('/api/register', $payload)->assertOk();
        $this->postJson('/api/register', $this->registrationPayload($captcha, 'second@example.com') + [
            'turnstile_token' => 'second-token',
        ])->assertStatus(422)->assertJsonValidationErrors(['captcha_id']);
    }
}
