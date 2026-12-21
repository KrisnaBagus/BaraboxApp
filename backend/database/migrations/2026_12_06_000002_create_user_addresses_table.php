<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('user_addresses')) {
            Schema::create('user_addresses', function (Blueprint $table) {
                $table->id();
                $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
                $table->enum('label', ['Home', 'Kos', 'Office', 'Other'])->default('Home');
                $table->string('recipient_name', 120);
                $table->string('recipient_phone', 24);
                $table->string('province', 80);
                $table->string('city', 80);
                $table->string('district', 80);
                $table->string('subdistrict', 80)->nullable();
                $table->string('postal_code', 10);
                $table->text('street_address');
                $table->text('location_details')->nullable();
                $table->text('delivery_instructions')->nullable();
                $table->decimal('latitude', 10, 7)->nullable();
                $table->decimal('longitude', 10, 7)->nullable();
                $table->boolean('is_default')->default(false)->index();
                $table->timestamps();

                $table->index(['user_id', 'is_default'], 'user_addresses_user_default_idx');
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('user_addresses');
    }
};
