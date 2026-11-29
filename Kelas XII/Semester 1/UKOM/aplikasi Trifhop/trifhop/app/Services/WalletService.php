<?php

namespace App\Services;

use App\Models\User;
use App\Models\Wallet;
use App\Models\WalletTransaction;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\ValidationException;

/**
 * Single source of truth for wallet mutations.
 *
 * Every mutation is wrapped in a DB transaction, locks the wallet row and
 * writes an immutable ledger entry. Reference columns make credits idempotent
 * so confirming the same order twice can never double-pay a seller.
 */
class WalletService
{
    public function walletFor(User $user): Wallet
    {
        return Wallet::firstOrCreate(
            ['user_id' => $user->id],
            ['balance' => 0]
        );
    }

    public function credit(
        User $user,
        float $amount,
        string $description,
        ?string $referenceType = null,
        ?int $referenceId = null
    ): ?WalletTransaction {
        $amount = round($amount, 2);

        if ($amount <= 0) {
            return null;
        }

        return DB::transaction(function () use ($user, $amount, $description, $referenceType, $referenceId) {
            $wallet = Wallet::where('user_id', $user->id)->lockForUpdate()->first();

            if (!$wallet) {
                $wallet = Wallet::create(['user_id' => $user->id, 'balance' => 0]);
            }

            if ($referenceType !== null && $referenceId !== null) {
                $alreadyCredited = WalletTransaction::where('reference_type', $referenceType)
                    ->where('reference_id', $referenceId)
                    ->where('type', 'credit')
                    ->exists();

                if ($alreadyCredited) {
                    return null;
                }
            }

            $wallet->balance = round((float) $wallet->balance + $amount, 2);
            $wallet->save();

            return WalletTransaction::create([
                'wallet_id' => $wallet->id,
                'user_id' => $user->id,
                'type' => 'credit',
                'amount' => $amount,
                'balance_after' => $wallet->balance,
                'status' => 'completed',
                'description' => $description,
                'reference_type' => $referenceType,
                'reference_id' => $referenceId,
            ]);
        });
    }

    public function debit(
        User $user,
        float $amount,
        string $description,
        ?string $referenceType = null,
        ?int $referenceId = null
    ): WalletTransaction {
        $amount = round($amount, 2);

        if ($amount <= 0) {
            throw ValidationException::withMessages([
                'amount' => ['Nominal penarikan harus lebih besar dari nol.'],
            ]);
        }

        return DB::transaction(function () use ($user, $amount, $description, $referenceType, $referenceId) {
            $wallet = Wallet::where('user_id', $user->id)->lockForUpdate()->first();

            if (!$wallet) {
                $wallet = Wallet::create(['user_id' => $user->id, 'balance' => 0]);
            }

            if (round((float) $wallet->balance, 2) < $amount) {
                throw ValidationException::withMessages([
                    'amount' => ['Saldo dompet tidak mencukupi.'],
                ]);
            }

            $wallet->balance = round((float) $wallet->balance - $amount, 2);
            $wallet->save();

            return WalletTransaction::create([
                'wallet_id' => $wallet->id,
                'user_id' => $user->id,
                'type' => 'debit',
                'amount' => $amount,
                'balance_after' => $wallet->balance,
                'status' => 'completed',
                'description' => $description,
                'reference_type' => $referenceType,
                'reference_id' => $referenceId,
            ]);
        });
    }
}
