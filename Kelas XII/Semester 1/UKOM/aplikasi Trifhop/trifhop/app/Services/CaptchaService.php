<?php

namespace App\Services;

use App\Models\CaptchaChallenge;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;

/**
 * Unified captcha: slider puzzle dan/atau Cloudflare Turnstile.
 *
 * Mode efektif dibaca dari config/services.php:
 * - slider_puzzle : hanya puzzle
 * - turnstile     : hanya Turnstile
 * - hybrid        : Turnstile + puzzle
 *
 * Rasio target puzzle selalu disimpan server-side dan tidak pernah
 * dikirim ke klien. Turnstile diverifikasi langsung ke Cloudflare.
 */
class CaptchaService
{
    public const WIDTH = 440;
    public const HEIGHT = 220;
    public const PIECE_SIZE = 64;
    public const TTL_SECONDS = 180;
    public const TOLERANCE = 0.05;
    public const MAX_ATTEMPTS = 5;

    public const MODE_SLIDER = 'slider_puzzle';
    public const MODE_TURNSTILE = 'turnstile';
    public const MODE_HYBRID = 'hybrid';

    /**
     * Mode efektif setelah mempertimbangkan ketersediaan kredensial.
     */
    public function mode(): string
    {
        $configured = strtolower(trim((string) config('services.captcha.mode', self::MODE_HYBRID)));

        if (!in_array($configured, [self::MODE_SLIDER, self::MODE_TURNSTILE, self::MODE_HYBRID], true)) {
            $configured = self::MODE_SLIDER;
        }

        if ($this->needsTurnstile($configured) && !$this->turnstileConfigured()) {
            // Jangan mengunci pengguna bila kredensial Turnstile belum diisi.
            return self::MODE_SLIDER;
        }

        return $configured;
    }

    public function needsTurnstile(?string $mode = null): bool
    {
        return in_array($mode ?? $this->mode(), [self::MODE_TURNSTILE, self::MODE_HYBRID], true);
    }

    public function needsSlider(?string $mode = null): bool
    {
        return in_array($mode ?? $this->mode(), [self::MODE_SLIDER, self::MODE_HYBRID], true);
    }

    public function create(Request $request): array
    {
        // Bersihkan tantangan lama agar tabel tidak membengkak.
        CaptchaChallenge::where('expires_at', '<', now()->subHour())->delete();

        $targetRatio = random_int(20, 80) / 100;
        $pieceY = random_int(18, max(18, self::HEIGHT - self::PIECE_SIZE - 18));
        $id = (string) Str::uuid();

        [$background, $piece] = $this->render($targetRatio, $pieceY);

        CaptchaChallenge::create([
            'id' => $id,
            'target_ratio' => $targetRatio,
            'piece_y' => $pieceY,
            'attempts' => 0,
            'max_attempts' => self::MAX_ATTEMPTS,
            'expires_at' => now()->addSeconds(self::TTL_SECONDS),
            'ip_address' => $request->ip(),
            'user_agent' => Str::limit((string) $request->userAgent(), 255, ''),
        ]);

        $mode = $this->mode();

        return [
            'captcha_id' => $id,
            'mode' => $mode,
            'provider' => $mode,
            'turnstile_site_key' => $this->needsTurnstile($mode)
                ? (string) config('services.captcha.turnstile.site_key')
                : null,
            'turnstile_origin' => (string) config('services.captcha.turnstile.origin', 'https://trifhop.app'),
            'turnstile_enabled' => $this->needsTurnstile($mode),
            'slider_enabled' => $this->needsSlider($mode),
            'background' => $background,
            'piece' => $piece,
            'piece_y' => $pieceY,
            'width' => self::WIDTH,
            'height' => self::HEIGHT,
            'piece_size' => self::PIECE_SIZE,
            'expires_in_seconds' => self::TTL_SECONDS,
            'max_attempts' => self::MAX_ATTEMPTS,
            'tolerance' => self::TOLERANCE,
        ];
    }

    /**
     * Verifikasi terpadu sesuai mode aktif.
     *
     * Urutan: Turnstile lebih dahulu (tidak mengonsumsi tantangan puzzle),
     * lalu puzzle/nonce. Bila Turnstile gagal, pengguna dapat memuat ulang
     * widget tanpa kehilangan percobaan puzzle.
     *
     * @param array<string,mixed> $data
     */
    public function verifyRequest(Request $request, array $data): void
    {
        $mode = $this->mode();

        if ($this->needsTurnstile($mode)) {
            $this->verifyTurnstile($request, (string) ($data['turnstile_token'] ?? ''));
        }

        $captchaId = (string) ($data['captcha_id'] ?? '');

        if ($this->needsSlider($mode)) {
            $this->verifySlider($captchaId, (float) ($data['slider_ratio'] ?? -1));
            return;
        }

        $this->consumeChallenge($captchaId);
    }

