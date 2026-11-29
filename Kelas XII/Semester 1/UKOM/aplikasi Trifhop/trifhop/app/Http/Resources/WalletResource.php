<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class WalletResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'user_id' => $this->user_id,
            'balance' => (float) $this->balance,
            'formatted_balance' => $this->formatted_balance,
            'transactions' => $this->whenLoaded(
                'transactions',
                fn () => WalletTransactionResource::collection($this->transactions)
            ),
            'updated_at' => $this->updated_at,
        ];
    }
}
