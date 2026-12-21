<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class EquipmentReturnItem extends Model
{
    protected $fillable = [
        'equipment_return_id',
        'equipment_item_id',
        'expected_quantity',
        'returned_usable_quantity',
        'damaged_quantity',
        'missing_quantity',
        'condition',
        'item_notes',
    ];

    protected $casts = [
        'expected_quantity' => 'integer',
        'returned_usable_quantity' => 'integer',
        'damaged_quantity' => 'integer',
        'missing_quantity' => 'integer',
    ];

    public function equipmentReturn(): BelongsTo
    {
        return $this->belongsTo(EquipmentReturn::class);
    }
}
