<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Order;
use App\Models\OrderPayment;
use App\Models\PaymentTransaction;
use App\Services\PaymentService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class PaymentController extends Controller
{
    public function __construct(private readonly PaymentService $paymentService)
    {
    }

    public function show(Request $request, string $orderId): JsonResponse
    {
        $resolvedOrderId = $this->resolveNumericOrderId($orderId, $request->user()->id);
        $orderPayment = OrderPayment::query()
            ->with('transactions')
            ->where('order_id', $resolvedOrderId)
            ->where('user_id', $request->user()->id)
            ->firstOrFail();

        return response()->json([
            'data' => [
                'order_id' => $orderPayment->order_id,
                'total_amount' => $orderPayment->total_amount,
                'dp_amount' => $orderPayment->dp_amount,
                'remaining_amount' => $orderPayment->remaining_amount,
                'paid_amount' => $orderPayment->paid_amount,
                'payment_status' => $orderPayment->payment_status,
                'handover_allowed' => $orderPayment->isFullyPaid(),
                'transactions' => $orderPayment->transactions,
            ],
        ]);
    }

    public function createDp(Request $request, string $orderId): JsonResponse
    {
        return $this->createStageTransaction($request, $orderId, 'DP');
    }

    public function createRemaining(Request $request, string $orderId): JsonResponse
    {
        return $this->createStageTransaction($request, $orderId, 'REMAINING');
    }

    private function resolveNumericOrderId(string $orderKey, int $userId): int
    {
        if (ctype_digit($orderKey)) {
            return (int) $orderKey;
        }
        $order = Order::query()
            ->where('order_number', $orderKey)
            ->where('user_id', $userId)
            ->firstOrFail();
        return (int) $order->id;
    }

    private function createStageTransaction(Request $request, string $orderKey, string $stage): JsonResponse
    {
        $orderId = $this->resolveNumericOrderId($orderKey, $request->user()->id);
        $validated = $request->validate([
            'payment_method' => ['required', 'in:QRIS,EWALLET,VIRTUAL_ACCOUNT'],
        ]);

        return DB::transaction(function () use ($request, $orderId, $stage, $validated) {
            /** @var OrderPayment $orderPayment */
            $orderPayment = OrderPayment::query()
                ->where('order_id', $orderId)
                ->where('user_id', $request->user()->id)
                ->lockForUpdate()
                ->firstOrFail();

            if ($stage === 'DP' && $orderPayment->dp_paid_at !== null) {
                return response()->json(['message' => '50% Down Payment is already paid.'], 409);
            }

            if ($stage === 'REMAINING') {
                if ($orderPayment->dp_paid_at === null) {
                    return response()->json(['message' => '50% Down Payment must be verified before remaining balance.'], 422);
                }
                if ($orderPayment->isFullyPaid()) {
                    return response()->json(['message' => 'Order is already fully paid.'], 409);
                }
            }

            // Expire any stale pending transaction for this stage before issuing a fresh reference
            PaymentTransaction::query()
                ->where('order_payment_id', $orderPayment->id)
                ->where('stage', $stage)
                ->where('status', 'PENDING')
                ->where('expires_at', '<', now())
                ->update(['status' => 'EXPIRED']);

            $amount = $stage === 'DP' ? $orderPayment->dp_amount : $orderPayment->remaining_amount;
            $reference = $stage . '-' . $orderId . '-' . strtoupper(Str::random(8));

            $tx = PaymentTransaction::create([
                'order_payment_id' => $orderPayment->id,
                'stage' => $stage,
                'payment_reference' => $reference,
                'gateway_provider' => 'MIDTRANS',
                'payment_method' => $validated['payment_method'],
                'amount' => $amount,
                'status' => 'PENDING',
                'expires_at' => now()->addMinutes($stage === 'DP' ? 60 : 30),
            ]);

            if ($stage === 'DP' && $orderPayment->payment_status === 'UNPAID') {
                $orderPayment->payment_status = 'PENDING_DP';
                $orderPayment->save();
            }

            return response()->json([
                'message' => 'Payment session created. Complete payment via Midtrans gateway.',
                'data' => $tx,
            ], 201);
        });
    }

    public function midtransWebhook(Request $request): JsonResponse
    {
        $payload = $request->all();
        $validSignature = $this->paymentService->verifyMidtransSignature(
            (string) ($payload['order_id'] ?? ''),
            (string) ($payload['status_code'] ?? ''),
            (string) ($payload['gross_amount'] ?? ''),
            (string) ($payload['signature_key'] ?? '')
        );

        if (!$validSignature) {
            return response()->json(['message' => 'Invalid webhook signature.'], 401);
        }

        $result = $this->paymentService->handleVerifiedWebhook($payload);
        return response()->json(['status' => $result['status']], $result['http_code']);
    }

    /**
     * CRITICAL HANDOVER SECURITY:
     * Only authorized delivery/admin staff can confirm handover, and ONLY after backend verifies FULLY_PAID.
     */
    public function confirmHandover(Request $request, int $orderId): JsonResponse
    {
        $user = $request->user();
        $role = strtoupper((string) ($user->role ?? 'CUSTOMER'));
        if (!in_array($role, ['DRIVER', 'ADMIN', 'STAFF'], true)) {
            return response()->json(['message' => 'Only authorized staff can confirm equipment handover.'], 403);
        }

        return DB::transaction(function () use ($user, $orderId) {
            /** @var OrderPayment $orderPayment */
            $orderPayment = OrderPayment::query()
                ->where('order_id', $orderId)
                ->lockForUpdate()
                ->firstOrFail();

            if (!$orderPayment->isFullyPaid()) {
                return response()->json([
                    'message' => 'Equipment handover blocked: remaining 50% balance has not been verified as FULLY_PAID.',
                    'payment_status' => $orderPayment->payment_status,
                ], 422);
            }

            $orderPayment->handover_confirmed_at = now();
            $orderPayment->handover_confirmed_by_staff_id = $user->id;
            $orderPayment->save();

            return response()->json([
                'message' => 'Equipment handover confirmed.',
                'handover_confirmed_at' => $orderPayment->handover_confirmed_at,
            ]);
        });
    }
}
