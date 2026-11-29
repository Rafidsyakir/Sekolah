<?php

namespace TestsFeature;

use App\Models\Transaction;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class AdminReportingTest extends TestCase
{
    use RefreshDatabase;

    private function admin(): User
    {
        return User::create([
            'name' => 'Admin Report',
            'email' => 'admin.report@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'admin',
        ]);
    }

    private function customer(): User
    {
        return User::create([
            'name' => 'Customer Report',
            'email' => 'customer.report@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);
    }

    private function order(User $customer, string $status, int $total, $orderedAt): Transaction
    {
        return Transaction::create([
            'user_id' => $customer->id,
            'invoice_code' => 'TRFREPORT' . strtoupper(substr(md5(uniqid('', true)), 0, 8)),
            'total_price' => $total,
            'status' => $status,
            'payment_status' => 'PAID',
            'customer_name' => $customer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Laporan No. 1',
            'ordered_at' => $orderedAt,
        ]);
    }

    public function test_orders_csv_export_is_real_and_respects_status_filter(): void
    {
        $customer = $this->customer();
        $finished = $this->order($customer, 'finished', 150000, now());
        $pending = $this->order($customer, 'pending', 90000, now());

        $response = $this->actingAs($this->admin())
            ->get('/admin/orders/export?status=finished');

        $response->assertOk();
        $this->assertStringContainsString('text/csv', $response->headers->get('content-type'));

        $csv = $response->streamedContent();
        $this->assertStringContainsString('Invoice', $csv);
        $this->assertStringContainsString($finished->invoice_code, $csv);
        $this->assertStringNotContainsString($pending->invoice_code, $csv);
    }

    public function test_reports_date_filter_excludes_orders_outside_period(): void
    {
        $customer = $this->customer();
        $this->order($customer, 'finished', 150000, now());
        $this->order($customer, 'finished', 999000, now()->subYears(2));

        $response = $this->actingAs($this->admin())->get(
            '/admin/reports?start_date=' . now()->subMonth()->format('Y-m-d') . '&end_date=' . now()->format('Y-m-d')
        );

        $response->assertOk()
            ->assertSee('Rp 150.000')
            ->assertDontSee('Rp 999.000');
    }

    public function test_reports_reject_end_date_before_start_date(): void
    {
        $this->actingAs($this->admin())
            ->get('/admin/reports?start_date=2026-02-01&end_date=2026-01-01')
            ->assertSessionHasErrors('end_date');
    }
}
