<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Address;
use Illuminate\Http\Request;

class AddressController extends Controller
{
    private const MAX_ADDRESSES = 10;

    public function index(Request $request)
    {
        $addresses = Address::where('user_id', $request->user()->id)
            ->orderByDesc('is_default')
            ->latest()
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Daftar alamat berhasil diambil',
            'data' => $addresses,
        ]);
    }

    public function store(Request $request)
    {
        $validated = $this->validated($request);
        $userId = $request->user()->id;

        if (Address::where('user_id', $userId)->count() >= self::MAX_ADDRESSES) {
            return response()->json([
                'success' => false,
                'message' => 'Maksimal ' . self::MAX_ADDRESSES . ' alamat tersimpan.',
            ], 422);
        }

        $isFirst = !Address::where('user_id', $userId)->exists();
        $makeDefault = $isFirst || (bool) ($validated['is_default'] ?? false);

        if ($makeDefault) {
            Address::where('user_id', $userId)->update(['is_default' => false]);
        }

        $address = Address::create([
            'user_id' => $userId,
            'label' => $validated['label'] ?? 'Rumah',
            'recipient_name' => $validated['recipient_name'],
            'phone' => $validated['phone'],
            'address' => $validated['address'],
            'district' => $validated['district'] ?? null,
            'city' => $validated['city'] ?? null,
            'province' => $validated['province'] ?? null,
            'postal_code' => $validated['postal_code'] ?? null,
            'is_default' => $makeDefault,
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Alamat berhasil disimpan',
            'data' => $address,
        ], 201);
    }

    public function update(Request $request, int $id)
    {
        $address = Address::where('user_id', $request->user()->id)->find($id);

        if (!$address) {
            return response()->json(['success' => false, 'message' => 'Alamat tidak ditemukan'], 404);
        }

        $validated = $this->validated($request);
        $makeDefault = (bool) ($validated['is_default'] ?? $address->is_default);

        if ($makeDefault && !$address->is_default) {
            Address::where('user_id', $address->user_id)->update(['is_default' => false]);
        }

        $address->update([
            'label' => $validated['label'] ?? $address->label,
            'recipient_name' => $validated['recipient_name'],
            'phone' => $validated['phone'],
            'address' => $validated['address'],
            'district' => $validated['district'] ?? null,
            'city' => $validated['city'] ?? null,
            'province' => $validated['province'] ?? null,
            'postal_code' => $validated['postal_code'] ?? null,
            'is_default' => $makeDefault,
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Alamat berhasil diperbarui',
            'data' => $address->fresh(),
        ]);
    }

    public function destroy(Request $request, int $id)
    {
        $address = Address::where('user_id', $request->user()->id)->find($id);

        if (!$address) {
            return response()->json(['success' => false, 'message' => 'Alamat tidak ditemukan'], 404);
        }

        $wasDefault = $address->is_default;
        $address->delete();

        if ($wasDefault) {
            $next = Address::where('user_id', $request->user()->id)->latest()->first();
            if ($next) {
                $next->update(['is_default' => true]);
            }
        }

        return response()->json([
            'success' => true,
            'message' => 'Alamat berhasil dihapus',
        ]);
    }

    public function setDefault(Request $request, int $id)
    {
        $address = Address::where('user_id', $request->user()->id)->find($id);

        if (!$address) {
            return response()->json(['success' => false, 'message' => 'Alamat tidak ditemukan'], 404);
        }

        Address::where('user_id', $address->user_id)->update(['is_default' => false]);
        $address->update(['is_default' => true]);

        return response()->json([
            'success' => true,
            'message' => 'Alamat utama diperbarui',
            'data' => $address->fresh(),
        ]);
    }

    private function validated(Request $request): array
    {
        return $request->validate([
            'label' => 'nullable|string|max:50',
            'recipient_name' => 'required|string|max:100',
            'phone' => ['required', 'string', 'max:20', 'regex:/^[0-9+()\-\s]{8,20}$/'],
            'address' => 'required|string|max:500',
            'district' => 'nullable|string|max:100',
            'city' => 'nullable|string|max:100',
            'province' => 'nullable|string|max:100',
            'postal_code' => 'nullable|string|max:10',
            'is_default' => 'nullable|boolean',
        ]);
    }
}