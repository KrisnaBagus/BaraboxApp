<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (!Schema::hasTable('order_payments')) {
            Schema::create('order_payments', function (Blueprint $table) {
                $table->id();
                $table->unsignedBigInteger('order_id')->unique();
                $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
                // Integer Indonesian Rupiah amounts computed strictly on backend
                $table->unsignedBigInteger('total_amount');
                $table->unsignedBigInteger('dp_amount');
                $table->unsignedBigInteger('remaining_amount');
                $table->unsignedBigInteger('paid_amount')->default(0);
                $table->enum('payment_status', [
                    'UNPAID',
                    'PENDING_DP',
                    'DP_PAID',
                    'AWAITING_REMAINING',
                    'FULLY_PAID',
                    'FAILED',
                    'EXPIRED',
                ])->default('UNPAID')->index();
                $table->timestamp('dp_paid_at')->nullable();
                $table->timestamp('remaining_paid_at')->nullable();
                $table->timestamp('handover_unlocked_at')->nullable();
                $table->timestamp('handover_confirmed_at')->nullable();
                $table->unsignedBigInteger('handover_confirmed_by_staff_id')->nullable();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('payment_transactions')) {
            Schema::create('payment_transactions', function (Blueprint $table) {
                $table->id();
                $table->foreignId('order_payment_id')->constrained('order_payments')->cascadeOnDelete();
                $table->enum('stage', ['DP', 'REMAINING']);
                $table->string('payment_reference', 80)->unique();
                $table->string('gateway_provider', 40)->default('MIDTRANS');
                $table->string('payment_method', 40);
                $table->unsignedBigInteger('amount');
                $table->enum('status', ['PENDING', 'PAID', 'FAILED', 'EXPIRED'])->default('PENDING')->index();
                $table->string('payment_url', 500)->nullable();
                $table->timestamp('expires_at')->nullable();
                $table->timestamp('paid_at')->nullable();
                $table->string('webhook_idempotency_key', 120)->nullable()->unique();
                $table->string('raw_gateway_status', 60)->nullable();
                $table->string('receipt_number', 60)->nullable()->unique();
                $table->timestamps();

                $table->index(['order_payment_id', 'stage', 'status'], 'payment_tx_order_stage_status_idx');
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('payment_transactions');
        Schema::dropIfExists('order_payments');
    }
};
