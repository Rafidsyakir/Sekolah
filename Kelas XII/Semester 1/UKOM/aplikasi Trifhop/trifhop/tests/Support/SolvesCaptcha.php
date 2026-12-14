<?php

namespace Tests\Support;

use App\Models\CaptchaChallenge;
use Illuminate\Support\Str;

trait SolvesCaptcha
{
    protected function captchaPayload(float $ratio = 0.5): array
    {
        $id = (string) Str::uuid();

        CaptchaChallenge::create([
            'id' => $id,
            'target_ratio' => $ratio,
            'piece_y' => 60,
            'attempts' => 0,
            'max_attempts' => 5,
            'expires_at' => now()->addMinutes(3),
        ]);

        return [
            'captcha_id' => $id,
            'slider_ratio' => $ratio,
        ];
    }
}
