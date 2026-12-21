<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('equipment_items')) {
            Schema::create('equipment_items', function (Blueprint $table) {
                $table->id();
                $table->string('sku', 60)->unique();
                $table->string('name', 140);
                $table->string('category', 50)->index();
                $table->text('description')->nullable();
                $table->unsignedInteger('price_per_session');
                $table->string('unit_label', 30)->default('session');
                $table->unsignedInteger('total_stock')->default(0);
                $table->unsignedInteger('available_stock')->default(0);
                $table->string('image_url')->nullable();
                $table->boolean('is_active')->default(true)->index();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('bbq_packages')) {
            Schema::create('bbq_packages', function (Blueprint $table) {
                $table->id();
                $table->string('slug', 80)->unique();
                $table->string('name', 140);
                $table->text('description')->nullable();
                $table->unsignedInteger('capacity_people')->default(4);
                $table->string('seating_style', 40)->default('CHAIR');
                $table->unsignedInteger('price_per_day');
                $table->json('included_food_summary')->nullable();
                $table->string('image_url')->nullable();
                $table->boolean('is_active')->default(true)->index();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('package_equipment_items')) {
            Schema::create('package_equipment_items', function (Blueprint $table) {
                $table->id();
                $table->foreignId('bbq_package_id')->constrained('bbq_packages')->cascadeOnDelete();
                $table->foreignId('equipment_item_id')->constrained('equipment_items')->cascadeOnDelete();
                $table->unsignedInteger('required_quantity')->default(1);
                $table->timestamps();

                $table->unique(['bbq_package_id', 'equipment_item_id'], 'pkg_equipment_unique');
            });
        }

        if (!Schema::hasTable('custom_packages')) {
            Schema::create('custom_packages', function (Blueprint $table) {
                $table->id();
                $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
                $table->unsignedBigInteger('order_id')->nullable()->index();
                $table->unsignedInteger('rental_duration_days')->default(1);
                $table->unsignedInteger('equipment_subtotal')->default(0);
                $table->unsignedInteger('food_subtotal')->default(0);
                $table->unsignedInteger('total_amount')->default(0);
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('custom_package_items')) {
            Schema::create('custom_package_items', function (Blueprint $table) {
                $table->id();
                $table->foreignId('custom_package_id')->constrained('custom_packages')->cascadeOnDelete();
                $table->enum('item_type', ['EQUIPMENT', 'FOOD', 'BEVERAGE']);
                $table->unsignedBigInteger('item_id');
                $table->string('item_name_snapshot', 140);
                $table->unsignedInteger('unit_price_snapshot');
                $table->unsignedInteger('quantity');
                $table->unsignedInteger('line_subtotal');
                $table->timestamps();
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('custom_package_items');
        Schema::dropIfExists('custom_packages');
        Schema::dropIfExists('package_equipment_items');
        Schema::dropIfExists('bbq_packages');
        Schema::dropIfExists('equipment_items');
    }
};
