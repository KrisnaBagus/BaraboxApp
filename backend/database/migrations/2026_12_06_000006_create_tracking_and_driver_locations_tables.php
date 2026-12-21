<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('delivery_tracking')) {
            Schema::create('delivery_tracking', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_id')->unique()->constrained('orders')->cascadeOnDelete();
                $table->unsignedBigInteger('driver_user_id')->nullable()->index();
                $table->string('driver_name', 120)->nullable();
                $table->string('driver_phone', 24)->nullable();
                $table->string('vehicle_plate', 24)->nullable();
                $table->enum('tracking_phase', ['DELIVERY', 'PICKUP'])->default('DELIVERY');
                $table->timestamp('driver_arrived_at')->nullable();
                $table->timestamp('last_status_at')->nullable();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('driver_locations')) {
            Schema::create('driver_locations', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_id')->constrained('orders')->cascadeOnDelete();
                $table->unsignedBigInteger('driver_user_id')->index();
                $table->decimal('latitude', 10, 7);
                $table->decimal('longitude', 10, 7);
                $table->float('accuracy_meters')->nullable();
                $table->boolean('is_active_task')->default(true)->index();
                $table->timestamp('recorded_at');
                $table->timestamps();

                $table->index(['order_id', 'recorded_at'], 'driver_locations_order_recorded_idx');
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('driver_locations');
        Schema::dropIfExists('delivery_tracking');
    }
};
