<?php

use App\Http\Controllers\Api\PaymentController;
use Illuminate\Support\Facades\Route;

// Public Midtrans webhook endpoint (authenticated strictly via SHA-512 signature verification)
Route::post('/v1/webhooks/midtrans', [PaymentController::class, 'midtransWebhook']);

Route::middleware('auth:sanctum')->prefix('v1/orders/{orderId}')->group(function () {
    Route::get('/payments', [PaymentController::class, 'show']);
    Route::post('/payments/dp', [PaymentController::class, 'createDp']);
    Route::post('/payments/remaining', [PaymentController::class, 'createRemaining']);
    Route::post('/confirm-handover', [PaymentController::class, 'confirmHandover']);
});
