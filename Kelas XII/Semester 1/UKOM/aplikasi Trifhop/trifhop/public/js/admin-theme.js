/**
 * Trifhop Admin Studio - theme controller.
 * Persists light/dark preference and syncs every theme toggle.
 */
(function () {
    'use strict';

    const STORAGE_KEY = 'trifhop-admin-theme';
    const root = document.documentElement;

    function currentTheme() {
        return root.classList.contains('light') ? 'light' : 'dark';
    }

    function syncControls(theme) {
        const isDark = theme === 'dark';
        const label = isDark ? 'Aktifkan mode terang' : 'Aktifkan mode gelap';
        document.querySelectorAll('[data-theme-toggle]').forEach((button) => {
            button.setAttribute('aria-label', label);
            button.setAttribute('title', label);
            button.setAttribute('aria-pressed', String(!isDark));
            const icon = button.querySelector('[data-theme-icon]');
            if (icon) icon.textContent = isDark ? 'light_mode' : 'dark_mode';
        });
    }

    function applyTheme(theme, persist) {
        const next = theme === 'light' ? 'light' : 'dark';
        root.classList.toggle('dark', next === 'dark');
        root.classList.toggle('light', next === 'light');
        root.dataset.theme = next;
        root.style.colorScheme = next;

        const meta = document.querySelector('meta[name="color-scheme"]');
        if (meta) meta.setAttribute('content', next);

        const themeColor = document.querySelector('meta[name="theme-color"]');
        if (themeColor) themeColor.setAttribute('content', next === 'light' ? '#f4f7fb' : '#051424');

        if (persist) {
            try {
                localStorage.setItem(STORAGE_KEY, next);
            } catch (error) {
                /* Private mode can reject storage; theme still works for this page. */
            }
        }

        syncControls(next);
        window.dispatchEvent(new CustomEvent('themechange', { detail: { theme: next } }));
    }

    document.querySelectorAll('[data-theme-toggle]').forEach((button) => {
        button.addEventListener('click', function () {
            applyTheme(currentTheme() === 'dark' ? 'light' : 'dark', true);
        });
    });

    syncControls(currentTheme());
})();
