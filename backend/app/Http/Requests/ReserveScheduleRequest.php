<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class ReserveScheduleRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'order_id' => ['required', 'integer'],
            'rental_duration_days' => ['required', 'integer', 'min:1', 'max:7'],
            'delivery_date' => ['required', 'date', 'after_or_equal:today'],
            'delivery_slot_id' => ['required', 'integer', 'exists:delivery_slots,id'],
            'pickup_date' => ['required', 'date', 'after_or_equal:delivery_date'],
            'pickup_slot_id' => ['required', 'integer', 'exists:pickup_slots,id'],
            'delivery_notes' => ['nullable', 'string', 'max:500'],
            'pickup_address' => ['nullable', 'string', 'max:500'],
            'pickup_instructions' => ['nullable', 'string', 'max:500'],
        ];
    }
}
