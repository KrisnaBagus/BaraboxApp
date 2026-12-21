<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class RentalSchedule extends Model
{
    protected $fillable = [
        'order_id',
        'rental_duration_days',
        'delivery_date',
        'delivery_slot_id',
        'delivery_start_time',
        'delivery_end_time',
        'delivery_notes',
        'delivery_status',
        'pickup_date',
        'pickup_slot_id',
        'pickup_start_time',
        'pickup_end_time',
        'pickup_address',
        'pickup_instructions',
        'pickup_status',
    ];

    protected $casts = [
        'delivery_date' => 'date',
        'pickup_date' => 'date',
        'rental_duration_days' => 'integer',
    ];

    public function deliverySlot(): BelongsTo
    {
        return $this->belongsTo(DeliverySlot::class);
    }

    public function pickupSlot(): BelongsTo
    {
        return $this->belongsTo(PickupSlot::class);
    }
}
