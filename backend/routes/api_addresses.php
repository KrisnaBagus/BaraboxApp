<?php

use App\Http\Controllers\Api\UserAddressController;
use Illuminate\Support\Facades\Route;

Route::middleware('auth:sanctum')->prefix('v1/addresses')->group(function () {
    Route::get('/', [UserAddressController::class, 'index']);
    Route::post('/', [UserAddressController::class, 'store']);
    Route::put('/{address}', [UserAddressController::class, 'update']);
    Route::patch('/{address}/default', [UserAddressController::class, 'setDefault']);
    Route::delete('/{address}', [UserAddressController::class, 'destroy']);
});