    /**
     * Kompatibilitas untuk pemanggil lama yang hanya memakai slider.
     */
    public function verify(string $captchaId, float $sliderRatio): void
    {
        $this->verifySlider($captchaId, $sliderRatio);
    }

    /**
     * Validasi Turnstile server-side melalui siteverify Cloudflare.
     */
    public function verifyTurnstile(Request $request, string $token): void
    {
        $token = trim($token);

        if ($token === '') {
            throw ValidationException::withMessages([
                'turnstile_token' => ['Selesaikan verifikasi Turnstile terlebih dahulu.'],
            ]);
        }

        if (!$this->turnstileConfigured()) {
            throw ValidationException::withMessages([
                'turnstile_token' => ['Verifikasi Turnstile belum dikonfigurasi di server.'],
            ]);
        }

        $payload = [
            'secret' => (string) config('services.captcha.turnstile.secret_key'),
            'response' => $token,
        ];

        if ($request->ip()) {
            $payload['remoteip'] = $request->ip();
        }

        try {
            $response = Http::asForm()
                ->acceptJson()
                ->timeout((int) config('services.captcha.turnstile.timeout', 8))
                ->post(
                    (string) config('services.captcha.turnstile.verify_url', 'https://challenges.cloudflare.com/turnstile/v0/siteverify'),
                    $payload
                );
        } catch (ConnectionException $e) {
            Log::warning('Turnstile siteverify tidak dapat dihubungi', [
                'error' => $e->getMessage(),
            ]);

            throw ValidationException::withMessages([
                'turnstile_token' => ['Layanan verifikasi Turnstile sedang tidak tersedia. Coba lagi.'],
            ]);
        }

        $body = (array) $response->json();

        if (!$response->successful() || empty($body['success'])) {
            Log::warning('Turnstile menolak token', [
                'status' => $response->status(),
                'error_codes' => $body['error-codes'] ?? [],
            ]);

            throw ValidationException::withMessages([
                'turnstile_token' => ['Verifikasi Turnstile tidak valid atau sudah kedaluwarsa. Muat ulang captcha.'],
            ]);
        }
    }

    /**
     * Validasi puzzle sekali pakai.
     */
    private function verifySlider(string $captchaId, float $sliderRatio): void
    {
        $challenge = DB::transaction(function () use ($captchaId, $sliderRatio): array {
            $challenge = CaptchaChallenge::whereKey($captchaId)->lockForUpdate()->first();

            if (!$challenge) {
                return ['error' => 'Captcha tidak ditemukan. Muat ulang captcha.'];
            }

            if ($challenge->used_at !== null) {
                return ['error' => 'Captcha sudah digunakan. Muat ulang captcha.'];
            }

            if ($challenge->expires_at->isPast()) {
                $challenge->update(['used_at' => now()]);
                return ['error' => 'Captcha sudah kedaluwarsa. Muat ulang captcha.'];
            }

            if ($challenge->attempts >= $challenge->max_attempts) {
                $challenge->update(['used_at' => now()]);
                return ['error' => 'Batas percobaan captcha habis. Muat ulang captcha.'];
            }

            $challenge->increment('attempts');
            $distance = abs((float) $challenge->target_ratio - $sliderRatio);

            if ($distance > self::TOLERANCE) {
                $remaining = max(0, (int) $challenge->max_attempts - (int) $challenge->attempts);
                if ($remaining === 0) {
                    $challenge->update(['used_at' => now()]);
                }

                return [
                    'error' => $remaining > 0
                        ? 'Posisi puzzle belum tepat. Coba lagi.'
                        : 'Batas percobaan captcha habis. Muat ulang captcha.',
                    'remaining_attempts' => $remaining,
                ];
            }

            $challenge->update(['used_at' => now()]);

            return ['success' => true];
        });

        if (isset($challenge['error'])) {
            $remaining = $challenge['remaining_attempts'] ?? null;
            $message = $remaining !== null
                ? $challenge['error'] . ' Sisa percobaan: ' . $remaining . '.'
                : $challenge['error'];

            throw ValidationException::withMessages([
                'captcha_id' => [$message],
                'slider_ratio' => [$message],
            ]);
        }
    }

