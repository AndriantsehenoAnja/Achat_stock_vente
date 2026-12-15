package itu.ecole.dev.service;

import itu.ecole.dev.dto.FactureForm;
import itu.ecole.dev.dto.FactureStatistiques;
import itu.ecole.dev.dto.FactureVue;
import itu.ecole.dev.entity.AvoirFournisseur;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.entity.FactureFournisseurLigne;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.PaiementAffectation;
import itu.ecole.dev.entity.ReceiptLine;
import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutAvoir;
import itu.ecole.dev.entity.enums.StatutPaiementFacture;
import itu.ecole.dev.entity.enums.StatutRapprochement;
import itu.ecole.dev.entity.enums.StatutReception;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.AvoirFournisseurRepository;
import itu.ecole.dev.repository.BonCommandeRepository;
import itu.ecole.dev.repository.FactureFournisseurRepository;
import itu.ecole.dev.repository.PaiementAffectationRepository;
import itu.ecole.dev.repository.ReceptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class FactureService {
    private static final BigDecimal CENT = new BigDecimal("100");
    private static final BigDecimal TOLERANCE_MAX = new BigDecimal("100.00");

    private final FactureFournisseurRepository factureRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final ReceptionRepository receptionRepository;
    private final PaiementAffectationRepository paiementAffectationRepository;
    private final AvoirFournisseurRepository avoirRepository;

    public FactureService(FactureFournisseurRepository factureRepository,
                          BonCommandeRepository bonCommandeRepository,
                          ReceptionRepository receptionRepository,
                          PaiementAffectationRepository paiementAffectationRepository,
                          AvoirFournisseurRepository avoirRepository) {
        this.factureRepository = factureRepository;
        this.bonCommandeRepository = bonCommandeRepository;
        this.receptionRepository = receptionRepository;
        this.paiementAffectationRepository = paiementAffectationRepository;
        this.avoirRepository = avoirRepository;
    }

    public List<FactureVue> rechercher() {
        return factureRepository.findAllDetails().stream().map(this::vue).toList();
    }

    public FactureStatistiques statistiques() {
        List<FactureVue> vues = rechercher();
        long enControle = vues.stream()
                .filter(v -> v.getFacture().getStatutValidation() == StatutValidationFacture.EN_CONTROLE)
                .count();
        long bloquees = vues.stream()
                .filter(v -> v.getFacture().getStatutValidation() == StatutValidationFacture.BLOQUEE_ECART)
                .count();
        long validees = vues.stream()
                .filter(v -> v.getFacture().getStatutValidation() == StatutValidationFacture.VALIDEE)
                .count();
        long soldees = vues.stream().filter(FactureVue::isSoldee).count();
        BigDecimal montantDu = vues.stream().filter(FactureVue::isPayable)
                .map(FactureVue::getSolde)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new FactureStatistiques(vues.size(), enControle, bloquees, validees, soldees, montantDu);
    }

    public List<BonCommande> bonsCommandeFacturables() {
        return bonCommandeRepository.findFacturables(StatutReception.VALIDEE);
    }

    public FactureFournisseur trouver(Integer id) {
        return factureRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette facture fournisseur n'existe pas."));
    }

    public BonCommande bonCommande(Integer id) {
        return bonCommandeRepository.findWithLinesById(id)
                .orElseThrow(() -> new BusinessException("Ce bon de commande n'existe pas."));
    }

    public List<PaiementAffectation> paiements(FactureFournisseur facture) {
        return paiementAffectationRepository.findDetailsByFactureId(facture.getId());
    }

    public List<AvoirFournisseur> avoirs(FactureFournisseur facture) {
        return avoirRepository.findByFactureOrigineIdOrderByDateAvoirDesc(facture.getId());
    }

    public FactureVue vue(FactureFournisseur facture) {
        BigDecimal paye = paiementAffectationRepository.sommeAffecteeParFacture(facture.getId());
        BigDecimal avoirs = avoirRepository.sommeImputeeParFacture(facture.getId(), StatutAvoir.IMPUTE);
        return new FactureVue(facture, paye, avoirs);
    }

    public List<FactureVue> facturesPayables() {
        return factureRepository.findPayables(
                        List.of(StatutValidationFacture.VALIDEE, StatutValidationFacture.EXCEPTION_AUTORISEE),
                        StatutPaiementFacture.SOLDEE)
                .stream().map(this::vue).filter(FactureVue::isPayable).toList();
    }

    public FactureForm preparerFormulaire(Integer bonCommandeId) {
        BonCommande bc = chargerBonCommandeFacturable(bonCommandeId);
        Map<Integer, BigDecimal> acceptees = quantitesAcceptees(bc.getId());
        FactureForm form = new FactureForm();
        form.setBonCommandeId(bc.getId());
        form.setDateFacture(LocalDate.now());
        form.setDateEcheance(LocalDate.now().plusDays(30));
        for (BonCommandeLigne bcLigne : bc.getLignes()) {
            BigDecimal acceptee = acceptees.getOrDefault(bcLigne.getId(), BigDecimal.ZERO);
            if (acceptee.signum() <= 0) continue;
            FactureForm.Ligne ligne = new FactureForm.Ligne();
            ligne.setBonCommandeLigneId(bcLigne.getId());
            ligne.setQuantiteFacturee(acceptee);
            ligne.setPrixUnitaireHt(bcLigne.getPrixUnitaireHt());
            ligne.setTauxTva(bcLigne.getTauxTva());
            form.getLignes().add(ligne);
        }
        if (form.getLignes().isEmpty()) {
            throw new BusinessException("Aucune quantité acceptée ne peut être facturée pour ce bon de commande.");
        }
        return form;
    }

    public FactureForm formulaireDepuis(FactureFournisseur facture) {
        FactureForm form = new FactureForm();
        form.setBonCommandeId(facture.getBonCommande() == null ? null : facture.getBonCommande().getId());
        form.setNumeroFactureFournisseur(facture.getNumeroFactureFournisseur());
        form.setDateFacture(facture.getDateFacture());
        form.setDateEcheance(facture.getDateEcheance());
        for (FactureFournisseurLigne ligne : facture.getLignes()) {
            if (ligne.getBonCommandeLigne() == null) continue;
            FactureForm.Ligne saisie = new FactureForm.Ligne();
            saisie.setBonCommandeLigneId(ligne.getBonCommandeLigne().getId());
            saisie.setQuantiteFacturee(ligne.getQuantiteFacturee());
            saisie.setPrixUnitaireHt(ligne.getPrixUnitaireHt());
            saisie.setTauxTva(ligne.getTauxTva());
            form.getLignes().add(saisie);
        }
        return form;
    }

    @Transactional
    public FactureFournisseur creer(Utilisateur finance, FactureForm form) {
        verifierFinance(finance);
        validerFormulaire(form);
        BonCommande bc = chargerBonCommandeFacturable(form.getBonCommandeId());
        if (factureRepository.existsByBonCommandeId(bc.getId())) {
            throw new BusinessException("Une facture existe déjà pour ce bon de commande.");
        }
        FactureFournisseur facture = new FactureFournisseur();
        facture.setNumeroInterne(factureRepository.prochainNumero());
        facture.setFournisseur(bc.getFournisseur());
        facture.setBonCommande(bc);
        facture.setStatutValidation(StatutValidationFacture.EN_CONTROLE);
        facture.setStatutPaiement(StatutPaiementFacture.A_PAYER);
        facture.setMontantRegle(BigDecimal.ZERO);
        construire(facture, bc, form);
        return factureRepository.save(facture);
    }

    @Transactional
    public FactureFournisseur modifier(Integer id, Utilisateur finance, FactureForm form) {
        verifierFinance(finance);
        validerFormulaire(form);
        FactureFournisseur facture = trouver(id);
        if (!estModifiable(facture)) {
            throw new BusinessException("Une facture validée ne peut plus être modifiée.");
        }
        if (facture.getBonCommande() == null
                || !Objects.equals(facture.getBonCommande().getId(), form.getBonCommandeId())) {
            throw new BusinessException("Le bon de commande d'origine de la facture ne peut pas être modifié.");
        }
        construire(facture, facture.getBonCommande(), form);
        return factureRepository.save(facture);
    }

    @Transactional
    public void supprimer(Integer id, Utilisateur finance) {
        verifierFinance(finance);
        FactureFournisseur facture = trouver(id);
        if (!estModifiable(facture)) {
            throw new BusinessException("Une facture validée ne peut plus être supprimée.");
        }
        if (!paiementAffectationRepository.findByFactureFournisseurId(id).isEmpty()) {
            throw new BusinessException("Cette facture est déjà utilisée par un paiement.");
        }
        if (avoirRepository.existsByFactureOrigineId(id)) {
            throw new BusinessException("Cette facture est déjà liée à un avoir.");
        }
        factureRepository.delete(facture);
    }

    @Transactional
    public FactureFournisseur valider(Integer id, Utilisateur finance) {
        verifierFinance(finance);
        FactureFournisseur facture = trouver(id);
        if (facture.getStatutValidation() == StatutValidationFacture.BLOQUEE_ECART) {
            throw new BusinessException("Des écarts bloquants subsistent : une exception du Directeur est requise.");
        }
        if (facture.getStatutValidation() != StatutValidationFacture.EN_CONTROLE) {
            throw new BusinessException("Cette facture est déjà validée.");
        }
        facture.setStatutValidation(StatutValidationFacture.VALIDEE);
        facture.setDateValidation(OffsetDateTime.now());
        facture.setValideePar(finance);
        facture.setMotifBlocageOuException(null);
        return factureRepository.save(facture);
    }

    @Transactional
    public FactureFournisseur autoriserException(Integer id, Utilisateur directeur, String motif) {
        verifierDirecteur(directeur);
        FactureFournisseur facture = trouver(id);
        if (facture.getStatutValidation() != StatutValidationFacture.BLOQUEE_ECART) {
            throw new BusinessException("Seule une facture bloquée par un écart peut recevoir une exception.");
        }
        if (motif == null || motif.isBlank()) {
            throw new BusinessException("Motivez l'exception accordée à cette facture.");
        }
        facture.setStatutValidation(StatutValidationFacture.EXCEPTION_AUTORISEE);
        facture.setDateValidation(OffsetDateTime.now());
        facture.setValideePar(directeur);
        facture.setMotifBlocageOuException(motif.trim());
        return factureRepository.save(facture);
    }

    public boolean peutGerer(FactureFournisseur facture, Utilisateur utilisateur) {
        return estFinance(utilisateur) && estModifiable(facture);
    }

    public boolean peutValider(FactureFournisseur facture, Utilisateur utilisateur) {
        return estFinance(utilisateur)
                && facture.getStatutValidation() == StatutValidationFacture.EN_CONTROLE;
    }

    public boolean peutAutoriserException(FactureFournisseur facture, Utilisateur utilisateur) {
        return estDirecteur(utilisateur)
                && facture.getStatutValidation() == StatutValidationFacture.BLOQUEE_ECART;
    }

    private void construire(FactureFournisseur facture, BonCommande bc, FactureForm form) {
        String numero = form.getNumeroFactureFournisseur().trim();
        factureRepository.findByFournisseurIdAndNumeroFactureFournisseur(bc.getFournisseur().getId(), numero)
                .filter(autre -> !Objects.equals(autre.getId(), facture.getId()))
                .ifPresent(autre -> {
                    throw new BusinessException("Cette facture fournisseur a déjà été saisie.");
                });

        List<Reception> receptions = receptionRepository.findValideesParBonCommande(
                bc.getId(), StatutReception.VALIDEE);
        if (receptions.isEmpty()) {
            throw new BusinessException("Aucune réception validée ne permet de rapprocher cette facture.");
        }
        Map<Integer, BigDecimal> acceptees = new HashMap<>();
        Map<Integer, ReceiptLine> lignesRecues = new HashMap<>();
        for (Reception reception : receptions) {
            for (ReceiptLine ligne : reception.getLignes()) {
                if (ligne.getQuantiteAcceptee().signum() <= 0) continue;
                Integer bcLigneId = ligne.getBonCommandeLigne().getId();
                acceptees.merge(bcLigneId, ligne.getQuantiteAcceptee(), BigDecimal::add);
                lignesRecues.putIfAbsent(bcLigneId, ligne);
            }
        }

        Map<Integer, FactureForm.Ligne> saisies = new HashMap<>();
        for (FactureForm.Ligne saisie : form.getLignes()) {
            if (saisie == null || saisie.getBonCommandeLigneId() == null
                    || saisies.put(saisie.getBonCommandeLigneId(), saisie) != null) {
                throw new BusinessException("Une ligne de facture est invalide ou dupliquée.");
            }
        }

        List<FactureFournisseurLigne> existantes = new ArrayList<>(facture.getLignes());
        existantes.forEach(facture::removeLigne);

        BigDecimal totalHt = BigDecimal.ZERO;
        BigDecimal totalTva = BigDecimal.ZERO;
        boolean bloque = false;

        for (BonCommandeLigne bcLigne : bc.getLignes()) {
            BigDecimal acceptee = acceptees.getOrDefault(bcLigne.getId(), BigDecimal.ZERO);
            if (acceptee.signum() <= 0) continue;
            FactureForm.Ligne saisie = saisies.get(bcLigne.getId());
            if (saisie == null) {
                throw new BusinessException("Toutes les quantités acceptées doivent être facturées : "
                        + bcLigne.getArticle().getReference() + ".");
            }
            BigDecimal quantite = valeur(saisie.getQuantiteFacturee());
            if (quantite.signum() <= 0) {
                throw new BusinessException("La quantité facturée doit être supérieure à zéro pour "
                        + bcLigne.getArticle().getReference() + ".");
            }
            BigDecimal prix = saisie.getPrixUnitaireHt() == null
                    ? bcLigne.getPrixUnitaireHt() : saisie.getPrixUnitaireHt();
            if (prix.signum() < 0) {
                throw new BusinessException("Le prix unitaire facturé ne peut pas être négatif.");
            }
            BigDecimal tauxTva = saisie.getTauxTva() == null ? bcLigne.getTauxTva() : saisie.getTauxTva();
            if (tauxTva.signum() < 0 || tauxTva.compareTo(CENT) > 0) {
                throw new BusinessException("Le taux de TVA doit être compris entre 0 et 100.");
            }

            FactureFournisseurLigne ligne = new FactureFournisseurLigne();
            ligne.setBonCommandeLigne(bcLigne);
            ligne.setArticle(bcLigne.getArticle());
            ligne.setReceiptLine(lignesRecues.get(bcLigne.getId()));
            ligne.setQuantiteFacturee(quantite.setScale(2, RoundingMode.HALF_UP));
            ligne.setPrixUnitaireHt(prix.setScale(2, RoundingMode.HALF_UP));
            ligne.setTauxTva(tauxTva.setScale(2, RoundingMode.HALF_UP));
            BigDecimal ht = ligne.getQuantiteFacturee().multiply(ligne.getPrixUnitaireHt())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal tva = ht.multiply(ligne.getTauxTva())
                    .divide(CENT, 2, RoundingMode.HALF_UP);
            ligne.setMontantHt(ht);
            ligne.setMontantTva(tva);
            ligne.setMontantTtc(ht.add(tva));
            appliquerRapprochement(ligne, bcLigne, acceptee, bc.getFournisseur());
            if (ligne.getStatutRapprochement() == StatutRapprochement.ECART_BLOQUE) {
                bloque = true;
            }
            totalHt = totalHt.add(ht);
            totalTva = totalTva.add(tva);
            facture.addLigne(ligne);
        }

        if (saisies.size() != facture.getLignes().size()) {
            throw new BusinessException("La facture doit reprendre exactement les lignes réceptionnées.");
        }
        if (facture.getLignes().isEmpty()) {
            throw new BusinessException("La facture ne contient aucune ligne facturable.");
        }

        facture.setNumeroFactureFournisseur(numero);
        facture.setDateFacture(form.getDateFacture());
        facture.setDateEcheance(form.getDateEcheance());
        facture.setMontantHt(totalHt);
        facture.setMontantTva(totalTva);
        facture.setMontantTtc(totalHt.add(totalTva));
        facture.setStatutValidation(bloque
                ? StatutValidationFacture.BLOQUEE_ECART
                : StatutValidationFacture.EN_CONTROLE);
        facture.setDateValidation(null);
        facture.setValideePar(null);
        facture.setMotifBlocageOuException(bloque
                ? "Écart détecté lors du rapprochement BC / réception / facture." : null);
    }

    private void appliquerRapprochement(FactureFournisseurLigne ligne,
                                        BonCommandeLigne bcLigne,
                                        BigDecimal quantiteAcceptee,
                                        Fournisseur fournisseur) {
        BigDecimal quantiteFacturee = ligne.getQuantiteFacturee();
        BigDecimal prixFacture = ligne.getPrixUnitaireHt();
        BigDecimal prixBc = bcLigne.getPrixUnitaireHt();
        BigDecimal ecartQuantite = quantiteFacturee.subtract(quantiteAcceptee);
        BigDecimal ecartPrix = prixFacture.subtract(prixBc);
        BigDecimal quantiteRapprochee = quantiteFacturee.min(quantiteAcceptee).max(BigDecimal.ZERO);

        StatutRapprochement statut = StatutRapprochement.CONFORME;

        if (ecartPrix.signum() != 0) {
            BigDecimal pourcentage = prixBc.signum() == 0
                    ? TOLERANCE_MAX
                    : ecartPrix.abs().multiply(CENT).divide(prixBc, 4, RoundingMode.HALF_UP);
            statut = pourcentage.compareTo(valeur(fournisseur.getTolerancePrixPct())) > 0
                    ? StatutRapprochement.ECART_BLOQUE
                    : StatutRapprochement.ECART_TOLERE;
        }

        if (ecartQuantite.signum() > 0) {
            BigDecimal pourcentage = quantiteAcceptee.signum() == 0
                    ? TOLERANCE_MAX
                    : ecartQuantite.multiply(CENT).divide(quantiteAcceptee, 4, RoundingMode.HALF_UP);
            if (pourcentage.compareTo(valeur(fournisseur.getToleranceQtePct())) > 0) {
                statut = StatutRapprochement.ECART_BLOQUE;
            } else if (statut != StatutRapprochement.ECART_BLOQUE) {
                statut = StatutRapprochement.ECART_TOLERE;
            }
        }

        ligne.setQuantiteRapprochee(quantiteRapprochee.setScale(2, RoundingMode.HALF_UP));
        ligne.setEcartQuantite(ecartQuantite.setScale(2, RoundingMode.HALF_UP));
        ligne.setEcartPrixUnitaire(ecartPrix.setScale(2, RoundingMode.HALF_UP));
        ligne.setStatutRapprochement(statut);
    }

    public Map<Integer, BigDecimal> quantitesAcceptees(Integer bonCommandeId) {
        Map<Integer, BigDecimal> acceptees = new HashMap<>();
        for (Reception reception : receptionRepository.findValideesParBonCommande(
                bonCommandeId, StatutReception.VALIDEE)) {
            for (ReceiptLine ligne : reception.getLignes()) {
                if (ligne.getQuantiteAcceptee().signum() <= 0) continue;
                acceptees.merge(ligne.getBonCommandeLigne().getId(),
                        ligne.getQuantiteAcceptee(), BigDecimal::add);
            }
        }
        return acceptees;
    }

    private BonCommande chargerBonCommandeFacturable(Integer id) {
        if (id == null) throw new BusinessException("Sélectionnez un bon de commande.");
        BonCommande bc = bonCommandeRepository.findWithLinesById(id)
                .orElseThrow(() -> new BusinessException("Ce bon de commande n'existe pas."));
        if (bc.getLignes().isEmpty()) {
            throw new BusinessException("Ce bon de commande ne contient aucune ligne.");
        }
        return bc;
    }

    private void validerFormulaire(FactureForm form) {
        if (form == null || form.getBonCommandeId() == null
                || form.getNumeroFactureFournisseur() == null
                || form.getNumeroFactureFournisseur().isBlank()
                || form.getDateFacture() == null || form.getDateEcheance() == null
                || form.getLignes() == null) {
            throw new BusinessException("Complétez les informations obligatoires de la facture.");
        }
        if (form.getNumeroFactureFournisseur().trim().length() > 50) {
            throw new BusinessException("Le numéro de facture fournisseur est limité à 50 caractères.");
        }
        if (form.getDateEcheance().isBefore(form.getDateFacture())) {
            throw new BusinessException("La date d'échéance ne peut pas précéder la date de facture.");
        }
    }

    private boolean estModifiable(FactureFournisseur facture) {
        return facture.getStatutValidation() == StatutValidationFacture.EN_CONTROLE
                || facture.getStatutValidation() == StatutValidationFacture.BLOQUEE_ECART;
    }

    private boolean estFinance(Utilisateur utilisateur) {
        return utilisateur != null && (utilisateur.getRole() == RoleUtilisateur.FINANCE
                || utilisateur.getRole() == RoleUtilisateur.DIRECTEUR);
    }

    private boolean estDirecteur(Utilisateur utilisateur) {
        return utilisateur != null && utilisateur.getRole() == RoleUtilisateur.DIRECTEUR;
    }

    private void verifierFinance(Utilisateur utilisateur) {
        if (!estFinance(utilisateur)) {
            throw new BusinessException("Cette action est réservée au rôle Finance.");
        }
    }

    private void verifierDirecteur(Utilisateur utilisateur) {
        if (!estDirecteur(utilisateur)) {
            throw new BusinessException("Cette action est réservée au rôle Directeur.");
        }
    }

    private BigDecimal valeur(BigDecimal montant) {
        return montant == null ? BigDecimal.ZERO : montant;
    }
}
