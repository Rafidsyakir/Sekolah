<?php

namespace App\Console\Commands;

use App\Support\PublicUrl;
use Illuminate\Console\Command;

class TunnelStatusCommand extends Command
{
    /**
     * Cek cepat alamat publik backend: apakah tunnel aktif, host mana yang
     * dipakai gambar/callback, dan apakah konfigurasinya saling cocok.
     *
     * Pemakaian:
     *   php artisan trifhop:tunnel
     *   php artisan trifhop:tunnel --json
     */
    protected $signature = 'trifhop:tunnel
                            {--json : Cetak hasil sebagai JSON untuk script}';

    protected $description = 'Tampilkan status alamat publik Trifhop (ngrok/LAN) beserta validasinya';

    public function handle(): int
    {
        $appUrl = rtrim((string) config('app.url'), '/');
        $tunnel = PublicUrl::tunnelUrl();
        $active = PublicUrl::origin();

        $checks = [
            'app_url' => $appUrl,
            'tunnel_url' => $tunnel,
            'active_url' => $active,
            'mode' => $tunnel !== null ? 'tunnel' : 'lan',
            'storage_url' => PublicUrl::storageUrl('/storage/probe.jpg'),
            'product_sample_url' => PublicUrl::absolute('/images/products'),
            'midtrans_notification_url' => config('services.midtrans.notification_url')
                ?: PublicUrl::absolute('/api/midtrans/notification'),
            'turnstile_origin' => (string) config('services.captcha.turnstile.origin'),
        ];

        $problems = [];

        if ($tunnel !== null && ! str_starts_with($tunnel, 'https://')) {
            $problems[] = 'TUNNEL_URL sebaiknya memakai https:// (Midtrans menolak callback non-HTTPS).';
        }

        if ($tunnel === null && str_starts_with($appUrl, 'http://') && ! $this->isLoopbackOrLan($appUrl)) {
            $problems[] = 'APP_URL publik tetapi bukan HTTPS; Midtrans webhook tidak akan masuk.';
        }

        if (str_contains((string) config('services.captcha.turnstile.origin'), 'ngrok')) {
            $problems[] = 'TURNSTILE_WEBVIEW_ORIGIN masih menunjuk domain ngrok; gunakan https://trifhop.app.';
        }

        $checks['problems'] = $problems;

        if ($this->option('json')) {
            $this->line(json_encode($checks, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES));

            return empty($problems) ? self::SUCCESS : self::FAILURE;
        }

        $this->newLine();
        $this->line('  <fg=cyan;options=bold>Trifhop — Alamat Publik</>');
        $this->newLine();
        $this->line('  APP_URL            : ' . ($appUrl ?: '-'));
        $this->line('  TUNNEL_URL         : ' . ($tunnel ?: '<fg=gray>(kosong — mode LAN)</>'));
        $this->line('  Alamat aktif       : <fg=green;options=bold>' . $active . '</>');
        $this->line('  Mode               : ' . $checks['mode']);
        $this->line('  URL gambar         : ' . $checks['storage_url']);
        $this->line('  Callback Midtrans  : ' . $checks['midtrans_notification_url']);
        $this->line('  Origin Turnstile   : ' . $checks['turnstile_origin']);
        $this->newLine();

        if (empty($problems)) {
            $this->line('  <fg=green>OK</> Konfigurasi alamat konsisten.');

            return self::SUCCESS;
        }

        foreach ($problems as $problem) {
            $this->line('  <fg=yellow>!</> ' . $problem);
        }

        return self::FAILURE;
    }

    /**
     * True bila URL menunjuk ke localhost atau IP LAN biasa.
     */
    protected function isLoopbackOrLan(string $url): bool
    {
        $host = parse_url($url, PHP_URL_HOST) ?: '';

        if (in_array($host, ['localhost', '127.0.0.1', '::1'], true)) {
            return true;
        }

        return (bool) preg_match('/^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/', $host);
    }
}
