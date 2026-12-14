<?php

namespace Tests\Feature;

use App\Models\Category;
use App\Models\Product;
use App\Models\Transaction;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class DashboardMetricsTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $name, string $email, string $role): User
    {
        return User::create([
            'name' => $name,
            'email' => $email,
            'password' => Hash::make('rahasia123'),
            'role' => $role,
        ]);
    }

    private function order(User $customer, string $invoice, string $status, int $total): Transaction
    {
        return Transaction::create([
            'user_id' => $customer->id,
            'invoice_code' => $invoice,
            'total_price' => $total,
            'status' => $status,
            'payment_status' => $status === 'finished' ? 'PAID' : 'UNPAID',
            'customer_name' => $customer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Metrik No. 1',
            'ordered_at' => now(),
        ]);
    }

    public function test_dashboard_uses_units_and_finished_revenue_consistently(): void
    {
        $admin = $this->user('Admin Metrik', 'admin.metrik@example.com', 'admin');
        $customer = $this->user('Customer Metrik', 'customer.metrik@example.com', 'customer');
        $category = Category::create([
            'name' => 'Jaket Metrik',
            'slug' => 'jaket-metrik',
            'is_active' => true,
        ]);
        $product = Product::create([
            'user_id' => $customer->id,
            'category_id' => $category->id,
            'name' => 'Jaket Denim Metrik',
            'description' => 'Produk untuk pengujian metrik.',
            'price' => 50000,
            'stock' => 7,
            'reserved_stock' => 0,
            'condition' => 'good',
            'image_url' => '/images/products/test.jpg',
            'status' => 'available',
            'review_status' => 'approved',
        ]);

        $finished = $this->order($customer, 'TRFMETRIK001', 'finished', 150000);
        $finished->details()->create([
            'product_id' => $product->id,
            'price_at_purchase' => 50000,
            'quantity' => 3,
        ]);

        $pending = $this->order($customer, 'TRFMETRIK002', 'pending', 250000);
        $pending->details()->create([
            'product_id' => $product->id,
            'price_at_purchase' => 50000,
            'quantity' => 5,
        ]);

        $dashboard = $this->actingAs($admin)->get('/admin/dashboard');

        $dashboard->assertOk();
        $this->assertSame(150000, (int) $dashboard->viewData('totalRevenue'));
        $this->assertSame(2, $dashboard->viewData('totalOrders'));
        $this->assertSame(3, (int) $dashboard->viewData('soldProducts'));
        $this->assertSame(7, (int) $dashboard->viewData('availableStock'));
        $this->assertSame(150000, (int) $dashboard->viewData('salesByMonth')->sum('total'));
        $this->assertSame(3, (int) $dashboard->viewData('topProducts')->first()->sales_count);

        $orders = $this->actingAs($admin)->get('/admin/orders');
        $orders->assertOk();
        $this->assertSame(150000, (int) $orders->viewData('totalRevenue'));
    }

    public function test_unpaid_finished_orders_are_excluded_from_revenue(): void
    {
        $admin = $this->user('Admin Unpaid', 'admin.unpaid@example.com', 'admin');
        $customer = $this->user('Customer Unpaid', 'customer.unpaid@example.com', 'customer');

        Transaction::create([
            'user_id' => $customer->id,
            'invoice_code' => 'TRFUNPAID001',
            'total_price' => 500000,
            'status' => 'finished',
            'payment_status' => 'UNPAID',
            'customer_name' => $customer->name,
            'customer_phone' => '08123456789',
            'shipping_address' => 'Jl. Unpaid No. 1',
            'ordered_at' => now(),
        ]);

        $dashboard = $this->actingAs($admin)->get('/admin/dashboard');
        $dashboard->assertOk();
        $this->assertSame(0, (int) $dashboard->viewData('totalRevenue'));
        $this->assertSame(0, (int) $dashboard->viewData('soldProducts'));

        $orders = $this->actingAs($admin)->get('/admin/orders');
        $orders->assertOk();
        $this->assertSame(0, (int) $orders->viewData('totalRevenue'));
        $this->assertSame(0, (int) $orders->viewData('completedOrders'));

        $reports = $this->actingAs($admin)->get('/admin/reports');
        $reports->assertOk();
        $this->assertSame(0, (int) $reports->viewData('totalRevenue'));
        $this->assertSame(0, (int) $reports->viewData('completedOrders'));
        $this->assertSame(0, (int) $reports->viewData('productsSold'));
    }

    public function test_report_can_be_downloaded_as_csv(): void
    {
        $admin = $this->user('Admin CSV', 'admin.csv@example.com', 'admin');

        $response = $this->actingAs($admin)->get('/admin/reports/export');

        $response->assertOk();
        $response->assertHeader('content-type', 'text/csv; charset=UTF-8');
        $this->assertStringContainsString('Laporan Trifhop', $response->streamedContent());
        $this->assertStringContainsString('Ringkasan', $response->streamedContent());
    }

    public function test_guest_cannot_download_report_csv(): void
    {
        $this->get('/admin/reports/export')->assertRedirect(route('admin.login'));
    }

    public function test_report_can_be_downloaded_as_pdf(): void
    {
        $admin = $this->user('Admin PDF', 'admin.pdf@example.com', 'admin');

        $response = $this->actingAs($admin)->get('/admin/reports/pdf');

        $response->assertOk();
        $response->assertHeader('content-type', 'application/pdf');
        $this->assertStringStartsWith('%PDF-', $response->getContent());
    }

    public function test_guest_cannot_download_report_pdf(): void
    {
        $this->get('/admin/reports/pdf')->assertRedirect(route('admin.login'));
    }

    public function test_reports_use_actual_sold_revenue_for_top_products(): void
    {
        $admin = $this->user('Admin Laporan', 'admin.laporan.metrik@example.com', 'admin');
        $customer = $this->user('Customer Laporan', 'customer.laporan.metrik@example.com', 'customer');
        $category = Category::create([
            'name' => 'Sepatu Metrik',
            'slug' => 'sepatu-metrik',
            'is_active' => true,
        ]);
        $product = Product::create([
            'user_id' => $customer->id,
            'category_id' => $category->id,
            'name' => 'Sepatu Metrik',
            'description' => 'Produk untuk pengujian laporan.',
            'price' => 120000,
            'stock' => 2,
            'reserved_stock' => 0,
            'condition' => 'good',
            'image_url' => '/images/products/test.jpg',
            'status' => 'available',
            'review_status' => 'approved',
        ]);
        $order = $this->order($customer, 'TRFMETRIK003', 'finished', 200000);
        $order->details()->create([
            'product_id' => $product->id,
            'price_at_purchase' => 100000,
            'quantity' => 2,
        ]);

        $response = $this->actingAs($admin)->get('/admin/reports');

        $response->assertOk();
        $this->assertSame(2, (int) $response->viewData('productsSold'));
        $this->assertSame(2, (int) $response->viewData('topProducts')->first()->total_sold);
        $this->assertSame(200000, (int) $response->viewData('topProducts')->first()->revenue);
    }
}