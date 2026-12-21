<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Database\Eloquent\Relations\HasOne;

class Order extends Model
{
    public const TERMINAL_STATUSES = ['COMPLETED', 'CANCELLED'];
    public const CANCELLABLE_STATUSES = ['PENDING_DP', 'DP_PAID'];

    protected $fillable = [
        'order_number',
        'user_id',
        'booking_type',
        'bbq_package_id',
        'package_name_snapshot',
        'rental_start_date',
        'rental_duration_days',
        'delivery_address_snapshot',
        'pickup_address_snapshot',
        'total_amount',
        'status',
        'cancellation_reason',
        'cancelled_at',
    ];

    protected $casts = [
        'rental_start_date' => 'date',
        'rental_duration_days' => 'integer',
        'total_amount' => 'integer',
        'cancelled_at' => 'datetime',
    ];

    public function items(): HasMany
    {
        return $this->hasMany(OrderItem::class);
    }

    public function payment(): HasOne
    {
        return $this->hasOne(OrderPayment::class, 'order_id');
    }

    public function schedule(): HasOne
    {
        return $this->hasOne(RentalSchedule::class, 'order_id');
    }

    public function review(): HasOne
    {
        return $this->hasOne(OrderReview::class, 'order_id');
    }

    public function isCancellable(): bool
    {
        return in_array($this->status, self::CANCELLABLE_STATUSES, true);
    }
}
