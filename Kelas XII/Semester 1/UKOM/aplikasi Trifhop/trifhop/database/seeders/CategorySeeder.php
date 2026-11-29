<?php

namespace Database\Seeders;

use App\Models\Category;
use Illuminate\Database\Seeder;
use Illuminate\Support\Str;

class CategorySeeder extends Seeder
{
    /**
     * Kategori marketplace yang lebih lengkap.
     * Idempoten: kategori dengan nama sama tidak diduplikasi.
     */
    public function run(): void
    {
        $categories = [
            // Kategori lama yang dipakai data produk demo.
            'Hoodie',
            'T-Shirt',
            'Jeans',
            'Jacket',
            'Knitwear',
            'Dress',
            'Skirt',
            'Sweater',

            // Kategori marketplace yang lebih lengkap.
            'Pakaian Pria',
            'Pakaian Wanita',
            'Pakaian Anak',
            'Sepatu',
            'Tas & Dompet',
            'Aksesoris Fashion',
            'Jam Tangan',
            'Perhiasan',
            'Elektronik & Gadget',
            'HP & Tablet',
            'Laptop & Komputer',
            'Gaming & Konsol',
            'Kamera & Fotografi',
            'Audio & Headphone',
            'Buku & Alat Tulis',
            'Mainan & Hobi',
            'Olahraga & Outdoor',
            'Perabot Rumah',
            'Peralatan Rumah Tangga',
            'Dekorasi & Kerajinan',
            'Kecantikan & Perawatan',
            'Kesehatan',
            'Perlengkapan Bayi',
            'Otomotif',
            'Musik & Alat Musik',
            'Perlengkapan Dapur',
            'Tanaman & Berkebun',
            'Hewan Peliharaan',
        ];

        foreach ($categories as $name) {
            Category::firstOrCreate(
                ['name' => $name],
                ['slug' => Str::slug($name)]
            );
        }
    }
}