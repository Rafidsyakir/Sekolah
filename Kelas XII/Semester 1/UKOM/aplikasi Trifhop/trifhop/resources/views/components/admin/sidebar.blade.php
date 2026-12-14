<aside id="admin-sidebar" aria-label="Navigasi samping" class="admin-sidebar">
    <div class="sidebar-brand">
        <div class="brand-mark" aria-hidden="true">T</div>
        <div class="brand-copy">
            <span class="brand-name">TRIFHOP</span>
            <span class="brand-sub">ADMIN STUDIO</span>
        </div>
        <span class="brand-version">v1.0</span>
    </div>

    @php
        $groups = [
            'Menu Utama' => [
                ['route' => 'admin.dashboard', 'label' => 'Dasbor', 'icon' => 'dashboard'],
                ['route' => 'admin.products.index', 'label' => 'Katalog', 'icon' => 'inventory_2'],
                ['route' => 'admin.product-moderation.index', 'label' => 'Moderasi', 'icon' => 'verified_user'],
                ['route' => 'admin.auctions.index', 'label' => 'Lelang', 'icon' => 'gavel'],
                ['route' => 'admin.orders.index', 'label' => 'Pesanan', 'icon' => 'shopping_bag'],
                ['route' => 'admin.customers.index', 'label' => 'Pelanggan', 'icon' => 'group'],
            ],
            'Promosi & Konten' => [
                ['route' => 'admin.points.index', 'label' => 'Poin', 'icon' => 'stars'],
                ['route' => 'admin.coupons.index', 'label' => 'Kupon', 'icon' => 'local_offer'],
                ['route' => 'admin.categories.index', 'label' => 'Kategori', 'icon' => 'category'],
                ['route' => 'admin.reports.index', 'label' => 'Laporan', 'icon' => 'bar_chart'],
            ],
            'Konfigurasi' => [
                ['route' => 'admin.settings.index', 'label' => 'Pengaturan', 'icon' => 'settings'],
            ],
        ];
    @endphp

    <nav class="sidebar-nav" aria-label="Navigasi utama">
        @foreach($groups as $groupLabel => $links)
            <p class="nav-label">{{ $groupLabel }}</p>
            @foreach($links as $link)
                @php($active = request()->routeIs($link['route']) || (str_ends_with($link['route'], '.index') && request()->routeIs(substr($link['route'], 0, -5) . '*')))
                <a href="{{ route($link['route']) }}" @if($active) aria-current="page" @endif class="sidebar-link">
                    <span class="material-symbols-outlined" aria-hidden="true">{{ $link['icon'] }}</span>
                    <span>{{ $link['label'] }}</span>
                    @if($link['route'] === 'admin.product-moderation.index' && ($pendingModeration ?? 0) > 0)
                        <span class="nav-badge is-amber">{{ $pendingModeration }}</span>
                    @elseif($link['route'] === 'admin.auctions.index' && ($activeAuctionsCount ?? 0) > 0)
                        <span class="nav-badge is-mint">{{ $activeAuctionsCount }} live</span>
                    @endif
                </a>
            @endforeach
        @endforeach
    </nav>

    <div class="sidebar-foot">
        <div class="server-card">
            <span class="server-dot" aria-hidden="true"></span>
            <div class="min-w-0">
                <p class="server-label">Server terhubung</p>
                <p class="server-host" title="{{ $serverHost ?? request()->getHost() }}">{{ $serverHost ?? request()->getHost() }}</p>
            </div>
        </div>
    </div>
</aside>