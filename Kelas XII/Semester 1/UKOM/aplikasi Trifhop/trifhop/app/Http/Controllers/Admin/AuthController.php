<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\Hash;

class AuthController extends Controller
{
    public function showLoginForm(Request $request)
    {
        if (Auth::check() && Auth::user()->isAdmin()) {
            return redirect()->route('admin.dashboard');
        }

        // Halaman tujuan dari redirect Midtrans (success/failure) dipakai
        // setelah login supaya admin tetap mendarat di halaman yang benar,
        // termasuk ketika URL-nya berupa domain ngrok.
        $intended = (string) $request->session()->get('url.intended', '');

        if ($intended !== '' && $this->isMidtransReturn($intended)) {
            $request->session()->flash('midtrans_return_url', $intended);
        }

        return view('admin.auth.login');
    }

    public function login(Request $request)
    {
        $credentials = $request->validate([
            'email' => 'required|email',
            'password' => 'required',
        ]);

        if (Auth::attempt($credentials)) {
            $user = Auth::user();
            
            if ($user->isAdmin()) {
                $request->session()->regenerate();

                // Kembali ke halaman Midtrans jika sebelumnya diarahkan ke sana.
                $returnUrl = $request->session()->pull('midtrans_return_url');

                if (is_string($returnUrl) && $this->isMidtransReturn($returnUrl)) {
                    return redirect()->away($returnUrl);
                }

                return redirect()->intended(route('admin.dashboard'));
            }
            
            Auth::logout();
            return back()->withErrors([
                'email' => 'Akun ini tidak memiliki akses admin.',
            ]);
        }

        return back()->withErrors([
            'email' => 'Email atau kata sandi yang dimasukkan tidak sesuai.',
        ])->withInput($request->except('password'));
    }

    /**
     * Hanya izinkan URL return yang memang dihasilkan sistem Midtrans/Trifhop
     * (mencegah open redirect ke domain lain lewat query success/failure).
     */
    protected function isMidtransReturn(string $url): bool
    {
        $host = parse_url($url, PHP_URL_HOST);

        if (! is_string($host) || $host === '') {
            return false;
        }

        $allowed = array_filter(array_unique(array_merge(
            [(string) parse_url((string) config('app.url'), PHP_URL_HOST)],
            [(string) parse_url((string) config('services.tunnel.url'), PHP_URL_HOST)],
            ['checkout.trifhop'],
        )));

        if (in_array($host, $allowed, true)) {
            return true;
        }

        // Domain ngrok berubah setiap restart; tetap terima pola resmi ngrok.
        return (bool) preg_match('/^(?:[a-z0-9-]+\.)?ngrok(-free)?\.(app|dev|io)$/i', $host);
    }

    public function logout(Request $request)
    {
        Auth::logout();
        $request->session()->invalidate();
        $request->session()->regenerateToken();
        return redirect()->route('admin.login');
    }
}
