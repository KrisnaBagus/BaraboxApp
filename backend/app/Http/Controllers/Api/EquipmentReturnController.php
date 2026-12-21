<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\EquipmentItem;
use App\Models\EquipmentReturn;
use App\Models\EquipmentReturnItem;
use App\Models\Order;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class EquipmentReturnController extends Controller
{
    private const STAFF_ROLES = ['DRIVER', 'ADMIN', 'STAFF'];

    public function show(Request $request, string $orderNumber): JsonResponse
    {
        $order = Order::query()->where('order_number', $orderNumber)->firstOrFail();
        $user = $request->user();
        $isStaff = in_array(strtoupper((string) ($user->role ?? 'CUSTOMER')), self::STAFF_ROLES, true);

        if (!$isStaff && (int) $order->user_id !== (int) $user->id) {
            return response()->json(['message' => 'Forbidden.'], 403);
        }

        $record = EquipmentReturn::query()
            ->with('items')
            ->where('order_id', $order->id)
            ->first();

        return response()->json([
            'data' => [
                'order_number' => $order->order_number,
                'order_status' => $order->status,
                'pickup_address' => $order->pickup_address_snapshot,
                'return_record' => $record,
            ],
        ]);
    }

    /**
     * Authorized staff updates pickup workflow statuses (explicitly cannot jump straight to COMPLETED).
     */
    public function updatePickupStatus(Request $request, string $orderNumber): JsonResponse
    {
        $user = $request->user();
        if (!in_array(strtoupper((string) ($user->role ?? 'CUSTOMER')), self::STAFF_ROLES, true)) {
            return response()->json(['message' => 'Authorized staff role required.'], 403);
        }

        $validated = $request->validate([
            'pickup_status' => [
                'required',
                'in:PICKUP_SCHEDULED,DRIVER_ASSIGNED,ON_PICKUP,PICKUP_DRIVER_ARRIVED,EQUIPMENT_COLLECTED,INSPECTION',
            ],
        ]);

        return DB::transaction(function () use ($orderNumber, $validated) {
            $order = Order::query()->where('order_number', $orderNumber)->lockForUpdate()->firstOrFail();
            $order->status = $validated['pickup_status'];
            $order->save();

            $inspectionStatus = match ($validated['pickup_status']) {
                'EQUIPMENT_COLLECTED' => 'COLLECTED',
                'INSPECTION' => 'IN_INSPECTION',
                default => 'PENDING_COLLECTION',
            };

            $record = EquipmentReturn::updateOrCreate(
                ['order_id' => $order->id],
                [
                    'pickup_status' => $validated['pickup_status'],
                    'inspection_status' => $inspectionStatus,
                ]
            );

            return response()->json([
                'message' => 'Pickup status updated.',
                'data' => $record,
            ]);
        });
    }

    /**
     * Authorized staff completes equipment inspection, restores ONLY usable equipment to stock,
     * prevents duplicate returns, and marks the order COMPLETED only once all completion rules pass.
     */
    public function completeInspection(Request $request, string $orderNumber): JsonResponse
    {
        $user = $request->user();
        if (!in_array(strtoupper((string) ($user->role ?? 'CUSTOMER')), self::STAFF_ROLES, true)) {
            return response()->json(['message' => 'Authorized staff role required.'], 403);
        }

        $validated = $request->validate([
            'inspection_notes' => ['nullable', 'string', 'max:500'],
            'issues_handled' => ['required', 'boolean'],
            'items' => ['required', 'array', 'min:1'],
            'items.*.equipment_item_id' => ['required', 'integer', 'exists:equipment_items,id'],
            'items.*.expected_quantity' => ['required', 'integer', 'min:1'],
            'items.*.returned_usable_quantity' => ['required', 'integer', 'min:0'],
            'items.*.damaged_quantity' => ['required', 'integer', 'min:0'],
            'items.*.missing_quantity' => ['required', 'integer', 'min:0'],
            'items.*.condition' => ['required', 'in:GOOD,NEEDS_CLEANING,DAMAGED,MISSING'],
            'items.*.item_notes' => ['nullable', 'string', 'max:300'],
        ]);

        return DB::transaction(function () use ($user, $orderNumber, $validated) {
            /** @var Order $order */
            $order = Order::query()->where('order_number', $orderNumber)->lockForUpdate()->firstOrFail();

            if (!in_array($order->status, ['EQUIPMENT_COLLECTED', 'INSPECTION'], true)) {
                return response()->json([
                    'message' => 'Equipment must be collected before inspection can complete the order.',
                ], 422);
            }

            $record = EquipmentReturn::query()
                ->where('order_id', $order->id)
                ->lockForUpdate()
                ->first();

            if ($record && $record->inventory_restored) {
                return response()->json([
                    'message' => 'Duplicate return blocked: inventory was already restored for this order.',
                ], 409);
            }

            $hasIssues = false;
            $usableById = [];
            foreach ($validated['items'] as $line) {
                $sum = $line['returned_usable_quantity'] + $line['damaged_quantity'] + $line['missing_quantity'];
                if ($sum !== $line['expected_quantity']) {
                    return response()->json([
                        'message' => 'Usable + damaged + missing quantities must equal expected quantity.',
                    ], 422);
                }
                if ($line['damaged_quantity'] > 0 || $line['missing_quantity'] > 0) {
                    $hasIssues = true;
                }
                $eqId = (int) $line['equipment_item_id'];
                $usableById[$eqId] = ($usableById[$eqId] ?? 0) + (int) $line['returned_usable_quantity'];
            }

            // Lock equipment rows and restore ONLY usable returned stock (damaged/missing stay excluded)
            ksort($usableById);
            $lockedEquip = EquipmentItem::query()
                ->whereIn('id', array_keys($usableById))
                ->lockForUpdate()
                ->get()
                ->keyBy('id');

            foreach ($usableById as $eqId => $usableQty) {
                if ($usableQty > 0 && $lockedEquip->has($eqId)) {
                    $eq = $lockedEquip->get($eqId);
                    $eq->available_stock = min((int) $eq->total_stock, (int) $eq->available_stock + $usableQty);
                    $eq->save();
                }
            }

            $canComplete = !$hasIssues || (bool) $validated['issues_handled'];
            $finalOrderStatus = $canComplete ? 'COMPLETED' : 'INSPECTION';

            $record = EquipmentReturn::updateOrCreate(
                ['order_id' => $order->id],
                [
                    'pickup_status' => $finalOrderStatus,
                    'inspection_status' => $canComplete ? 'COMPLETED' : 'IN_INSPECTION',
                    'inspection_notes' => $validated['inspection_notes'] ?? null,
                    'inspected_at' => now(),
                    'staff_user_id' => $user->id,
                    'staff_name' => $user->name ?? 'BaraBox Staff',
                    'inventory_restored' => true,
                    'issues_handled' => $canComplete,
                ]
            );

            $record->items()->delete();
            foreach ($validated['items'] as $line) {
                EquipmentReturnItem::create([
                    'equipment_return_id' => $record->id,
                    'equipment_item_id' => $line['equipment_item_id'],
                    'expected_quantity' => $line['expected_quantity'],
                    'returned_usable_quantity' => $line['returned_usable_quantity'],
                    'damaged_quantity' => $line['damaged_quantity'],
                    'missing_quantity' => $line['missing_quantity'],
                    'condition' => $line['condition'],
                    'item_notes' => $line['item_notes'] ?? null,
                ]);
            }

            $order->status = $finalOrderStatus;
            $order->save();

            return response()->json([
                'message' => $canComplete
                    ? 'Inspection completed, usable inventory restored, and order marked COMPLETED.'
                    : 'Usable inventory restored; order stays in INSPECTION until damaged/missing issues are handled.',
                'data' => $record->load('items'),
            ]);
        });
    }
}
