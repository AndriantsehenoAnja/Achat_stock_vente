package itu.ecole.dev.service;

import itu.ecole.dev.dto.ReceptionForm;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.Depot;
import itu.ecole.dev.entity.MouvementStock;
import itu.ecole.dev.entity.ReceiptLine;
import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutBonCommande;
import itu.ecole.dev.entity.enums.StatutReception;
import itu.ecole.dev.entity.enums.TypeMouvementStock;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.BonCommandeRepository;
import itu.ecole.dev.repository.DepotRepository;
import itu.ecole.dev.repository.MouvementStockRepository;
import itu.ecole.dev.repository.ReceptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ReceptionService {
    private final ReceptionRepository receptionRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final DepotRepository depotRepository;
    private final MouvementStockRepository mouvementStockRepository;

    public ReceptionService(ReceptionRepository receptionRepository,
                            BonCommandeRepository bonCommandeRepository,
                            DepotRepository depotRepository,
                            MouvementStockRepository mouvementStockRepository) {
        this.receptionRepository = receptionRepository;
        this.bonCommandeRepository = bonCommandeRepository;
        this.depotRepository = depotRepository;
        this.mouvementStockRepository = mouvementStockRepository;
    }

    public List<Reception> rechercher() { return receptionRepository.findAllDetails(); }

    public List<BonCommande> bonsCommandeRecevables() { return bonCommandeRepository.findRecevables(); }

    public BonCommande bonCommande(Integer id) {
        return bonCommandeRepository.findWithLinesById(id)
                .orElseThrow(() -> new BusinessException("Ce bon de commande n'existe pas."));
    }

    public List<Depot> depotsStock() {
        return depotRepository.findAll().stream()
                .filter(d -> !Boolean.TRUE.equals(d.getEstQuarantaine()))
                .sorted(Comparator.comparing(Depot::getCode)).toList();
    }

    public List<Depot> depotsQuarantaine() {
        return depotRepository.findByEstQuarantaineTrue().stream()
                .sorted(Comparator.comparing(Depot::getCode)).toList();
    }

    public Reception trouver(Integer id) {
        return receptionRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette réception n'existe pas."));
    }

    public ReceptionForm preparerFormulaire(Integer bonCommandeId) {
        BonCommande bc = bonCommandeRepository.findRecevableById(bonCommandeId)
                .orElseThrow(() -> new BusinessException("Ce bon de commande n'est pas recevable."));
        ReceptionForm form = new ReceptionForm();
        form.setBonCommandeId(bc.getId());
        Integer depotIdParDefaut = depotsStock().stream().findFirst()
                .map(Depot::getId)
                .orElseThrow(() -> new BusinessException("Aucun dépôt de stock n'est configuré."));
        for (BonCommandeLigne bcLigne : bc.getLignes()) {
            ReceptionForm.Ligne ligne = new ReceptionForm.Ligne();
            ligne.setBonCommandeLigneId(bcLigne.getId());
            ligne.setDepotId(depotIdParDefaut);
            form.getLignes().add(ligne);
        }
        return form;
    }

    public ReceptionForm formulaireDepuis(Reception reception) {
        ReceptionForm form = new ReceptionForm();
        form.setBonCommandeId(reception.getBonCommande().getId());
        form.setNumeroBlFournisseur(reception.getNumeroBlFournisseur());
        Integer depotIdParDefaut = depotsStock().stream().findFirst().map(Depot::getId).orElse(null);
        for (BonCommandeLigne bcLigne : reception.getBonCommande().getLignes()) {
            ReceptionForm.Ligne saisie = new ReceptionForm.Ligne();
            saisie.setBonCommandeLigneId(bcLigne.getId());
            List<ReceiptLine> recues = reception.getLignes().stream()
                    .filter(l -> Objects.equals(l.getBonCommandeLigne().getId(), bcLigne.getId())).toList();
            saisie.setQuantiteRecue(recues.stream().map(ReceiptLine::getQuantiteRecue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            saisie.setQuantiteAcceptee(recues.stream().map(ReceiptLine::getQuantiteAcceptee)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            ReceiptLine ligneAcceptee = recues.stream().filter(l -> l.getQuantiteAcceptee().signum() > 0)
                    .findFirst().orElse(null);
            ReceiptLine ligneReference = ligneAcceptee != null
                    ? ligneAcceptee : recues.isEmpty() ? null : recues.getFirst();
            if (ligneAcceptee != null) {
                saisie.setDepotId(ligneAcceptee.getDepotDestination().getId());
            }
            if (ligneReference != null) {
                saisie.setNumeroLot(ligneReference.getNumeroLot());
                saisie.setDatePeremption(ligneReference.getDatePeremption());
            }
            if (saisie.getDepotId() == null) saisie.setDepotId(depotIdParDefaut);
            recues.stream().filter(l -> l.getMotifRefus() != null).findFirst()
                    .ifPresent(l -> saisie.setMotifRefus(l.getMotifRefus()));
            form.getLignes().add(saisie);
        }
        return form;
    }

    @Transactional
    public Reception creer(Utilisateur magasinier, ReceptionForm form) {
        verifierMagasinier(magasinier);
        validerFormulaire(form);
        BonCommande bc = bonCommandeRepository.findRecevableById(form.getBonCommandeId())
                .orElseThrow(() -> new BusinessException("Ce bon de commande n'est pas recevable."));
        verifierBlUnique(bc.getId(), form.getNumeroBlFournisseur(), null);
        Reception reception = new Reception();
        reception.setNumero(receptionRepository.prochainNumero());
        reception.setBonCommande(bc);
        reception.setMagasinier(magasinier);
        reception.setDateReception(LocalDateTime.now());
        reception.setStatut(StatutReception.BROUILLON);
        reception.setNumeroBlFournisseur(form.getNumeroBlFournisseur().trim());
        construireLignes(reception, bc, form);
        return receptionRepository.save(reception);
    }

    @Transactional
    public Reception modifier(Integer id, Utilisateur magasinier, ReceptionForm form) {
        verifierMagasinier(magasinier);
        validerFormulaire(form);
        Reception reception = trouver(id);
        verifierBrouillon(reception);
        if (!Objects.equals(reception.getBonCommande().getId(), form.getBonCommandeId())) {
            throw new BusinessException("Le bon de commande d'origine de la réception ne peut pas être modifié.");
        }
        verifierBlUnique(form.getBonCommandeId(), form.getNumeroBlFournisseur(), id);
        construireLignes(reception, reception.getBonCommande(), form);
        reception.setNumeroBlFournisseur(form.getNumeroBlFournisseur().trim());
        return receptionRepository.save(reception);
    }

    @Transactional
    public void supprimer(Integer id, Utilisateur magasinier) {
        verifierMagasinier(magasinier);
        Reception reception = trouver(id);
        verifierBrouillon(reception);
        receptionRepository.delete(reception);
    }

    @Transactional
    public Reception valider(Integer id, Utilisateur magasinier) {
        verifierMagasinier(magasinier);
        Reception reception = trouver(id);
        verifierBrouillon(reception);
        BonCommande bc = reception.getBonCommande();
        if (reception.getLignes().isEmpty()) {
            throw new BusinessException("Ajoutez au moins une quantité reçue avant de valider.");
        }

        Map<Integer, BigDecimal> accepteesParLigne = new HashMap<>();
        Map<StockKey, StockValue> mouvements = new HashMap<>();
        for (ReceiptLine ligne : reception.getLignes()) {
            if (ligne.getQuantiteAcceptee().signum() > 0) {
                BigDecimal totalAccepte = accepteesParLigne.merge(
                        ligne.getBonCommandeLigne().getId(), ligne.getQuantiteAcceptee(), BigDecimal::add);
                BigDecimal restante = ligne.getBonCommandeLigne().getQuantiteCommandee()
                        .subtract(ligne.getBonCommandeLigne().getQuantiteRecueAcceptee());
                if (totalAccepte.compareTo(restante) > 0) {
                    throw new BusinessException("La quantité acceptée dépasse le reliquat du BC pour l'article "
                            + ligne.getArticle().getReference() + ".");
                }
            }
            if (ligne.getQuantiteRecue().signum() > 0) {
                ajouterMouvement(mouvements, ligne.getArticle().getId(), ligne.getDepotDestination().getId(),
                        ligne.getNumeroLot(), ligne.getBonCommandeLigne().getPrixUnitaireHt(), ligne.getQuantiteRecue());
            }
        }

        for (ReceiptLine ligne : reception.getLignes()) {
            if (ligne.getQuantiteAcceptee().signum() > 0) {
                BonCommandeLigne bcLigne = ligne.getBonCommandeLigne();
                bcLigne.setQuantiteRecueAcceptee(bcLigne.getQuantiteRecueAcceptee()
                        .add(ligne.getQuantiteAcceptee()));
            }
        }
        mouvements.forEach((cle, valeur) -> {
            MouvementStock mouvement = new MouvementStock();
            mouvement.setArticle(ligneArticle(reception, cle.articleId()));
            mouvement.setDepot(depotRepository.getReferenceById(cle.depotId()));
            mouvement.setNumeroLot(cle.numeroLot());
            mouvement.setTypeMouvement(TypeMouvementStock.ENTREE_ACHAT);
            mouvement.setQuantite(valeur.quantite());
            mouvement.setCoutUnitaireHt(valeur.coutPondere());
            mouvement.setDocumentOrigineType("RECEPTION");
            mouvement.setDocumentOrigineId(reception.getId());
            mouvement.setDateMouvement(LocalDateTime.now());
            mouvement.setUtilisateur(magasinier);
            mouvementStockRepository.save(mouvement);
        });

        reception.setStatut(StatutReception.VALIDEE);
        reception.setDateValidation(OffsetDateTime.now());
        reception.setValideePar(magasinier);
        mettreAJourStatutBonCommande(bc);
        return reception;
    }

    public boolean peutGerer(Reception reception, Utilisateur utilisateur) {
        return estMagasinier(utilisateur) && reception.getStatut() == StatutReception.BROUILLON;
    }

    private void construireLignes(Reception reception, BonCommande bc, ReceptionForm form) {
        if (form.getLignes().size() != bc.getLignes().size()) {
            throw new BusinessException("La réception doit reprendre toutes les lignes du bon de commande.");
        }
        Map<Integer, ReceptionForm.Ligne> saisies = new HashMap<>();
        for (ReceptionForm.Ligne saisie : form.getLignes()) {
            if (saisie == null || saisie.getBonCommandeLigneId() == null
                    || saisies.put(saisie.getBonCommandeLigneId(), saisie) != null) {
                throw new BusinessException("Une ligne de réception est invalide ou dupliquée.");
            }
        }
        List<Depot> depotsStock = depotsStock();
        List<Depot> depotsQuarantaine = depotsQuarantaine();
        List<ReceiptLine> anciennes = new ArrayList<>(reception.getLignes());
        anciennes.forEach(reception::removeLigne);
        boolean auMoinsUneQuantite = false;

        for (BonCommandeLigne bcLigne : bc.getLignes()) {
            ReceptionForm.Ligne saisie = saisies.get(bcLigne.getId());
            if (saisie == null) throw new BusinessException("Une ligne du bon de commande est manquante.");
            BigDecimal recue = valeur(saisie.getQuantiteRecue());
            BigDecimal acceptee = valeur(saisie.getQuantiteAcceptee());
            BigDecimal refusee = recue.subtract(acceptee);
            if (recue.signum() < 0 || acceptee.signum() < 0 || acceptee.compareTo(recue) > 0) {
                throw new BusinessException("Pour chaque article, les quantités doivent vérifier 0 ≤ acceptée ≤ reçue.");
            }
            if (recue.signum() == 0) continue;
            auMoinsUneQuantite = true;
            if (acceptee.compareTo(bcLigne.getQuantiteCommandee()
                    .subtract(bcLigne.getQuantiteRecueAcceptee())) > 0) {
                throw new BusinessException("La quantité acceptée dépasse le reliquat commandé pour "
                        + bcLigne.getArticle().getReference() + ".");
            }
            if (refusee.signum() > 0 && (saisie.getMotifRefus() == null || saisie.getMotifRefus().isBlank())) {
                throw new BusinessException("Indiquez le motif de refus pour " + bcLigne.getArticle().getReference() + ".");
            }
            if (saisie.getNumeroLot() != null && saisie.getNumeroLot().length() > 50) {
                throw new BusinessException("Le numéro de lot ne peut pas dépasser 50 caractères.");
            }
            Depot destination = depotsStock.stream().filter(d -> Objects.equals(d.getId(), saisie.getDepotId()))
                    .findFirst().orElseThrow(() -> new BusinessException("Choisissez un dépôt de stock valide."));
            if (Boolean.TRUE.equals(bcLigne.getArticle().getGestionLot())
                    && (saisie.getNumeroLot() == null || saisie.getNumeroLot().isBlank())) {
                throw new BusinessException("Le numéro de lot est obligatoire pour "
                        + bcLigne.getArticle().getReference() + ".");
            }
            if (saisie.getDatePeremption() != null && saisie.getDatePeremption().isBefore(LocalDate.now())) {
                throw new BusinessException("La date de péremption ne peut pas être passée pour "
                        + bcLigne.getArticle().getReference() + ".");
            }

            if (acceptee.signum() > 0) {
                ajouterLigne(reception, bcLigne, destination, acceptee, acceptee, BigDecimal.ZERO,
                        saisie.getNumeroLot(), saisie.getDatePeremption(), null);
            }
            if (refusee.signum() > 0) {
                Depot quarantaine = depotsQuarantaine.stream().findFirst()
                        .orElseThrow(() -> new BusinessException("Aucun dépôt de quarantaine n'est configuré."));
                ajouterLigne(reception, bcLigne, quarantaine, refusee, BigDecimal.ZERO, refusee,
                        saisie.getNumeroLot(), saisie.getDatePeremption(), saisie.getMotifRefus().trim());
            }
        }
        if (!auMoinsUneQuantite) throw new BusinessException("Saisissez au moins une quantité reçue.");
    }

    private void ajouterLigne(Reception reception, BonCommandeLigne bcLigne, Depot depot,
                              BigDecimal recue, BigDecimal acceptee, BigDecimal refusee,
                              String lot, LocalDate peremption, String motif) {
        ReceiptLine ligne = new ReceiptLine();
        ligne.setBonCommandeLigne(bcLigne);
        ligne.setArticle(bcLigne.getArticle());
        ligne.setDepotDestination(depot);
        ligne.setQuantiteRecue(recue);
        ligne.setQuantiteAcceptee(acceptee);
        ligne.setQuantiteRefusee(refusee);
        ligne.setNumeroLot(lot == null || lot.isBlank() ? null : lot.trim());
        ligne.setDatePeremption(peremption);
        ligne.setMotifRefus(motif);
        reception.addLigne(ligne);
    }

    private void mettreAJourStatutBonCommande(BonCommande bc) {
        BigDecimal commande = bc.getLignes().stream().map(BonCommandeLigne::getQuantiteCommandee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal acceptee = bc.getLignes().stream().map(BonCommandeLigne::getQuantiteRecueAcceptee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (acceptee.compareTo(commande) >= 0) bc.setStatut(StatutBonCommande.CLOTURE);
        else if (acceptee.signum() > 0) bc.setStatut(StatutBonCommande.PARTIELLEMENT_RECU);
    }

    private void ajouterMouvement(Map<StockKey, StockValue> mouvements, Integer articleId,
                                   Integer depotId, String lot, BigDecimal cout, BigDecimal quantite) {
        StockKey cle = new StockKey(articleId, depotId, lot);
        StockValue existant = mouvements.get(cle);
        if (existant == null) mouvements.put(cle, new StockValue(quantite, cout.multiply(quantite)));
        else mouvements.put(cle, new StockValue(existant.quantite().add(quantite),
                existant.coutTotal().add(cout.multiply(quantite))));
    }

    private itu.ecole.dev.entity.Article ligneArticle(Reception reception, Integer articleId) {
        return reception.getLignes().stream().filter(l -> l.getArticle().getId().equals(articleId))
                .findFirst().orElseThrow().getArticle();
    }

    private void validerFormulaire(ReceptionForm form) {
        if (form == null || form.getBonCommandeId() == null || form.getNumeroBlFournisseur() == null
                || form.getNumeroBlFournisseur().isBlank() || form.getLignes() == null) {
            throw new BusinessException("Indiquez le bon de commande et le numéro du bon de livraison.");
        }
        if (form.getNumeroBlFournisseur().trim().length() > 50) {
            throw new BusinessException("Le numéro du bon de livraison ne peut pas dépasser 50 caractères.");
        }
    }

    private void verifierBlUnique(Integer bcId, String bl, Integer receptionId) {
        if (receptionRepository.findByBonCommandeId(bcId).stream()
                .anyMatch(r -> !Objects.equals(r.getId(), receptionId)
                        && r.getNumeroBlFournisseur().equalsIgnoreCase(bl.trim()))) {
            throw new BusinessException("Ce numéro de bon de livraison existe déjà pour ce bon de commande.");
        }
    }

    private void verifierBrouillon(Reception reception) {
        if (reception.getStatut() != StatutReception.BROUILLON) {
            throw new BusinessException("Une réception validée ne peut plus être modifiée ou supprimée.");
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

    private BigDecimal valeur(BigDecimal valeur) { return valeur == null ? BigDecimal.ZERO : valeur; }

    private record StockKey(Integer articleId, Integer depotId, String numeroLot) { }

    private record StockValue(BigDecimal quantite, BigDecimal coutTotal) {
        private BigDecimal coutPondere() {
            return coutTotal.divide(quantite, 2, RoundingMode.HALF_UP);
        }
    }
}
