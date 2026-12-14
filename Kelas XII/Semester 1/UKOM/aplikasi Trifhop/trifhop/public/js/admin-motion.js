/* Trifhop Admin Studio — restrained motion choreography. */
(function () {
    'use strict';

    var reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduceMotion) return;

    function animateCounter(element) {
        var raw = (element.textContent || '').trim();
        var match = raw.match(/^([^\d]*)([\d.]+)(.*)$/);
        if (!match) return;

        var prefix = match[1];
        var target = Number(match[2].replace(/\./g, ''));
        var suffix = match[3];
        if (!Number.isFinite(target) || target < 0) return;

        var formatter;
        try { formatter = new Intl.NumberFormat('id-ID'); } catch (error) { return; }
        var started = 0;
        var duration = 900;

        element.classList.add('is-counting');
        element.textContent = prefix + formatter.format(0) + suffix;

        function frame(now) {
            if (!started) started = now;
            var progress = Math.min((now - started) / duration, 1);
            var eased = 1 - Math.pow(1 - progress, 4);
            element.textContent = prefix + formatter.format(Math.round(target * eased)) + suffix;
            if (progress < 1) {
                window.requestAnimationFrame(frame);
            } else {
                element.classList.remove('is-counting');
            }
        }

        window.requestAnimationFrame(frame);
    }

    function init() {
        document.querySelectorAll('.dash-stat-value').forEach(animateCounter);

        // Re-run the counter when the dashboard is refreshed in place.
        document.querySelectorAll('[data-refresh-dashboard]').forEach(function (button) {
            button.addEventListener('click', function () {
                window.setTimeout(function () {
                    document.querySelectorAll('.dash-stat-value').forEach(animateCounter);
                }, 120);
            });
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init, { once: true });
    } else {
        init();
    }
})();
