<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Rules\PersonName;
use App\Services\WalletService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Validation\ValidationException;
use Illuminate\Validation\Rules\Password;

class UserController extends Controller
{
    /**
     * Get user profile
     */
    public function profile(Request $request, WalletService $walletService)
    {
        $user = $request->user();
        $wallet = $walletService->walletFor($user);

        return response()->json([
            'success' => true,
            'data' => array_merge($user->toArray(), [
                'wallet_balance' => (float) $wallet->balance,
                'wallet' => [
                    'id' => $wallet->id,
                    'balance' => (float) $wallet->balance,
                    'formatted_balance' => $wallet->formatted_balance,
                ],
            ]),
        ]);
    }

    /**
     * Update user profile
     */
    public function updateProfile(Request $request)
    {
        try {
            if ($request->has('name')) {
                $request->merge(['name' => trim((string) $request->input('name'))]);
            }

            $validated = $request->validate([
                'name' => ['sometimes', 'required', 'string', 'min:2', 'max:255', new PersonName()],
                'phone' => 'nullable|string|max:20',
                'address' => 'nullable|string',
            ], [
                'name.required' => 'Nama wajib diisi.',
                'name.min' => 'Nama minimal 2 karakter.',
                'name.max' => 'Nama maksimal 255 karakter.',
                'name.regex' => 'Nama hanya boleh berisi huruf, spasi, tanda hubung, dan apostrof.',
            ]);

            $user = $request->user();
            $user->update($validated);

            return response()->json([
                'success' => true,
                'message' => 'Profile updated successfully',
                'data' => $user,
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Data yang dikirim belum valid.',
                'errors' => $e->errors(),
            ], 422);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Failed to update profile',
                'error' => $e->getMessage(),
            ], 500);
        }
    }

    /**
     * Change password
     */
    public function changePassword(Request $request)
    {
        try {
            $validated = $request->validate([
                'current_password' => 'required|string',
                'new_password' => [
                    'required',
                    'string',
                    'confirmed',
                    Password::min(8)->letters()->numbers()->symbols(),
                ],
            ], [
                'current_password.required' => 'Kata sandi saat ini wajib diisi.',
                'new_password.required' => 'Kata sandi baru wajib diisi.',
                'new_password.confirmed' => 'Konfirmasi kata sandi baru tidak cocok.',
                'new_password.min' => 'Kata sandi baru minimal 8 karakter.',
                'new_password.letters' => 'Kata sandi baru harus mengandung huruf.',
                'new_password.numbers' => 'Kata sandi baru harus mengandung angka.',
                'new_password.symbols' => 'Kata sandi baru harus mengandung simbol.',
            ]);

            $user = $request->user();

            if (!Hash::check($validated['current_password'], $user->password)) {
                return response()->json([
                    'success' => false,
                    'message' => 'Kata sandi saat ini tidak sesuai.',
                ], 401);
            }

            $user->update([
                'password' => Hash::make($validated['new_password']),
            ]);

            // Sesi lain harus login ulang setelah kata sandi berubah.
            $currentToken = $request->user()->currentAccessToken();
            if ($currentToken) {
                $user->tokens()->where('id', '!=', $currentToken->id)->delete();
            } else {
                $user->tokens()->delete();
            }

            return response()->json([
                'success' => true,
                'message' => 'Kata sandi berhasil diubah. Sesi lain telah dikeluarkan.',
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Data yang dikirim belum valid.',
                'errors' => $e->errors(),
            ], 422);
        } catch (\Exception $e) {
            return response()->json([
                'success' => false,
                'message' => 'Gagal mengubah kata sandi. Silakan coba lagi.',
                'error' => $e->getMessage(),
            ], 500);
        }
    }
}
