<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class UpsertUserAddressRequest extends FormRequest
{
    public function authorize(): bool
    {
        return $this->user() !== null;
    }

    public function rules(): array
    {
        return [
            'label' => ['required', 'in:Home,Kos,Office,Other'],
            'recipient_name' => ['required', 'string', 'min:2', 'max:120'],
            'recipient_phone' => ['required', 'string', 'regex:/^[0-9+\-\s]{9,20}$/'],
            'province' => ['required', 'string', 'max:80'],
            'city' => ['required', 'string', 'max:80'],
            'district' => ['required', 'string', 'max:80'],
            'subdistrict' => ['nullable', 'string', 'max:80'],
            'postal_code' => ['required', 'digits:5'],
            'street_address' => ['required', 'string', 'min:5', 'max:500'],
            'location_details' => ['nullable', 'string', 'max:300'],
            'delivery_instructions' => ['nullable', 'string', 'max:300'],
            'latitude' => ['nullable', 'numeric', 'between:-90,90', 'required_with:longitude'],
            'longitude' => ['nullable', 'numeric', 'between:-180,180', 'required_with:latitude'],
            'is_default' => ['sometimes', 'boolean'],
        ];
    }
}