    /**
     * Mode Turnstile tetap memakai captcha_id sebagai nonce sekali pakai.
     */
    private function consumeChallenge(string $captchaId): void
    {
        $error = DB::transaction(function () use ($captchaId): ?string {
            $challenge = CaptchaChallenge::whereKey($captchaId)->lockForUpdate()->first();

            if (!$challenge) {
                return 'Captcha tidak ditemukan. Muat ulang captcha.';
            }

            if ($challenge->used_at !== null) {
                return 'Captcha sudah digunakan. Muat ulang captcha.';
            }

            if ($challenge->expires_at->isPast()) {
                $challenge->update(['used_at' => now()]);
                return 'Captcha sudah kedaluwarsa. Muat ulang captcha.';
            }

            $challenge->update(['used_at' => now()]);

            return null;
        });

        if ($error !== null) {
            throw ValidationException::withMessages([
                'captcha_id' => [$error],
            ]);
        }
    }

    private function turnstileConfigured(): bool
    {
        return trim((string) config('services.captcha.turnstile.site_key')) !== ''
            && trim((string) config('services.captcha.turnstile.secret_key')) !== '';
    }

    /**
     * @return array{0:string,1:string} data URL background dan piece
     */
    private function render(float $targetRatio, int $pieceY): array
    {
        if (!function_exists('imagecreatetruecolor')) {
            throw new \RuntimeException('Ekstensi GD PHP diperlukan untuk captcha.');
        }

        $width = self::WIDTH;
        $height = self::HEIGHT;
        $pieceSize = self::PIECE_SIZE;
        $pieceX = (int) round($targetRatio * ($width - $pieceSize));

        $background = imagecreatetruecolor($width, $height);
        imageantialias($background, true);

        // Latar gradasi obsidian dengan aksen lavender dan mint.
        for ($y = 0; $y < $height; $y++) {
            $t = $y / max(1, $height - 1);
            $r = (int) (8 + 18 * $t);
            $g = (int) (12 + 22 * $t);
            $b = (int) (26 + 42 * $t);
            $lineColor = imagecolorallocate($background, $r, $g, $b);
            imageline($background, 0, $y, $width, $y, $lineColor);
        }

        $lavender = imagecolorallocatealpha($background, 167, 139, 250, 74);
        $mint = imagecolorallocatealpha($background, 110, 231, 183, 82);
        $line = imagecolorallocatealpha($background, 196, 181, 253, 88);

        for ($i = 0; $i < 9; $i++) {
            $cx = random_int(-30, $width + 30);
            $cy = random_int(-30, $height + 30);
            $radius = random_int(18, 74);
            imagefilledellipse($background, $cx, $cy, $radius * 2, $radius * 2, $i % 2 === 0 ? $lavender : $mint);
        }

        for ($i = 0; $i < 6; $i++) {
            $x1 = random_int(0, $width);
            $y1 = random_int(0, $height);
            imageline($background, $x1, $y1, $x1 + random_int(30, 170), $y1 + random_int(-45, 45), $line);
        }

        // Potongan diambil sebelum celah digambar.
        $piece = imagecreatetruecolor($pieceSize, $pieceSize);
        imagealphablending($piece, false);
        imagesavealpha($piece, true);
        $transparent = imagecolorallocatealpha($piece, 0, 0, 0, 127);
        imagefill($piece, 0, 0, $transparent);
        imagecopy($piece, $background, 0, 0, $pieceX, $pieceY, $pieceSize, $pieceSize);

        // Celah puzzle di latar: gelap dengan garis tepi lavender.
        $hole = imagecolorallocatealpha($background, 5, 8, 18, 12);
        imagefilledrectangle($background, $pieceX, $pieceY, $pieceX + $pieceSize - 1, $pieceY + $pieceSize - 1, $hole);
        imagerectangle($background, $pieceX, $pieceY, $pieceX + $pieceSize - 1, $pieceY + $pieceSize - 1, $line);

        // Aksen kecil di empat sisi celah agar terasa seperti puzzle.
        $knob = imagecolorallocatealpha($background, 5, 8, 18, 12);
        imagefilledellipse($background, $pieceX + (int) ($pieceSize / 2), $pieceY, 18, 18, $knob);
        imagefilledellipse($background, $pieceX + (int) ($pieceSize / 2), $pieceY + $pieceSize, 18, 18, $knob);

        ob_start();
        imagepng($background, null, 6);
        $backgroundPng = (string) ob_get_clean();

        ob_start();
        imagepng($piece, null, 6);
        $piecePng = (string) ob_get_clean();

        imagedestroy($background);
        imagedestroy($piece);

        return [
            'data:image/png;base64,' . base64_encode($backgroundPng),
            'data:image/png;base64,' . base64_encode($piecePng),
        ];
    }
}
