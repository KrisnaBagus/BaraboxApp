<?php

use App\Models\Order;
use Illuminate\Support\Facades\Broadcast;

/**
 * Private WebSocket channel authorization:
 * Only the order owner or authorized delivery/admin staff may subscribe to live order updates.
 */
Broadcast::channel('orders.{orderNumber}', function ($user, string $orderNumber) {
    $order = Order::query()->where('order_number', $orderNumber)->first();
    if (!$order) {
        return false;
    }

    $role = strtoupper((string) ($user->role ?? 'CUSTOMER'));
    if (in_array($role, ['DRIVER', 'ADMIN', 'STAFF'], true)) {
        return true;
    }

    return (int) $order->user_id === (int) $user->id;
});
