(function () {
    'use strict';

    const montant = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 });

    function formatAr(valeur) {
        return montant.format(Math.round(valeur)) + ' Ar';
    }

    function nombre(valeur) {
        const resultat = parseFloat(valeur);
        return isNaN(resultat) ? 0 : resultat;
    }

    function normaliser(texte) {
        return (texte || '')
            .toString()
            .toLowerCase()
            .normalize('NFD')
            .replace(/[\u0300-\u036f]/g, '');
    }

    // ------------------------------------------------------------------
    // Formulaire de consultation : fournisseurs et critère
    // ------------------------------------------------------------------

    const consultationForm = document.querySelector('[data-consultation-form]');

    if (consultationForm) {
        const recherche = consultationForm.querySelector('[data-supplier-search]');
        const options = Array.from(consultationForm.querySelectorAll('.supplier-option'));
        const compteur = consultationForm.querySelector('[data-supplier-count]');
        const resume = consultationForm.querySelector('[data-supplier-summary]');
        const critere = consultationForm.querySelector('[data-critere-select]');
        const critereHint = consultationForm.querySelector('[data-critere-hint]');
        const critereSummary = consultationForm.querySelector('[data-critere-summary]');

        function selectionnes() {
            const coches = consultationForm.querySelectorAll(
                '.supplier-option input[type="checkbox"]:checked:not(:disabled)').length;
            const verrouilles = consultationForm.querySelectorAll(
                '.supplier-option input[type="hidden"][name="fournisseurIds"]').length;
            return coches + verrouilles;
        }

        function mettreAJourCompteur() {
            const total = selectionnes();
            if (compteur) {
                compteur.textContent = String(total);
            }
            if (resume) {
                resume.textContent = String(total);
            }
        }

        if (recherche) {
            recherche.addEventListener('input', function () {
                const terme = normaliser(recherche.value.trim());
                options.forEach(function (option) {
                    const contenu = normaliser(option.dataset.search || option.textContent);
                    option.hidden = terme !== '' && contenu.indexOf(terme) === -1;
                });
            });
        }

        consultationForm.querySelectorAll('.supplier-option input[type="checkbox"]').forEach(function (coche) {
            coche.addEventListener('change', mettreAJourCompteur);
        });

        if (critere) {
            critere.addEventListener('change', function () {
                const option = critere.selectedOptions[0];
                const description = option ? option.dataset.description || '' : '';
                if (critereHint) {
                    critereHint.textContent = description;
                }
                if (critereSummary) {
                    critereSummary.textContent = description;
                }
            });
        }

        mettreAJourCompteur();
    }

    // ------------------------------------------------------------------
    // Formulaire de pro-forma : totaux et estimation
    // ------------------------------------------------------------------

    const proformaForm = document.querySelector('[data-proforma-form]');

    if (proformaForm) {
        const lignes = Array.from(proformaForm.querySelectorAll('[data-proforma-line]'));
        const totalHt = document.getElementById('total-ht');
        const totalTva = document.getElementById('total-tva');
        const totalTtc = document.getElementById('total-ttc');
        const resumeHt = document.getElementById('summary-total-ht');
        const resumeTtc = document.getElementById('summary-total-ttc');
        const resumeEstimation = document.getElementById('summary-estimation');
        const resumeEcart = document.getElementById('summary-ecart');
        const noteInput = proformaForm.querySelector('[data-note-input]');
        const noteEtoiles = proformaForm.querySelector('[data-note-stars]');

        function mettreAJourNote() {
            if (!noteInput || !noteEtoiles) {
                return;
            }
            const valeur = Math.max(0, Math.min(5, Math.round(nombre(noteInput.value))));
            let etoiles = '';
            for (let index = 1; index <= 5; index++) {
                etoiles += index <= valeur ? '★' : '☆';
            }
            noteEtoiles.textContent = etoiles;
        }

        function mettreAJourTotaux() {
            let sommeHt = 0;
            let sommeTva = 0;
            let estimation = 0;

            lignes.forEach(function (ligne) {
                const quantite = nombre(ligne.dataset.quantite);
                const tauxTva = nombre(ligne.dataset.tva);
                const prix = nombre(ligne.querySelector('[data-prix-input]').value);
                const ht = quantite * prix;
                const tva = ht * tauxTva / 100;

                sommeHt += ht;
                sommeTva += tva;
                estimation += nombre(ligne.dataset.estimation);

                const montantLigne = ligne.querySelector('[data-montant-ht]');
                if (montantLigne) {
                    montantLigne.textContent = formatAr(ht);
                }
            });

            const sommeTtc = sommeHt + sommeTva;

            if (totalHt) {
                totalHt.textContent = formatAr(sommeHt);
            }
            if (totalTva) {
                totalTva.textContent = formatAr(sommeTva);
            }
            if (totalTtc) {
                totalTtc.textContent = formatAr(sommeTtc);
            }
            if (resumeHt) {
                resumeHt.textContent = formatAr(sommeHt);
            }
            if (resumeTtc) {
                resumeTtc.textContent = formatAr(sommeTtc);
            }
            if (resumeEstimation) {
                resumeEstimation.textContent = formatAr(estimation);
            }

            if (resumeEcart) {
                if (sommeHt === 0) {
                    resumeEcart.textContent = 'Saisissez les prix pour comparer à l’estimation.';
                    resumeEcart.className = 'budget-state';
                } else if (estimation === 0) {
                    resumeEcart.textContent = 'Aucune estimation disponible sur la demande.';
                    resumeEcart.className = 'budget-state';
                } else if (sommeHt > estimation) {
                    resumeEcart.textContent = 'Surcoût de ' + formatAr(sommeHt - estimation)
                        + ' par rapport à l’estimation.';
                    resumeEcart.className = 'budget-state is-negative';
                } else {
                    resumeEcart.textContent = 'Économie de ' + formatAr(estimation - sommeHt)
                        + ' par rapport à l’estimation.';
                    resumeEcart.className = 'budget-state is-positive';
                }
            }
        }

        proformaForm.addEventListener('input', function (event) {
            if (event.target.matches('[data-prix-input]')) {
                mettreAJourTotaux();
            }
        });

        if (noteInput) {
            noteInput.addEventListener('input', mettreAJourNote);
        }

        mettreAJourTotaux();
        mettreAJourNote();
    }
})();
