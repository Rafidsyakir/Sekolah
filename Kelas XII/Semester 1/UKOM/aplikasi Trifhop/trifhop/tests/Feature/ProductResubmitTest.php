<?php

namespace Tests\Feature;

use App\Models\Category;
use App\Models\Product;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class ProductResubmitTest extends TestCase
{
    use RefreshDatabase;

    private function user(string $email): User
    {
        return User::create([
            'name' => 'Seller Test',
            'email' => $email,
            'password' => Hash::make('rahasia123'),
            'role' => 'customer',
        ]);
    }

    private function product(User $seller, string $reviewStatus = 'rejected'): Product
    {
        $category = Category::firstOrCreate(['slug' => 'jaket'], ['name' => 'Jaket']);

        return Product::create([
            'user_id' => $seller->id,
            'category_id' => $category->id,
            'name' => 'Jaket Denim',
            'description' => 'Deskripsi lama yang perlu diperbaiki.',
            'price' => 120000,
            'stock' => 1,
            'reserved_stock' => 0,
            'weight' => 500,
            'condition' => 'good',
            'size' => 'M',
            'image_url' => '/images/products/test.jpg',
            'additional_images' => [],
            'status' => 'available',
            'review_status' => $reviewStatus,
            'rejection_reason' => $reviewStatus === 'rejected' ? 'Foto kurang jelas' : null,
        ]);
    }

    private function payload(): array
    {
        return [
            'name' => 'Jaket Denim Premium',
            'category_id' => Category::first()->id,
            'price' => 135000,
            'condition' => 'like_new',
            'description' => 'Sudah diperbaiki, foto jelas, bahan tebal tanpa sobek.',
            'size' => 'L',
            'brand' => 'Levis',
            'color' => 'Biru',
            'stock' => 2,
            'weight' => 700,
        ];
    }

    public function test_owner_can_resubmit_rejected_product_for_moderation(): void
    {
        $seller = $this->user('seller.resubmit@example.com');
        $product = $this->product($seller);
        Sanctum::actingAs($seller);

        $this->postJson("/api/my-products/{$product->id}/resubmit", $this->payload())
            ->assertOk()
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.review_status', 'pending_review')
            ->assertJsonPath('data.name', 'Jaket Denim Premium');

        $product->refresh();
        $this->assertSame('pending_review', $product->review_status);
        $this->assertNull($product->rejection_reason);
        $this->assertSame(135000, (int) $product->price);
        $this->assertSame(2, (int) $product->stock);
        $this->assertSame(700, (int) $product->weight);
    }

    public function test_non_owner_cannot_resubmit_product(): void
    {
        $owner = $this->user('seller.owner@example.com');
        $other = $this->user('seller.other@example.com');
        $product = $this->product($owner);
        Sanctum::actingAs($other);

        $this->postJson("/api/my-products/{$product->id}/resubmit", $this->payload())
            ->assertForbidden()
            ->assertJsonPath('success', false);

        $this->assertSame('rejected', $product->refresh()->review_status);
    }

    public function test_approved_product_cannot_be_resubmitted(): void
    {
        $seller = $this->user('seller.approved@example.com');
        $product = $this->product($seller, 'approved');
        Sanctum::actingAs($seller);

        $this->postJson("/api/my-products/{$product->id}/resubmit", $this->payload())
            ->assertStatus(422)
            ->assertJsonPath('success', false);
    }
}
