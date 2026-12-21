<?php

use App\Http\Controllers\Api\ProfileController;
use Illuminate\Support\Facades\Route;

Route::middleware('auth:sanctum')->prefix('profile')->group(function () {
    Route::get('/', [ProfileController::class, 'show']);
    Route::put('/', [ProfileController::class, 'update']);
    Route::post('/email-verification', [ProfileController::class, 'requestEmailChange']);
    Route::post('/email-verify', [ProfileController::class, 'verifyEmailChange']);
    Route::put('/password', [ProfileController::class, 'changePassword']);
    Route::post('/avatar', [ProfileController::class, 'uploadAvatar']);
    Route::get('/payment-history', [ProfileController::class, 'paymentHistory']);
    Route::get('/favorites', [ProfileController::class, 'favorites']);
    Route::post('/favorites/toggle', [ProfileController::class, 'toggleFavorite']);
    Route::put('/notifications', [ProfileController::class, 'updateNotificationPreferences']);
    Route::post('/logout', [ProfileController::class, 'logout']);
});
