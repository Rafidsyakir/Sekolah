<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>@yield('title', 'Admin Trifhop')</title>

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
    @vite(['resources/css/app.css', 'resources/js/app.js'])
    <style>
        body { font-family: Inter, sans-serif; }
        .material-symbols-outlined {
            font-variation-settings: 'FILL' 0, 'wght' 500, 'GRAD' 0, 'opsz' 24;
        }
        [x-cloak] { display: none !important; }

        /* Shared high-contrast legacy compatibility for all admin views */
        main h1, main h2, main h3 { color: #0f172a; }
        main .bg-surface-dark { background: #ffffff !important; }
        main table thead, main table tfoot { background: #f1f5f9 !important; }
        main table th { color: #334155 !important; }
        main table tbody tr { background: #ffffff; }
        main table tbody tr:hover { background: #f8fafc; }
        main table td { color: #475569; }
        main [class~="text-slate-100"],
        main [class~="text-slate-200"],
        main [class~="text-slate-300"],
        main [class~="text-gray-300"] { color: #334155 !important; }
        main [class~="text-slate-400"] { color: #64748b !important; }
        main [class~="text-slate-500"] { color: #64748b !important; }
        main [class*="bg-slate-900/"],
        main [class*="bg-slate-800/"],
        main [class*="bg-gray-800"],
        main [class*="bg-gray-900"] { background-color: #ffffff !important; }
        main th[class*="text-white"],
        main td[class*="text-white"],
        main p[class*="text-white"],
        main dd[class*="text-white"],
        main h4[class*="text-white"],
        main h5[class*="text-white"],
        main h6[class*="text-white"] {
            color: #0f172a !important;
        }
        main span[class*="text-slate-100"],
        main span[class*="text-slate-200"],
        main span[class*="text-slate-300"],
        main span[class*="text-gray-300"],
        main p[class*="text-slate-100"],
        main p[class*="text-slate-200"],
        main p[class*="text-slate-300"],
        main p[class*="text-gray-300"] {
            color: #334155 !important;
        }
        main input, main textarea, main select {
            background: #ffffff !important;
            color: #0f172a !important;
            border-color: #cbd5e1 !important;
        }
        main input::placeholder, main textarea::placeholder { color: #94a3b8 !important; }

        /* Dark theme surface and color mapping for legacy utility classes */
        html.dark { color-scheme: dark; }
        html.dark body { background-color: #070b14; color: #cbd5e1; }
        html.dark #admin-content { scrollbar-color: #334155 #0b1120; }
        html.dark main :is([class~="bg-white"], [class~="bg-white/95"]) { background-color: #0f172a !important; }
        html.dark main :is([class~="bg-slate-50"], [class*="bg-slate-50/"]:not([class*="hover:bg-slate-50"])) { background-color: #111827 !important; }
        html.dark main [class~="bg-slate-100"] { background-color: #1e293b !important; }
        html.dark main [class~="bg-slate-200"] { background-color: #334155 !important; }
        html.dark main [class~="bg-slate-900"] { background-color: #4f46e5 !important; }
        html.dark main [class~="bg-slate-800"] { background-color: #4338ca !important; }
        html.dark main [class~="bg-slate-950"] { background-color: #020617 !important; }
        html.dark main [class~="bg-slate-900/30"] { background-color: rgba(2, 6, 23, .72) !important; }
        html.dark main :is([class~="bg-indigo-50"], [class*="bg-indigo-50/"]:not([class*="hover:bg-indigo-50"])) { background-color: rgba(99, 102, 241, .16) !important; }
        html.dark main [class~="bg-indigo-100"] { background-color: rgba(99, 102, 241, .24) !important; }
        html.dark main [class~="bg-indigo-700"] { background-color: #4f46e5 !important; }
        html.dark main [class~="bg-indigo-800"] { background-color: #4338ca !important; }
        html.dark main :is([class~="bg-rose-50"], [class*="bg-rose-50/"]:not([class*="hover:bg-rose-50"])) { background-color: rgba(244, 63, 94, .14) !important; }
        html.dark main [class~="bg-rose-100"] { background-color: rgba(244, 63, 94, .24) !important; }
        html.dark main [class~="bg-rose-600"] { background-color: #e11d48 !important; }
        html.dark main [class~="bg-rose-700"] { background-color: #be123c !important; }
        html.dark main :is([class~="bg-emerald-50"], [class*="bg-emerald-50/"]:not([class*="hover:bg-emerald-50"])) { background-color: rgba(16, 185, 129, .14) !important; }
        html.dark main [class~="bg-emerald-100"] { background-color: rgba(16, 185, 129, .24) !important; }
        html.dark main [class~="bg-emerald-600"] { background-color: #059669 !important; }
        html.dark main [class~="bg-emerald-700"] { background-color: #047857 !important; }
        html.dark main :is([class~="bg-amber-50"], [class*="bg-amber-50/"]:not([class*="hover:bg-amber-50"])) { background-color: rgba(245, 158, 11, .14) !important; }
        html.dark main :is([class~="bg-sky-50"], [class*="bg-sky-50/"]:not([class*="hover:bg-sky-50"])) { background-color: rgba(14, 165, 233, .14) !important; }
        html.dark main :is([class~="bg-violet-50"], [class*="bg-violet-50/"]:not([class*="hover:bg-violet-50"])) { background-color: rgba(139, 92, 246, .16) !important; }
        html.dark main :is([class~="bg-blue-50"], [class*="bg-blue-50/"]:not([class*="hover:bg-blue-50"])) { background-color: rgba(59, 130, 246, .16) !important; }
        html.dark main :is([class~="bg-red-50"], [class*="bg-red-50/"]:not([class*="hover:bg-red-50"])) { background-color: rgba(239, 68, 68, .14) !important; }
        html.dark main :is([class~="bg-green-50"], [class*="bg-green-50/"]:not([class*="hover:bg-green-50"])) { background-color: rgba(34, 197, 94, .14) !important; }

        html.dark main [class~="text-slate-900"] { color: #f8fafc !important; }
        html.dark main [class~="text-slate-800"] { color: #f1f5f9 !important; }
        html.dark main [class~="text-slate-700"] { color: #e2e8f0 !important; }
        html.dark main [class~="text-slate-600"] { color: #cbd5e1 !important; }
        html.dark main :is([class~="text-slate-500"], [class~="text-slate-400"]) { color: #94a3b8 !important; }
        html.dark main [class~="text-slate-300"] { color: #64748b !important; }
        html.dark main [class~="text-slate-200"] { color: #cbd5e1 !important; }
        html.dark main :is([class~="text-slate-100"], [class~="text-slate-50"]) { color: #f8fafc !important; }
        html.dark main [class~="text-white"] { color: #f8fafc !important; }
        html.dark main [class~="text-indigo-900"] { color: #c7d2fe !important; }
        html.dark main :is([class~="text-indigo-800"], [class~="text-indigo-700"]) { color: #a5b4fc !important; }
        html.dark main [class~="text-indigo-600"] { color: #818cf8 !important; }
        html.dark main :is([class~="text-rose-800"], [class~="text-rose-700"], [class~="text-rose-600"]) { color: #fda4af !important; }
        html.dark main [class~="text-rose-500"] { color: #fb7185 !important; }
        html.dark main :is([class~="text-emerald-800"], [class~="text-emerald-700"], [class~="text-emerald-600"]) { color: #6ee7b7 !important; }
        html.dark main [class~="text-amber-700"] { color: #fcd34d !important; }
        html.dark main [class~="text-sky-700"] { color: #7dd3fc !important; }
        html.dark main [class~="text-violet-700"] { color: #c4b5fd !important; }
        html.dark main [class~="text-blue-400"] { color: #93c5fd !important; }
        html.dark main [class~="text-red-400"] { color: #fca5a5 !important; }
        html.dark main [class~="text-green-400"] { color: #86efac !important; }

        html.dark main :is([class~="border-slate-100"], [class~="border-slate-200"], [class~="border-slate-300"], [class*="border-slate-200/"], [class*="border-slate-300/"]) { border-color: #334155 !important; }
        html.dark main [class~="border-slate-900"] { border-color: #4f46e5 !important; }
        html.dark main [class~="border-white"] { border-color: #334155 !important; }
        html.dark main :is([class~="border-indigo-50"], [class~="border-indigo-100"], [class~="border-indigo-200"], [class~="border-indigo-700"], [class*="border-indigo-100/"], [class*="border-indigo-200/"]) { border-color: rgba(129, 140, 248, .32) !important; }
        html.dark main :is([class~="border-rose-200"], [class~="border-rose-400"]) { border-color: rgba(251, 113, 133, .32) !important; }
        html.dark main :is([class~="border-emerald-200"], [class*="border-emerald-200/"]) { border-color: rgba(52, 211, 153, .30) !important; }
        html.dark main [class~="border-amber-200"] { border-color: rgba(251, 191, 36, .30) !important; }
        html.dark main [class~="border-sky-200"] { border-color: rgba(56, 189, 248, .30) !important; }
        html.dark main [class~="border-violet-200"] { border-color: rgba(167, 139, 250, .30) !important; }
        html.dark main [class~="border-blue-50"] { border-color: rgba(96, 165, 250, .26) !important; }
        html.dark main [class~="border-red-50"] { border-color: rgba(248, 113, 113, .26) !important; }
        html.dark main [class~="border-green-50"] { border-color: rgba(74, 222, 128, .26) !important; }
        html.dark main :is([class~="divide-slate-100"], [class~="divide-slate-200"]) > :not([hidden]) ~ :not([hidden]) { border-color: #1e293b !important; }

        html.dark main :is([class~="ring-indigo-50"], [class~="ring-indigo-600/10"]) { --tw-ring-color: rgba(129, 140, 248, .24) !important; }
        html.dark main :is([class~="ring-rose-600/10"], [class~="ring-amber-600/10"], [class~="ring-sky-600/10"], [class~="ring-emerald-600/10"]) { --tw-ring-color: rgba(148, 163, 184, .22) !important; }
        html.dark main [class~="ring-white"] { --tw-ring-color: #0f172a !important; }
        html.dark main [class~="ring-slate-600/10"] { --tw-ring-color: rgba(148, 163, 184, .22) !important; }

        html.dark main input, html.dark main textarea, html.dark main select {
            background: #0b1220 !important;
            color: #f1f5f9 !important;
            border-color: #334155 !important;
        }
        html.dark main input::placeholder, html.dark main textarea::placeholder { color: #64748b !important; }
        html.dark main :is(input, textarea, select):focus { border-color: #818cf8 !important; background-color: #0f172a !important; }
        html.dark main input[type="checkbox"], html.dark main input[type="radio"] { accent-color: #818cf8; }
        html.dark main select option { background-color: #0f172a; color: #f1f5f9; }

        html.dark main table thead, html.dark main table tfoot { background-color: #111827 !important; }
        html.dark main table th { color: #94a3b8 !important; }
        html.dark main table tbody tr { background-color: #0f172a !important; }
        html.dark main table tbody tr:hover { background-color: #172033 !important; }
        html.dark main table td { color: #cbd5e1 !important; }

        html.dark main :is([class*="hover:bg-slate-50"]):hover { background-color: #1e293b !important; }
        html.dark main :is([class*="hover:bg-slate-100"]):hover { background-color: #1e293b !important; }
        html.dark main :is([class*="hover:bg-indigo-50"]):hover { background-color: rgba(99, 102, 241, .16) !important; }
        html.dark main :is([class*="hover:bg-rose-50"]):hover { background-color: rgba(244, 63, 94, .16) !important; }
        html.dark main :is([class*="hover:bg-emerald-100"]):hover { background-color: rgba(16, 185, 129, .20) !important; }

        /* Keep interactive hover feedback dark instead of inheriting the light utilities. */
        html.dark main tbody tr:hover { background-color: #1e293b !important; }
        html.dark main :is(a, button)[class*="hover:bg-slate-100"]:hover,
        html.dark main :is(a, button)[class*="hover:bg-slate-50"]:hover {
            background-color: #334155 !important;
            color: #f1f5f9 !important;
        }
        html.dark main :is(a, button)[class*="hover:bg-rose-50"]:hover {
            background-color: rgba(244, 63, 94, .15) !important;
            border-color: rgba(244, 63, 94, .35) !important;
            color: #fda4af !important;
        }
        html.dark main .quick-link[class*="hover:bg-"]:hover {
            background-color: #1e293b !important;
            border-color: #334155 !important;
        }

        html.dark #admin-sidebar nav { scrollbar-width: thin; scrollbar-color: #475569 #0f172a; }
        html.dark #admin-sidebar nav::-webkit-scrollbar { width: 8px; }
        html.dark #admin-sidebar nav::-webkit-scrollbar-track { background: #0f172a; }
        html.dark #admin-sidebar nav::-webkit-scrollbar-thumb { background: #475569; border-radius: 9999px; }

        /* Sidebar hover and active states must win over the light hover utilities. */
        html.dark #admin-sidebar nav a:hover { background-color: #1e293b !important; color: #ffffff !important; }
        html.dark #admin-sidebar nav a[aria-current="page"] { background-color: rgba(99, 102, 241, .15) !important; color: #a5b4fc !important; }
        html.dark #admin-sidebar nav a[aria-current="page"]:hover { background-color: rgba(99, 102, 241, .22) !important; color: #c7d2fe !important; }

        /* Category artwork is a light-background illustration; keep it readable on dark cards. */
        html.dark main .category-icon { background-color: #e2e8f0 !important; }
        html.dark main .category-icon img { mix-blend-mode: multiply; }

        #admin-content .text-rose-700::first-letter,
        #admin-content .text-rose-600::first-letter {
            text-transform: uppercase;
        }
        #admin-content nav[role="navigation"] a {
            display: inline-flex;
            min-height: 2.75rem;
            align-items: center;
        }
        @media (max-width: 639px) {
            #admin-content h1 { font-size: 1.5rem; line-height: 2rem; letter-spacing: -0.02em; }
        }
        :focus-visible {
            outline: 3px solid #4338ca;
            outline-offset: 2px;
            border-radius: 0.5rem;
        }
        html.dark :focus-visible { outline-color: #a5b4fc; }
        @media (prefers-reduced-motion: reduce) {
            *, *::before, *::after {
                animation-duration: 0.01ms !important;
                animation-iteration-count: 1 !important;
                transition-duration: 0.01ms !important;
                scroll-behavior: auto !important;
            }
        }
        @media print {
            #admin-sidebar, header, #sidebar-backdrop, .no-print { display: none !important; }
            body { background: #ffffff !important; }
            html.dark body, html.dark #admin-content { background: #ffffff !important; color: #0f172a !important; }
            html.dark #admin-content * {
                background-color: transparent !important;
                border-color: #cbd5e1 !important;
                color: #0f172a !important;
                box-shadow: none !important;
            }
            #admin-shell { display: block !important; height: auto !important; overflow: visible !important; }
            main { overflow: visible !important; }
            #admin-content { overflow: visible !important; }
            #admin-content > div { max-width: none !important; padding: 0 !important; }
            * { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
        }
        @page { margin: 12mm; }
    </style>
    @stack('styles')
    @yield('styles')
</head>
<body class="min-h-screen bg-[#f8f9ff] text-slate-800 antialiased dark:bg-slate-950 dark:text-slate-200">
    <a href="#admin-content" class="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[60] focus:rounded-lg focus:bg-indigo-700 focus:px-4 focus:py-3 focus:text-sm focus:font-bold focus:text-white">Lewati ke konten</a>
    @php
        $pendingModeration = \App\Models\Product::where('review_status', 'pending_review')->count();
    @endphp

    <div id="admin-shell" class="flex h-screen overflow-hidden">
        @include('components.admin.sidebar')

        <main class="flex min-w-0 flex-1 flex-col overflow-hidden">
            <header class="h-16 shrink-0 border-b border-slate-200/80 bg-white/95 dark:border-slate-800 dark:bg-slate-900/95">
                <div class="flex h-full items-center justify-between px-4 sm:px-6 lg:px-8">
                    <div class="flex min-w-0 items-center gap-3">
                        <button id="sidebar-toggle" type="button"
                                class="flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 lg:hidden"
                                aria-label="Buka menu" aria-controls="admin-sidebar" aria-expanded="false">
                            <span class="material-symbols-outlined text-xl">menu</span>
                        </button>
                        <div class="min-w-0">
                            <p class="truncate text-sm font-bold text-slate-900 dark:text-white">@yield('title', 'Admin Trifhop')</p>
                            <p class="hidden text-[11px] text-slate-500 sm:block dark:text-slate-400">Administrasi toko</p>
                        </div>
                    </div>

                    <div class="flex items-center gap-2 sm:gap-3">
                        <button id="theme-toggle" type="button" aria-label="Aktifkan tema gelap" aria-pressed="false" title="Aktifkan tema gelap"
                                class="flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-500 transition hover:border-indigo-200 hover:text-indigo-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:border-indigo-500 dark:hover:text-indigo-300">
                            <span id="theme-toggle-icon" class="material-symbols-outlined text-lg" aria-hidden="true">dark_mode</span>
                        </button>
                        <a href="{{ route('admin.reports.index') }}" class="hidden h-11 items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 text-xs font-semibold text-slate-600 transition hover:border-indigo-200 hover:bg-indigo-50 hover:text-indigo-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:border-indigo-500 dark:hover:bg-indigo-500/10 dark:hover:text-indigo-300 sm:flex">
                            <span class="material-symbols-outlined text-lg">bar_chart</span>
                            Laporan
                        </a>
                        <a href="{{ route('admin.product-moderation.index') }}" title="Moderasi produk" aria-label="Moderasi produk{{ $pendingModeration > 0 ? ' (' . $pendingModeration . ' menunggu)' : '' }}" class="relative flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-500 transition hover:border-indigo-200 hover:text-indigo-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:border-indigo-500 dark:hover:text-indigo-300">
                            <span class="material-symbols-outlined text-lg">fact_check</span>
                            @if($pendingModeration > 0)
                                <span class="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-rose-500 px-1 text-[10px] font-bold text-white ring-2 ring-white dark:ring-slate-900">{{ $pendingModeration > 9 ? '9+' : $pendingModeration }}</span>
                            @endif
                        </a>
                        <div class="hidden h-9 items-center gap-2 rounded-lg bg-slate-50 px-2 dark:bg-slate-800 sm:flex">
                            <div class="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-100 text-xs font-bold text-indigo-700 dark:bg-indigo-500/20 dark:text-indigo-300">
                                {{ strtoupper(substr(Auth::user()->name ?? 'A', 0, 2)) }}
                            </div>
                            <span class="hidden max-w-32 truncate text-xs font-semibold text-slate-700 dark:text-slate-200 md:block">{{ Auth::user()->name ?? 'Administrator' }}</span>
                        </div>
                    </div>
                </div>
            </header>

            <div id="admin-content" tabindex="-1" class="flex-1 overflow-y-auto outline-none">
                <div class="mx-auto w-full max-w-[1600px] p-4 sm:p-6 lg:p-8">
                    @if(session('success'))
                        <div role="status" aria-live="polite" class="mb-5 flex items-center gap-3 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800">
                            <span class="material-symbols-outlined text-lg" aria-hidden="true">check_circle</span>
                            {{ session('success') }}
                        </div>
                    @endif

                    @if(session('error'))
                        <div role="alert" class="mb-5 flex items-center gap-3 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-800">
                            <span class="material-symbols-outlined text-lg" aria-hidden="true">error</span>
                            {{ session('error') }}
                        </div>
                    @endif

                    @yield('content')
                </div>
            </div>
        </main>
    </div>

    <div id="sidebar-backdrop" aria-hidden="true" class="fixed inset-0 z-40 hidden bg-slate-900/30 backdrop-blur-sm lg:hidden"></div>
    <script>
        const sidebar = document.getElementById('admin-sidebar');
        const sidebarToggle = document.getElementById('sidebar-toggle');
        const sidebarBackdrop = document.getElementById('sidebar-backdrop');

        function setSidebar(open) {
            if (!sidebar) return;
            sidebar.classList.toggle('-translate-x-full', !open);
            sidebarBackdrop?.classList.toggle('hidden', !open);
            sidebarToggle?.setAttribute('aria-expanded', String(open));
            sidebarToggle?.setAttribute('aria-label', open ? 'Tutup menu' : 'Buka menu');
        }

        sidebarToggle?.addEventListener('click', () => setSidebar(true));
        sidebarBackdrop?.addEventListener('click', () => setSidebar(false));
        document.addEventListener('keydown', (event) => {
            if (event.key !== 'Escape') return;
            setSidebar(false);
            if (window.matchMedia('(max-width: 1023px)').matches) sidebarToggle?.focus();
        });
    </script>
    <script>
        document.addEventListener('invalid', (event) => {
            const field = event.target;
            if (!(field instanceof HTMLInputElement || field instanceof HTMLSelectElement || field instanceof HTMLTextAreaElement)) return;
            field.setCustomValidity(field.validity.valueMissing ? 'Kolom ini wajib diisi.' : 'Format isian belum sesuai.');
        }, true);

        document.addEventListener('input', (event) => {
            if (event.target instanceof HTMLInputElement || event.target instanceof HTMLTextAreaElement) {
                event.target.setCustomValidity('');
            }
        }, true);

        document.addEventListener('change', (event) => {
            if (event.target instanceof HTMLInputElement || event.target instanceof HTMLSelectElement || event.target instanceof HTMLTextAreaElement) {
                event.target.setCustomValidity('');
            }
        }, true);
    </script>
    <script>
        (() => {
            const key = 'trifhop-admin-theme';
            const root = document.documentElement;
            const toggle = document.getElementById('theme-toggle');
            const icon = document.getElementById('theme-toggle-icon');
            const media = window.matchMedia('(prefers-color-scheme: dark)');

            function savedTheme() {
                try { return localStorage.getItem(key); } catch (error) { return null; }
            }

            function syncToggle() {
                const dark = root.classList.contains('dark');
                if (!toggle || !icon) return;
                toggle.setAttribute('aria-pressed', String(dark));
                toggle.setAttribute('aria-label', dark ? 'Aktifkan tema terang' : 'Aktifkan tema gelap');
                toggle.setAttribute('title', dark ? 'Aktifkan tema terang' : 'Aktifkan tema gelap');
                icon.textContent = dark ? 'light_mode' : 'dark_mode';
            }

            function applyTheme(dark, persist) {
                root.classList.toggle('dark', dark);
                root.style.colorScheme = dark ? 'dark' : 'light';
                if (persist) {
                    try { localStorage.setItem(key, dark ? 'dark' : 'light'); } catch (error) {}
                }
                syncToggle();
                window.dispatchEvent(new CustomEvent('themechange', { detail: { dark } }));
            }

            toggle?.addEventListener('click', () => applyTheme(!root.classList.contains('dark'), true));
            media.addEventListener('change', (event) => {
                if (!savedTheme()) applyTheme(event.matches, false);
            });
            syncToggle();
        })();
    </script>

    @stack('scripts')
    @yield('scripts')
</body>
</html>
