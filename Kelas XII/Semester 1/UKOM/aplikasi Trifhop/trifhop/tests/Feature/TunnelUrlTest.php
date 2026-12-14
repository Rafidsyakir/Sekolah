<?php

namespace Tests\Feature;

use App\Models\Product;
use App\Models\Transaction;
use App\Models\User;
use App\Support\PublicUrl;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

/**
 * Memastikan alamat publik (ngrok HTTPS <-> LAN) selalu konsisten:
 * gambar, callback Midtrans, dan URL generator mengikuti host yang aktif.
 */
class TunnelUrlTest extends TestCase
{
    use RefreshDatabase;

    /**
     * Paksa mode tunnel untuk satu test lalu kembalikan ke mode asal.
     */
    private function useTunnel(?string $url): void
    {
        config(['services.tunnel.url' => $url]);
        $this->app->instance('url', PublicUrl::urlGenerator());
    }

    public function test_lan_mode_uses_app_url_for_images_and_callbacks(): void
    {
        // APP_URL diambil dari .env pengembang (berubah tiap ganti Wi-Fi),
        // jadi generator harus dibangun ulang SETELAH config di-override.
        config([
            'services.tunnel.url' => '',
            'app.url' => 'http://192.168.40.238:8000',
            'services.midtrans.notification_url' => '',
        ]);
        $this->app['url'] = (new \Illuminate\Routing\UrlGenerator(
            $this->app['routes'],
            Request::create('http://192.168.40.238:8000', 'GET')
        ));
        $this->app->instance('url', PublicUrl::urlGenerator());

        $this->assertSame('lan', PublicUrl::mode());

        // Path publik seperti /images/... tidak boleh mendapat awalan /storage.
        $this->assertSame(
            'http://192.168.40.238:8000/images/products/seed-1.jpg',
            PublicUrl::storageUrl('/images/products/seed-1.jpg')
        );

        $this->assertSame(
            'http://192.168.40.238:8000/storage/products/upload.jpg',
            PublicUrl::storageUrl('storage/app/public/products/upload.jpg')
        );

        $this->assertSame(
            'http://192.168.40.238:8000/api/midtrans/notification',
            PublicUrl::absolute('/api/midtrans/notification')
        );
    }

    public function test_tunnel_mode_overrides_host_for_images_and_callbacks(): void
    {
        config([
            'services.tunnel.url' => 'https://trifhop-test.ngrok-free.app',
            'app.url' => 'http://192.168.40.238:8000',
            'services.midtrans.notification_url' => '',
        ]);
        $this->app->instance('url', PublicUrl::urlGenerator());

        $this->assertSame('tunnel', PublicUrl::mode());

        $this->assertSame(
            'https://trifhop-test.ngrok-free.app/api/midtrans/notification',
            PublicUrl::absolute('/api/midtrans/notification')
        );

        // Mode tunnel selalu HTTPS (diperlukan Midtrans webhook).
        $this->assertSame('https', parse_url(PublicUrl::absolute('/'), PHP_URL_SCHEME));
    }

    public function test_external_image_urls_are_not_rewritten(): void
    {
        $this->assertSame(
            'https://images.example.com/a.jpg',
            PublicUrl::storageUrl('https://images.example.com/a.jpg')
        );

        $this->assertNull(PublicUrl::storageUrl(''));
        $this->assertNull(PublicUrl::storageUrl(null));
    }

    public function test_product_resource_follows_forwarded_proxy_headers(): void
    {
        config([
            'services.tunnel.url' => '',
            'app.url' => 'http://127.0.0.1:8000',
        ]);

        $request = Request::create('/api/products', 'GET', [], [], [], [
            'HTTP_HOST' => '127.0.0.1:8000',
            'HTTP_X_FORWARDED_HOST' => 'abc123.ngrok-free.app',
            'HTTP_X_FORWARDED_PROTO' => 'https',
        ]);

        // Laravel me-resolve generator saat memproses request ini.
        $this->app->instance('request', $request);
        $this->app->instance('url', PublicUrl::urlGenerator());

        $product = new Product([
            'name' => 'Produk Uji',
            'price' => 10000,
            'stock' => 1,
            'image_url' => '/images/products/seed-1.jpg',
        ]);
        $product->additional_images = ['/storage/products/a.jpg'];

        $payload = (new \App\Http\Resources\ProductResource($product))->resolve($request);

        $this->assertSame(
            'https://abc123.ngrok-free.app/images/products/seed-1.jpg',
            $payload['absolute_image_url']
        );
        $this->assertSame(
            ['https://abc123.ngrok-free.app/storage/products/a.jpg'],
            $payload['absolute_additional_images']
        );
    }

    public function test_midtrans_callback_respects_manual_override(): void
    {
        $this->useTunnel('https://abc123.ngrok-free.app');
        config(['services.midtrans.notification_url' => 'https://callback.trifhop.test/midtrans']);

        $controller = new class extends \App\Http\Controllers\Api\CheckoutController {
            public function exposedNotificationUrl(): ?string
            {
                return $this->notificationUrl();
            }
        };

        // Env manual menang agar operator bisa menunjuk endpoint produksi.
        $this->assertSame('https://callback.trifhop.test/midtrans', $controller->exposedNotificationUrl());
    }

    public function test_midtrans_callback_falls_back_to_tunnel_url(): void
    {
        config(['services.midtrans.notification_url' => '']);
        $this->useTunnel('https://abc123.ngrok-free.app');

        $controller = new class extends \App\Http\Controllers\Api\CheckoutController {
            public function exposedNotificationUrl(): ?string
            {
                return $this->notificationUrl();
            }
        };

        $this->assertSame(
            'https://abc123.ngrok-free.app/api/midtrans/notification',
            $controller->exposedNotificationUrl()
        );
    }

    public function test_tunnel_status_command_reports_active_mode(): void
    {
        config([
            'services.tunnel.url' => 'https://abc123.ngrok-free.app',
            'app.url' => 'http://192.168.40.238:8000',
        ]);

        $this->artisan('trifhop:tunnel')
            ->expectsOutputToContain('https://abc123.ngrok-free.app')
            ->assertSuccessful();
    }

    public function test_tunnel_status_flags_non_https_url(): void
    {
        config(['services.tunnel.url' => 'http://abc123.ngrok-free.app']);

        $this->artisan('trifhop:tunnel')->assertFailed();
    }

    public function test_url_resolution_does_not_touch_order_totals(): void
    {
        // Regresi: perubahan URL tidak boleh memengaruhi data transaksi.
        $customer = User::create([
            'name' => 'Customer Tunnel',
            'email' => 'customer.tunnel@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);

        $order = Transaction::create([
            'user_id' => $customer->id,
            'invoice_code' => 'TRFTUNNEL01',
            'total_price' => 150000,
            'status' => 'pending',
            'payment_status' => 'PAID',
            'customer_name' => 'Customer Tunnel',
            'customer_phone' => '081200000000',
            'shipping_address' => 'Jl. Tunnel No. 1, Bandung',
            'ordered_at' => now(),
        ]);

        $this->useTunnel('https://abc123.ngrok-free.app');

        $this->assertSame(150000.0, (float) $order->fresh()->total_price);
    }
}
