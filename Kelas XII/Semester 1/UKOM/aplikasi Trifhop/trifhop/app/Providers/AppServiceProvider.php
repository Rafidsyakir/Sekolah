<?php

namespace App\Providers;

use Illuminate\Support\ServiceProvider;

class AppServiceProvider extends ServiceProvider
{
    /**
     * Register any application services.
     */
    public function register(): void
    {
        //
    }

    /**
     * Bootstrap any application services.
     */
    public function boot(): void
    {
        $path = trim(request()->path(), '/');

        if ($path === '' || $path === 'login' || $path === 'admin' || str_starts_with($path, 'admin/')) {
            app()->setLocale('id');
        }
    }
}
