<?php

use App\Http\Controllers\Api\EquipmentReturnController;
use Illuminate\Support\Facades\Route;

Route::middleware('auth:sanctum')->prefix('v1/orders/{orderNumber}')->group(function () {
    Route::get('/return', [EquipmentReturnController::class, 'show']);
    Route::post('/pickup-status', [EquipmentReturnController::class, 'updatePickupStatus']);
    Route::post('/complete-inspection', [EquipmentReturnController::class, 'completeInspection']);
});
