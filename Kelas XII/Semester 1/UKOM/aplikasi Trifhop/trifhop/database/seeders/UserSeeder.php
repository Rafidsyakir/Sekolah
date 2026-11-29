<?php

namespace Database\Seeders;

use Illuminate\Database\Seeder;
use App\Models\User;
use Illuminate\Support\Facades\Hash;

class UserSeeder extends Seeder
{
    public function run(): void
    {
        // Admin User. Ganti kata sandi demo ini sebelum produksi.
        User::updateOrCreate([
            'email' => 'admin@trifhop.com',
        ], [
            'name' => 'Admin Trifhop',
            'password' => Hash::make('Trifhop#Admin2026'),
            'role' => 'admin',
            'phone' => '081234567890',
            'address' => 'Jl. Admin No. 1, Jakarta',
        ]);

        // Customer User untuk testing
        User::updateOrCreate([
            'email' => 'customer@test.com',
        ], [
            'name' => 'Customer Test',
            'password' => Hash::make('Trifhop#Customer2026'),
            'role' => 'customer',
            'phone' => '081234567891',
            'address' => 'Jl. Customer No. 2, Bandung',
        ]);
    }
}
