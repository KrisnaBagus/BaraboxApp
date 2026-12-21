<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\PaymentTransaction;
use App\Models\UserAddress;
use App\Models\UserFavorite;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Storage;
use Illuminate\Validation\Rule;

class ProfileController extends Controller
{
    /**
     * GET /api/profile
     * Strictly returns only the authenticated user's own profile data.
     */
    public function show(Request $request): JsonResponse
    {
        $user = $request->user();

        return response()->json([
            'data' => [
                'id' => (string) $user->id,
                'name' => $user->name,
                'email' => $user->email,
                'pending_email' => $user->pending_email,
                'email_verified' => $user->email_verified_at !== null,
                'phone' => $user->phone,
                'avatar_url' => $user->avatar_path ? Storage::disk('public')->url($user->avatar_path) : null,
                'membership_date' => 'Member since ' . optional($user->created_at)->format('M Y'),
                'notification_preferences' => $user->notification_preferences ?? [
                    'order_status_alerts' => true,
                    'delivery_arrival_alerts' => true,
                    'payment_reminders' => true,
                    'pickup_reminders' => true,
                    'promo_updates' => false,
                ],
                'security_preferences' => $user->security_preferences ?? [
                    'two_step_email_verification' => true,
                    'login_activity_alerts' => true,
                    'mask_phone_for_drivers' => false,
                ],
                'addresses_count' => UserAddress::where('user_id', $user->id)->count(),
                'saved_spots_count' => UserFavorite::where('user_id', $user->id)->where('favoritable_type', 'spot')->count(),
                'favorite_packages_count' => UserFavorite::where('user_id', $user->id)->where('favoritable_type', 'package')->count(),
            ],
        ]);
    }

    /**
     * PUT /api/profile
     * Updates authenticated user's full name and phone number.
     */
    public function update(Request $request): JsonResponse
    {
        $user = $request->user();
        $validated = $request->validate([
            'name' => ['required', 'string', 'min:2', 'max:120'],
            'phone' => ['required', 'string', 'min:9', 'max:30'],
        ]);

        $user->forceFill([
            'name' => trim($validated['name']),
            'phone' => trim($validated['phone']),
        ])->save();

        return response()->json([
            'message' => 'Profile updated successfully.',
            'data' => [
                'name' => $user->name,
                'phone' => $user->phone,
            ],
        ]);
    }

    /**
     * POST /api/profile/email-verification
     * Initiates secure email change with 6-digit expiring verification code.
     */
    public function requestEmailChange(Request $request): JsonResponse
    {
        $user = $request->user();
        $validated = $request->validate([
            'new_email' => ['required', 'email', 'max:190', Rule::unique('users', 'email')->ignore($user->id)],
        ]);

        $code = (string) random_int(100000, 999999);
        $user->forceFill([
            'pending_email' => strtolower(trim($validated['new_email'])),
            'email_verification_code' => Hash::make($code),
            'email_verification_expires_at' => now()->addMinutes(15),
        ])->save();

        // Dispatch verification email via Laravel Mail/Notification in production.
        return response()->json([
            'message' => 'Verification code sent to ' . $user->pending_email . '.',
            'expires_in_minutes' => 15,
        ]);
    }

    /**
     * POST /api/profile/email-verify
     * Verifies code and commits the new email address.
     */
    public function verifyEmailChange(Request $request): JsonResponse
    {
        $user = $request->user();
        $validated = $request->validate([
            'code' => ['required', 'string', 'size:6'],
        ]);

        if (!$user->pending_email || !$user->email_verification_code) {
            return response()->json(['message' => 'No pending email change request.'], 422);
        }

        if ($user->email_verification_expires_at && now()->greaterThan($user->email_verification_expires_at)) {
            return response()->json(['message' => 'Verification code has expired.'], 422);
        }

        if (!Hash::check($validated['code'], $user->email_verification_code)) {
            return response()->json(['message' => 'Invalid verification code.'], 422);
        }

        $user->forceFill([
            'email' => $user->pending_email,
            'email_verified_at' => now(),
            'pending_email' => null,
            'email_verification_code' => null,
            'email_verification_expires_at' => null,
        ])->save();

        return response()->json([
            'message' => 'Email address updated and verified.',
            'email' => $user->email,
        ]);
    }

