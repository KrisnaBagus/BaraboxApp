<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

class OrderPayment extends Model
{
    protected $fillable = [
        'order_id',
        'user_id',
        'total_amount',
        'dp_amount',
        'remaining_amount',
        'paid_amount',
        'payment_status',
        'dp_paid_at',
        'remaining_paid_at',
        'handover_unlocked_at',
        'handover_confirmed_at',
        'handover_confirmed_by_staff_id',
    ];

    protected $casts = [
        'total_amount' => 'integer',
        'dp_amount' => 'integer',
        'remaining_amount' => 'integer',
        'paid_amount' => 'integer',
        'dp_paid_at' => 'datetime',
        'remaining_paid_at' => 'datetime',
        'handover_unlocked_at' => 'datetime',
        'handover_confirmed_at' => 'datetime',
    ];

    public function transactions(): HasMany
    {
        return $this->hasMany(PaymentTransaction::class);
    }

    public function isFullyPaid(): bool
    {
        return $this->payment_status === 'FULLY_PAID'
            && $this->paid_amount >= $this->total_amount;
    }
}
