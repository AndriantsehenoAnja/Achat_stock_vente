package itu.ecole.dev.service;

import itu.ecole.dev.dto.RetourForm;
import itu.ecole.dev.dto.RetourStatistiques;
import itu.ecole.dev.entity.Article;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.Depot;
import itu.ecole.dev.entity.MouvementStock;
import itu.ecole.dev.entity.ReceiptLine;
import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.RetourFournisseur;
import itu.ecole.dev.entity.RetourFournisseurLigne;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutReception;
import itu.ecole.dev.entity.enums.StatutRetourFournisseur;
import itu.ecole.dev.entity.enums.TypeMouvementStock;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.DepotRepository;
import itu.ecole.dev.repository.MouvementStockRepository;
import itu.ecole.dev.repository.ReceptionRepository;
import itu.ecole.dev.repository.RetourFournisseurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class RetourService {
    private final RetourFournisseurRepository retourRepository;
    private final ReceptionRepository receptionRepository;
    private final DepotRepository depotRepository;
    private final MouvementStockRepository mouvementStockRepository;

    public RetourService(RetourFournisseurRepository retourRepository,
                         ReceptionRepository receptionRepository,
                         DepotRepository depotRepository,
                         MouvementStockRepository mouvementStockRepository) {
        this.retourRepository = retourRepository;
        this.receptionRepository = receptionRepository;
        this.depotRepository = depotRepository;
        this.mouvementStockRepository = mouvementStockRepository;
    }

    public List<RetourFournisseur> rechercher() {
        return retourRepository.findAllDetails();
    }

    public RetourStatistiques statistiques() {
        List<RetourFournisseur> retours = rechercher();
        long brouillons = retours.stream()
                .filter(r -> r.getStatut() == StatutRetourFournisseur.BROUILLON).count();
        long valides = retours.stream()
                .filter(r -> r.getStatut() == StatutRetourFournisseur.VALIDE).count();
        long annules = retours.stream()
                .filter(r -> r.getStatut() == StatutRetourFournisseur.ANNULE).count();
        return new RetourStatistiques(retours.size(), brouillons, valides, annules);
    }

    public List<Reception> receptionsValidees() {
        return receptionRepository.findByStatutWithDetails(StatutReception.VALIDEE);
    }

    public List<Depot> depotsStock() {
        return depotRepository.findByEstQuarantaineFalse().stream()
                .sorted(Comparator.comparing(Depot::getCode)).toList();
    }

    public RetourFournisseur trouver(Integer id) {
        return retourRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Ce retour fournisseur n'existe pas."));
    }

    public Reception reception(Integer id) {
        return receptionRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette réception n'existe pas."));
    }

    public RetourForm preparerFormulaire(Integer receptionId) {
        Reception reception = reception(receptionId);
        if (reception.getStatut() != StatutReception.VALIDEE) {
            throw new BusinessException("Seule une réception validée peut être retournée.");
        }
        RetourForm form = new RetourForm();
        form.setReceptionId(reception.getId());
        Map<Integer, LigneReception> lignes = lignesRetournables(reception);
        for (LigneReception ligne : lignes.values()) {
            RetourForm.Ligne saisie = new RetourForm.Ligne();
            saisie.setBonCommandeLigneId(ligne.bcLigne().getId());
            saisie.setDepotId(ligne.depotId());
            saisie.setNumeroLot(ligne.numeroLot());
            saisie.setQuantiteRetournee(BigDecimal.ZERO);
            form.getLignes().add(saisie);
        }
        if (form.getLignes().isEmpty()) {
            throw new BusinessException("Aucune quantité acceptée de cette réception ne reste à retourner.");
        }
        return form;
    }

    public RetourForm formulaireDepuis(RetourFournisseur retour) {
        RetourForm form = new RetourForm();
        form.setReceptionId(retour.getReception() == null ? null : retour.getReception().getId());
        form.setMotif(retour.getMotif());
        for (RetourFournisseurLigne ligne : retour.getLignes()) {
            RetourForm.Ligne saisie = new RetourForm.Ligne();
            saisie.setBonCommandeLigneId(ligne.getBonCommandeLigne() == null
                    ? null : ligne.getBonCommandeLigne().getId());
            saisie.setDepotId(ligne.getDepot().getId());
            saisie.setNumeroLot(ligne.getNumeroLot());
            saisie.setQuantiteRetournee(ligne.getQuantiteRetournee());
            form.getLignes().add(saisie);
        }
        return form;
    }

    @Transactional
    public RetourFournisseur creer(Utilisateur magasinier, RetourForm form) {
        verifierMagasinier(magasinier);
        validerFormulaire(form);
        Reception reception = reception(form.getReceptionId());
        if (reception.getStatut() != StatutReception.VALIDEE) {
            throw new BusinessException("Seule une réception validée peut générer un retour.");
        }
        RetourFournisseur retour = new RetourFournisseur();
        retour.setNumero(retourRepository.prochainNumero());
        retour.setFournisseur(reception.getBonCommande().getFournisseur());
        retour.setReception(reception);
        retour.setDateRetour(LocalDateTime.now());
        retour.setStatut(StatutRetourFournisseur.BROUILLON);
        construire(retour, reception, form);
        return retourRepository.save(retour);
    }

    @Transactional
    public RetourFournisseur modifier(Integer id, Utilisateur magasinier, RetourForm form) {
        verifierMagasinier(magasinier);
        validerFormulaire(form);
        RetourFournisseur retour = trouver(id);
        verifierBrouillon(retour);
        if (retour.getReception() == null
                || !Objects.equals(retour.getReception().getId(), form.getReceptionId())) {
            throw new BusinessException("La réception d'origine du retour ne peut pas être modifiée.");
        }
        Reception reception = reception(form.getReceptionId());
        construire(retour, reception, form);
        return retourRepository.save(retour);
    }

    @Transactional
    public void supprimer(Integer id, Utilisateur magasinier) {
        verifierMagasinier(magasinier);
        RetourFournisseur retour = trouver(id);
        verifierBrouillon(retour);
        retourRepository.delete(retour);
    }

    @Transactional
    public RetourFournisseur valider(Integer id, Utilisateur magasinier) {
        verifierMagasinier(magasinier);
        RetourFournisseur retour = trouver(id);
        verifierBrouillon(retour);
        if (retour.getLignes().isEmpty()) {
            throw new BusinessException("Ajoutez au moins une quantité à retourner.");
        }
        Reception reception = retour.getReception();
        if (reception == null || reception.getStatut() != StatutReception.VALIDEE) {
            throw new BusinessException("La réception d'origine doit être validée.");
        }

        Map<Integer, BigDecimal> acceptees = quantitesAcceptees(reception);
        Map<MouvementCle, MouvementValeur> mouvements = new LinkedHashMap<>();

        for (RetourFournisseurLigne ligne : retour.getLignes()) {
            BonCommandeLigne bcLigne = ligne.getBonCommandeLigne();
            if (bcLigne == null) {
                throw new BusinessException("Une ligne de retour n'est reliée à aucun bon de commande.");
            }
            BigDecimal quantite = valeur(ligne.getQuantiteRetournee());
            if (quantite.signum() <= 0) {
                throw new BusinessException("Les quantités retournées doivent être strictement positives.");
            }
            BigDecimal acceptee = acceptees.getOrDefault(bcLigne.getId(), BigDecimal.ZERO);
            BigDecimal plafond = acceptee.min(bcLigne.getQuantiteRetournable());
            if (quantite.compareTo(plafond) > 0) {
                throw new BusinessException("La quantité retournée dépasse le disponible pour "
                        + bcLigne.getArticle().getReference() + " (" + plafond + ").");
            }
            if (Boolean.TRUE.equals(ligne.getArticle().getGestionLot())
                    && (ligne.getNumeroLot() == null || ligne.getNumeroLot().isBlank())) {
                throw new BusinessException("Le numéro de lot est obligatoire pour "
                        + ligne.getArticle().getReference() + ".");
            }
            bcLigne.setQuantiteRetournee(bcLigne.getQuantiteRetournee().add(quantite));
            ajouterMouvement(mouvements, ligne.getArticle(), ligne.getDepot(),
                    ligne.getNumeroLot(), bcLigne.getPrixUnitaireHt(), quantite);
        }

        mouvements.forEach((cle, valeurMouvement) -> {
            MouvementStock mouvement = new MouvementStock();
            mouvement.setArticle(valeurMouvement.article());
            mouvement.setDepot(valeurMouvement.depot());
            mouvement.setNumeroLot(valeurMouvement.lotUnique());
            mouvement.setTypeMouvement(TypeMouvementStock.RETOUR_FOURNISSEUR);
            mouvement.setQuantite(valeurMouvement.quantite().negate());
            mouvement.setCoutUnitaireHt(valeurMouvement.coutPondere());
            mouvement.setDocumentOrigineType("RETOUR");
            mouvement.setDocumentOrigineId(retour.getId());
            mouvement.setDateMouvement(LocalDateTime.now());
            mouvement.setUtilisateur(magasinier);
            mouvementStockRepository.save(mouvement);
        });

        retour.setStatut(StatutRetourFournisseur.VALIDE);
        return retour;
    }

    public boolean peutGerer(RetourFournisseur retour, Utilisateur utilisateur) {
        return estMagasinier(utilisateur) && retour.getStatut() == StatutRetourFournisseur.BROUILLON;
    }

    public boolean peutValider(RetourFournisseur retour, Utilisateur utilisateur) {
        return peutGerer(retour, utilisateur);
    }

    private void construire(RetourFournisseur retour, Reception reception, RetourForm form) {
        Map<Integer, LigneReception> references = lignesRetournables(reception);
        Map<Integer, RetourForm.Ligne> saisies = new HashMap<>();
        for (RetourForm.Ligne saisie : form.getLignes()) {
            if (saisie == null || saisie.getBonCommandeLigneId() == null
                    || saisies.put(saisie.getBonCommandeLigneId(), saisie) != null) {
                throw new BusinessException("Une ligne de retour est invalide ou dupliquée.");
            }
        }
        if (saisies.size() != references.size()) {
            throw new BusinessException("Le retour doit reprendre toutes les lignes retournables de la réception.");
        }

        List<Depot> depotsStock = depotsStock();
        List<RetourFournisseurLigne> anciennes = new ArrayList<>(retour.getLignes());
        anciennes.forEach(retour::removeLigne);
        boolean auMoinsUneQuantite = false;

        for (LigneReception reference : references.values()) {
            RetourForm.Ligne saisie = saisies.get(reference.bcLigne().getId());
            if (saisie == null) {
                throw new BusinessException("Une ligne retournable est manquante.");
            }
            BigDecimal quantite = valeur(saisie.getQuantiteRetournee());
            if (quantite.signum() < 0) {
                throw new BusinessException("Les quantités retournées ne peuvent pas être négatives.");
            }
            if (quantite.signum() == 0) continue;
            if (quantite.compareTo(reference.plafond()) > 0) {
                throw new BusinessException("La quantité retournée dépasse le disponible pour "
                        + reference.bcLigne().getArticle().getReference()
                        + " (" + reference.plafond() + ").");
            }
            Depot depot = depotsStock.stream()
                    .filter(d -> Objects.equals(d.getId(), saisie.getDepotId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException("Choisissez un dépôt de stock valide."));
            Article article = reference.bcLigne().getArticle();
            if (Boolean.TRUE.equals(article.getGestionLot())
                    && (saisie.getNumeroLot() == null || saisie.getNumeroLot().isBlank())) {
                throw new BusinessException("Le numéro de lot est obligatoire pour "
                        + article.getReference() + ".");
            }
            if (saisie.getNumeroLot() != null && saisie.getNumeroLot().length() > 50) {
                throw new BusinessException("Le numéro de lot ne peut pas dépasser 50 caractères.");
            }

            RetourFournisseurLigne ligne = new RetourFournisseurLigne();
            ligne.setBonCommandeLigne(reference.bcLigne());
            ligne.setArticle(article);
            ligne.setDepot(depot);
            ligne.setNumeroLot(saisie.getNumeroLot() == null || saisie.getNumeroLot().isBlank()
                    ? null : saisie.getNumeroLot().trim());
            ligne.setQuantiteRetournee(quantite.setScale(2, RoundingMode.HALF_UP));
            retour.addLigne(ligne);
            auMoinsUneQuantite = true;
        }

        if (!auMoinsUneQuantite) {
            throw new BusinessException("Saisissez au moins une quantité à retourner.");
        }
        retour.setMotif(form.getMotif().trim());
    }

    private Map<Integer, LigneReception> lignesRetournables(Reception reception) {
        Map<Integer, BigDecimal> acceptees = quantitesAcceptees(reception);
        Map<Integer, ReceiptLine> references = new HashMap<>();
        Map<Integer, Set<String>> lots = new HashMap<>();
        for (ReceiptLine ligne : reception.getLignes()) {
            if (ligne.getQuantiteAcceptee().signum() <= 0) continue;
            Integer bcLigneId = ligne.getBonCommandeLigne().getId();
            references.putIfAbsent(bcLigneId, ligne);
            lots.computeIfAbsent(bcLigneId, id -> new HashSet<>())
                    .add(ligne.getNumeroLot() == null ? "" : ligne.getNumeroLot());
        }

        Map<Integer, LigneReception> resultat = new LinkedHashMap<>();
        for (Map.Entry<Integer, ReceiptLine> entree : references.entrySet()) {
            ReceiptLine reference = entree.getValue();
            BonCommandeLigne bcLigne = reference.getBonCommandeLigne();
            BigDecimal acceptee = acceptees.getOrDefault(bcLigne.getId(), BigDecimal.ZERO);
            BigDecimal plafond = acceptee.min(bcLigne.getQuantiteRetournable());
            if (plafond.signum() <= 0) continue;
            Set<String> lotsLigne = lots.getOrDefault(bcLigne.getId(), Set.of());
            String lotUnique = lotsLigne.size() == 1 ? lotsLigne.iterator().next() : null;
            if (lotUnique != null && lotUnique.isBlank()) lotUnique = null;
            resultat.put(bcLigne.getId(), new LigneReception(
                    bcLigne,
                    reference.getDepotDestination().getId(),
                    lotUnique,
                    plafond));
        }
        return resultat;
    }

    public Map<Integer, BigDecimal> quantitesAcceptees(Reception reception) {
        Map<Integer, BigDecimal> acceptees = new HashMap<>();
        for (ReceiptLine ligne : reception.getLignes()) {
            if (ligne.getQuantiteAcceptee().signum() <= 0) continue;
            acceptees.merge(ligne.getBonCommandeLigne().getId(),
                    ligne.getQuantiteAcceptee(), BigDecimal::add);
        }
        return acceptees;
    }

    public Map<Integer, BigDecimal> plafonds(Reception reception) {
        Map<Integer, BigDecimal> plafonds = new LinkedHashMap<>();
        lignesRetournables(reception).forEach((id, ligne) -> plafonds.put(id, ligne.plafond()));
        return plafonds;
    }

    private void ajouterMouvement(Map<MouvementCle, MouvementValeur> mouvements,
                                  Article article, Depot depot, String lot,
                                  BigDecimal cout, BigDecimal quantite) {
        MouvementCle cle = new MouvementCle(article.getId(), depot.getId());
        MouvementValeur existant = mouvements.get(cle);
        if (existant == null) {
            mouvements.put(cle, new MouvementValeur(article, depot, quantite,
                    cout.multiply(quantite), lot));
        } else {
            mouvements.put(cle, existant.ajouter(quantite, cout.multiply(quantite), lot));
        }
    }

    private void validerFormulaire(RetourForm form) {
        if (form == null || form.getReceptionId() == null || form.getMotif() == null
                || form.getMotif().isBlank() || form.getLignes() == null) {
            throw new BusinessException("Indiquez la réception d'origine et le motif du retour.");
        }
        if (form.getMotif().trim().length() > 2000) {
            throw new BusinessException("Le motif du retour est trop long.");
        }
    }

    private void verifierBrouillon(RetourFournisseur retour) {
        if (retour.getStatut() != StatutRetourFournisseur.BROUILLON) {
            throw new BusinessException("Un retour validé ne peut plus être modifié ou supprimé.");
        }
    }

    private boolean estMagasinier(Utilisateur utilisateur) {
        return utilisateur != null && (utilisateur.getRole() == RoleUtilisateur.MAGASINIER
                || utilisateur.getRole() == RoleUtilisateur.DIRECTEUR);
    }

    private void verifierMagasinier(Utilisateur utilisateur) {
        if (!estMagasinier(utilisateur)) {
            throw new BusinessException("Cette action est réservée au rôle Magasinier.");
        }
    }

    private BigDecimal valeur(BigDecimal montant) {
        return montant == null ? BigDecimal.ZERO : montant;
    }

    private record LigneReception(BonCommandeLigne bcLigne, Integer depotId,
                                  String numeroLot, BigDecimal plafond) { }

    private record MouvementCle(Integer articleId, Integer depotId) { }

    private record MouvementValeur(Article article, Depot depot, BigDecimal quantite,
                                   BigDecimal coutTotal, String lot) {
        private BigDecimal coutPondere() {
            return coutTotal.divide(quantite, 2, RoundingMode.HALF_UP);
        }

        private String lotUnique() {
            return lot;
        }

        private MouvementValeur ajouter(BigDecimal quantiteAjoutee,
                                        BigDecimal coutAjoute,
                                        String nouveauLot) {
            String lotCommun = Objects.equals(lot, nouveauLot) ? lot : null;
            return new MouvementValeur(article, depot, quantite.add(quantiteAjoutee),
                    coutTotal.add(coutAjoute), lotCommun);
        }
    }
}
