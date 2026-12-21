<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class PaymentTransaction extends Model
{
    protected $fillable = [
        'order_payment_id',
        'stage',
        'payment_reference',
        'gateway_provider',
        'payment_method',
        'amount',
        'status',
        'payment_url',
        'expires_at',
        'paid_at',
        'webhook_idempotency_key',
        'raw_gateway_status',
        'receipt_number',
    ];

    protected $casts = [
        'amount' => 'integer',
        'expires_at' => 'datetime',
        'paid_at' => 'datetime',
    ];

    public function orderPayment(): BelongsTo
    {
        return $this->belongsTo(OrderPayment::class);
    }
}
