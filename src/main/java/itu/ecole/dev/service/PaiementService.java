package itu.ecole.dev.service;

import itu.ecole.dev.dto.FactureVue;
import itu.ecole.dev.dto.PaiementForm;
import itu.ecole.dev.dto.PaiementStatistiques;
import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.PaiementAffectation;
import itu.ecole.dev.entity.PaiementFournisseur;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.ModePaiement;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutAvoir;
import itu.ecole.dev.entity.enums.StatutPaiementFacture;
import itu.ecole.dev.entity.enums.StatutPaiementFournisseur;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.AvoirFournisseurRepository;
import itu.ecole.dev.repository.FactureFournisseurRepository;
import itu.ecole.dev.repository.PaiementAffectationRepository;
import itu.ecole.dev.repository.PaiementFournisseurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class PaiementService {
    private final PaiementFournisseurRepository paiementRepository;
    private final PaiementAffectationRepository affectationRepository;
    private final FactureFournisseurRepository factureRepository;
    private final AvoirFournisseurRepository avoirRepository;

    public PaiementService(PaiementFournisseurRepository paiementRepository,
                           PaiementAffectationRepository affectationRepository,
                           FactureFournisseurRepository factureRepository,
                           AvoirFournisseurRepository avoirRepository) {
        this.paiementRepository = paiementRepository;
        this.affectationRepository = affectationRepository;
        this.factureRepository = factureRepository;
        this.avoirRepository = avoirRepository;
    }

    public List<PaiementFournisseur> rechercher() {
        return paiementRepository.findAllDetails();
    }

    public PaiementStatistiques statistiques() {
        List<PaiementFournisseur> paiements = rechercher();
        long valides = paiements.stream()
                .filter(p -> p.getStatut() == StatutPaiementFournisseur.VALIDE).count();
        long annules = paiements.stream()
                .filter(p -> p.getStatut() == StatutPaiementFournisseur.ANNULE).count();
        BigDecimal verse = paiements.stream()
                .filter(p -> p.getStatut() == StatutPaiementFournisseur.VALIDE)
                .map(p -> valeur(p.getMontantTotalVerse()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PaiementStatistiques(paiements.size(), valides, annules, verse);
    }

    public PaiementFournisseur trouver(Integer id) {
        return paiementRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Ce paiement fournisseur n'existe pas."));
    }

    public FactureVue vue(FactureFournisseur facture) {
        BigDecimal paye = affectationRepository.sommeAffecteeParFacture(facture.getId());
        BigDecimal avoirs = avoirRepository.sommeImputeeParFacture(facture.getId(), StatutAvoir.IMPUTE);
        return new FactureVue(facture, paye, avoirs);
    }

    public List<FactureVue> facturesPayables() {
        return factureRepository.findPayables(
                        List.of(StatutValidationFacture.VALIDEE, StatutValidationFacture.EXCEPTION_AUTORISEE),
                        StatutPaiementFacture.SOLDEE)
                .stream().map(this::vue).filter(FactureVue::isPayable).toList();
    }

    public PaiementForm preparerFormulaire() {
        PaiementForm form = new PaiementForm();
        form.setDatePaiement(LocalDate.now());
        form.setModePaiement(ModePaiement.VIREMENT);
        return form;
    }

    public PaiementForm preparerFormulaire(Integer factureId) {
        PaiementForm form = preparerFormulaire();
        if (factureId == null) return form;
        FactureFournisseur facture = factureRepository.findById(factureId)
                .orElseThrow(() -> new BusinessException("Cette facture n'existe pas."));
        FactureVue vue = vue(facture);
        if (!vue.isPayable()) {
            throw new BusinessException("Cette facture n'est pas payable ou son solde est nul.");
        }
        form.setFournisseurId(facture.getFournisseur().getId());
        PaiementForm.Affectation affectation = new PaiementForm.Affectation();
        affectation.setFactureId(facture.getId());
        affectation.setMontantAffecte(vue.getSolde());
        form.getAffectations().add(affectation);
        form.setMontantTotalVerse(vue.getSolde());
        return form;
    }

    @Transactional
    public PaiementFournisseur creer(Utilisateur finance, PaiementForm form) {
        verifierFinance(finance);
        validerFormulaire(form);

        Map<Integer, BigDecimal> montants = new HashMap<>();
        for (PaiementForm.Affectation affectation : form.getAffectations()) {
            if (affectation == null || affectation.getFactureId() == null) continue;
            BigDecimal montant = valeur(affectation.getMontantAffecte());
            if (montant.signum() <= 0) continue;
            if (montants.putIfAbsent(affectation.getFactureId(), montant) != null) {
                throw new BusinessException("Une même facture ne peut être affectée qu'une seule fois.");
            }
        }
        if (montants.isEmpty()) {
            throw new BusinessException("Affectez le paiement à au moins une facture.");
        }

        Map<Integer, FactureFournisseur> factures = new HashMap<>();
        for (Integer factureId : montants.keySet()) {
            factures.put(factureId, factureRepository.findById(factureId)
                    .orElseThrow(() -> new BusinessException("Une facture sélectionnée n'existe pas.")));
        }

        Fournisseur fournisseur = factures.values().iterator().next().getFournisseur();
        boolean memeFournisseur = factures.values().stream()
                .allMatch(f -> Objects.equals(f.getFournisseur().getId(), fournisseur.getId()));
        if (!memeFournisseur) {
            throw new BusinessException("Toutes les factures d'un paiement doivent concerner le même fournisseur.");
        }
        if (form.getFournisseurId() != null && !Objects.equals(form.getFournisseurId(), fournisseur.getId())) {
            throw new BusinessException("Le fournisseur du paiement ne correspond pas aux factures sélectionnées.");
        }

        BigDecimal totalAffecte = BigDecimal.ZERO;
        for (Map.Entry<Integer, BigDecimal> entree : montants.entrySet()) {
            FactureFournisseur facture = factures.get(entree.getKey());
            if (!facture.isPayable()) {
                throw new BusinessException("La facture " + facture.getNumeroInterne()
                        + " n'est pas validée pour le paiement.");
            }
            FactureVue vue = vue(facture);
            if (!vue.isPayable()) {
                throw new BusinessException("La facture " + facture.getNumeroInterne() + " est déjà soldée.");
            }
            BigDecimal montant = entree.getValue().setScale(2, RoundingMode.HALF_UP);
            if (montant.compareTo(vue.getSolde()) > 0) {
                throw new BusinessException("Le montant affecté à la facture " + facture.getNumeroInterne()
                        + " dépasse son solde de " + vue.getSolde() + " Ar.");
            }
            entree.setValue(montant);
            totalAffecte = totalAffecte.add(montant);
        }

        BigDecimal totalVerse = valeur(form.getMontantTotalVerse()).setScale(2, RoundingMode.HALF_UP);
        if (totalVerse.signum() == 0) {
            totalVerse = totalAffecte;
        }
        if (totalVerse.compareTo(totalAffecte) != 0) {
            throw new BusinessException("Le montant total versé doit correspondre à la somme des affectations.");
        }

        PaiementFournisseur paiement = new PaiementFournisseur();
        paiement.setNumeroReglement(paiementRepository.prochainNumero());
        paiement.setFournisseur(fournisseur);
        paiement.setDatePaiement(form.getDatePaiement());
        paiement.setModePaiement(form.getModePaiement());
        paiement.setReferenceBancaire(form.getReferenceBancaire() == null
                || form.getReferenceBancaire().isBlank() ? null : form.getReferenceBancaire().trim());
        paiement.setMontantTotalVerse(totalVerse);
        paiement.setUtilisateur(finance);
        paiement.setStatut(StatutPaiementFournisseur.VALIDE);

        for (Map.Entry<Integer, BigDecimal> entree : montants.entrySet()) {
            PaiementAffectation affectation = new PaiementAffectation();
            affectation.setFactureFournisseur(factures.get(entree.getKey()));
            affectation.setMontantAffecte(entree.getValue());
            paiement.addAffectation(affectation);
        }

        PaiementFournisseur enregistre = paiementRepository.saveAndFlush(paiement);
        rafraichirFactures(factures.keySet());
        return enregistre;
    }

    @Transactional
    public PaiementFournisseur annuler(Integer id, Utilisateur finance) {
        verifierFinance(finance);
        PaiementFournisseur paiement = trouver(id);
        if (paiement.getStatut() == StatutPaiementFournisseur.ANNULE) {
            throw new BusinessException("Ce paiement est déjà annulé.");
        }
        if (!paiement.getAffectations().isEmpty()) {
            throw new BusinessException("Un paiement affecté à une facture ne peut pas être annulé.");
        }
        paiement.setStatut(StatutPaiementFournisseur.ANNULE);
        return paiementRepository.save(paiement);
    }

    public boolean peutGerer(Utilisateur utilisateur) {
        return estFinance(utilisateur);
    }

    public boolean peutAnnuler(PaiementFournisseur paiement, Utilisateur utilisateur) {
        return estFinance(utilisateur)
                && paiement.getStatut() == StatutPaiementFournisseur.VALIDE
                && paiement.getAffectations().isEmpty();
    }

    private void rafraichirFactures(Set<Integer> factureIds) {
        for (Integer factureId : factureIds) {
            FactureFournisseur facture = factureRepository.findById(factureId).orElse(null);
            if (facture == null) continue;
            BigDecimal paye = valeur(affectationRepository.sommeAffecteeParFacture(factureId));
            BigDecimal avoirs = valeur(avoirRepository.sommeImputeeParFacture(factureId, StatutAvoir.IMPUTE));
            BigDecimal couverture = paye.add(avoirs);
            StatutPaiementFacture statut;
            if (facture.getMontantTtc() != null
                    && couverture.compareTo(facture.getMontantTtc()) >= 0
                    && facture.getMontantTtc().signum() > 0) {
                statut = StatutPaiementFacture.SOLDEE;
            } else if (couverture.signum() > 0) {
                statut = StatutPaiementFacture.PARTIELLEMENT_PAYEE;
            } else {
                statut = StatutPaiementFacture.A_PAYER;
            }
            facture.setMontantRegle(paye);
            facture.setStatutPaiement(statut);
            factureRepository.save(facture);
        }
    }

    private void validerFormulaire(PaiementForm form) {
        if (form == null || form.getDatePaiement() == null || form.getModePaiement() == null
                || form.getAffectations() == null) {
            throw new BusinessException("Complétez les informations obligatoires du paiement.");
        }
        if (form.getDatePaiement().isAfter(LocalDate.now())) {
            throw new BusinessException("La date de paiement ne peut pas être future.");
        }
        if (form.getReferenceBancaire() != null && form.getReferenceBancaire().length() > 100) {
            throw new BusinessException("La référence bancaire est limitée à 100 caractères.");
        }
    }

    private boolean estFinance(Utilisateur utilisateur) {
        return utilisateur != null && (utilisateur.getRole() == RoleUtilisateur.FINANCE
                || utilisateur.getRole() == RoleUtilisateur.DIRECTEUR);
    }

    private void verifierFinance(Utilisateur utilisateur) {
        if (!estFinance(utilisateur)) {
            throw new BusinessException("Cette action est réservée au rôle Finance.");
        }
    }

    private BigDecimal valeur(BigDecimal montant) {
        return montant == null ? BigDecimal.ZERO : montant;
    }
}
