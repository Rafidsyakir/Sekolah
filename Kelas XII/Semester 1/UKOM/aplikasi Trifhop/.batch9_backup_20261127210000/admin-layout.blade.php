<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>@yield('title', 'Admin Trifhop')</title>

    <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&family=Plus+Jakarta+Sans:wght@600;700;800&family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200&display=swap" rel="stylesheet">
    <script>
        tailwind.config = {
            theme: {
                extend: {
                    fontFamily: {
                        sans: ['Inter', 'sans-serif'],
                        display: ['Plus Jakarta Sans', 'sans-serif']
                    },
                    colors: {
                        primary: {
                            50: '#eef2ff',
                            100: '#e0e7ff',
                            600: '#4f46e5',
                            700: '#4338ca',
                            800: '#3730a3'
                        }
                    }
                }
            }
        };
    </script>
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
<body class="min-h-screen bg-[#f8f9ff] text-slate-800 antialiased">
    <a href="#admin-content" class="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[60] focus:rounded-lg focus:bg-indigo-700 focus:px-4 focus:py-3 focus:text-sm focus:font-bold focus:text-white">Lewati ke konten</a>
    @php
        $pendingModeration = \App\Models\Product::where('review_status', 'pending_review')->count();
    @endphp

    <div id="admin-shell" class="flex h-screen overflow-hidden">
        @include('components.admin.sidebar')

        <main class="flex min-w-0 flex-1 flex-col overflow-hidden">
            <header class="h-16 shrink-0 border-b border-slate-200/80 bg-white/95">
                <div class="flex h-full items-center justify-between px-4 sm:px-6 lg:px-8">
                    <div class="flex min-w-0 items-center gap-3">
                        <button id="sidebar-toggle" type="button"
                                class="flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-50 lg:hidden"
                                aria-label="Buka menu" aria-controls="admin-sidebar" aria-expanded="false">
                            <span class="material-symbols-outlined text-xl">menu</span>
                        </button>
                        <div class="min-w-0">
                            <p class="truncate text-sm font-bold text-slate-900">@yield('title', 'Admin Trifhop')</p>
                            <p class="hidden text-[11px] text-slate-500 sm:block">Administrasi toko</p>
                        </div>
                    </div>

                    <div class="flex items-center gap-2 sm:gap-3">
                        <a href="{{ route('admin.reports.index') }}" class="hidden h-11 items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 text-xs font-semibold text-slate-600 transition hover:border-indigo-200 hover:bg-indigo-50 hover:text-indigo-700 sm:flex">
                            <span class="material-symbols-outlined text-lg">bar_chart</span>
                            Laporan
                        </a>
                        <a href="{{ route('admin.product-moderation.index') }}" title="Moderasi produk" aria-label="Moderasi produk{{ $pendingModeration > 0 ? ' (' . $pendingModeration . ' menunggu)' : '' }}" class="relative flex h-11 w-11 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-500 transition hover:border-indigo-200 hover:text-indigo-700">
                            <span class="material-symbols-outlined text-lg">fact_check</span>
                            @if($pendingModeration > 0)
                                <span class="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-rose-500 px-1 text-[10px] font-bold text-white ring-2 ring-white">{{ $pendingModeration > 9 ? '9+' : $pendingModeration }}</span>
                            @endif
                        </a>
                        <div class="flex h-9 items-center gap-2 rounded-lg bg-slate-50 px-2">
                            <div class="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-100 text-xs font-bold text-indigo-700">
                                {{ strtoupper(substr(Auth::user()->name ?? 'A', 0, 2)) }}
                            </div>
                            <span class="hidden max-w-32 truncate text-xs font-semibold text-slate-700 md:block">{{ Auth::user()->name ?? 'Administrator' }}</span>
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

    @stack('scripts')
    @yield('scripts')
</body>
</html>
