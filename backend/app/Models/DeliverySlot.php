<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class DeliverySlot extends Model
{
    protected $fillable = [
        'slot_date',
        'slot_name',
        'start_time',
        'end_time',
        'maximum_capacity',
        'reserved_capacity',
        'availability_status',
    ];

    protected $casts = [
        'slot_date' => 'date',
        'maximum_capacity' => 'integer',
        'reserved_capacity' => 'integer',
    ];

    public function hasCapacity(): bool
    {
        return $this->availability_status === 'AVAILABLE'
            && $this->reserved_capacity < $this->maximum_capacity;
    }
}
