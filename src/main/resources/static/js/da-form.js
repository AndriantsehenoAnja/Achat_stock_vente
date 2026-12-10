(function () {
    'use strict';

    const form = document.querySelector('[data-da-form]');
    if (!form) {
        return;
    }

    const linesContainer = form.querySelector('[data-lines]');
    const template = document.getElementById('ligne-template');
    const addButton = form.querySelector('[data-add-line]');
    const centreSelect = form.querySelector('[data-centre-select]');
    const totalHt = document.getElementById('total-ht');
    const totalTva = document.getElementById('total-tva');
    const totalTtc = document.getElementById('total-ttc');
    const budgetCentre = document.getElementById('budget-centre');
    const budgetState = document.getElementById('budget-state');
    const lineCount = document.getElementById('nombre-lignes');

    const montant = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 });

    function formatAr(valeur) {
        return montant.format(Math.round(valeur)) + ' Ar';
    }

    function lignes() {
        return Array.from(linesContainer.querySelectorAll('[data-line]'));
    }

    function reindexer() {
        lignes().forEach(function (ligne, index) {
            ligne.querySelectorAll('[data-name]').forEach(function (champ) {
                const nom = champ.dataset.name;
                champ.name = 'lignes[' + index + '].' + nom;
                champ.id = 'lignes' + index + '.' + nom;
            });
        });
        if (lineCount) {
            lineCount.textContent = String(lignes().length);
        }
    }

    function valeursLigne(ligne) {
        const article = ligne.querySelector('[data-name="articleId"]');
        const quantite = ligne.querySelector('[data-name="quantiteDemandee"]');
        const prix = ligne.querySelector('[data-name="prixEstimeUnitaire"]');

        const qte = parseFloat(quantite && quantite.value ? quantite.value : '0') || 0;
        const pu = parseFloat(prix && prix.value ? prix.value : '0') || 0;
        const option = article && article.selectedOptions ? article.selectedOptions[0] : null;
        const tva = option && option.dataset.tva ? parseFloat(option.dataset.tva) : 20;
        const ht = qte * pu;

        return {
            ht: ht,
            tva: isNaN(tva) ? 20 : tva,
            ttc: ht * (1 + (isNaN(tva) ? 20 : tva) / 100)
        };
    }

    function mettreAJourBudget(total) {
        if (!budgetCentre || !budgetState) {
            return;
        }

        const option = centreSelect && centreSelect.selectedOptions ? centreSelect.selectedOptions[0] : null;
        const budget = option && option.dataset.budget ? parseFloat(option.dataset.budget) : null;

        if (budget === null || isNaN(budget)) {
            budgetCentre.textContent = '—';
            budgetState.textContent = 'Sélectionnez un centre de coût pour vérifier le budget.';
            budgetState.className = 'budget-state';
            return;
        }

        budgetCentre.textContent = formatAr(budget);

        if (total > budget) {
            budgetState.textContent = 'Dépassement de ' + formatAr(total - budget) + ' par rapport au budget du centre.';
            budgetState.className = 'budget-state is-negative';
        } else {
            budgetState.textContent = 'Budget suffisant — reste ' + formatAr(budget - total) + '.';
            budgetState.className = 'budget-state is-positive';
        }
    }

    function mettreAJourTotaux() {
        let sommeHt = 0;
        let sommeTva = 0;
        let sommeTtc = 0;

        lignes().forEach(function (ligne) {
            const valeurs = valeursLigne(ligne);
            sommeHt += valeurs.ht;
            sommeTva += valeurs.ht * valeurs.tva / 100;
            sommeTtc += valeurs.ttc;

            const totalLigne = ligne.querySelector('[data-line-total]');
            if (totalLigne) {
                totalLigne.textContent = formatAr(valeurs.ht);
            }
        });

        if (totalHt) {
            totalHt.textContent = formatAr(sommeHt);
        }
        if (totalTva) {
            totalTva.textContent = formatAr(sommeTva);
        }
        if (totalTtc) {
            totalTtc.textContent = formatAr(sommeTtc);
        }

        mettreAJourBudget(sommeHt);
    }

    function nettoyerLignesVides() {
        lignes().forEach(function (ligne) {
            const article = ligne.querySelector('[data-name="articleId"]');
            const quantite = ligne.querySelector('[data-name="quantiteDemandee"]');
            const prix = ligne.querySelector('[data-name="prixEstimeUnitaire"]');

            const vide = (!article || !article.value)
                && (!quantite || !quantite.value)
                && (!prix || !prix.value);

            if (vide && lignes().length > 1) {
                ligne.remove();
            }
        });
        reindexer();
    }

    linesContainer.addEventListener('input', mettreAJourTotaux);
    linesContainer.addEventListener('change', mettreAJourTotaux);

    linesContainer.addEventListener('click', function (event) {
        const bouton = event.target.closest('[data-remove-line]');
        if (!bouton) {
            return;
        }

        const ligne = bouton.closest('[data-line]');
        if (lignes().length > 1) {
            ligne.remove();
        } else {
            ligne.querySelectorAll('select').forEach(function (select) {
                select.value = '';
            });
            ligne.querySelectorAll('input').forEach(function (input) {
                input.value = '';
            });
        }

        reindexer();
        mettreAJourTotaux();
    });

    if (addButton && template) {
        addButton.addEventListener('click', function () {
            const clone = template.content.firstElementChild.cloneNode(true);
            linesContainer.appendChild(clone);
            reindexer();
            mettreAJourTotaux();
            const select = clone.querySelector('select');
            if (select) {
                select.focus();
            }
        });
    }

    if (centreSelect) {
        centreSelect.addEventListener('change', mettreAJourTotaux);
    }

    form.addEventListener('submit', nettoyerLignesVides);

    reindexer();
    mettreAJourTotaux();
})();
