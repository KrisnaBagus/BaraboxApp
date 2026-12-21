<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (Schema::hasTable('users')) {
            Schema::table('users', function (Blueprint $table) {
                if (!Schema::hasColumn('users', 'phone')) {
                    $table->string('phone', 30)->nullable()->after('email');
                }
                if (!Schema::hasColumn('users', 'avatar_path')) {
                    $table->string('avatar_path')->nullable()->after('phone');
                }
                if (!Schema::hasColumn('users', 'pending_email')) {
                    $table->string('pending_email')->nullable()->after('avatar_path');
                }
                if (!Schema::hasColumn('users', 'email_verification_code')) {
                    $table->string('email_verification_code')->nullable()->after('pending_email');
                }
                if (!Schema::hasColumn('users', 'email_verification_expires_at')) {
                    $table->timestamp('email_verification_expires_at')->nullable()->after('email_verification_code');
                }
                if (!Schema::hasColumn('users', 'notification_preferences')) {
                    $table->json('notification_preferences')->nullable()->after('email_verification_expires_at');
                }
                if (!Schema::hasColumn('users', 'security_preferences')) {
                    $table->json('security_preferences')->nullable()->after('notification_preferences');
                }
            });
        }

        Schema::create('user_favorites', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->enum('favoritable_type', ['spot', 'package']);
            $table->string('favoritable_id', 64);
            $table->timestamps();

            $table->unique(['user_id', 'favoritable_type', 'favoritable_id'], 'user_favorites_unique_item');
            $table->index(['user_id', 'favoritable_type']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('user_favorites');

        if (Schema::hasTable('users')) {
            Schema::table('users', function (Blueprint $table) {
                $columns = [
                    'phone',
                    'avatar_path',
                    'pending_email',
                    'email_verification_code',
                    'email_verification_expires_at',
                    'notification_preferences',
                    'security_preferences',
                ];
                foreach ($columns as $col) {
                    if (Schema::hasColumn('users', $col)) {
                        $table->dropColumn($col);
                    }
                }
            });
        }
    }
};
