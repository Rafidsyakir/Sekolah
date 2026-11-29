<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Address;
use App\Models\Product;
use Illuminate\Http\Request;

class ShippingController extends Controller
{
    /**
     * Tarif dasar per zona (Rupiah) untuk 1 kg pertama.
     * Struktur ini bisa diganti API RajaOngkir/komerce tanpa mengubah aplikasi.
     */
    private const ZONES = [
        'JABODETABEK' => 9000,
        'JAWA' => 12000,
        'BALI_NUSA' => 22000,
        'SUMATERA' => 18000,
        'KALIMANTAN' => 24000,
        'SULAWESI' => 27000,
        'MALUKU' => 32000,
        'PAPUA' => 38000,
        'LAINNYA' => 20000,
    ];

    private const COURIERS = [
        ['courier' => 'JNE', 'service' => 'REG', 'name' => 'JNE Reguler', 'multiplier' => 1.0, 'etd' => '2-4 hari'],
        ['courier' => 'JNE', 'service' => 'YES', 'name' => 'JNE YES', 'multiplier' => 1.8, 'etd' => '1 hari'],
        ['courier' => 'J&T', 'service' => 'EZ', 'name' => 'J&T Express', 'multiplier' => 0.95, 'etd' => '2-4 hari'],
        ['courier' => 'SiCepat', 'service' => 'REG', 'name' => 'SiCepat Reguler', 'multiplier' => 1.05, 'etd' => '2-5 hari'],
        ['courier' => 'POS', 'service' => 'REG', 'name' => 'POS Indonesia', 'multiplier' => 1.10, 'etd' => '3-6 hari'],
    ];

    /**
     * Hitung ongkir berdasarkan alamat tujuan + berat total.
     * POST /api/shipping/cost
     */
    public function cost(Request $request)
    {
        $validated = $request->validate([
            'address_id' => 'nullable|integer|exists:addresses,id',
            'province' => 'nullable|string|max:100',
            'city' => 'nullable|string|max:100',
            'weight' => 'nullable|integer|min:1|max:100000',
            'items' => 'nullable|array',
            'items.*.product_id' => 'required_with:items|integer|exists:products,id',
            'items.*.quantity' => 'required_with:items|integer|min:1|max:99',
        ]);

        $province = $validated['province'] ?? null;
        $city = $validated['city'] ?? null;

        if (!empty($validated['address_id'])) {
            $address = Address::where('user_id', $request->user()->id)->find((int) $validated['address_id']);
            if ($address) {
                $province = $address->province ?: $province;
                $city = $address->city ?: $city;
            }
        }

        $weight = (int) ($validated['weight'] ?? 0);
        if ($weight <= 0 && !empty($validated['items'])) {
            $weight = 0;
            foreach ($validated['items'] as $item) {
                $product = Product::find($item['product_id']);
                if ($product) {
                    $weight += max(100, (int) $product->weight) * (int) $item['quantity'];
                }
            }
        }
        $weight = max(500, $weight ?: 1000);

        $zone = $this->resolveZone($province, $city);
        $base = self::ZONES[$zone] ?? self::ZONES['LAINNYA'];
        $extraKg = max(0, (int) ceil(($weight - 1000) / 1000));

        $options = array_map(function (array $courier) use ($base, $extraKg, $weight) {
            $firstKg = (int) round($base * $courier['multiplier']);
            $perKg = (int) round($base * 0.35 * $courier['multiplier']);
            $cost = $firstKg + ($extraKg * $perKg);

            return [
                'courier' => $courier['courier'],
                'service' => $courier['service'],
                'name' => $courier['name'],
                'cost' => $cost,
                'etd' => $courier['etd'],
                'weight' => $weight,
            ];
        }, self::COURIERS);

        return response()->json([
            'success' => true,
            'message' => 'Ongkir berhasil dihitung',
            'data' => [
                'zone' => $zone,
                'province' => $province,
                'city' => $city,
                'weight' => $weight,
                'options' => $options,
            ],
        ]);
    }

    private function resolveZone(?string $province, ?string $city): string
    {
        $text = strtolower(trim(($province ?? '') . ' ' . ($city ?? '')));

        if ($text === '') {
            return 'JAWA';
        }

        $isJabodetabek = str_contains($text, 'jakarta') || str_contains($text, 'bogor')
            || str_contains($text, 'depok') || str_contains($text, 'tangerang') || str_contains($text, 'bekasi');
        if ($isJabodetabek) {
            return 'JABODETABEK';
        }

        $map = [
            'JAWA' => ['jawa', 'yogyakarta', 'banten', 'jakarta'],
            'BALI_NUSA' => ['bali', 'nusa tenggara', 'mataram', 'kupang', 'ntb', 'ntt'],
            'SUMATERA' => ['sumatera', 'sumatra', 'aceh', 'riau', 'jambi', 'bengkulu', 'lampung', 'bangka', 'batam', 'medan', 'palembang', 'padang'],
            'KALIMANTAN' => ['kalimantan', 'pontianak', 'banjarmasin', 'samarinda', 'balikpapan'],
            'SULAWESI' => ['sulawesi', 'makassar', 'manado', 'palu', 'kendari', 'gorontalo'],
            'MALUKU' => ['maluku', 'ambon', 'ternate'],
            'PAPUA' => ['papua', 'jayapura', 'merauke', 'sorong'],
        ];

        foreach ($map as $zone => $keywords) {
            foreach ($keywords as $keyword) {
                if (str_contains($text, $keyword)) {
                    return $zone;
                }
            }
        }

        return 'LAINNYA';
    }
}