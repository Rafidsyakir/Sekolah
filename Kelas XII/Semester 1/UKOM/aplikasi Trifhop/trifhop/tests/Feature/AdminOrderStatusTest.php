<?php

namespace Tests\Feature;

use App\Models\Transaction;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class AdminOrderStatusTest extends TestCase
{
    use RefreshDatabase;

    private function admin(): User
    {
        return User::create([
            'name' => 'Admin Test',
            'email' => 'admin.test@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'admin',
        ]);
    }

    private function order(string $status = 'pending'): Transaction
    {
        $customer = User::create([
            'name' => 'Customer Test',
            'email' => 'customer.order@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);

        return Transaction::create([
            'user_id' => $customer->id,
            'invoice_code' => 'TRFTEST' . strtoupper(substr(md5((string) microtime(true)), 0, 6)),
            'total_price' => 150000,
            'status' => $status,
            'customer_name' => 'Customer Test',
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Test No. 1',
            'ordered_at' => now(),
        ]);
    }

    public function test_admin_orders_page_loads_without_error(): void
    {
        $this->order();

        $this->actingAs($this->admin())
            ->get('/admin/orders')
            ->assertOk()
            ->assertSee('Manajemen Pesanan');
    }

    public function test_admin_can_complete_order_via_post(): void
    {
        $order = $this->order();

        $this->actingAs($this->admin())
            ->post("/admin/orders/{$order->id}/update-status", ['status' => 'finished'])
            ->assertRedirect("/admin/orders/{$order->id}");

        $order->refresh();
        $this->assertSame('finished', $order->status);
        $this->assertNotNull($order->finished_at);
    }

    public function test_update_status_also_accepts_patch(): void
    {
        $order = $this->order();

        $this->actingAs($this->admin())
            ->patch("/admin/orders/{$order->id}/update-status", ['status' => 'finished'])
            ->assertRedirect("/admin/orders/{$order->id}");

        $this->assertSame('finished', $order->refresh()->status);
    }

    public function test_setting_status_back_to_pending_does_not_fail(): void
    {
        $order = $this->order('packed');

        $this->actingAs($this->admin())
            ->post("/admin/orders/{$order->id}/update-status", ['status' => 'pending'])
            ->assertRedirect("/admin/orders/{$order->id}");

        $this->assertSame('pending', $order->refresh()->status);
    }

    public function test_order_detail_page_loads(): void
    {
        $order = $this->order();

        $this->actingAs($this->admin())
            ->get("/admin/orders/{$order->id}")
            ->assertOk()
            ->assertSee('Detail Pesanan');
    }
}
