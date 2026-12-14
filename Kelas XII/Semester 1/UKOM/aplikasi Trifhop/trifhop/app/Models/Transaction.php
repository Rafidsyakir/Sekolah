<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Carbon\Carbon;

class Transaction extends Model
{
    use HasFactory;

    protected $fillable = [
        'user_id',
        'client_order_id',
        'coupon_code',
        'invoice_code',
        'total_price',
        'discount_amount',
        'points_used',
        'points_discount',
        'refund_status',
        'refund_amount',
        'refund_reference',
        'refund_failure_reason',
        'refunded_at',
        'status',
        'order_type',
        'auction_id',
        'payment_status',
        'xendit_invoice_id',
        'xendit_external_id',
        'xendit_invoice_url',
        'midtrans_transaction_id',
        'midtrans_order_id',
        'midtrans_token',
        'midtrans_redirect_url',
        'midtrans_transaction_status',
        'paid_at',
        'coupon_redeemed_at',
        'customer_name',
        'customer_phone',
        'shipping_address',
        'courier',
        'courier_service',
        'shipping_weight',
        'tracking_number',
        'ordered_at',
        'packed_at',
        'sent_at',
        'finished_at',
        'midtrans_transaction_status',
    ];

    protected $appends = [
        'payment_deadline',
    ];

    protected $casts = [
        'total_price' => 'float',
        'discount_amount' => 'integer',
        'points_used' => 'integer',
        'points_discount' => 'integer',
        'paid_at' => 'datetime',
        'ordered_at' => 'datetime',
        'packed_at' => 'datetime',
        'sent_at' => 'datetime',
        'finished_at' => 'datetime',
        'refunded_at' => 'datetime',
        'refund_amount' => 'integer',
        'coupon_redeemed_at' => 'datetime',
        'shipping_weight' => 'integer',
    ];

    /**
     * Batas bayar 24 jam untuk pesanan yang masih menunggu pembayaran.
     * Null untuk pesanan yang sudah dibayar/selesai/dibatalkan.
     */
    public function getPaymentDeadlineAttribute(): ?string
    {
        if (!$this->ordered_at) {
            return null;
        }

        if (in_array(strtolower((string) $this->status), ['cancelled', 'expired', 'finished'], true)) {
            return null;
        }

        if (in_array(strtoupper((string) $this->payment_status), ['PAID', 'SETTLEMENT', 'CAPTURE'], true)) {
            return null;
        }

        return $this->ordered_at->copy()->addHours(24)->toIso8601String();
    }

    // Accessor untuk payment_url (alias untuk xendit_invoice_url)
    public function getPaymentUrlAttribute()
    {
        return $this->xendit_invoice_url;
    }

    public function setPaymentUrlAttribute($value)
    {
        $this->attributes['xendit_invoice_url'] = $value;
    }

    // Accessor untuk external_id (alias untuk xendit_external_id)
    public function getExternalIdAttribute()
    {
        return $this->xendit_external_id;
    }

    public function setExternalIdAttribute($value)
    {
        $this->attributes['xendit_external_id'] = $value;
    }

    // Relasi ke user
    public function user()
    {
        return $this->belongsTo(User::class);
    }

    // Relasi ke transaction details
    public function details()
    {
        return $this->hasMany(TransactionDetail::class);
    }

    public function auction()
    {
        return $this->belongsTo(Auction::class);
    }

    // Alias for items
    public function items()
    {
        return $this->details();
    }

    // Generate invoice code
    public static function generateInvoiceCode()
    {
        $prefix = 'TRF';
        $date = Carbon::now()->format('Ymd');
        $random = strtoupper(substr(md5(uniqid()), 0, 6));
        return $prefix . $date . $random;
    }

    // Update status
    public function updateStatus($status)
    {
        $timestampField = $status . '_at';
        $this->update([
            'status' => $status,
            $timestampField => Carbon::now(),
        ]);
    }

    // Scope untuk pending orders
    public function scopePending($query)
    {
        return $query->where('status', 'pending');
    }

    // Scope untuk finished orders
    public function scopeFinished($query)
    {
        return $query->where('status', 'finished');
    }

    /**
     * Hanya transaksi yang benar-benar sudah dibayar. Dipakai untuk metrik
     * pendapatan agar pesanan lama berstatus selesai tetapi belum dibayar
     * tidak ikut dihitung.
     */
    public function scopePaid($query)
    {
        return $query->whereRaw("UPPER(payment_status) IN ('PAID', 'SETTLEMENT', 'CAPTURE')");
    }

    public function decrementStockForPayment(): void
    {
        $transaction = self::whereKey($this->id)->lockForUpdate()->firstOrFail();

        foreach ($transaction->details()->get() as $detail) {
            if ($detail->stock_decremented || $detail->stock_restored) {
                continue;
            }

            $product = Product::whereKey($detail->product_id)->lockForUpdate()->first();
            if (!$product) {
                continue;
            }

            $product->update([
                'stock' => max(0, (int) $product->stock - (int) $detail->quantity),
                'reserved_stock' => max(0, (int) $product->reserved_stock - (int) $detail->quantity),
                'status' => ((int) $product->stock - (int) $detail->quantity) > 0 ? 'available' : 'sold_out',
            ]);

            $detail->update([
                'stock_reserved' => false,
                'stock_decremented' => true,
            ]);
        }
    }

    public function releaseStockReservation(): void
    {
        $transaction = self::whereKey($this->id)->lockForUpdate()->firstOrFail();

        foreach ($transaction->details()->get() as $detail) {
            if (!$detail->stock_reserved || $detail->stock_decremented) {
                continue;
            }

            $product = Product::whereKey($detail->product_id)->lockForUpdate()->first();
            if ($product) {
                $product->update([
                    'reserved_stock' => max(0, (int) $product->reserved_stock - (int) $detail->quantity),
                ]);
            }

            $detail->update(['stock_reserved' => false]);
        }
    }

    public function restoreStockAfterRefund(): void
    {
        $transaction = self::whereKey($this->id)->lockForUpdate()->firstOrFail();

        foreach ($transaction->details()->get() as $detail) {
            if (!$detail->stock_decremented || $detail->stock_restored) {
                continue;
            }

            $product = Product::whereKey($detail->product_id)->lockForUpdate()->first();
            if ($product) {
                $product->update([
                    'stock' => (int) $product->stock + (int) $detail->quantity,
                    'status' => 'available',
                ]);
            }

            $detail->update([
                'stock_decremented' => false,
                'stock_restored' => true,
            ]);
        }
    }
}
