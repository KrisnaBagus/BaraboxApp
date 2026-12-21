<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Requests\ReserveScheduleRequest;
use App\Http\Requests\RevalidateScheduleRequest;
use App\Models\DeliverySlot;
use App\Models\PickupSlot;
use App\Models\RentalSchedule;
use Carbon\Carbon;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class ScheduleController extends Controller
{
    private const MIN_SAME_DAY_USAGE_HOURS = 2;

    public function deliverySlots(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'date' => ['required', 'date', 'after_or_equal:today'],
        ]);

        $slots = DeliverySlot::query()
            ->whereDate('slot_date', $validated['date'])
            ->orderBy('start_time')
            ->get()
            ->map(fn (DeliverySlot $slot) => [
                'id' => (string) $slot->id,
                'slot_name' => $slot->slot_name,
                'start_time' => substr((string) $slot->start_time, 0, 5),
                'end_time' => substr((string) $slot->end_time, 0, 5),
                'maximum_capacity' => $slot->maximum_capacity,
                'reserved_capacity' => $slot->reserved_capacity,
                'availability_status' => $slot->hasCapacity() ? 'AVAILABLE' : $slot->availability_status,
            ]);

        return response()->json(['data' => $slots]);
    }

    public function pickupSlots(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'date' => ['required', 'date', 'after_or_equal:today'],
            'same_day' => ['nullable', 'boolean'],
            'delivery_end_time' => ['nullable', 'date_format:H:i'],
        ]);

        $isSameDay = filter_var($validated['same_day'] ?? false, FILTER_VALIDATE_BOOLEAN);
        $deliveryEndHour = isset($validated['delivery_end_time'])
            ? (int) explode(':', $validated['delivery_end_time'])[0]
            : null;

        $slots = PickupSlot::query()
            ->whereDate('slot_date', $validated['date'])
            ->orderBy('start_time')
            ->get()
            ->map(function (PickupSlot $slot) use ($isSameDay, $deliveryEndHour) {
                $startHour = (int) explode(':', (string) $slot->start_time)[0];
                $tooEarly = $isSameDay && $deliveryEndHour !== null
                    && $startHour < ($deliveryEndHour + self::MIN_SAME_DAY_USAGE_HOURS);

                $status = $tooEarly
                    ? 'DISABLED'
                    : ($slot->hasCapacity() ? 'AVAILABLE' : $slot->availability_status);

                return [
                    'id' => (string) $slot->id,
                    'slot_name' => $slot->slot_name,
                    'start_time' => substr((string) $slot->start_time, 0, 5),
                    'end_time' => substr((string) $slot->end_time, 0, 5),
                    'maximum_capacity' => $slot->maximum_capacity,
                    'reserved_capacity' => $slot->reserved_capacity,
                    'availability_status' => $status,
                ];
            });

        return response()->json(['data' => $slots]);
    }

    public function revalidate(RevalidateScheduleRequest $request): JsonResponse
    {
        $data = $request->validated();

        $delivery = DeliverySlot::query()
            ->where('id', $data['delivery_slot_id'])
            ->whereDate('slot_date', $data['delivery_date'])
            ->first();

        if (!$delivery || !$delivery->hasCapacity()) {
            return response()->json([
                'valid' => false,
                'message' => 'Selected delivery slot is full or no longer available.',
            ], 409);
        }

        $pickup = PickupSlot::query()
            ->where('id', $data['pickup_slot_id'])
            ->whereDate('slot_date', $data['pickup_date'])
            ->first();

        if (!$pickup || !$pickup->hasCapacity()) {
            return response()->json([
                'valid' => false,
                'message' => 'Selected pickup slot is full or no longer available.',
            ], 409);
        }

        if ($data['delivery_date'] === $data['pickup_date']) {
            $deliveryEndHour = (int) explode(':', (string) $delivery->end_time)[0];
            $pickupStartHour = (int) explode(':', (string) $pickup->start_time)[0];
            if ($pickupStartHour < ($deliveryEndHour + self::MIN_SAME_DAY_USAGE_HOURS)) {
                return response()->json([
                    'valid' => false,
                    'message' => 'Pickup cannot occur before the rental usage period ends.',
                ], 422);
            }
        }

        return response()->json([
            'valid' => true,
            'message' => 'Delivery and pickup slots verified.',
        ]);
    }

    /**
     * Atomically reserves both delivery and pickup slots with pessimistic row locking
     * to prevent overbooking and duplicate reservations under concurrency.
     */
    public function reserve(ReserveScheduleRequest $request): JsonResponse
    {
        $data = $request->validated();

        // Enforce calendar-day rule: Pickup Date = Start Date + (Duration - 1)
        $expectedPickupDate = Carbon::parse($data['delivery_date'])
            ->addDays($data['rental_duration_days'] - 1)
            ->toDateString();

        if ($data['pickup_date'] !== $expectedPickupDate) {
            return response()->json([
                'message' => "Pickup date must be {$expectedPickupDate} for a {$data['rental_duration_days']}-day rental.",
            ], 422);
        }

        return DB::transaction(function () use ($data) {
            if (RentalSchedule::query()->where('order_id', $data['order_id'])->exists()) {
                return response()->json([
                    'message' => 'Schedule already reserved for this order.',
                ], 409);
            }

            $delivery = DeliverySlot::query()
                ->where('id', $data['delivery_slot_id'])
                ->whereDate('slot_date', $data['delivery_date'])
                ->lockForUpdate()
                ->first();

            if (!$delivery || !$delivery->hasCapacity()) {
                return response()->json([
                    'message' => 'Delivery slot capacity is full.',
                ], 409);
            }

            $pickup = PickupSlot::query()
                ->where('id', $data['pickup_slot_id'])
                ->whereDate('slot_date', $data['pickup_date'])
                ->lockForUpdate()
                ->first();

            if (!$pickup || !$pickup->hasCapacity()) {
                return response()->json([
                    'message' => 'Pickup slot capacity is full.',
                ], 409);
            }

            if ($data['delivery_date'] === $data['pickup_date']) {
                $deliveryEndHour = (int) explode(':', (string) $delivery->end_time)[0];
                $pickupStartHour = (int) explode(':', (string) $pickup->start_time)[0];
                if ($pickupStartHour < ($deliveryEndHour + self::MIN_SAME_DAY_USAGE_HOURS)) {
                    return response()->json([
                        'message' => 'Pickup cannot occur before the rental usage period ends.',
                    ], 422);
                }
            }

            $delivery->reserved_capacity += 1;
            if ($delivery->reserved_capacity >= $delivery->maximum_capacity) {
                $delivery->availability_status = 'FULL';
            }
            $delivery->save();

            $pickup->reserved_capacity += 1;
            if ($pickup->reserved_capacity >= $pickup->maximum_capacity) {
                $pickup->availability_status = 'FULL';
            }
            $pickup->save();

            $schedule = RentalSchedule::create([
                'order_id' => $data['order_id'],
                'rental_duration_days' => $data['rental_duration_days'],
                'delivery_date' => $data['delivery_date'],
                'delivery_slot_id' => $delivery->id,
                'delivery_start_time' => $delivery->start_time,
                'delivery_end_time' => $delivery->end_time,
                'delivery_notes' => $data['delivery_notes'] ?? null,
                'delivery_status' => 'SCHEDULED',
                'pickup_date' => $data['pickup_date'],
                'pickup_slot_id' => $pickup->id,
                'pickup_start_time' => $pickup->start_time,
                'pickup_end_time' => $pickup->end_time,
                'pickup_address' => $data['pickup_address'] ?? null,
                'pickup_instructions' => $data['pickup_instructions'] ?? null,
                'pickup_status' => 'SCHEDULED',
            ]);

            return response()->json([
                'message' => 'Delivery and pickup schedule reserved.',
                'data' => $schedule,
            ], 201);
        });
    }
}
