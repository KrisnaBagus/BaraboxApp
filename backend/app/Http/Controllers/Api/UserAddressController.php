<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Requests\UpsertUserAddressRequest;
use App\Models\UserAddress;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class UserAddressController extends Controller
{
    public function index(Request $request): JsonResponse
    {
        $addresses = UserAddress::query()
            ->where('user_id', $request->user()->id)
            ->orderByDesc('is_default')
            ->orderByDesc('updated_at')
            ->get();

        return response()->json(['data' => $addresses]);
    }

    public function store(UpsertUserAddressRequest $request): JsonResponse
    {
        $user = $request->user();
        $data = $request->validated();

        $address = DB::transaction(function () use ($user, $data) {
            $hasExisting = UserAddress::query()->where('user_id', $user->id)->exists();
            $makeDefault = (bool) ($data['is_default'] ?? false) || !$hasExisting;

            if ($makeDefault) {
                UserAddress::query()
                    ->where('user_id', $user->id)
                    ->update(['is_default' => false]);
            }

            return UserAddress::create(array_merge($data, [
                'user_id' => $user->id,
                'is_default' => $makeDefault,
            ]));
        });

        return response()->json([
            'message' => 'Address created.',
            'data' => $address,
        ], 201);
    }

    public function update(UpsertUserAddressRequest $request, UserAddress $address): JsonResponse
    {
        $this->authorize('update', $address);
        $data = $request->validated();

        $updated = DB::transaction(function () use ($address, $data) {
            if (!empty($data['is_default'])) {
                UserAddress::query()
                    ->where('user_id', $address->user_id)
                    ->where('id', '!=', $address->id)
                    ->update(['is_default' => false]);
            }
            $address->update($data);
            return $address->fresh();
        });

        return response()->json([
            'message' => 'Address updated.',
            'data' => $updated,
        ]);
    }

    public function setDefault(Request $request, UserAddress $address): JsonResponse
    {
        $this->authorize('update', $address);

        DB::transaction(function () use ($address) {
            UserAddress::query()
                ->where('user_id', $address->user_id)
                ->update(['is_default' => false]);

            $address->update(['is_default' => true]);
        });

        return response()->json([
            'message' => 'Default address updated.',
            'data' => $address->fresh(),
        ]);
    }

    public function destroy(Request $request, UserAddress $address): JsonResponse
    {
        $this->authorize('delete', $address);

        DB::transaction(function () use ($address) {
            $wasDefault = $address->is_default;
            $userId = $address->user_id;
            $address->delete();

            if ($wasDefault) {
                $replacement = UserAddress::query()
                    ->where('user_id', $userId)
                    ->orderByDesc('updated_at')
                    ->first();
                if ($replacement) {
                    $replacement->update(['is_default' => true]);
                }
            }
        });

        return response()->json(['message' => 'Address deleted.']);
    }
}
