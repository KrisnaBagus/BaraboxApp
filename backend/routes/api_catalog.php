<?php

use App\Http\Controllers\Api\CatalogAndBuilderController;
use Illuminate\Support\Facades\Route;

Route::prefix('v1/catalog')->group(function () {
    Route::get('/packages', [CatalogAndBuilderController::class, 'packages']);
    Route::get('/equipment', [CatalogAndBuilderController::class, 'equipment']);
    Route::middleware('auth:sanctum')->post('/reserve-inventory', [CatalogAndBuilderController::class, 'reserveInventory']);
});
