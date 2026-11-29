<?php

namespace Tests\Feature;

use App\Models\Coupon;
use App\Models\Transaction;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class AdminListFiltersTest extends TestCase
{
    use RefreshDatabase;

    private function admin(): User
    {
        return User::create([
            'name' => 'Admin Filter',
            'email' => 'admin.filter@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'admin',
        ]);
    }

    private function customer(string $name, string $email, string $phone = '081200000000'): User
    {
        return User::create([
            'name' => $name,
            'email' => $email,
            'phone' => $phone,
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);
    }

    private function order(User $customer, string $invoice, string $status = 'pending'): Transaction
    {
        return Transaction::create([
            'user_id' => $customer->id,
            'invoice_code' => $invoice,
            'total_price' => 150000,
            'status' => $status,
            'customer_name' => $customer->name,
            'customer_phone' => $customer->phone,
            'shipping_address' => 'Jl. Filter No. 1',
            'ordered_at' => now(),
        ]);
    }

    public function test_orders_can_be_searched_by_customer_name_or_invoice(): void
    {
        $alice = $this->customer('Alice Filter', 'alice.filter@example.com');
        $bob = $this->customer('Bob Filter', 'bob.filter@example.com');
        $this->order($alice, 'TRFALICE001');
        $this->order($bob, 'TRFBOB001');
        $admin = $this->admin();

        $this->actingAs($admin)
            ->get('/admin/orders?q=Alice')
            ->assertOk()
            ->assertSee('TRFALICE001')
            ->assertDontSee('TRFBOB001');

        $this->actingAs($admin)
            ->get('/admin/orders?q=TRFBOB001')
            ->assertOk()
            ->assertSee('TRFBOB001')
            ->assertDontSee('TRFALICE001');
    }

    public function test_processing_tab_combines_packed_and_sent_orders(): void
    {
        $customer = $this->customer('Processing Filter', 'processing.filter@example.com');
        $this->order($customer, 'TRFPENDING01', 'pending');
        $this->order($customer, 'TRFPACKED01', 'packed');
        $this->order($customer, 'TRFSENT001', 'sent');
        $this->order($customer, 'TRFFINISH01', 'finished');

        $this->actingAs($this->admin())
            ->get('/admin/orders?status=processing')
            ->assertOk()
            ->assertSee('TRFPACKED01')
            ->assertSee('TRFSENT001')
            ->assertDontSee('TRFPENDING01')
            ->assertDontSee('TRFFINISH01');
    }

    public function test_order_export_respects_search_query(): void
    {
        $alice = $this->customer('Alice Export', 'alice.export@example.com');
        $bob = $this->customer('Bob Export', 'bob.export@example.com');
        $this->order($alice, 'TRFEXPORTALICE');
        $this->order($bob, 'TRFEXPORTBOB');

        $response = $this->actingAs($this->admin())
            ->get('/admin/orders/export?q=Alice');

        $response->assertOk();
        $csv = $response->streamedContent();

        $this->assertStringContainsString('TRFEXPORTALICE', $csv);
        $this->assertStringNotContainsString('TRFEXPORTBOB', $csv);
        $this->assertStringContainsString('Tanggal', $csv);
    }

    public function test_customers_can_be_searched_by_name_email_or_phone(): void
    {
        $alice = $this->customer('Alice Search', 'alice.search@example.com', '081211112222');
        $bob = $this->customer('Bob Search', 'bob.search@example.com', '081233334444');
        $admin = $this->admin();

        $this->actingAs($admin)
            ->get('/admin/customers?q=alice.search@example.com')
            ->assertOk()
            ->assertSee($alice->name)
            ->assertDontSee($bob->name);

        $this->actingAs($admin)
            ->get('/admin/customers?q=081233334444')
            ->assertOk()
            ->assertSee($bob->name)
            ->assertDontSee($alice->name);
    }

    public function test_coupon_list_shows_expiry_and_expired_status(): void
    {
        Coupon::create([
            'code' => 'EXPIRED10',
            'type' => 'percentage',
            'value' => 10,
            'minimum_purchase' => 0,
            'used_count' => 0,
            'starts_at' => now()->subMonth(),
            'expires_at' => now()->subDay(),
            'is_active' => true,
        ]);

        $this->actingAs($this->admin())
            ->get('/admin/coupons')
            ->assertOk()
            ->assertSee('EXPIRED10')
            ->assertSee('Kedaluwarsa')
            ->assertSee('Berlaku hingga');
    }
}
