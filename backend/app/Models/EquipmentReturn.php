<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

class EquipmentReturn extends Model
{
    protected $fillable = [
        'order_id',
        'pickup_status',
        'inspection_status',
        'inspection_notes',
        'inspected_at',
        'staff_user_id',
        'staff_name',
        'inventory_restored',
        'issues_handled',
    ];

    protected $casts = [
        'inspected_at' => 'datetime',
        'inventory_restored' => 'boolean',
        'issues_handled' => 'boolean',
    ];

    public function items(): HasMany
    {
        return $this->hasMany(EquipmentReturnItem::class);
    }
}
