<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsToMany;

class BbqPackage extends Model
{
    protected $fillable = [
        'slug',
        'name',
        'description',
        'capacity_people',
        'seating_style',
        'price_per_day',
        'included_food_summary',
        'image_url',
        'is_active',
    ];

    protected $casts = [
        'capacity_people' => 'integer',
        'price_per_day' => 'integer',
        'included_food_summary' => 'array',
        'is_active' => 'boolean',
    ];

    public function equipmentItems(): BelongsToMany
    {
        return $this->belongsToMany(EquipmentItem::class, 'package_equipment_items')
            ->withPivot('required_quantity');
    }

    /**
     * Live package availability calculated strictly from actual equipment inventory.
     */
    public function availablePackageSets(): int
    {
        $items = $this->equipmentItems;
        if ($items->isEmpty()) {
            return 0;
        }
        return (int) $items->min(function (EquipmentItem $item) {
            $required = max(1, (int) $item->pivot->required_quantity);
            return intdiv((int) $item->available_stock, $required);
        });
    }
}
