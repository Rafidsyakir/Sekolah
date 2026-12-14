<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class OrderRoutesTest extends TestCase
{
    use RefreshDatabase;

    public function test_current_and_past_order_routes_are_not_shadowed_by_order_detail(): void
    {
        $user = User::create([
            'name' => 'Order Route User',
            'email' => 'order.routes@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);

        Sanctum::actingAs($user);

        $this->getJson('/api/orders/current')
            ->assertOk()
            ->assertJsonPath('success', true);

        $this->getJson('/api/orders/past')
            ->assertOk()
            ->assertJsonPath('success', true);
    }

    public function test_guest_api_request_redirects_to_login_instead_of_error(): void
    {
        $this->get('/login')->assertOk();

        $this->get('/api/orders/current')->assertRedirect('/login');
    }
}
