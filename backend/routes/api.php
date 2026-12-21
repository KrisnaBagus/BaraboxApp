<?php

use Illuminate\Support\Facades\Route;

/*
|--------------------------------------------------------------------------
| BaraBox X Butcher & Grill Pack — Unified API Routes
|--------------------------------------------------------------------------
| Aggregates all modular phase route files under /api.
*/

Route::get('/health', function () {
    return response()->json([
        'service' => 'barabox-api',
        'status' => 'ok',
        'timestamp' => now()->toIso8601String(),
    ]);
});

require __DIR__ . '/api_auth.php';
require __DIR__ . '/api_schedules.php';
require __DIR__ . '/api_addresses.php';
require __DIR__ . '/api_catalog.php';
require __DIR__ . '/api_payments.php';
require __DIR__ . '/api_orders.php';
require __DIR__ . '/api_tracking.php';
require __DIR__ . '/api_returns.php';
require __DIR__ . '/api_profile.php';
