<?php

namespace App\Rules;

use Closure;
use Illuminate\Contracts\Validation\ValidationRule;

/**
 * Nama orang: huruf Unicode, spasi, tanda hubung, dan apostrof saja.
 * Angka, emoji, dan simbol acak ditolak agar data pelanggan rapi.
 */
class PersonName implements ValidationRule
{
    public function validate(string $attribute, mixed $value, Closure $fail): void
    {
        if (!is_string($value) || trim($value) === '') {
            $fail('Nama wajib diisi.');
            return;
        }

        if (!preg_match("/^[\p{L}]+(?:[ '\\-][\p{L}]+)*$/u", trim($value))) {
            $fail('Nama hanya boleh berisi huruf, spasi, tanda hubung, dan apostrof.');
        }
    }
}
