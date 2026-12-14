<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Services\CaptchaService;
use Illuminate\Http\Request;

class CaptchaController extends Controller
{
    public function show(Request $request, CaptchaService $captchaService)
    {
        return response()->json([
            'success' => true,
            'message' => 'Captcha baru berhasil dibuat.',
            'data' => $captchaService->create($request),
        ], 201);
    }
}
