<?php

use App\Http\Controllers\Api\ScheduleController;
use Illuminate\Support\Facades\Route;

Route::prefix('v1/schedules')->group(function () {
    Route::get('/delivery-slots', [ScheduleController::class, 'deliverySlots']);
    Route::get('/pickup-slots', [ScheduleController::class, 'pickupSlots']);
    Route::post('/revalidate', [ScheduleController::class, 'revalidate']);
    Route::post('/reserve', [ScheduleController::class, 'reserve']);
});
