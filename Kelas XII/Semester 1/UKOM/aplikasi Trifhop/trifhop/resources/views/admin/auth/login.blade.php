<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Masuk Admin - Trifhop</title>
    <script>
        (() => {
            const key = 'trifhop-admin-theme';
            let saved = null;
            try { saved = localStorage.getItem(key); } catch (error) {}
            const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
            const dark = saved === 'dark' || (saved !== 'light' && prefersDark);
            document.documentElement.classList.toggle('dark', dark);
            document.documentElement.style.colorScheme = dark ? 'dark' : 'light';
        })();
    </script>
    @vite('resources/css/app.css')
    <style>
        body { font-family: Inter, sans-serif; background: #f8f9ff; }
        .bg-grid-pattern { background-size: 32px 32px; background-image: linear-gradient(to right, rgba(99,102,241,.05) 1px, transparent 1px), linear-gradient(to bottom, rgba(99,102,241,.05) 1px, transparent 1px); }
        .material-symbols-outlined { font-variation-settings: 'FILL' 0, 'wght' 500, 'GRAD' 0, 'opsz' 24; }

        html.dark { color-scheme: dark; }
        html.dark body { background: #070b14; color: #cbd5e1; }
        html.dark .bg-grid-pattern { background-image: linear-gradient(to right, rgba(129,140,248,.08) 1px, transparent 1px), linear-gradient(to bottom, rgba(129,140,248,.08) 1px, transparent 1px); }
        html.dark .bg-white { background-color: #0f172a !important; }
        html.dark .bg-slate-50 { background-color: #111827 !important; }
        html.dark :is(.bg-indigo-50, .bg-emerald-50) { background-color: rgba(99,102,241,.16) !important; }
        html.dark .bg-emerald-50 { background-color: rgba(16,185,129,.14) !important; }
        html.dark .bg-rose-50 { background-color: rgba(244,63,94,.14) !important; }
        html.dark .text-slate-900 { color: #f8fafc !important; }
        html.dark .text-slate-800 { color: #f1f5f9 !important; }
        html.dark .text-slate-700 { color: #e2e8f0 !important; }
        html.dark .text-slate-600 { color: #cbd5e1 !important; }
        html.dark :is(.text-slate-500, .text-slate-400) { color: #94a3b8 !important; }
        html.dark .text-indigo-700 { color: #a5b4fc !important; }
        html.dark .text-emerald-800 { color: #6ee7b7 !important; }
        html.dark .text-emerald-600 { color: #34d399 !important; }
        html.dark .text-rose-800 { color: #fda4af !important; }
        html.dark :is(.border-slate-200\/80, .border-slate-200\/70, .border-slate-300, .border-indigo-100\/80, .border-indigo-200\/60) { border-color: #334155 !important; }
        html.dark :is(.border-emerald-200\/60, .border-rose-200) { border-color: rgba(148,163,184,.3) !important; }
        html.dark input { background-color: #0b1220 !important; border-color: #334155 !important; color: #f1f5f9 !important; }
        html.dark input::placeholder { color: #64748b !important; }
        html.dark input:focus { background-color: #0f172a !important; border-color: #818cf8 !important; }
        html.dark input[type="checkbox"] { accent-color: #818cf8; }
        html.dark :is([class*="hover:bg-slate-50"]):hover { background-color: #1e293b !important; }
    </style>
</head>
<body class="min-h-screen bg-[#f8f9ff] text-slate-800 antialiased dark:bg-slate-950 dark:text-slate-200">
    <button id="login-theme-toggle" type="button" aria-label="Aktifkan tema gelap" aria-pressed="false" title="Aktifkan tema gelap"
            class="fixed right-4 top-4 z-50 flex h-11 w-11 items-center justify-center rounded-xl border border-slate-200/80 bg-white/95 text-slate-500 shadow-sm transition hover:bg-slate-50 hover:text-slate-800 dark:border-slate-700 dark:bg-slate-900/95 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white">
        <span id="login-theme-icon" class="material-symbols-outlined text-lg" aria-hidden="true">dark_mode</span>
    </button>
    <main class="flex min-h-screen flex-col lg:flex-row">
        <section class="bg-grid-pattern flex w-full flex-col justify-between border-b border-indigo-100/80 p-8 sm:p-12 lg:w-1/2 lg:border-b-0 lg:border-r lg:p-16">
            <div>
                <div class="mb-12 flex items-center gap-3.5">
                    <div class="flex h-12 w-12 items-center justify-center rounded-xl bg-indigo-700 text-2xl font-extrabold text-white shadow-lg shadow-indigo-500/20">T</div>
                    <div>
                        <div class="flex items-center gap-2"><span class="font-display text-2xl font-bold tracking-tight text-slate-900">Trifhop</span><span class="rounded-full border border-indigo-200/60 bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">Admin</span></div>
                        <p class="text-xs font-medium tracking-wide text-slate-500">Portal operasional marketplace thrift</p>
                    </div>
                </div>
                <div class="max-w-xl">
                    <div class="mb-6 inline-flex items-center gap-2 rounded-full border border-emerald-200/60 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-800"><span class="h-2 w-2 animate-pulse rounded-full bg-emerald-500"></span>Operasional marketplace terlindungi</div>
                    <h1 class="font-display mb-5 text-3xl font-extrabold leading-tight tracking-tight text-slate-900 sm:text-4xl">Kelola katalog thrift, pesanan, dan konsinyasi dalam satu portal.</h1>
                    <p class="mb-10 text-sm leading-relaxed text-slate-600 sm:text-base">Pantau performa penjualan, tinjau pengajuan produk, dan pastikan setiap transaksi Trifhop berjalan dengan rapi.</p>
                </div>
                <div class="grid max-w-xl grid-cols-1 gap-4 sm:grid-cols-2">
                    @foreach([
                        ['icon' => 'inventory_2', 'title' => 'Katalog terpusat', 'text' => 'Kelola produk, stok, kategori, dan harga.'],
                        ['icon' => 'verified_user', 'title' => 'Moderasi aman', 'text' => 'Tinjau produk konsinyasi sebelum tayang.'],
                        ['icon' => 'shopping_bag', 'title' => 'Pesanan real-time', 'text' => 'Pantau transaksi dari pending hingga selesai.'],
                        ['icon' => 'analytics', 'title' => 'Wawasan penjualan', 'text' => 'Gunakan laporan untuk keputusan bisnis.'],
                    ] as $feature)
                        <div class="flex items-start gap-3.5 rounded-xl border border-slate-200/80 bg-white p-4 shadow-sm">
                            <div class="rounded-lg bg-indigo-50 p-2 text-indigo-700"><span class="material-symbols-outlined text-xl">{{ $feature['icon'] }}</span></div>
                            <div><h4 class="text-sm font-bold text-slate-900">{{ $feature['title'] }}</h4><p class="mt-0.5 text-xs text-slate-500">{{ $feature['text'] }}</p></div>
                        </div>
                    @endforeach
                </div>
            </div>
            <div class="mt-12 flex flex-wrap items-center justify-between gap-4 border-t border-slate-200/70 pt-6 text-xs font-medium text-slate-500"><span>&copy; {{ date('Y') }} Trifhop</span><span class="flex items-center gap-1"><span class="material-symbols-outlined text-sm">security</span> Akses admin aman</span></div>
        </section>

        <section class="flex w-full items-center justify-center bg-white p-8 sm:p-12 lg:w-1/2 lg:p-16">
            <div class="w-full max-w-md">
                <div class="mb-8"><p class="mb-2 text-xs font-bold uppercase tracking-[0.16em] text-indigo-700">Portal admin</p><h2 class="font-display text-3xl font-bold tracking-tight text-slate-900">Selamat datang kembali</h2><p class="mt-2 text-sm text-slate-500">Masuk untuk melanjutkan ke dasbor Trifhop.</p></div>
                @if ($errors->any())
                    <div class="mb-6 flex items-center gap-3 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-800"><span class="material-symbols-outlined text-lg">error</span><span>{{ $errors->first() }}</span></div>
                @endif
                <form method="POST" action="{{ route('admin.login.post') }}" class="space-y-5">
                    @csrf
                    <div><label for="email" class="mb-2 block text-sm font-semibold text-slate-700">Email admin</label><div class="relative"><span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">mail</span><input id="email" type="email" name="email" required value="{{ old('email') }}" placeholder="admin@trifhop.com" autocomplete="email" class="h-12 w-full rounded-xl border border-slate-200 bg-slate-50 pl-10 pr-4 text-sm focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10"></div></div>
                    <div><label for="passwordInput" class="mb-2 block text-sm font-semibold text-slate-700">Kata Sandi</label><div class="relative"><span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-slate-400">lock</span><input id="passwordInput" type="password" name="password" required placeholder="Masukkan kata sandi" autocomplete="current-password" class="h-12 w-full rounded-xl border border-slate-200 bg-slate-50 pl-10 pr-12 text-sm focus:border-indigo-600 focus:bg-white focus:ring-4 focus:ring-indigo-600/10"><button type="button" onclick="togglePassword()" class="absolute right-1 top-1/2 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-lg text-slate-400 hover:bg-slate-50 hover:text-slate-700" id="togglePasswordButton" title="Tampilkan kata sandi" aria-label="Tampilkan kata sandi"><span id="toggleIcon" class="material-symbols-outlined text-lg">visibility</span></button></div></div>
                    <div class="flex items-center justify-between"><label class="flex min-h-11 items-center gap-2 text-sm text-slate-600"><input type="checkbox" name="remember" class="rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"> Ingat saya</label><span class="text-xs text-slate-400">Akses terlindungi</span></div>
                    <button type="submit" class="flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-indigo-700 text-sm font-bold text-white shadow-lg shadow-indigo-600/20 transition hover:bg-indigo-800"><span class="material-symbols-outlined text-lg">login</span> Masuk</button>
                </form>
                <div class="mt-8 flex items-center justify-center gap-2 text-xs text-slate-400"><span class="material-symbols-outlined text-sm text-emerald-600">shield</span> Dilindungi autentikasi aman</div>
            </div>
        </section>
    </main>
    <script>
        (() => {
            const key = 'trifhop-admin-theme';
            const root = document.documentElement;
            const toggle = document.getElementById('login-theme-toggle');
            const icon = document.getElementById('login-theme-icon');

            function sync() {
                const dark = root.classList.contains('dark');
                toggle.setAttribute('aria-pressed', String(dark));
                toggle.setAttribute('aria-label', dark ? 'Aktifkan tema terang' : 'Aktifkan tema gelap');
                toggle.setAttribute('title', dark ? 'Aktifkan tema terang' : 'Aktifkan tema gelap');
                icon.textContent = dark ? 'light_mode' : 'dark_mode';
            }

            toggle.addEventListener('click', () => {
                const dark = !root.classList.contains('dark');
                root.classList.toggle('dark', dark);
                root.style.colorScheme = dark ? 'dark' : 'light';
                try { localStorage.setItem(key, dark ? 'dark' : 'light'); } catch (error) {}
                sync();
            });
            sync();
        })();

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
