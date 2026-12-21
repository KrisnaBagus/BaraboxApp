<?php

namespace App\Events;

use Illuminate\Broadcasting\InteractsWithSockets;
use Illuminate\Broadcasting\PrivateChannel;
use Illuminate\Contracts\Broadcasting\ShouldBroadcast;
use Illuminate\Foundation\Events\Dispatchable;
use Illuminate\Queue\SerializesModels;

class DriverLocationUpdated implements ShouldBroadcast
{
    use Dispatchable, InteractsWithSockets, SerializesModels;

    public function __construct(
        public readonly string $orderNumber,
        public readonly float $latitude,
        public readonly float $longitude,
        public readonly ?float $accuracyMeters,
        public readonly string $recordedAt
    ) {
    }

    public function broadcastOn(): array
    {
        return [new PrivateChannel('orders.' . $this->orderNumber)];
    }

    public function broadcastAs(): string
    {
        return 'driver.location.updated';
    }
}
