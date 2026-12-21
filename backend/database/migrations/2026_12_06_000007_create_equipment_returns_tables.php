<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('equipment_returns')) {
            Schema::create('equipment_returns', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_id')->unique()->constrained('orders')->cascadeOnDelete();
                $table->enum('pickup_status', [
                    'PICKUP_SCHEDULED',
                    'DRIVER_ASSIGNED',
                    'ON_PICKUP',
                    'PICKUP_DRIVER_ARRIVED',
                    'EQUIPMENT_COLLECTED',
                    'INSPECTION',
                    'COMPLETED',
                ])->default('PICKUP_SCHEDULED');
                $table->enum('inspection_status', [
                    'PENDING_COLLECTION',
                    'COLLECTED',
                    'IN_INSPECTION',
                    'COMPLETED',
                ])->default('PENDING_COLLECTION');
                $table->text('inspection_notes')->nullable();
                $table->timestamp('inspected_at')->nullable();
                $table->unsignedBigInteger('staff_user_id')->nullable();
                $table->string('staff_name', 120)->nullable();
                $table->boolean('inventory_restored')->default(false);
                $table->boolean('issues_handled')->default(false);
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('equipment_return_items')) {
            Schema::create('equipment_return_items', function (Blueprint $table) {
                $table->id();
                $table->foreignId('equipment_return_id')->constrained('equipment_returns')->cascadeOnDelete();
                $table->foreignId('equipment_item_id')->constrained('equipment_items')->cascadeOnDelete();
                $table->unsignedInteger('expected_quantity');
                $table->unsignedInteger('returned_usable_quantity')->default(0);
                $table->unsignedInteger('damaged_quantity')->default(0);
                $table->unsignedInteger('missing_quantity')->default(0);
                $table->enum('condition', ['GOOD', 'NEEDS_CLEANING', 'DAMAGED', 'MISSING'])->default('GOOD');
                $table->text('item_notes')->nullable();
                $table->timestamps();
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('equipment_return_items');
        Schema::dropIfExists('equipment_returns');
    }
};
