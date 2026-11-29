<aside id="admin-sidebar" aria-label="Navigasi samping" class="fixed inset-y-0 left-0 z-50 flex w-60 -translate-x-full flex-col border-r border-slate-200/80 bg-white px-3 py-4 transition-transform duration-300 dark:border-slate-800 dark:bg-slate-900 lg:static lg:translate-x-0">
    <div class="flex min-h-0 flex-1 flex-col">
        <div class="mb-4 flex items-center gap-3 px-3 py-2">
            <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-700 text-xl font-extrabold text-white shadow-md shadow-indigo-600/20">T</div>
            <div class="min-w-0">
                <p class="truncate text-lg font-extrabold tracking-tight text-slate-900 dark:text-white">Trifhop</p>
                <p class="truncate text-[11px] font-medium leading-none text-slate-400 dark:text-slate-500">Administrasi toko</p>
            </div>
        </div>

        <div class="mb-5 px-2">
            <a href="{{ route('admin.products.create') }}" class="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-700 px-3 py-2.5 text-xs font-semibold text-white shadow-sm transition hover:bg-indigo-800 dark:bg-indigo-600 dark:hover:bg-indigo-500">
                <span class="material-symbols-outlined text-base" aria-hidden="true">add</span>
                Tambah produk
            </a>
        </div>

        @php
            $links = [
                ['route' => 'admin.dashboard', 'label' => 'Dasbor', 'icon' => 'dashboard'],
                ['route' => 'admin.products.index', 'label' => 'Katalog', 'icon' => 'inventory_2'],
                ['route' => 'admin.product-moderation.index', 'label' => 'Moderasi', 'icon' => 'verified'],
                ['route' => 'admin.orders.index', 'label' => 'Pesanan', 'icon' => 'shopping_bag'],
                ['route' => 'admin.customers.index', 'label' => 'Pelanggan', 'icon' => 'group'],
                ['route' => 'admin.coupons.index', 'label' => 'Kupon', 'icon' => 'local_offer'],
                ['route' => 'admin.categories.index', 'label' => 'Kategori', 'icon' => 'category'],
                ['route' => 'admin.reports.index', 'label' => 'Laporan', 'icon' => 'bar_chart'],
                ['route' => 'admin.settings.index', 'label' => 'Pengaturan', 'icon' => 'settings'],
            ];
        @endphp
        <nav class="-mx-1 min-h-0 flex-1 space-y-1 overflow-y-auto px-1" aria-label="Navigasi utama">
            @foreach($links as $link)
                @php($active = request()->routeIs($link['route']) || (str_ends_with($link['route'], '.index') && request()->routeIs(substr($link['route'], 0, -5).'*')))
                <a href="{{ route($link['route']) }}" @if($active) aria-current="page" @endif class="{{ $active ? 'bg-indigo-50/80 text-indigo-700 font-semibold dark:bg-indigo-500/15 dark:text-indigo-300' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-white' }} flex min-h-11 items-center justify-between gap-3 rounded-lg px-3 py-2 text-xs transition">
                    <span class="flex items-center gap-3">
                        <span class="material-symbols-outlined text-lg" aria-hidden="true">{{ $link['icon'] }}</span>
                        <span>{{ $link['label'] }}</span>
                    </span>
                    @if($link['route'] === 'admin.product-moderation.index' && ($pendingModeration ?? 0) > 0)
                        <span class="rounded-full border border-rose-200 bg-rose-50 px-1.5 py-0.5 text-[10px] font-bold text-rose-600">{{ $pendingModeration }}</span>
                    @endif
                </a>
            @endforeach
        </nav>
    </div>

    <div class="mt-auto">
        <div class="flex items-center justify-between rounded-xl border border-slate-200/70 bg-slate-50 p-2 dark:border-slate-700 dark:bg-slate-800/60">
            <div class="flex min-w-0 items-center gap-2.5">
                <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-indigo-100 text-xs font-bold text-indigo-700 dark:bg-indigo-500/20 dark:text-indigo-300">
                    {{ strtoupper(substr(Auth::user()->name ?? 'A', 0, 2)) }}
                </div>
                <div class="min-w-0">
                    <p class="truncate text-xs font-bold text-slate-800 dark:text-slate-100">{{ Auth::user()->name ?? 'Administrator' }}</p>
                    <p class="truncate text-[10px] text-slate-500 dark:text-slate-400">Administrator</p>
                </div>
            </div>
            <form action="{{ route('admin.logout') }}" method="POST">
                @csrf
                <button type="submit" title="Keluar" aria-label="Keluar" class="flex h-11 w-11 min-h-0 items-center justify-center rounded-lg text-slate-400 hover:text-slate-700 dark:text-slate-500 dark:hover:text-white">
                    <span class="material-symbols-outlined text-base" aria-hidden="true">logout</span>
                </button>
            </form>
        </div>
    </div>
</aside>
