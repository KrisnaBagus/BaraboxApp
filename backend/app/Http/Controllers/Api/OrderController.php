<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Order;
use App\Models\OrderItem;
use App\Models\OrderPayment;
use App\Models\OrderReview;
use App\Services\PaymentService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class OrderController extends Controller
{
    /**
     * POST /api/v1/orders
     * Creates a real user-owned order, order_items, order_payments (50/50 split),
     * and initial order_status_history inside one DB transaction.
     */
    public function store(Request $request, PaymentService $paymentService): JsonResponse
    {
        $validated = $request->validate([
            'order_number' => ['nullable', 'string', 'max:40'],
            'package_id' => ['nullable', 'string', 'max:64'],
            'package_name' => ['required', 'string', 'max:180'],
            'delivery_address' => ['required', 'string', 'max:500'],
            'pickup_address' => ['nullable', 'string', 'max:500'],
            'rental_start_date' => ['required', 'string', 'max:40'],
            'rental_duration_days' => ['required', 'integer', 'min:1', 'max:14'],
            'delivery_schedule' => ['required', 'string', 'max:120'],
            'pickup_schedule' => ['required', 'string', 'max:120'],
            'participant_count' => ['nullable', 'integer', 'min:1', 'max:100'],
            'total_amount' => ['required', 'integer', 'min:1000'],
            'payment_method' => ['nullable', 'in:QRIS,EWALLET,VIRTUAL_ACCOUNT'],
            'items' => ['nullable', 'array'],
            'items.*.item_id' => ['required_with:items', 'string', 'max:64'],
            'items.*.name' => ['required_with:items', 'string', 'max:180'],
            'items.*.quantity' => ['required_with:items', 'integer', 'min:1'],
            'items.*.unit_price' => ['required_with:items', 'integer', 'min:0'],
            'items.*.is_package' => ['nullable', 'boolean'],
        ]);

        return DB::transaction(function () use ($request, $validated, $paymentService) {
            $userId = $request->user()->id;
            $orderNumber = !empty($validated['order_number'])
                ? $validated['order_number']
                : 'BBX-' . now()->format('Ymd') . '-' . strtoupper(Str::random(4));

            $total = (int) $validated['total_amount'];
            $split = $paymentService->calculateFiftyFifty($total);

            $parsedDate = now()->toDateString();
            try {
                $parsedDate = \Illuminate\Support\Carbon::parse($validated['rental_start_date'])->toDateString();
            } catch (\Throwable $e) {
                $parsedDate = now()->toDateString();
            }

            $order = Order::create([
                'user_id' => $userId,
                'order_number' => $orderNumber,
                'booking_type' => !empty($validated['package_id']) ? 'PACKAGE' : 'CUSTOM',
                'bbq_package_id' => null,
                'package_name_snapshot' => $validated['package_name'],
                'delivery_address_snapshot' => $validated['delivery_address'],
                'pickup_address_snapshot' => $validated['pickup_address'] ?? $validated['delivery_address'],
                'rental_start_date' => $parsedDate,
                'rental_duration_days' => (int) $validated['rental_duration_days'],
                'total_amount' => $total,
                'status' => 'PENDING_DP',
            ]);

            foreach ($validated['items'] ?? [] as $idx => $item) {
                $numericItemId = ctype_digit((string) $item['item_id'])
                    ? (int) $item['item_id']
                    : (abs(crc32((string) $item['item_id'])) % 1000000) + 1 + $idx;

                OrderItem::create([
                    'order_id' => $order->id,
                    'item_type' => !empty($item['is_package']) ? 'PACKAGE' : 'EQUIPMENT',
                    'item_id' => $numericItemId,
                    'item_name_snapshot' => $item['name'],
                    'quantity' => (int) $item['quantity'],
                    'unit_price_snapshot' => (int) $item['unit_price'],
                    'line_total' => (int) $item['quantity'] * (int) $item['unit_price'],
                ]);
            }

            $payment = OrderPayment::create([
                'order_id' => $order->id,
                'user_id' => $userId,
                'total_amount' => $total,
                'dp_amount' => $split['dp_amount'],
                'remaining_amount' => $split['remaining_amount'],
                'paid_amount' => 0,
                'payment_status' => 'PENDING_DP',
            ]);

            DB::table('order_status_history')->insert([
                'order_id' => $order->id,
                'status' => 'PENDING_DP',
                'note' => 'Order created by customer; awaiting 50% DP.',
                'updated_by_user_id' => $userId,
                'created_at' => now(),
                'updated_at' => now(),
            ]);

            return response()->json([
                'message' => 'Order created successfully.',
                'data' => [
                    'id' => $order->id,
                    'order_number' => $order->order_number,
                    'status' => $order->status,
                    'total_amount' => $order->total_amount,
                    'dp_amount' => $payment->dp_amount,
                    'remaining_amount' => $payment->remaining_amount,
                ],
            ], 201);
        });
    }
    /**
     * Paginated user-specific orders classified strictly by backend status.
     */
    public function index(Request $request): JsonResponse
    {
        $tab = strtolower((string) $request->query('tab', 'active'));
        $perPage = min(50, max(1, (int) $request->query('per_page', 10)));

        $query = Order::query()
            ->with(['items', 'payment', 'schedule', 'review'])
            ->where('user_id', $request->user()->id)
            ->orderByDesc('created_at');

        if ($tab === 'history') {
            $query->whereIn('status', Order::TERMINAL_STATUSES);
        } else {
            $query->whereNotIn('status', Order::TERMINAL_STATUSES);
        }

        $paginated = $query->paginate($perPage);

        return response()->json([
            'data' => $paginated->items(),
            'meta' => [
                'current_page' => $paginated->currentPage(),
                'last_page' => $paginated->lastPage(),
                'per_page' => $paginated->perPage(),
                'total' => $paginated->total(),
            ],
        ]);
    }

    public function show(Request $request, string $orderNumber): JsonResponse
    {
        $order = Order::query()
            ->with(['items', 'payment.transactions', 'schedule', 'review'])
            ->where('order_number', $orderNumber)
            ->where('user_id', $request->user()->id)
            ->firstOrFail();

        return response()->json(['data' => $order]);
    }

    public function cancel(Request $request, string $orderNumber): JsonResponse
    {
        $validated = $request->validate([
            'reason' => ['nullable', 'string', 'max:300'],
        ]);

        return DB::transaction(function () use ($request, $orderNumber, $validated) {
            /** @var Order|null $order */
            $order = Order::query()
                ->where('order_number', $orderNumber)
                ->where('user_id', $request->user()->id)
                ->lockForUpdate()
                ->first();

            if (!$order) {
                return response()->json(['message' => 'Order not found.'], 404);
            }

            if (!$order->isCancellable()) {
                return response()->json([
                    'message' => "Order in status {$order->status} cannot be cancelled.",
                ], 422);
            }

            $order->status = 'CANCELLED';
            $order->cancellation_reason = $validated['reason'] ?? 'Cancelled by customer';
            $order->cancelled_at = now();
            $order->save();

            DB::table('order_status_history')->insert([
                'order_id' => $order->id,
                'status' => 'CANCELLED',
                'note' => $order->cancellation_reason,
                'updated_by_user_id' => $request->user()->id,
                'created_at' => now(),
                'updated_at' => now(),
            ]);

            return response()->json([
                'message' => 'Order cancelled.',
                'data' => $order->fresh(),
            ]);
        });
    }

    public function review(Request $request, string $orderNumber): JsonResponse
    {
        $validated = $request->validate([
            'rating' => ['required', 'integer', 'min:1', 'max:5'],
            'comment' => ['nullable', 'string', 'max:500'],
        ]);

        $order = Order::query()
            ->where('order_number', $orderNumber)
            ->where('user_id', $request->user()->id)
            ->firstOrFail();

        if ($order->status !== 'COMPLETED') {
            return response()->json(['message' => 'Only completed orders can be reviewed.'], 422);
        }

        if ($order->review()->exists()) {
            return response()->json(['message' => 'Review already submitted for this order.'], 409);
        }

        $review = OrderReview::create([
            'order_id' => $order->id,
            'user_id' => $request->user()->id,
            'rating' => $validated['rating'],
            'comment' => $validated['comment'] ?? null,
        ]);

        return response()->json([
            'message' => 'Review submitted.',
            'data' => $review,
        ], 201);
    }
}
