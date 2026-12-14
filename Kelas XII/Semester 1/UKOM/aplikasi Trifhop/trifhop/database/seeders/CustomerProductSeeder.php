<?php

namespace Database\Seeders;

use App\Models\Category;
use App\Models\Product;
use App\Models\User;
use Illuminate\Database\Seeder;

/**
 * Contoh katalog milik beberapa customer agar toko mereka langsung berisi.
 * Jalankan dengan: php artisan db:seed --class=CustomerProductSeeder
 */
class CustomerProductSeeder extends Seeder
{
    public function run(): void
    {
        $catalog = [
            'rafidsyakir30@gmail.com' => [
                [
                    'category' => 'jacket',
                    'name' => 'Nike Windrunner Vintage Navy',
                    'price' => 189000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => 'M',
                    'color' => 'Navy',
                    'brand' => 'Nike',
                    'image_url' => '/images/products/seed-7.jpg',
                    'description' => 'Jaket windrunner Nike vintage warna navy. Ringan, original, dan cocok untuk gaya kasual sehari-hari.',
                ],
                [
                    'category' => 'jacket',
                    'name' => "Levi's 70500 Denim Jacket",
                    'price' => 245000,
                    'stock' => 1,
                    'condition' => 'like-new',
                    'size' => 'L',
                    'color' => 'Blue',
                    'brand' => "Levi's",
                    'image_url' => '/images/products/seed-6.jpg',
                    'description' => 'Denim jacket Levi\'s tipe 70500 dengan wash biru klasik. Kondisi terawat dan siap dipakai.',
                ],
                [
                    'category' => 't-shirt',
                    'name' => 'Stüssy Basic Tee Off-White',
                    'price' => 159000,
                    'stock' => 3,
                    'condition' => 'good',
                    'size' => 'M',
                    'color' => 'Off-White',
                    'brand' => 'Stüssy',
                    'image_url' => '/images/products/seed-4.jpg',
                    'description' => 'Kaos Stüssy basic warna off-white dengan bahan katun tebal. Nyaman untuk daily wear.',
                ],
            ],
            'kazzto30@gmail.com' => [
                [
                    'category' => 'hoodie',
                    'name' => 'Carhartt Hoodie Black',
                    'price' => 275000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => 'L',
                    'color' => 'Black',
                    'brand' => 'Carhartt',
                    'image_url' => '/images/products/seed-1.jpg',
                    'description' => 'Hoodie Carhartt warna hitam dengan bahan fleece tebal. Jahitan kuat dan nyaman dipakai.',
                ],
                [
                    'category' => 't-shirt',
                    'name' => 'Uniqlo Oversized Tee Yellow',
                    'price' => 99000,
                    'stock' => 4,
                    'condition' => 'new',
                    'size' => 'XL',
                    'color' => 'Yellow',
                    'brand' => 'Uniqlo',
                    'image_url' => '/images/products/seed-3.jpg',
                    'description' => 'Kaos oversized Uniqlo warna kuning. Bahan katun adem dengan potongan longgar.',
                ],
                [
                    'category' => 'jacket',
                    'name' => 'Dickies Bomber Jacket Navy',
                    'price' => 219000,
                    'stock' => 1,
                    'condition' => 'good',
                    'size' => 'M',
                    'color' => 'Navy',
                    'brand' => 'Dickies',
                    'image_url' => '/images/products/seed-7.jpg',
                    'description' => 'Bomber jacket Dickies warna navy. Desain minimalis dengan bahan yang tahan lama.',
                ],
            ],
            'nirmarafid@gmail.com' => [
                [
                    'category' => 'hoodie',
                    'name' => 'Champion Reverse Weave Hoodie Black',
                    'price' => 235000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => 'L',
                    'color' => 'Black',
                    'brand' => 'Champion',
                    'image_url' => '/images/products/seed-1.jpg',
                    'description' => 'Hoodie Champion Reverse Weave warna hitam. Bahan tebal khas Champion dan tetap nyaman.',
                ],
                [
                    'category' => 'jeans',
                    'name' => "Vintage Levi's 501 Original",
                    'price' => 210000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => '32',
                    'color' => 'Blue',
                    'brand' => "Levi's",
                    'image_url' => '/images/products/seed-5.jpg',
                    'description' => 'Jeans Levi\'s 501 original dengan potongan straight leg. Warna biru vintage yang natural.',
                ],
                [
                    'category' => 'knitwear',
                    'name' => 'Knit Sweater Oatmeal',
                    'price' => 145000,
                    'stock' => 3,
                    'condition' => 'good',
                    'size' => 'M',
                    'color' => 'Oatmeal',
                    'brand' => 'Unbranded',
                    'image_url' => '/images/products/seed-11.jpg',
                    'description' => 'Sweater rajutan warna oatmeal dengan tekstur lembut. Cocok untuk cuaca dingin.',
                ],
            ],
            'rfffdd3012@gmail.com' => [
                [
                    'category' => 't-shirt',
                    'name' => 'Supreme Box Logo Tee Black',
                    'price' => 320000,
                    'stock' => 1,
                    'condition' => 'good',
                    'size' => 'L',
                    'color' => 'Black',
                    'brand' => 'Supreme',
                    'image_url' => '/images/products/seed-4.jpg',
                    'description' => 'Kaos Supreme Box Logo warna hitam. Item streetwear favorit dengan bahan katun premium.',
                ],
                [
                    'category' => 'hoodie',
                    'name' => 'Adidas Trefoil Hoodie Charcoal',
                    'price' => 185000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => 'M',
                    'color' => 'Charcoal',
                    'brand' => 'Adidas',
                    'image_url' => '/images/products/seed-1.jpg',
                    'description' => 'Hoodie Adidas dengan logo trefoil warna charcoal. Bahan lembut dan potongan relaxed.',
                ],
                [
                    'category' => 'jeans',
                    'name' => 'Zara Straight Jeans Blue',
                    'price' => 175000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => '30',
                    'color' => 'Blue',
                    'brand' => 'Zara',
                    'image_url' => '/images/products/seed-5.jpg',
                    'description' => 'Jeans Zara straight fit warna biru. Potongan rapi untuk tampilan casual maupun semi-formal.',
                ],
            ],
            'nanangbima70@gmail.com' => [
                [
                    'category' => 'hoodie',
                    'name' => 'Nike Vintage Hoodie Navy',
                    'price' => 199000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => 'XL',
                    'color' => 'Navy',
                    'brand' => 'Nike',
                    'image_url' => '/images/products/seed-1.jpg',
                    'description' => 'Hoodie Nike vintage warna navy dengan logo bordir. Bahan tebal dan nyaman.',
                ],
                [
                    'category' => 'jacket',
                    'name' => 'Puffer Jacket Ivory',
                    'price' => 260000,
                    'stock' => 1,
                    'condition' => 'like-new',
                    'size' => 'L',
                    'color' => 'Ivory',
                    'brand' => 'Unbranded',
                    'image_url' => '/images/products/seed-6.jpg',
                    'description' => 'Puffer jacket warna ivory dengan lapisan hangat. Kondisi seperti baru dan siap dipakai.',
                ],
                [
                    'category' => 'skirt',
                    'name' => 'Pleated Midi Skirt Grey',
                    'price' => 120000,
                    'stock' => 2,
                    'condition' => 'good',
                    'size' => 'M',
                    'color' => 'Grey',
                    'brand' => 'Unbranded',
                    'image_url' => '/images/products/seed-10.jpg',
                    'description' => 'Rok midi pleated warna abu-abu. Potongan flowy dan mudah dipadukan.',
                ],
            ],
        ];

        foreach ($catalog as $email => $products) {
            $seller = User::where('email', $email)->first();
            if (!$seller) {
                $this->command?->warn("Customer {$email} tidak ditemukan, dilewati.");
                continue;
            }

            foreach ($products as $item) {
                $categoryId = Category::where('slug', $item['category'])->value('id');
                if (!$categoryId) {
                    $this->command?->warn("Kategori {$item['category']} tidak ditemukan, dilewati.");
                    continue;
                }

                Product::updateOrCreate(
                    ['user_id' => $seller->id, 'name' => $item['name']],
                    [
                        'category_id' => $categoryId,
                        'description' => $item['description'],
                        'price' => $item['price'],
                        'stock' => $item['stock'],
                        'reserved_stock' => 0,
                        'condition' => $item['condition'],
                        'size' => $item['size'],
                        'color' => $item['color'],
                        'brand' => $item['brand'],
                        'image_url' => $item['image_url'],
                        'additional_images' => [],
                        'status' => 'available',
                        'sale_type' => 'fixed',
                        'review_status' => 'approved',
                        'is_featured' => false,
                    ]
                );
            }
        }

        $this->command?->info('Produk contoh untuk customer berhasil ditambahkan.');
    }
}
