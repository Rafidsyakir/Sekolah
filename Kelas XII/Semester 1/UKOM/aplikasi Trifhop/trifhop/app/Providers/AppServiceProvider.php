<?php

namespace App\Providers;

use App\Support\PublicUrl;
use Illuminate\Support\Facades\URL;
use Illuminate\Support\ServiceProvider;

class AppServiceProvider extends ServiceProvider
{
    /**
     * Register any application services.
     */
    public function register(): void
    {
        //
    }

    /**
     * Bootstrap any application services.
     */
    public function boot(): void
    {
        $path = trim(request()->path(), '/');

        if ($path === '' || $path === 'login' || $path === 'admin' || str_starts_with($path, 'admin/')) {
            app()->setLocale('id');
        }

        $this->forceHttpsWhenTunnelled();
        $this->bindTunnelAwareUrlGenerator();
    }

    /**
     * ngrok/cloudflared meneruskan trafik HTTPS ke Laravel lewat HTTP biasa.
     * Tanpa ini Laravel mengira koneksi tidak aman -> redirect loop,
     * URL aset/gambar memakai http://, dan cookie session ditolak.
     */
    protected function forceHttpsWhenTunnelled(): void
    {
        // Daftar proxy diatur sekali di bootstrap/app.php (trustProxies).
        if (PublicUrl::tunnelUrl() !== null) {
            URL::forceScheme('https');
        }
    }

    /**
     * Ganti generator URL default dengan versi yang sadar tunnel.
     *
     * Dengan begitu route(), url(), asset(), redirect, dan resource gambar
     * otomatis memakai domain ngrok saat mode tunnel aktif — bukan 127.0.0.1.
     */
    protected function bindTunnelAwareUrlGenerator(): void
    {
        // PENTING: jangan memakai app()->extend('url', ...) di sini.
        // Saat boot, service "url" belum resolved sehingga closure extend
        // dipanggil saat resolve -> request() -> resolve lagi (rekursi tanpa
        // henti, jalan lambat/stack overflow). Karena itu base generator
        // diambil langsung dari factory dan di-override sebagai instance.
        $base = $this->app['url'];

        $this->app->instance('url', PublicUrl::urlGenerator($base));
    }
}
