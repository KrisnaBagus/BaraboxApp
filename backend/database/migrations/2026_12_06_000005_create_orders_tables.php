<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('orders')) {
            Schema::create('orders', function (Blueprint $table) {
                $table->id();
                $table->string('order_number', 40)->unique();
                $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
                $table->enum('booking_type', ['PACKAGE', 'CUSTOM'])->default('PACKAGE');
                $table->unsignedBigInteger('bbq_package_id')->nullable();
                $table->string('package_name_snapshot', 160);
                $table->date('rental_start_date');
                $table->unsignedInteger('rental_duration_days')->default(1);
                $table->text('delivery_address_snapshot');
                $table->text('pickup_address_snapshot');
                $table->unsignedBigInteger('total_amount');
                $table->enum('status', [
                    'PENDING_DP',
                    'DP_PAID',
                    'PREPARING',
                    'READY_FOR_DELIVERY',
                    'ON_DELIVERY',
                    'DRIVER_ARRIVED',
                    'AWAITING_FINAL_PAYMENT',
                    'FULLY_PAID',
                    'EQUIPMENT_DELIVERED',
                    'ACTIVE_RENTAL',
                    'PICKUP_SCHEDULED',
                    'ON_PICKUP',
                    'INSPECTION',
                    'COMPLETED',
                    'CANCELLED',
                ])->default('PENDING_DP')->index();
                $table->text('cancellation_reason')->nullable();
                $table->timestamp('cancelled_at')->nullable();
                $table->timestamps();

                $table->index(['user_id', 'status'], 'orders_user_status_idx');
            });
        }

        if (!Schema::hasTable('order_items')) {
            Schema::create('order_items', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_id')->constrained('orders')->cascadeOnDelete();
                $table->enum('item_type', ['PACKAGE', 'EQUIPMENT', 'FOOD', 'BEVERAGE']);
                $table->unsignedBigInteger('item_id');
                $table->string('item_name_snapshot', 160);
                $table->unsignedInteger('quantity');
                $table->unsignedBigInteger('unit_price_snapshot');
                $table->unsignedBigInteger('line_total');
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('order_status_history')) {
            Schema::create('order_status_history', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_id')->constrained('orders')->cascadeOnDelete();
                $table->string('status', 40);
                $table->text('note')->nullable();
                $table->unsignedBigInteger('updated_by_user_id')->nullable();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('order_reviews')) {
            Schema::create('order_reviews', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_id')->unique()->constrained('orders')->cascadeOnDelete();
                $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
                $table->unsignedTinyInteger('rating');
                $table->text('comment')->nullable();
                $table->timestamps();
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('order_reviews');
        Schema::dropIfExists('order_status_history');
        Schema::dropIfExists('order_items');
        Schema::dropIfExists('orders');
    }
};
