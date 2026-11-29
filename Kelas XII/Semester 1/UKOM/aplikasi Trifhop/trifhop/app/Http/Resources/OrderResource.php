<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class OrderResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'user_id' => $this->user_id,
            'client_order_id' => $this->client_order_id,
            'invoice_code' => $this->invoice_code,
            'total_price' => (float) $this->total_price,
            'discount_amount' => (float) $this->discount_amount,
            'coupon_code' => $this->coupon_code,
            'status' => $this->status,
            'is_completed' => $this->isCompleted(),
            'payment_status' => $this->payment_status,
            'midtrans_order_id' => $this->midtrans_order_id,
            'midtrans_redirect_url' => $this->midtrans_redirect_url,
            'customer_name' => $this->customer_name,
            'customer_phone' => $this->customer_phone,
            'shipping_address' => $this->shipping_address,
            'ordered_at' => $this->ordered_at,
            'packed_at' => $this->packed_at,
            'sent_at' => $this->sent_at,
            'finished_at' => $this->finished_at,
            'created_at' => $this->created_at,
            'updated_at' => $this->updated_at,
            'user' => $this->whenLoaded('user'),
            'details' => $this->whenLoaded('details'),
        ];
    }
}
