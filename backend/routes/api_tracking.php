<?php

use App\Http\Controllers\Api\TrackingController;
use Illuminate\Support\Facades\Route;

Route::middleware('auth:sanctum')->prefix('v1')->group(function () {
    Route::get('/orders/{orderNumber}/tracking', [TrackingController::class, 'show']);
    Route::post('/driver/orders/{orderNumber}/location', [TrackingController::class, 'updateDriverLocation']);
    Route::post('/driver/orders/{orderNumber}/arrived', [TrackingController::class, 'markDriverArrived']);
});
