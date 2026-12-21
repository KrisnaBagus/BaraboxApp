<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class RevalidateScheduleRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'delivery_date' => ['required', 'date', 'after_or_equal:today'],
            'delivery_slot_id' => ['required', 'integer', 'exists:delivery_slots,id'],
            'pickup_date' => ['required', 'date', 'after_or_equal:delivery_date'],
            'pickup_slot_id' => ['required', 'integer', 'exists:pickup_slots,id'],
        ];
    }
}
