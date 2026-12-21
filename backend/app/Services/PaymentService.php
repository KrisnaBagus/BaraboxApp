<?php

namespace App\Services;

use App\Models\OrderPayment;
use App\Models\PaymentTransaction;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class PaymentService
{
    /**
     * Authoritative integer Rupiah 50/50 split.
     * DP = 50% (integer floor), Remaining = Total - DP so DP + Remaining === Total always.
     */
    public function calculateSplit(int $totalAmountRupiah): array
    {
        $safeTotal = max(0, $totalAmountRupiah);
        $dp = intdiv($safeTotal, 2);
        $remaining = $safeTotal - $dp;

        return [
            'total_amount' => $safeTotal,
            'dp_amount' => $dp,
            'remaining_amount' => $remaining,
        ];
    }

    /**
     * Verifies Midtrans SHA-512 webhook signature using server-only MIDTRANS_SERVER_KEY.
     */
    public function verifyMidtransSignature(
        string $orderIdRef,
        string $statusCode,
        string $grossAmount,
        string $incomingSignature
    ): bool {
        $serverKey = (string) config('services.midtrans.server_key', env('MIDTRANS_SERVER_KEY', ''));
        if ($serverKey === '') {
            return false;
        }
        $expected = hash('sha512', $orderIdRef . $statusCode . $grossAmount . $serverKey);
        return hash_equals($expected, $incomingSignature);
    }

    /**
     * Processes a verified Midtrans webhook atomically with row locking and idempotency deduplication.
     */
    public function handleVerifiedWebhook(array $payload): array
    {
        $reference = (string) ($payload['order_id'] ?? '');
        $gatewayStatus = strtolower((string) ($payload['transaction_status'] ?? ''));
        $transactionId = (string) ($payload['transaction_id'] ?? $reference);
        $idempotencyKey = hash('sha256', $transactionId . '|' . $gatewayStatus);

        return DB::transaction(function () use ($reference, $gatewayStatus, $idempotencyKey) {
            if (PaymentTransaction::query()->where('webhook_idempotency_key', $idempotencyKey)->exists()) {
                return ['status' => 'duplicate_ignored', 'http_code' => 200];
            }

            /** @var PaymentTransaction|null $tx */
            $tx = PaymentTransaction::query()
                ->where('payment_reference', $reference)
                ->lockForUpdate()
                ->first();

            if (!$tx) {
                return ['status' => 'transaction_not_found', 'http_code' => 404];
            }

            /** @var OrderPayment $orderPayment */
            $orderPayment = OrderPayment::query()
                ->where('id', $tx->order_payment_id)
                ->lockForUpdate()
                ->firstOrFail();

            if ($tx->status === 'PAID') {
                return ['status' => 'already_paid', 'http_code' => 200];
            }

            $tx->webhook_idempotency_key = $idempotencyKey;
            $tx->raw_gateway_status = $gatewayStatus;

            if (in_array($gatewayStatus, ['settlement', 'capture'], true)) {
                $tx->status = 'PAID';
                $tx->paid_at = now();
                $tx->receipt_number = 'RCP-' . $tx->stage . '-' . strtoupper(Str::random(6));
                $tx->save();

                $orderPayment->paid_amount += $tx->amount;

                if ($tx->stage === 'DP') {
                    $orderPayment->payment_status = 'DP_PAID';
                    $orderPayment->dp_paid_at = now();
                } elseif ($tx->stage === 'REMAINING' && $orderPayment->paid_amount >= $orderPayment->total_amount) {
                    $orderPayment->payment_status = 'FULLY_PAID';
                    $orderPayment->remaining_paid_at = now();
                    $orderPayment->handover_unlocked_at = now();
                }
                $orderPayment->save();
            } elseif ($gatewayStatus === 'expire') {
                $tx->status = 'EXPIRED';
                $tx->save();
                if ($tx->stage === 'DP' && $orderPayment->payment_status !== 'DP_PAID') {
                    $orderPayment->payment_status = 'EXPIRED';
                    $orderPayment->save();
                }
            } elseif (in_array($gatewayStatus, ['deny', 'cancel', 'failure'], true)) {
                $tx->status = 'FAILED';
                $tx->save();
                if ($tx->stage === 'DP' && $orderPayment->payment_status !== 'DP_PAID') {
                    $orderPayment->payment_status = 'FAILED';
                    $orderPayment->save();
                }
            } else {
                $tx->save();
            }

            return ['status' => 'processed', 'http_code' => 200];
        });
    }
}
