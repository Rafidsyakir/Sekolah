<?php

namespace Tests\Feature;

use App\Models\Transaction;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class AdminShippingTest extends TestCase
{
    use RefreshDatabase;

    private function admin(): User
    {
        return User::create([
            'name' => 'Admin Shipping',
            'email' => 'admin.shipping@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'admin',
        ]);
    }

    private function order(string $status = 'pending', string $paymentStatus = 'PAID', array $overrides = []): Transaction
    {
        $customer = User::firstOrCreate(
            ['email' => 'customer.shipping@example.com'],
            [
                'name' => 'Customer Shipping',
                'password' => Hash::make('rahasia123'),
                'role' => 'customer',
            ]
        );

        return Transaction::create(array_merge([
            'user_id' => $customer->id,
            'invoice_code' => 'TRFSHIP' . strtoupper(substr(md5(uniqid('', true)), 0, 6)),
            'total_price' => 175000,
            'status' => $status,
            'payment_status' => $paymentStatus,
            'paid_at' => $paymentStatus === 'PAID' ? now() : null,
            'customer_name' => 'Customer Shipping',
            'customer_phone' => '081298765432',
            'shipping_address' => 'Jl. Pengiriman No. 8, Bandung',
            'ordered_at' => now(),
        ], $overrides));
    }

    public function test_shipping_monitor_page_loads_and_shows_orders(): void
    {
        $order = $this->order();

        $this->actingAs($this->admin())
            ->get('/admin/shipping')
            ->assertOk()
            ->assertSee('Pengiriman')
            ->assertSee($order->invoice_code)
            ->assertSee('LUNAS');
    }

    public function test_shipping_filter_separates_unpaid_orders(): void
    {
        $unpaid = $this->order('pending', 'UNPAID');
        $paid = $this->order('pending', 'PAID');

        $response = $this->actingAs($this->admin())
            ->get('/admin/shipping?status=unpaid')
            ->assertOk();

        $response->assertSee($unpaid->invoice_code);
        $response->assertDontSee($paid->invoice_code);
    }

    public function test_admin_can_save_courier_and_tracking_and_notify_buyer(): void
    {
        $order = $this->order('packed', 'PAID');

        $this->actingAs($this->admin())
            ->post("/admin/orders/{$order->id}/shipping", [
                'courier' => 'JNE',
                'courier_service' => 'REG',
                'tracking_number' => 'JNE123456789',
                'status' => 'sent',
            ])
            ->assertRedirect()
            ->assertSessionHas('success');

        $order->refresh();
        $this->assertSame('sent', $order->status);
        $this->assertSame('JNE', $order->courier);
        $this->assertSame('JNE123456789', $order->tracking_number);
        $this->assertNotNull($order->sent_at);
        $this->assertDatabaseHas('app_notifications', [
            'user_id' => $order->user_id,
            'type' => 'order_shipped',
        ]);
    }

    public function test_admin_cannot_ship_unpaid_order(): void
    {
        $order = $this->order('pending', 'UNPAID');

        $this->actingAs($this->admin())
            ->post("/admin/orders/{$order->id}/shipping", [
                'courier' => 'JNE',
                'tracking_number' => 'JNE0001',
                'status' => 'sent',
            ])
            ->assertRedirect()
            ->assertSessionHas('error');

        $this->assertSame('pending', $order->refresh()->status);
        $this->assertNull($order->tracking_number);
    }

    public function test_tracking_number_is_required_when_marking_sent(): void
    {
        $order = $this->order('packed', 'PAID');

        $this->actingAs($this->admin())
            ->post("/admin/orders/{$order->id}/shipping", [
                'courier' => 'JNE',
                'tracking_number' => '',
                'status' => 'sent',
            ])
            ->assertRedirect()
            ->assertSessionHas('error');

        $this->assertSame('packed', $order->refresh()->status);
    }

    public function test_cancelled_order_cannot_be_shipped(): void
    {
        $order = $this->order('cancelled', 'PAID');

        $this->actingAs($this->admin())
            ->post("/admin/orders/{$order->id}/shipping", [
                'courier' => 'JNE',
                'tracking_number' => 'JNE999',
                'status' => 'sent',
            ])
            ->assertRedirect()
            ->assertSessionHas('error');

        $this->assertSame('cancelled', $order->refresh()->status);
    }
}
