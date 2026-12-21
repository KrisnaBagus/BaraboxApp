<?php

namespace App\Events;

use Illuminate\Broadcasting\InteractsWithSockets;
use Illuminate\Broadcasting\PrivateChannel;
use Illuminate\Contracts\Broadcasting\ShouldBroadcast;
use Illuminate\Foundation\Events\Dispatchable;
use Illuminate\Queue\SerializesModels;

class OrderStatusUpdated implements ShouldBroadcast
{
    use Dispatchable, InteractsWithSockets, SerializesModels;

    public function __construct(
        public readonly string $orderNumber,
        public readonly string $status,
        public readonly string $paymentStatus,
        public readonly string $updatedAt
    ) {
    }

    public function broadcastOn(): array
    {
        return [new PrivateChannel('orders.' . $this->orderNumber)];
    }

    public function broadcastAs(): string
    {
        return 'order.status.updated';
    }
}
