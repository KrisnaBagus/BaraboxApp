<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('delivery_slots')) {
            Schema::create('delivery_slots', function (Blueprint $table) {
                $table->id();
                $table->date('slot_date')->index();
                $table->string('slot_name', 50);
                $table->time('start_time');
                $table->time('end_time');
                $table->unsignedInteger('maximum_capacity')->default(4);
                $table->unsignedInteger('reserved_capacity')->default(0);
                $table->enum('availability_status', ['AVAILABLE', 'FULL', 'DISABLED', 'EXPIRED'])->default('AVAILABLE');
                $table->timestamps();

                $table->unique(['slot_date', 'start_time', 'end_time'], 'delivery_slots_date_window_unique');
            });
        }

        if (!Schema::hasTable('pickup_slots')) {
            Schema::create('pickup_slots', function (Blueprint $table) {
                $table->id();
                $table->date('slot_date')->index();
                $table->string('slot_name', 50);
                $table->time('start_time');
                $table->time('end_time');
                $table->unsignedInteger('maximum_capacity')->default(4);
                $table->unsignedInteger('reserved_capacity')->default(0);
                $table->enum('availability_status', ['AVAILABLE', 'FULL', 'DISABLED', 'EXPIRED'])->default('AVAILABLE');
                $table->timestamps();

                $table->unique(['slot_date', 'start_time', 'end_time'], 'pickup_slots_date_window_unique');
            });
        }

        if (!Schema::hasTable('rental_schedules')) {
            Schema::create('rental_schedules', function (Blueprint $table) {
                $table->id();
                $table->unsignedBigInteger('order_id')->unique();
                $table->unsignedInteger('rental_duration_days')->default(1);

                // Delivery schedule snapshot
                $table->date('delivery_date');
                $table->foreignId('delivery_slot_id')->constrained('delivery_slots');
                $table->time('delivery_start_time');
                $table->time('delivery_end_time');
                $table->text('delivery_notes')->nullable();
                $table->enum('delivery_status', [
                    'SCHEDULED',
                    'PREPARING',
                    'READY_FOR_DELIVERY',
                    'ON_DELIVERY',
                    'DRIVER_ARRIVED',
                    'HANDED_OVER',
                ])->default('SCHEDULED');

                // Pickup schedule snapshot (Pickup Date = Start Date + (Duration - 1))
                $table->date('pickup_date');
                $table->foreignId('pickup_slot_id')->constrained('pickup_slots');
                $table->time('pickup_start_time');
                $table->time('pickup_end_time');
                $table->text('pickup_address')->nullable();
                $table->text('pickup_instructions')->nullable();
                $table->enum('pickup_status', [
                    'SCHEDULED',
                    'DRIVER_ASSIGNED',
                    'ON_PICKUP',
                    'COLLECTED',
                    'INSPECTED',
                    'COMPLETED',
                ])->default('SCHEDULED');

                $table->timestamps();
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('rental_schedules');
        Schema::dropIfExists('pickup_slots');
        Schema::dropIfExists('delivery_slots');
    }
};
