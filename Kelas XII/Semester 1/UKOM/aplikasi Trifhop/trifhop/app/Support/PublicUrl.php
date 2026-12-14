<?php

namespace App\Support;

use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Storage;

/**
 * Satu pintu untuk menentukan alamat publik backend.
 *
 * Urutan prioritas:
 *   1. TUNNEL_URL  -> URL ngrok/cloudflared yang aktif (HTTPS).
 *   2. APP_URL     -> alamat LAN/lokal seperti biasa.
 *
 * Tujuannya: mengganti mode tunnel <-> LAN cukup dengan mengubah satu baris
 * di .env, tanpa menyentuh kode, link gambar, maupun callback Midtrans.
 */
class PublicUrl
{
    /**
     * Tukar http://<host>/storage/... menjadi /storage/...
     *
     * Dipakai Supabase/backend lain supaya gambar tidak terikat ke host lama
     * ketika Ngrok/LAN/Turnstile origin silih berganti.
     */
    public static function toRelativeStorage(?string $path): string
    {
        $path = trim((string) $path);

        if ($path === '') {
            return '';
        }

        // URL eksternal (CDN, Unsplash, dsb.) dibiarkan apa adanya.
        if (filter_var($path, FILTER_VALIDATE_URL)) {
            return $path;
        }

        return self::normalizeRelative($path);
    }

    /**
     * Ambil URL publik untuk file di disk "public".
     */
    public static function storageUrl(?string $path): ?string
    {
        $path = trim((string) $path);

        if ($path === '') {
            return null;
        }

        if (filter_var($path, FILTER_VALIDATE_URL)) {
            return $path;
        }

        $relative = self::normalizeRelative($path);

        return rtrim(self::base()->to('/' . ltrim($relative, '/')), '/');
    }

    /**
     * URL absolut untuk sebuah path aplikasi (mis. "/api/midtrans/webhook").
     */
    public static function absolute(string $path = '/'): string
    {
        return self::base()->to($path);
    }

    /**
     * Service URL tanpa slash di akhir, dipakai untuk mendeteksi redirect loop.
     */
    public static function origin(): string
    {
        return rtrim(self::absolute('/'), '/');
    }

    /**
     * Mode alamat yang sedang aktif: "tunnel" atau "lan".
     */
    public static function mode(): string
    {
        return self::tunnelUrl() !== null ? 'tunnel' : 'lan';
    }

    /**
     * URL tunnel yang aktif, null bila tidak dikonfigurasi.
     */
    public static function tunnelUrl(): ?string
    {
        $tunnel = trim((string) config('services.tunnel.url', ''));

        if ($tunnel === '') {
            return null;
        }

        // Jaga-jaga: hanya terima http/https yang valid.
        if (! filter_var($tunnel, FILTER_VALIDATE_URL)) {
            return null;
        }

        return rtrim($tunnel, '/');
    }

    /**
     * Daftar origin tambahan (tunnel + APP_URL) untuk validasi host/CORS.
     *
     * @return array<int, string>
     */
    public static function allowedOrigins(): array
    {
        $origins = array_filter([
            self::tunnelUrl(),
            rtrim((string) config('app.url'), '/'),
        ]);

        return array_values(array_unique($origins));
    }

    /**
     * Bangun generator URL Laravel dengan host yang tepat.
     *
     * Kalau request datang lewat tunnel (header X-Forwarded-* dari ngrok),
     * host yang dipakai adalah host tunnel â€” bukan host internal Laravel.
     * Ini mencegah redirect loop pada Sanctum dan URL callback Midtrans
     * yang menunjuk ke 127.0.0.1.
     */
    public static function urlGenerator($generator = null)
    {
        $generator ??= app('url');
        $root = self::publicRoot();

        if ($root === null) {
            return $generator;
        }

        // Jangan menyentuh instance default: forceRootUrl() pada instance itu
        // membuat tagged section global ikut menunjuk host publik dan memicu
        // rekursi saat generator membuat URL lain. Clone dulu, lalu set host.
        $clone = clone $generator;
        $clone->forceRootUrl($root);

        // UrlGenerator::formatRoot() menukar skema root dengan $scheme yang
        // diminta; untuk mode tunnel skema itu WAJIB https agar Midtrans
        // menerima callback dan gambar tidak mixed-content.
        $scheme = parse_url($root, PHP_URL_SCHEME);

        if ($scheme === 'https') {
            $clone->forceScheme('https');
        }

        return $clone;
    }