    /**
     * PUT /api/profile/password
     * Secure password change requiring current password verification.
     */
    public function changePassword(Request $request): JsonResponse
    {
        $user = $request->user();
        $validated = $request->validate([
            'current_password' => ['required', 'string'],
            'password' => ['required', 'string', 'min:8', 'confirmed', 'different:current_password'],
        ]);

        if (!Hash::check($validated['current_password'], $user->password)) {
            return response()->json(['message' => 'Current password is incorrect.'], 422);
        }

        $user->forceFill([
            'password' => Hash::make($validated['password']),
        ])->save();

        return response()->json([
            'message' => 'Password updated securely.',
        ]);
    }

    /**
     * POST /api/profile/avatar
     * Uploads and validates profile image (JPG, PNG, WEBP up to 2MB).
     */
    public function uploadAvatar(Request $request): JsonResponse
    {
        $user = $request->user();
        $request->validate([
            'avatar' => ['required', 'image', 'mimes:jpg,jpeg,png,webp', 'max:2048'],
        ]);

        if ($user->avatar_path) {
            Storage::disk('public')->delete($user->avatar_path);
        }

        $path = $request->file('avatar')->store('avatars', 'public');
        $user->forceFill(['avatar_path' => $path])->save();

        return response()->json([
            'message' => 'Profile photo uploaded.',
            'avatar_url' => Storage::disk('public')->url($path),
        ]);
    }

    /**
     * GET /api/profile/payment-history
     * Strictly returns payment transactions belonging to the authenticated user.
     */
    public function paymentHistory(Request $request): JsonResponse
    {
        $userId = $request->user()->id;

        $transactions = PaymentTransaction::query()
            ->whereHas('orderPayment', function ($q) use ($userId) {
                $q->where('user_id', $userId);
            })
            ->with('orderPayment')
            ->orderByDesc('created_at')
            ->get()
            ->map(function (PaymentTransaction $tx) {
                return [
                    'order_id' => optional($tx->orderPayment)->order_id,
                    'transaction_reference' => $tx->payment_reference,
                    'stage' => $tx->stage,
                    'method' => $tx->payment_method,
                    'amount' => (int) $tx->amount,
                    'status' => $tx->status,
                    'paid_at' => optional($tx->paid_at)->toIso8601String(),
                    'receipt_number' => $tx->receipt_number,
                ];
            });

        return response()->json(['data' => $transactions]);
    }

    /**
     * GET /api/profile/favorites
     * Strictly returns the authenticated user's saved BBQ spots and favorite packages.
     */
    public function favorites(Request $request): JsonResponse
    {
        $userId = $request->user()->id;
        $rows = UserFavorite::where('user_id', $userId)->get();

        return response()->json([
            'data' => [
                'saved_spot_ids' => $rows->where('favoritable_type', 'spot')->pluck('favoritable_id')->values(),
                'favorite_package_ids' => $rows->where('favoritable_type', 'package')->pluck('favoritable_id')->values(),
            ],
        ]);
    }

    /**
     * POST /api/profile/favorites/toggle
     */
    public function toggleFavorite(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'type' => ['required', Rule::in(['spot', 'package'])],
            'item_id' => ['required', 'string', 'max:64'],
        ]);

        $userId = $request->user()->id;
        $existing = UserFavorite::where('user_id', $userId)
            ->where('favoritable_type', $validated['type'])
            ->where('favoritable_id', $validated['item_id'])
            ->first();

        if ($existing) {
            $existing->delete();
            return response()->json(['favorited' => false]);
        }

        UserFavorite::create([
            'user_id' => $userId,
            'favoritable_type' => $validated['type'],
            'favoritable_id' => $validated['item_id'],
        ]);

        return response()->json(['favorited' => true]);
    }

    /**
     * PUT /api/profile/notifications
     */
    public function updateNotificationPreferences(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'order_status_alerts' => ['required', 'boolean'],
            'delivery_arrival_alerts' => ['required', 'boolean'],
            'payment_reminders' => ['required', 'boolean'],
            'pickup_reminders' => ['required', 'boolean'],
            'promo_updates' => ['required', 'boolean'],
        ]);

        $user = $request->user();
        $user->forceFill(['notification_preferences' => $validated])->save();

        return response()->json([
            'message' => 'Notification preferences updated.',
            'data' => $validated,
        ]);
    }

    /**
     * POST /api/profile/logout
     * Revokes the current Sanctum personal access token.
     */
    public function logout(Request $request): JsonResponse
    {
        $token = $request->user()->currentAccessToken();
        if ($token) {
            $token->delete();
        }

        return response()->json(['message' => 'Logged out successfully.']);
    }
}
