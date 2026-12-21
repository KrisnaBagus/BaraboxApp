<?php

namespace App\Http\Controllers\Api;

use App\Events\DriverLocationUpdated;
use App\Events\OrderStatusUpdated;
use App\Http\Controllers\Controller;
use App\Models\Order;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class TrackingController extends Controller
{
    private const ACTIVE_TRANSIT_STATUSES = ['ON_DELIVERY', 'ON_PICKUP'];

    /**
     * Returns latest verified order status, driver info, and actual GPS coordinates (null if unavailable).
     * Serves both initial state and HTTP polling fallback when WebSocket is disconnected.
     */
    public function show(Request $request, string $orderNumber): JsonResponse
    {
        $order = Order::query()
            ->with('payment')
            ->where('order_number', $orderNumber)
            ->where('user_id', $request->user()->id)
            ->firstOrFail();

        $tracking = DB::table('delivery_tracking')->where('order_id', $order->id)->first();
        $latestLocation = in_array($order->status, self::ACTIVE_TRANSIT_STATUSES, true)
            ? DB::table('driver_locations')
                ->where('order_id', $order->id)
                ->where('is_active_task', true)
                ->orderByDesc('recorded_at')
                ->first()
            : null;

        return response()->json([
            'data' => [
                'order_number' => $order->order_number,
                'status' => $order->status,
                'payment_status' => $order->payment?->payment_status ?? 'PENDING_DP',
                'driver' => $tracking ? [
                    'name' => $tracking->driver_name,
                    'phone' => $tracking->driver_phone,
                    'vehicle_plate' => $tracking->vehicle_plate,
                ] : null,
                'driver_location' => $latestLocation ? [
                    'latitude' => (float) $latestLocation->latitude,
                    'longitude' => (float) $latestLocation->longitude,
                    'accuracy_meters' => $latestLocation->accuracy_meters !== null ? (float) $latestLocation->accuracy_meters : null,
                    'recorded_at' => (string) $latestLocation->recorded_at,
                ] : null,
                'last_updated_at' => (string) ($tracking?->last_status_at ?? $order->updated_at),
            ],
        ]);
    }

    /**
     * Authorized driver device uploads real GPS coordinates ONLY during ON_DELIVERY or ON_PICKUP.
     */
    public function updateDriverLocation(Request $request, string $orderNumber): JsonResponse
    {
        $user = $request->user();
        $role = strtoupper((string) ($user->role ?? 'CUSTOMER'));
        if (!in_array($role, ['DRIVER', 'ADMIN', 'STAFF'], true)) {
            return response()->json(['message' => 'Unauthorized: driver role required.'], 403);
        }

        $validated = $request->validate([
            'latitude' => ['required', 'numeric', 'between:-90,90'],
            'longitude' => ['required', 'numeric', 'between:-180,180'],
            'accuracy_meters' => ['nullable', 'numeric', 'min:0'],
        ]);

        $order = Order::query()->where('order_number', $orderNumber)->firstOrFail();

        if (!in_array($order->status, self::ACTIVE_TRANSIT_STATUSES, true)) {
            return response()->json([
                'message' => 'GPS tracking is only active during ON_DELIVERY or ON_PICKUP tasks.',
            ], 422);
        }

        $now = now();
        DB::table('driver_locations')->insert([
            'order_id' => $order->id,
            'driver_user_id' => $user->id,
            'latitude' => $validated['latitude'],
            'longitude' => $validated['longitude'],
            'accuracy_meters' => $validated['accuracy_meters'] ?? null,
            'is_active_task' => true,
            'recorded_at' => $now,
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        broadcast(new DriverLocationUpdated(
            orderNumber: $order->order_number,
            latitude: (float) $validated['latitude'],
            longitude: (float) $validated['longitude'],
            accuracyMeters: isset($validated['accuracy_meters']) ? (float) $validated['accuracy_meters'] : null,
            recordedAt: $now->toIso8601String()
        ));

        return response()->json(['message' => 'Driver GPS updated.']);
    }

    /**
     * Driver marks arrival -> stops transit GPS, prompts customer for remaining 50% balance if unpaid.
     */
    public function markDriverArrived(Request $request, string $orderNumber): JsonResponse
    {
        $user = $request->user();
        $role = strtoupper((string) ($user->role ?? 'CUSTOMER'));
        if (!in_array($role, ['DRIVER', 'ADMIN', 'STAFF'], true)) {
            return response()->json(['message' => 'Unauthorized: driver role required.'], 403);
        }

        return DB::transaction(function () use ($orderNumber) {
            $order = Order::query()->with('payment')->where('order_number', $orderNumber)->lockForUpdate()->firstOrFail();
            $isFullyPaid = $order->payment?->isFullyPaid() ?? false;
            $nextStatus = $isFullyPaid ? 'FULLY_PAID' : 'AWAITING_FINAL_PAYMENT';

            $order->status = $nextStatus;
            $order->save();

            // Stop active transit GPS upon arrival
            DB::table('driver_locations')
                ->where('order_id', $order->id)
                ->where('is_active_task', true)
                ->update(['is_active_task' => false]);

            $now = now();
            DB::table('delivery_tracking')->updateOrInsert(
                ['order_id' => $order->id],
                ['driver_arrived_at' => $now, 'last_status_at' => $now, 'updated_at' => $now]
            );

            broadcast(new OrderStatusUpdated(
                orderNumber: $order->order_number,
                status: $nextStatus,
                paymentStatus: $order->payment?->payment_status ?? 'DP_PAID',
                updatedAt: $now->toIso8601String()
            ));

            return response()->json([
                'message' => $isFullyPaid
                    ? 'Driver arrived. Order is fully paid; handover is unlocked.'
                    : 'Driver arrived. Customer notified to pay remaining 50% balance before handover.',
                'status' => $nextStatus,
                'handover_allowed' => $isFullyPaid,
            ]);
        });
    }
}
