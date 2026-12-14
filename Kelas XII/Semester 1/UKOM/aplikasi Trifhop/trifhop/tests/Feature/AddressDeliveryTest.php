<?php

namespace Tests\Feature;

use App\Models\Address;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class AddressDeliveryTest extends TestCase
{
    use RefreshDatabase;

    private function user(): User
    {
        return User::create([
            'name' => 'Pembeli Alamat',
            'email' => 'alamat@example.com',
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);
    }

    private function payload(array $overrides = []): array
    {
        return array_merge([
            'label' => 'Rumah',
            'recipient_name' => 'Pembeli Alamat',
            'phone' => '081234567890',
            'address' => 'Jl. Merdeka No. 10, RT 02/RW 03',
            'district' => 'Coblong',
            'city' => 'Bandung',
            'province' => 'Jawa Barat',
            'postal_code' => '40132',
            'delivery_note' => 'Pagar hijau sebelah warung',
            'latitude' => -6.8915,
            'longitude' => 107.6107,
        ], $overrides);
    }

    public function test_complete_delivery_address_is_saved_as_default(): void
    {
        $user = $this->user();
        Sanctum::actingAs($user);

        $this->postJson('/api/addresses', $this->payload())
            ->assertCreated()
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.city', 'Bandung')
            ->assertJsonPath('data.postal_code', '40132')
            ->assertJsonPath('data.delivery_note', 'Pagar hijau sebelah warung')
            ->assertJsonPath('data.is_default', true)
            ->assertJsonPath('data.full_address', 'Jl. Merdeka No. 10, RT 02/RW 03, Coblong, Bandung, Jawa Barat, 40132, Catatan: Pagar hijau sebelah warung');

        $this->assertDatabaseHas('addresses', [
            'user_id' => $user->id,
            'province' => 'Jawa Barat',
            'district' => 'Coblong',
            'postal_code' => '40132',
        ]);
    }

    public function test_address_requires_region_and_five_digit_postal_code(): void
    {
        Sanctum::actingAs($this->user());

        $this->postJson('/api/addresses', $this->payload([
            'district' => '',
            'city' => '',
            'province' => '',
            'postal_code' => '4013',
        ]))
            ->assertStatus(422)
            ->assertJsonValidationErrors(['district', 'city', 'province', 'postal_code']);

        $this->assertSame(0, Address::count());
    }

    public function test_second_address_can_become_default_without_leaving_two_defaults(): void
    {
        $user = $this->user();
        Sanctum::actingAs($user);

        $this->postJson('/api/addresses', $this->payload())->assertCreated();
        $second = $this->postJson('/api/addresses', $this->payload([
            'label' => 'Kantor',
            'address' => 'Jl. Asia Afrika No. 8',
            'district' => 'Sumur Bandung',
            'postal_code' => '40111',
            'is_default' => true,
        ]))->assertCreated()->json('data');

        $this->assertSame(1, Address::where('user_id', $user->id)->where('is_default', true)->count());
        $this->assertTrue((bool) Address::find($second['id'])->is_default);
    }
}
