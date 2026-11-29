<aside id="admin-sidebar" class="fixed inset-y-0 left-0 z-50 flex w-60 -translate-x-full flex-col border-r border-slate-200/80 bg-white px-3 py-4 transition-transform duration-300 lg:static lg:translate-x-0">
    <div>
        <div class="mb-4 flex items-center gap-3 px-3 py-2">
            <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-700 text-xl font-extrabold text-white shadow-md shadow-indigo-600/20">T</div>
            <div class="min-w-0">
                <p class="truncate text-lg font-extrabold tracking-tight text-slate-900">Trifhop</p>
                <p class="truncate text-[11px] font-medium leading-none text-slate-400">Admin marketplace</p>
            </div>
        </div>

        <div class="mb-5 px-2">
            <a href="{{ route('admin.products.create') }}" class="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-700 px-3 py-2.5 text-xs font-semibold text-white shadow-sm transition hover:bg-indigo-800">
                <span class="material-symbols-outlined text-base">add</span>
                New Product
            </a>
        </div>

        @php
            $links = [
                ['route' => 'admin.dashboard', 'label' => 'Dashboard', 'icon' => 'dashboard'],
                ['route' => 'admin.products.index', 'label' => 'Catalog', 'icon' => 'inventory_2'],
                ['route' => 'admin.product-moderation.index', 'label' => 'Konsinyasi', 'icon' => 'verified'],
                ['route' => 'admin.orders.index', 'label' => 'Orders', 'icon' => 'shopping_bag'],
                ['route' => 'admin.customers.index', 'label' => 'Customers', 'icon' => 'group'],
                ['route' => 'admin.coupons.index', 'label' => 'Coupons', 'icon' => 'local_offer'],
                ['route' => 'admin.categories.index', 'label' => 'Categories', 'icon' => 'category'],
                ['route' => 'admin.reports.index', 'label' => 'Reports', 'icon' => 'bar_chart'],
                ['route' => 'admin.settings.index', 'label' => 'Settings', 'icon' => 'settings'],
            ];
        @endphp
        <nav class="space-y-1">
            @foreach($links as $link)
                @php($active = request()->routeIs($link['route']) || ($link['route'] === 'admin.products.index' && request()->routeIs('admin.products.*')))
                <a href="{{ route($link['route']) }}" class="{{ $active ? 'bg-indigo-50/80 text-indigo-700 font-semibold' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900' }} flex items-center justify-between gap-3 rounded-lg px-3 py-2 text-xs transition">
                    <span class="flex items-center gap-3">
                        <span class="material-symbols-outlined text-lg">{{ $link['icon'] }}</span>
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
        <div class="mb-3 space-y-1 border-t border-slate-100 pt-3">
            <a href="{{ url('/README.md') }}" class="flex items-center gap-3 rounded-lg px-3 py-1.5 text-xs text-slate-500 transition hover:text-slate-800">
                <span class="material-symbols-outlined text-base">help</span>
                <span>Documentation</span>
            </a>
        </div>
        <div class="flex items-center justify-between rounded-xl border border-slate-200/70 bg-slate-50 p-2">
            <div class="flex min-w-0 items-center gap-2.5">
                <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-indigo-100 text-xs font-bold text-indigo-700">
                    {{ strtoupper(substr(Auth::user()->name ?? 'A', 0, 2)) }}
                </div>
                <div class="min-w-0">
                    <p class="truncate text-xs font-bold text-slate-800">{{ Auth::user()->name ?? 'Administrator' }}</p>
                    <p class="truncate text-[10px] text-slate-500">Administrator</p>
                </div>
            </div>
            <form action="{{ route('admin.logout') }}" method="POST">
                @csrf
                <button type="submit" title="Keluar / Sign Out" class="flex h-8 w-8 min-h-0 items-center justify-center rounded-lg text-slate-400 hover:text-slate-700">
                    <span class="material-symbols-outlined text-base">logout</span>
                </button>
            </form>
        </div>
    </div>
</aside>
