<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Resources\WalletResource;
use App\Http\Resources\WalletTransactionResource;
use App\Services\WalletService;
use Illuminate\Http\Request;
use Illuminate\Validation\ValidationException;
use App\Models\TransactionDetail;
use App\Models\WalletTransaction;
use Illuminate\Support\Facades\DB;

class WalletController extends Controller
{
    public function __construct(private readonly WalletService $walletService)
    {
    }

    /**
     * GET /api/wallet
     * Saldo + riwayat transaksi dompet.
     */
    public function index(Request $request)
    {
        $user = $request->user();

        // Reconcile all finished sales that predate automatic escrow credit.
        $finishedDetails = TransactionDetail::with(['transaction', 'product.seller'])
            ->whereHas('transaction', fn ($query) => $query->where('status', 'finished'))
            ->whereHas('product', fn ($query) => $query->where('user_id', $user->id))
            ->get();

        DB::transaction(function () use ($finishedDetails, $user): void {
            foreach ($finishedDetails as $detail) {
                $seller = $detail->product?->seller;
                if (!$seller) {
                    continue;
                }

                $this->walletService->credit(
                    $seller,
                    (float) $detail->price_at_purchase * (int) $detail->quantity,
                    'Dana penjualan pesanan #' . $detail->transaction->invoice_code,
                    'transaction_detail',
                    $detail->id
                );
            }
        });

        $wallet = $this->walletService->walletFor($user);
        $wallet->load(['transactions' => fn ($query) => $query->latest()->limit(100)]);

        return response()->json([
            'success' => true,
            'message' => 'Dompet berhasil diambil',
            'data' => new WalletResource($wallet),
        ]);
    }

    /**
     * POST /api/wallet/withdraw
     * Tarik saldo. Saldo langsung dipotong dan dicatat di ledger.
     */
    public function withdraw(Request $request)
    {
        try {
            $validated = $request->validate([
                'amount' => 'required|numeric|min:10000',
                'bank_name' => 'required|string|max:100',
                'account_number' => 'required|string|max:50',
                'account_name' => 'required|string|max:100',
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => 'Data penarikan tidak valid.',
                'errors' => $e->errors(),
            ], 422);
        }

        try {
            $user = $request->user();
            $description = sprintf(
                'Penarikan saldo ke %s %s a.n. %s',
                $validated['bank_name'],
                $validated['account_number'],
                $validated['account_name']
            );

            $transaction = $this->walletService->debit(
                $user,
                (float) $validated['amount'],
                $description,
                'withdrawal'
            );

            $wallet = $this->walletService->walletFor($user);
            $wallet->load(['transactions' => fn ($query) => $query->latest()->limit(100)]);

            return response()->json([
                'success' => true,
                'message' => 'Penarikan saldo berhasil diproses.',
                'data' => [
                    'wallet' => new WalletResource($wallet),
                    'transaction' => new WalletTransactionResource($transaction),
                ],
            ]);
        } catch (ValidationException $e) {
            return response()->json([
                'success' => false,
                'message' => $e->validator->errors()->first(),
                'errors' => $e->errors(),
            ], 422);
        } catch (\Throwable $e) {
            return response()->json([
                'success' => false,
                'message' => 'Penarikan saldo gagal diproses.',
                'error' => config('app.debug') ? $e->getMessage() : null,
            ], 500);
        }
    }
}