    /**
     * Host publik yang harus dipakai, atau null kalau cukup ikut request.
     *
     * - Request lewat proxy (ngrok)  -> host dari X-Forwarded-Host.
     * - Mode tunnel tanpa header     -> TUNNEL_URL.
     * - Selain itu (LAN/lokal)       -> null (tidak diubah).
     */
    protected static function publicRoot(): ?string
    {
        $request = request();

        if (self::isForwarded($request)) {
            return self::forwardedOrigin($request);
        }

        $tunnel = self::tunnelUrl();

        if ($tunnel === null) {
            return null;
        }

        return $tunnel;
    }

    /**
     * True bila request membawa header X-Forwarded-* dari reverse proxy.
     */
    protected static function isForwarded($request): bool
    {
        return $request->headers->has('X-Forwarded-Host')
            || $request->headers->has('X-Forwarded-Proto')
            || $request->headers->has('Forwarded');
    }

    /**
     * Origin asli di balik proxy (https://xxxx.ngrok-free.app).
     */
    protected static function forwardedOrigin($request): string
    {
        $proto = $request->headers->get('X-Forwarded-Proto', $request->getScheme());
        $host = $request->headers->get('X-Forwarded-Host', $request->getHost());

        // X-Forwarded-Host bisa berisi daftar dipisah koma.
        $host = trim(explode(',', (string) $host)[0]);
        $proto = trim(explode(',', (string) $proto)[0]);

        // Kembalikan ke domain publik (ngrok menyembunyikan port internal).
        $tunnel = self::tunnelUrl();
        if ($tunnel !== null) {
            return $tunnel;
        }

        $port = $request->headers->get('X-Forwarded-Port');
        $defaultPort = $proto === 'https' ? '443' : '80';

        if ($port !== null && trim($port) !== '' && trim($port) !== $defaultPort && ! str_contains($host, ':')) {
            $host .= ':' . trim($port);
        }

        return $proto . '://' . $host;
    }

    /**
     * Base generator: existing "url" service lalu generator yang sudah
     * diarahkan ke host tunnel bila perlu.
     */
    protected static function base()
    {
        return self::urlGenerator();
    }

    /**
     * Normalkan path storage menjadi "/storage/xxx" atau "images/xxx".
     */
    protected static function normalizeRelative(string $path): string
    {
        $path = ltrim($path, '/');

        // Hilangkan awalan storage_path bila ada.
        if (str_contains($path, 'storage/app/public/')) {
            $path = substr($path, strpos($path, 'storage/app/public/') + strlen('storage/app/public/'));
            $path = 'storage/' . ltrim($path, '/');
        }

        // Sudah "/images/..." atau "/storage/..." -> pakai apa adanya.
        // Jangan tambah "storage/" untuk folder publik lain.
        return $path;
    }

    /**
     * URL publik untuk file disk "public" + fallback file lokal.
     *
     * Dipakai Product::getAbsoluteImageUrlAttribute() supaya gambar hasil
     * upload tetap muncul ketika host berubah (tunnel <-> LAN).
     */
    public static function forDisk(?string $path, string $disk = 'public'): ?string
    {
        $path = trim((string) $path);

        if ($path === '') {
            return null;
        }

        if (filter_var($path, FILTER_VALIDATE_URL)) {
            return $path;
        }

        try {
            return rtrim(self::base()->to('/' . ltrim(self::normalizeRelative($path), '/')), '/');
        } catch (\Throwable $e) {
            Log::warning('Gagal membuat URL publik', ['path' => $path, 'error' => $e->getMessage()]);

            return Storage::disk($disk)->url($path);
        }
    }
}
