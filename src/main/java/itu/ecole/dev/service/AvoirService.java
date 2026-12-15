package itu.ecole.dev.service;

import itu.ecole.dev.dto.AvoirForm;
import itu.ecole.dev.dto.AvoirStatistiques;
import itu.ecole.dev.dto.FactureVue;
import itu.ecole.dev.entity.AvoirFournisseur;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.RetourFournisseur;
import itu.ecole.dev.entity.RetourFournisseurLigne;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutAvoir;
import itu.ecole.dev.entity.enums.StatutPaiementFacture;
import itu.ecole.dev.entity.enums.StatutRetourFournisseur;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.AvoirFournisseurRepository;
import itu.ecole.dev.repository.FactureFournisseurRepository;
import itu.ecole.dev.repository.FournisseurRepository;
import itu.ecole.dev.repository.PaiementAffectationRepository;
import itu.ecole.dev.repository.RetourFournisseurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class AvoirService {
    private static final BigDecimal CENT = new BigDecimal("100");

    private final AvoirFournisseurRepository avoirRepository;
    private final RetourFournisseurRepository retourRepository;
    private final FactureFournisseurRepository factureRepository;
    private final PaiementAffectationRepository affectationRepository;
    private final FournisseurRepository fournisseurRepository;

    public AvoirService(AvoirFournisseurRepository avoirRepository,
                        RetourFournisseurRepository retourRepository,
                        FactureFournisseurRepository factureRepository,
                        PaiementAffectationRepository affectationRepository,
                        FournisseurRepository fournisseurRepository) {
        this.avoirRepository = avoirRepository;
        this.retourRepository = retourRepository;
        this.factureRepository = factureRepository;
        this.affectationRepository = affectationRepository;
        this.fournisseurRepository = fournisseurRepository;
    }

    public List<AvoirFournisseur> rechercher() {
        return avoirRepository.findAllDetails();
    }

    public AvoirStatistiques statistiques() {
        List<AvoirFournisseur> avoirs = rechercher();
        long disponibles = avoirs.stream()
                .filter(a -> a.getStatut() == StatutAvoir.DISPONIBLE).count();
        long imputes = avoirs.stream()
                .filter(a -> a.getStatut() == StatutAvoir.IMPUTE).count();
        long annules = avoirs.stream()
                .filter(a -> a.getStatut() == StatutAvoir.ANNULE).count();
        BigDecimal montantDisponible = avoirs.stream()
                .filter(a -> a.getStatut() == StatutAvoir.DISPONIBLE)
                .map(a -> valeur(a.getMontantTtc()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new AvoirStatistiques(avoirs.size(), disponibles, imputes, annules, montantDisponible);
    }

    public AvoirFournisseur trouver(Integer id) {
        return avoirRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cet avoir fournisseur n'existe pas."));
    }

    public List<RetourFournisseur> retoursValides() {
        return retourRepository.findDetailsByStatut(StatutRetourFournisseur.VALIDE);
    }

    public List<FactureVue> facturesImputables() {
        return factureRepository.findPayables(
                        List.of(StatutValidationFacture.VALIDEE, StatutValidationFacture.EXCEPTION_AUTORISEE),
                        StatutPaiementFacture.SOLDEE)
                .stream().map(this::vue).filter(FactureVue::isPayable).toList();
    }

    public List<FactureVue> facturesImputables(AvoirFournisseur avoir) {
        return facturesImputables().stream()
                .filter(v -> Objects.equals(v.getFacture().getFournisseur().getId(),
                        avoir.getFournisseur().getId()))
                .toList();
    }

    public List<Fournisseur> fournisseursActifs() {
        return fournisseurRepository.findByActifTrue().stream()
                .sorted(Comparator.comparing(Fournisseur::getRaisonSociale)).toList();
    }

    public FactureVue vue(FactureFournisseur facture) {
        BigDecimal paye = affectationRepository.sommeAffecteeParFacture(facture.getId());
        BigDecimal avoirs = avoirRepository.sommeImputeeParFacture(facture.getId(), StatutAvoir.IMPUTE);
        return new FactureVue(facture, paye, avoirs);
    }

    public AvoirForm preparerFormulaire() {
        AvoirForm form = new AvoirForm();
        form.setDateAvoir(LocalDate.now());
        return form;
    }

    public AvoirForm preparerFormulaire(Integer retourId, Integer factureId) {
        AvoirForm form = preparerFormulaire();
        if (retourId != null) {
            RetourFournisseur retour = retourRepository.findDetailById(retourId)
                    .orElseThrow(() -> new BusinessException("Ce retour fournisseur n'existe pas."));
            if (retour.getStatut() != StatutRetourFournisseur.VALIDE) {
                throw new BusinessException("Seul un retour validé peut générer un avoir.");
            }
            form.setRetourId(retour.getId());
            form.setFournisseurId(retour.getFournisseur().getId());
            form.setMontantTtc(montantDuRetour(retour));
            if (retour.getReception() != null) {
                factureRepository.findByBonCommandeId(retour.getReception().getBonCommande().getId())
                        .filter(f -> vue(f).isPayable())
                        .ifPresent(f -> form.setFactureOrigineId(f.getId()));
            }
        }
        if (factureId != null) {
            FactureFournisseur facture = factureRepository.findById(factureId)
                    .orElseThrow(() -> new BusinessException("Cette facture n'existe pas."));
            FactureVue vue = vue(facture);
            if (!vue.isPayable()) {
                throw new BusinessException("Cette facture n'est pas imputable.");
            }
            form.setFactureOrigineId(facture.getId());
            if (form.getFournisseurId() == null) {
                form.setFournisseurId(facture.getFournisseur().getId());
            }
            if (form.getMontantTtc() == null) {
                form.setMontantTtc(vue.getSolde());
            }
        }
        return form;
    }

    @Transactional
    public AvoirFournisseur creer(Utilisateur finance, AvoirForm form) {
        verifierFinance(finance);
        if (form == null || form.getDateAvoir() == null || form.getMontantTtc() == null) {
            throw new BusinessException("Complétez la date et le montant de l'avoir.");
        }
        BigDecimal montant = form.getMontantTtc().setScale(2, RoundingMode.HALF_UP);
        if (montant.signum() <= 0) {
            throw new BusinessException("Le montant de l'avoir doit être strictement positif.");
        }

        RetourFournisseur retour = form.getRetourId() == null ? null
                : retourRepository.findDetailById(form.getRetourId())
                .orElseThrow(() -> new BusinessException("Ce retour fournisseur n'existe pas."));
        if (retour != null && retour.getStatut() != StatutRetourFournisseur.VALIDE) {
            throw new BusinessException("Seul un retour validé peut générer un avoir.");
        }

        FactureFournisseur facture = form.getFactureOrigineId() == null ? null
                : factureRepository.findDetailById(form.getFactureOrigineId())
                .orElseThrow(() -> new BusinessException("Cette facture n'existe pas."));
        if (facture != null && (facture.getStatutValidation() != StatutValidationFacture.VALIDEE
                && facture.getStatutValidation() != StatutValidationFacture.EXCEPTION_AUTORISEE)) {
            throw new BusinessException("La facture d'origine doit être validée.");
        }

        Fournisseur fournisseur = determinerFournisseur(form, retour, facture);
        if (facture != null && !Objects.equals(facture.getFournisseur().getId(), fournisseur.getId())) {
            throw new BusinessException("La facture et le fournisseur de l'avoir ne correspondent pas.");
        }
        if (retour != null && !Objects.equals(retour.getFournisseur().getId(), fournisseur.getId())) {
            throw new BusinessException("Le retour et le fournisseur de l'avoir ne correspondent pas.");
        }
        if (retour != null && facture != null && facture.getBonCommande() != null
                && retour.getReception() != null
                && !Objects.equals(retour.getReception().getBonCommande().getId(),
                        facture.getBonCommande().getId())) {
            throw new BusinessException("Le retour et la facture ne concernent pas le même bon de commande.");
        }

        AvoirFournisseur avoir = new AvoirFournisseur();
        avoir.setNumero(avoirRepository.prochainNumero());
        avoir.setFournisseur(fournisseur);
        avoir.setRetourFournisseur(retour);
        avoir.setFactureOrigine(facture);
        avoir.setDateAvoir(form.getDateAvoir());
        avoir.setMontantTtc(montant);
        avoir.setStatut(StatutAvoir.DISPONIBLE);

        if (facture != null) {
            verifierSoldeDisponible(facture, montant);
            avoir.setStatut(StatutAvoir.IMPUTE);
        }

        AvoirFournisseur enregistre = avoirRepository.saveAndFlush(avoir);
        if (facture != null) {
            rafraichirFacture(facture.getId());
        }
        return enregistre;
    }

    @Transactional
    public AvoirFournisseur imputer(Integer id, Utilisateur finance, Integer factureId) {
        verifierFinance(finance);
        AvoirFournisseur avoir = trouver(id);
        if (avoir.getStatut() != StatutAvoir.DISPONIBLE) {
            throw new BusinessException("Seul un avoir disponible peut être imputé.");
        }
        if (factureId == null) {
            throw new BusinessException("Sélectionnez la facture à laquelle imputer l'avoir.");
        }
        FactureFournisseur facture = factureRepository.findDetailById(factureId)
                .orElseThrow(() -> new BusinessException("Cette facture n'existe pas."));
        if (!facture.isPayable()) {
            throw new BusinessException("La facture sélectionnée n'est pas validée.");
        }
        if (!Objects.equals(facture.getFournisseur().getId(), avoir.getFournisseur().getId())) {
            throw new BusinessException("L'avoir et la facture doivent concerner le même fournisseur.");
        }
        verifierSoldeDisponible(facture, avoir.getMontantTtc());
        avoir.setFactureOrigine(facture);
        avoir.setStatut(StatutAvoir.IMPUTE);
        AvoirFournisseur enregistre = avoirRepository.saveAndFlush(avoir);
        rafraichirFacture(facture.getId());
        return enregistre;
    }

    @Transactional
    public AvoirFournisseur annuler(Integer id, Utilisateur finance) {
        verifierFinance(finance);
        AvoirFournisseur avoir = trouver(id);
        if (avoir.getStatut() == StatutAvoir.ANNULE) {
            throw new BusinessException("Cet avoir est déjà annulé.");
        }
        Integer factureId = avoir.getFactureOrigine() == null ? null : avoir.getFactureOrigine().getId();
        avoir.setStatut(StatutAvoir.ANNULE);
        AvoirFournisseur enregistre = avoirRepository.saveAndFlush(avoir);
        if (factureId != null) {
            rafraichirFacture(factureId);
        }
        return enregistre;
    }

    public boolean peutGerer(Utilisateur utilisateur) {
        return estFinance(utilisateur);
    }

    public boolean peutImputer(AvoirFournisseur avoir, Utilisateur utilisateur) {
        return estFinance(utilisateur) && avoir.getStatut() == StatutAvoir.DISPONIBLE;
    }

    public boolean peutAnnuler(AvoirFournisseur avoir, Utilisateur utilisateur) {
        return estFinance(utilisateur) && avoir.getStatut() != StatutAvoir.ANNULE;
    }

    private Fournisseur determinerFournisseur(AvoirForm form, RetourFournisseur retour,
                                              FactureFournisseur facture) {
        if (retour != null) return retour.getFournisseur();
        if (facture != null) return facture.getFournisseur();
        if (form.getFournisseurId() == null) {
            throw new BusinessException("Sélectionnez un fournisseur, un retour ou une facture.");
        }
        return fournisseurRepository.findById(form.getFournisseurId())
                .orElseThrow(() -> new BusinessException("Ce fournisseur n'existe pas."));
    }

    private BigDecimal montantDuRetour(RetourFournisseur retour) {
        BigDecimal total = BigDecimal.ZERO;
        for (RetourFournisseurLigne ligne : retour.getLignes()) {
            BonCommandeLigne bcLigne = ligne.getBonCommandeLigne();
            if (bcLigne == null || bcLigne.getPrixUnitaireHt() == null) continue;
            BigDecimal ht = ligne.getQuantiteRetournee().multiply(bcLigne.getPrixUnitaireHt())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal tva = ht.multiply(valeur(bcLigne.getTauxTva()))
                    .divide(CENT, 2, RoundingMode.HALF_UP);
            total = total.add(ht).add(tva);
        }
        return total;
    }

    private void verifierSoldeDisponible(FactureFournisseur facture, BigDecimal montant) {
        BigDecimal dejaImpute = valeur(avoirRepository.sommeImputeeParFacture(
                facture.getId(), StatutAvoir.IMPUTE));
        BigDecimal disponible = valeur(facture.getMontantTtc())
                .subtract(valeur(affectationRepository.sommeAffecteeParFacture(facture.getId())))
                .subtract(dejaImpute);
        if (montant.compareTo(disponible) > 0) {
            throw new BusinessException("Le montant de l'avoir dépasse le solde imputable de la facture ("
                    + disponible + " Ar).");
        }
    }

    private void rafraichirFacture(Integer factureId) {
        FactureFournisseur facture = factureRepository.findById(factureId).orElse(null);
        if (facture == null) return;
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
