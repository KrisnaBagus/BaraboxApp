<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class EquipmentItem extends Model
{
    protected $fillable = [
        'sku',
        'name',
        'category',
        'description',
        'price_per_session',
        'unit_label',
        'total_stock',
        'available_stock',
        'image_url',
        'is_active',
    ];

    protected $casts = [
        'price_per_session' => 'integer',
        'total_stock' => 'integer',
        'available_stock' => 'integer',
        'is_active' => 'boolean',
    ];
}
