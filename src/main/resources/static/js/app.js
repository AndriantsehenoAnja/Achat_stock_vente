(function () {
    'use strict';

    const shell = document.querySelector('.app-shell');
    const toggle = document.querySelector('[data-menu-toggle]');

    if (shell && toggle) {
        toggle.addEventListener('click', function () {
            shell.classList.toggle('sidebar-open');
        });

        shell.querySelectorAll('.nav-link').forEach(function (link) {
            link.addEventListener('click', function () {
                shell.classList.remove('sidebar-open');
            });
        });
    }

    document.querySelectorAll('[data-dismiss-alert]').forEach(function (button) {
        button.addEventListener('click', function () {
            const alert = button.closest('.alert');
            if (alert) {
                alert.remove();
            }
        });
    });

    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
        form.addEventListener('submit', function (event) {
            if (!window.confirm(form.dataset.confirm)) {
                event.preventDefault();
            }
        });
    });
})();
