<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Masuk Admin - Trifhop</title>
    <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Plus+Jakarta+Sans:wght@600;700;800&family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200&display=swap" rel="stylesheet">
    <script>
        tailwind.config = { theme: { extend: { fontFamily: { sans: ['Inter', 'sans-serif'], display: ['Plus Jakarta Sans', 'sans-serif'] }, colors: { primary: { 50: '#eef2ff', 100: '#e0e7ff', 600: '#4f46e5', 700: '#4338ca', 800: '#3730a3' } } } } };
    </script>
    <style>
        body { font-family: Inter, sans-serif; background: #f8f9ff; }
        .bg-grid-pattern { background-size: 32px 32px; background-image: linear-gradient(to right, rgba(99,102,241,.05) 1px, transparent 1px), linear-gradient(to bottom, rgba(99,102,241,.05) 1px, transparent 1px); }
        .material-symbols-outlined { font-variation-settings: 'FILL' 0, 'wght' 500, 'GRAD' 0, 'opsz' 24; }
    </style>
</head>
<body class="min-h-screen bg-[#f8f9ff] text-slate-800 antialiased">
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
