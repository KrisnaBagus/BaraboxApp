<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\BbqPackage;
use App\Models\EquipmentItem;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class CatalogAndBuilderController extends Controller
{
    public function packages(): JsonResponse
    {
        $packages = BbqPackage::query()
            ->with('equipmentItems')
            ->where('is_active', true)
            ->get()
            ->map(fn (BbqPackage $pkg) => [
                'id' => (string) $pkg->id,
                'slug' => $pkg->slug,
                'name' => $pkg->name,
                'description' => $pkg->description,
                'capacity_people' => $pkg->capacity_people,
                'seating_style' => $pkg->seating_style,
                'price_per_day' => $pkg->price_per_day,
                'available_sets' => $pkg->availablePackageSets(),
                'is_available' => $pkg->availablePackageSets() > 0,
                'included_equipment' => $pkg->equipmentItems->map(fn (EquipmentItem $eq) => [
                    'equipment_id' => $eq->id,
                    'name' => $eq->name,
                    'required_quantity' => (int) $eq->pivot->required_quantity,
                ]),
                'included_food' => $pkg->included_food_summary ?? [],
                'image_url' => $pkg->image_url,
            ]);

        return response()->json(['data' => $packages]);
    }

    public function equipment(Request $request): JsonResponse
    {
        $query = EquipmentItem::query()->where('is_active', true);
        if ($request->filled('category') && $request->string('category')->lower() !== 'all') {
            $query->where('category', $request->string('category'));
        }

        return response()->json(['data' => $query->orderBy('name')->get()]);
    }

    /**
     * Atomically reserves inventory for either a Ready-Made Package or Custom Builder order.
     * Enforces: no negative stock, no overbooking, and no duplicate charges for package-included equipment.
     */
    public function reserveInventory(Request $request): JsonResponse
    {
        $data = $request->validate([
            'booking_type' => ['required', 'in:PACKAGE,CUSTOM'],
            'bbq_package_id' => ['required_if:booking_type,PACKAGE', 'nullable', 'integer', 'exists:bbq_packages,id'],
            'equipment_items' => ['nullable', 'array'],
            'equipment_items.*.equipment_id' => ['required_with:equipment_items', 'integer', 'exists:equipment_items,id'],
            'equipment_items.*.quantity' => ['required_with:equipment_items', 'integer', 'min:1'],
        ]);

        return DB::transaction(function () use ($data) {
            $requiredByEquipmentId = [];
            $includedIds = [];

            if ($data['booking_type'] === 'PACKAGE') {
                $pkg = BbqPackage::query()->with('equipmentItems')->findOrFail($data['bbq_package_id']);
                foreach ($pkg->equipmentItems as $eq) {
                    $includedIds[] = (int) $eq->id;
                    $requiredByEquipmentId[(int) $eq->id] = (int) $eq->pivot->required_quantity;
                }
            }

            foreach (($data['equipment_items'] ?? []) as $line) {
                $eqId = (int) $line['equipment_id'];
                $qty = (int) $line['quantity'];

                if (in_array($eqId, $includedIds, true)) {
                    return response()->json([
                        'message' => 'Equipment already included in the selected Ready-Made Package cannot be charged twice.',
                    ], 422);
                }

                $requiredByEquipmentId[$eqId] = ($requiredByEquipmentId[$eqId] ?? 0) + $qty;
            }

            if (empty($requiredByEquipmentId)) {
                return response()->json(['message' => 'No equipment items specified.'], 422);
            }

            // Lock all target inventory rows in deterministic ID order to prevent deadlocks and overbooking
            ksort($requiredByEquipmentId);
            $lockedRows = EquipmentItem::query()
                ->whereIn('id', array_keys($requiredByEquipmentId))
                ->lockForUpdate()
                ->get()
                ->keyBy('id');

            foreach ($requiredByEquipmentId as $eqId => $qtyNeeded) {
                $item = $lockedRows->get($eqId);
                if (!$item || $item->available_stock < $qtyNeeded) {
                    return response()->json([
                        'message' => "Insufficient stock for " . ($item?->name ?? "equipment #$eqId") . ".",
                    ], 409);
                }
            }

            foreach ($requiredByEquipmentId as $eqId => $qtyNeeded) {
                $item = $lockedRows->get($eqId);
                $item->available_stock -= $qtyNeeded;
                $item->save();
            }

            return response()->json([
                'message' => 'Inventory reserved successfully.',
                'reserved_quantities' => $requiredByEquipmentId,
            ], 200);
        });
    }
}
