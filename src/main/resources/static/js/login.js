(function () {
    'use strict';

    const username = document.getElementById('username');
    const password = document.getElementById('password');
    const comptes = document.querySelectorAll('[data-demo-matricule]');

    if (!username || !password) {
        return;
    }

    comptes.forEach(function (compte) {
        compte.addEventListener('click', function () {
            username.value = compte.dataset.demoMatricule;
            password.value = compte.dataset.demoPassword;

            comptes.forEach(function (autre) {
                autre.classList.remove('is-selected');
            });
            compte.classList.add('is-selected');
            password.focus();
        });
    });
})();
