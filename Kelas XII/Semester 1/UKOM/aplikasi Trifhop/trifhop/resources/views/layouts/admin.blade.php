<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <meta name="color-scheme" content="dark light">
    <meta name="theme-color" content="#051424">
    <title>@yield('title', 'Admin Trifhop')</title>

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

    @vite(['resources/css/app.css', 'resources/js/app.js'])
    <link rel="stylesheet" href="{{ asset('css/admin-obsidian.css') }}?v=4">
    <script src="{{ asset('js/admin-theme.js') }}" defer></script>
    <script src="{{ asset('js/admin-motion.js') }}" defer></script>
    <style>
        .material-symbols-outlined { font-variation-settings: 'FILL' 0, 'wght' 500, 'GRAD' 0, 'opsz' 24; }
        [x-cloak] { display: none !important; }
    </style>
    @stack('styles')
    @yield('styles')
</head>
<body class="admin-body">
    <a href="#admin-content" class="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[60] focus:rounded-lg focus:bg-[#cebdff] focus:px-4 focus:py-3 focus:text-sm focus:font-bold focus:text-[#24134f]">Lewati ke konten</a>

    @php
        $pendingModeration = \App\Models\Product::where('review_status', 'pending_review')->count();
        $pendingAuctions = \App\Models\Auction::where('status', 'pending_review')->count();
        $activeAuctionsCount = \App\Models\Auction::where('status', 'active')->where('ends_at', '>', now())->count();
        $routeName = request()->route()?->getName() ?? '';
        $section = match (true) {
            str_starts_with($routeName, 'admin.products.') => ['label' => 'Katalog', 'route' => 'admin.products.index'],
            str_starts_with($routeName, 'admin.product-moderation.') => ['label' => 'Moderasi', 'route' => 'admin.product-moderation.index'],
            str_starts_with($routeName, 'admin.auctions.') => ['label' => 'Lelang', 'route' => 'admin.auctions.index'],
            str_starts_with($routeName, 'admin.orders.') => ['label' => 'Pesanan', 'route' => 'admin.orders.index'],
            str_starts_with($routeName, 'admin.customers.') => ['label' => 'Pelanggan', 'route' => 'admin.customers.index'],
            str_starts_with($routeName, 'admin.points.') => ['label' => 'Poin', 'route' => 'admin.points.index'],
            str_starts_with($routeName, 'admin.coupons.') => ['label' => 'Kupon', 'route' => 'admin.coupons.index'],
            str_starts_with($routeName, 'admin.categories.') => ['label' => 'Kategori', 'route' => 'admin.categories.index'],
            str_starts_with($routeName, 'admin.reports.') => ['label' => 'Laporan', 'route' => 'admin.reports.index'],
            str_starts_with($routeName, 'admin.settings.') => ['label' => 'Pengaturan', 'route' => 'admin.settings.index'],
            default => null,
        };
        $serverHost = request()->getHost();
        if (request()->getPort() && ! in_array(request()->getPort(), [80, 443], true)) {
            $serverHost .= ':' . request()->getPort();
        }
    @endphp

    <div id="admin-shell" class="admin-shell">
        @include('components.admin.sidebar')
        <div id="sidebar-backdrop" class="sidebar-backdrop" aria-hidden="true"></div>

        <div class="admin-main">
            <header class="admin-topbar no-print">
                <button id="sidebar-toggle" type="button" class="sidebar-toggle" aria-label="Buka menu" aria-controls="admin-sidebar" aria-expanded="false">
                    <span class="material-symbols-outlined text-xl">menu</span>
                </button>

                <a href="{{ route('admin.dashboard') }}" class="topbar-mobile-brand" aria-label="Dasbor Trifhop">
                    <span class="brand-mark topbar-mobile-mark" aria-hidden="true">T</span>
                    <span class="topbar-mobile-copy"><strong>TRIFHOP</strong><small>ADMIN STUDIO</small></span>
                </a>

                <form action="{{ route('admin.products.index') }}" method="GET" role="search" class="topbar-search">
                    <span class="material-symbols-outlined" aria-hidden="true">search</span>
                    <input type="search" name="search" value="{{ request()->routeIs('admin.products.index') ? request('search') : '' }}" placeholder="Cari produk, pesanan, pelanggan..." aria-label="Cari di admin Trifhop">
                </form>

                <span class="server-pill"><span class="dot"></span> LAN · {{ $serverHost }}</span>
                <span class="topbar-spacer"></span>

                <a href="{{ route('admin.products.create') }}" class="btn-top">
                    <span class="material-symbols-outlined text-[17px]" aria-hidden="true">add_circle</span>
                    <span class="hidden sm:inline">Tambah Produk</span>
                    <span class="sm:hidden">Produk</span>
                </a>
                <a href="{{ route('admin.orders.export') }}" class="btn-top-ghost">
                    <span class="material-symbols-outlined text-[17px]" aria-hidden="true">download</span>
                    Ekspor
                </a>

                <a href="{{ route('admin.product-moderation.index') }}" class="top-icon" title="Moderasi produk" aria-label="Moderasi produk{{ $pendingModeration > 0 ? ' (' . $pendingModeration . ' menunggu)' : '' }}">
                    <span class="material-symbols-outlined" aria-hidden="true">fact_check</span>
                    @if($pendingModeration > 0)
                        <span class="top-badge">{{ $pendingModeration > 9 ? '9+' : $pendingModeration }}</span>
                    @endif
                </a>
                <a href="{{ route('admin.auctions.index', ['status' => 'pending_review']) }}" class="top-icon" title="Antrean lelang" aria-label="Antrean lelang{{ $pendingAuctions > 0 ? ' (' . $pendingAuctions . ' menunggu)' : '' }}">
                    <span class="material-symbols-outlined" aria-hidden="true">gavel</span>
                    @if($pendingAuctions > 0)
                        <span class="top-badge">{{ $pendingAuctions > 9 ? '9+' : $pendingAuctions }}</span>
                    @endif
                </a>

                <button type="button" class="top-icon theme-toggle" data-theme-toggle aria-label="Aktifkan mode terang" title="Aktifkan mode terang" aria-pressed="false">
                    <span class="material-symbols-outlined" data-theme-icon aria-hidden="true">light_mode</span>
                </button>

                <details class="profile-menu">
                    <summary aria-label="Menu akun {{ Auth::user()->name ?? 'Administrator' }}">
                        <span class="profile-avatar">{{ strtoupper(substr(Auth::user()->name ?? 'A', 0, 2)) }}</span>
                        <span class="profile-copy">
                            <span class="profile-name">{{ Auth::user()->name ?? 'Administrator' }}</span>
                            <span class="profile-role">Super Admin</span>
                        </span>
                        <span class="material-symbols-outlined" aria-hidden="true">expand_more</span>
                    </summary>
                    <div class="profile-dropdown">
                        <a href="{{ route('admin.settings.index') }}"><span class="material-symbols-outlined">settings</span>Pengaturan</a>
                        <a href="{{ route('admin.reports.index') }}"><span class="material-symbols-outlined">bar_chart</span>Laporan</a>
                        <form action="{{ route('admin.logout') }}" method="POST">
                            @csrf
                            <button type="submit" class="logout"><span class="material-symbols-outlined">logout</span>Keluar</button>
                        </form>
                    </div>
                </details>
            </header>

            <main id="admin-content" tabindex="-1" class="admin-content">
                <div class="admin-content-inner">
                    <nav class="content-breadcrumb" aria-label="Breadcrumb">
                        <a href="{{ route('admin.dashboard') }}">Dasbor</a>
                        @if($section)
                            <span class="separator" aria-hidden="true">/</span>
                            @if($routeName === $section['route'])
                                <span class="current">{{ $section['label'] }}</span>
                            @else
                                <a href="{{ route($section['route']) }}">{{ $section['label'] }}</a>
                                <span class="separator" aria-hidden="true">/</span>
                                <span class="current">@yield('title', 'Detail')</span>
                            @endif
                        @endif
                    </nav>

                    @if(session('success'))
                        <div role="status" aria-live="polite" class="admin-flash is-success">
                            <span class="material-symbols-outlined" aria-hidden="true">check_circle</span>
                            {{ session('success') }}
                        </div>
                    @endif

                    @if(session('error'))
                        <div role="alert" class="admin-flash is-error">
                            <span class="material-symbols-outlined" aria-hidden="true">error</span>
                            {{ session('error') }}
                        </div>
                    @endif

                    @yield('content')
                </div>
            </main>
        </div>
    </div>

    <script>
        (() => {
            const sidebar = document.getElementById('admin-sidebar');
            const sidebarToggle = document.getElementById('sidebar-toggle');
            const sidebarBackdrop = document.getElementById('sidebar-backdrop');

            function setSidebar(open) {
                if (!sidebar) return;
                sidebar.classList.toggle('is-open', open);
                sidebarBackdrop?.classList.toggle('is-visible', open);
                sidebarToggle?.setAttribute('aria-expanded', String(open));
                sidebarToggle?.setAttribute('aria-label', open ? 'Tutup menu' : 'Buka menu');
            }

            sidebarToggle?.addEventListener('click', () => setSidebar(!sidebar?.classList.contains('is-open')));
            sidebarBackdrop?.addEventListener('click', () => setSidebar(false));
            document.addEventListener('keydown', (event) => {
                if (event.key !== 'Escape') return;
                setSidebar(false);
                if (window.matchMedia('(max-width: 1023px)').matches) sidebarToggle?.focus();
            });

            document.addEventListener('click', (event) => {
                const menu = document.querySelector('.profile-menu');
                if (menu?.open && !menu.contains(event.target)) menu.removeAttribute('open');
            });
        })();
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