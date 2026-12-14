<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="color-scheme" content="dark light">
    <title>Masuk Admin - Trifhop</title>
    <script>
        (function () {
            var key = 'trifhop-admin-theme';
            var theme = 'dark';
            try {
                var saved = localStorage.getItem(key);
                if (saved === 'light' || saved === 'dark') theme = saved;
            } catch (error) { /* storage can be unavailable */ }
            var root = document.documentElement;
            root.classList.remove('dark', 'light');
            root.classList.add(theme);
            root.setAttribute('data-theme', theme);
            root.style.colorScheme = theme;
            var meta = document.querySelector('meta[name="color-scheme"]');
            if (meta) meta.setAttribute('content', theme);
        })();
    </script>
    @vite('resources/css/app.css')
    <link rel="stylesheet" href="{{ asset('css/admin-obsidian.css') }}?v=4">
    <script src="{{ asset('js/admin-theme.js') }}" defer></script>
    <style>
        .material-symbols-outlined { font-variation-settings: 'FILL' 0, 'wght' 500, 'GRAD' 0, 'opsz' 24; }
    </style>
</head>
<body class="admin-body">
    <main class="login-page">
        <button type="button" class="login-theme-toggle" data-theme-toggle aria-label="Aktifkan mode terang" title="Aktifkan mode terang" aria-pressed="false">
            <span class="material-symbols-outlined" data-theme-icon aria-hidden="true">light_mode</span>
        </button>

        <section class="login-hero" aria-label="Tentang portal admin Trifhop">
            <a href="{{ route('admin.login') }}" class="login-brand">
                <span class="brand-mark" aria-hidden="true">T</span>
                <span>
                    <span class="login-brand-name d-block">TRIFHOP</span>
                    <span class="login-brand-sub d-block">ADMIN STUDIO</span>
                </span>
            </a>

            <div class="login-hero-body">
                <span class="login-pill"><span class="dot"></span> Portal operasional marketplace</span>
                <h1>Kelola katalog thrift, pesanan, dan lelang dalam <span>satu studio.</span></h1>
                <p class="login-hero-lede">Pantau performa penjualan, tinjau pengajuan produk dan lelang, serta pastikan setiap transaksi Trifhop berjalan rapi dari satu dasbor.</p>

                <div class="login-feature-grid">
                    @foreach([
                        ['icon' => 'inventory_2', 'title' => 'Katalog terpusat', 'text' => 'Produk, stok, kategori, dan harga dalam satu kendali.'],
                        ['icon' => 'verified_user', 'title' => 'Moderasi aman', 'text' => 'Tinjau produk dan lelang sebelum tayang.'],
                        ['icon' => 'shopping_bag', 'title' => 'Pesanan terpantau', 'text' => 'Ikuti transaksi dari pending hingga selesai.'],
                        ['icon' => 'analytics', 'title' => 'Wawasan penjualan', 'text' => 'Laporan siap pakai untuk keputusan bisnis.'],
                    ] as $feature)
                        <div class="login-feature">
                            <span class="login-feature-icon"><span class="material-symbols-outlined">{{ $feature['icon'] }}</span></span>
                            <div>
                                <h2>{{ $feature['title'] }}</h2>
                                <p>{{ $feature['text'] }}</p>
                            </div>
                        </div>
                    @endforeach
                </div>
            </div>

            <div class="login-hero-foot">
                <span>&copy; {{ date('Y') }} Trifhop Admin Studio</span>
                <span class="inline-flex items-center gap-1.5"><span class="material-symbols-outlined text-[14px] text-[#45dfa4]">security</span> Akses admin terlindungi</span>
            </div>
        </section>

        <section class="login-panel">
            <div class="login-card">
                <p class="login-eyebrow">Portal admin</p>
                <h2>Selamat datang kembali</h2>
                <p>Masuk untuk melanjutkan ke dasbor Trifhop.</p>

                @if ($errors->any())
                    <div class="login-error" role="alert">
                        <span class="material-symbols-outlined text-[17px]">error</span>
                        <span>{{ $errors->first() }}</span>
                    </div>
                @endif

                {{-- Diisi saat redirect balik dari halaman Midtrans. --}}
                @if (session('midtrans_return_url'))
                    <div class="login-error" role="status" style="background:rgba(59,130,246,.12);color:#93c5fd;border-color:rgba(59,130,246,.35);">
                        <span class="material-symbols-outlined text-[17px]">info</span>
                        <span>Masuk untuk melanjutkan ke halaman pembayaran.</span>
                    </div>
                @endif

                <form method="POST" action="{{ route('admin.login.post') }}" class="login-form">
                    @csrf
                    <div class="login-field">
                        <label for="email">Email admin</label>
                        <div class="login-input-wrap">
                            <span class="material-symbols-outlined">mail</span>
                            <input id="email" type="email" name="email" required value="{{ old('email') }}" placeholder="admin@trifhop.com" autocomplete="email" class="login-input">
                        </div>
                    </div>
                    <div class="login-field">
                        <label for="passwordInput">Kata sandi</label>
                        <div class="login-input-wrap">
                            <span class="material-symbols-outlined">lock</span>
                            <input id="passwordInput" type="password" name="password" required placeholder="Masukkan kata sandi" autocomplete="current-password" class="login-input" style="padding-right:45px">
                            <button type="button" onclick="togglePassword()" class="login-eye" id="togglePasswordButton" title="Tampilkan kata sandi" aria-label="Tampilkan kata sandi">
                                <span id="toggleIcon" class="material-symbols-outlined text-[17px]">visibility</span>
                            </button>
                        </div>
                    </div>
                    <div class="login-row">
                        <label class="login-remember"><input type="checkbox" name="remember" class="rounded border-slate-300"> Ingat saya</label>
                        <span class="login-secure">Akses terlindungi</span>
                    </div>
                    <button type="submit" class="login-submit"><span class="material-symbols-outlined text-[18px]">login</span> Masuk ke studio</button>
                </form>

                <div class="login-note"><span class="material-symbols-outlined">shield</span> Dilindungi autentikasi aman</div>
            </div>
        </section>
    </main>

    <script>
        function togglePassword() {
            const input = document.getElementById('passwordInput');
            const icon = document.getElementById('toggleIcon');
            input.type = input.type === 'password' ? 'text' : 'password';
            icon.textContent = input.type === 'password' ? 'visibility' : 'visibility_off';
            const toggle = document.getElementById('togglePasswordButton');
            const visible = input.type === 'text';
            toggle.setAttribute('aria-label', visible ? 'Sembunyikan kata sandi' : 'Tampilkan kata sandi');
            toggle.setAttribute('title', visible ? 'Sembunyikan kata sandi' : 'Tampilkan kata sandi');
        }

        document.addEventListener('invalid', (event) => {
            const field = event.target;
            if (!(field instanceof HTMLInputElement)) return;
            field.setCustomValidity(field.validity.valueMissing ? 'Kolom ini wajib diisi.' : 'Format isian belum sesuai.');
        }, true);

        document.addEventListener('input', (event) => {
            if (event.target instanceof HTMLInputElement) {
                event.target.setCustomValidity('');
            }
        }, true);
    </script>
</body>
</html>