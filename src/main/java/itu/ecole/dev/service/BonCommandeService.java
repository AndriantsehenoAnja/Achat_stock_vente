package itu.ecole.dev.service;

import itu.ecole.dev.dto.BonCommandeForm;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.DemandeAchatLigne;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutBonCommande;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.BonCommandeRepository;
import itu.ecole.dev.repository.DemandeAchatRepository;
import itu.ecole.dev.repository.FournisseurRepository;
import itu.ecole.dev.repository.ReceptionRepository;
import itu.ecole.dev.repository.FactureFournisseurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class BonCommandeService {
    private final BonCommandeRepository bonCommandeRepository;
    private final DemandeAchatRepository demandeAchatRepository;
    private final FournisseurRepository fournisseurRepository;
    private final ReceptionRepository receptionRepository;
    private final FactureFournisseurRepository factureRepository;

    public BonCommandeService(BonCommandeRepository bonCommandeRepository,
                              DemandeAchatRepository demandeAchatRepository,
                              FournisseurRepository fournisseurRepository,
                              ReceptionRepository receptionRepository,
                              FactureFournisseurRepository factureRepository) {
        this.bonCommandeRepository = bonCommandeRepository;
        this.demandeAchatRepository = demandeAchatRepository;
        this.fournisseurRepository = fournisseurRepository;
        this.receptionRepository = receptionRepository;
        this.factureRepository = factureRepository;
    }

    public List<BonCommande> rechercher() { return bonCommandeRepository.findAllDetails(); }

    public BonCommande trouver(Integer id) {
        return bonCommandeRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Ce bon de commande n'existe pas."));
    }

    public List<DemandeAchat> demandesApprouveesDisponibles() {
        return demandeAchatRepository.findByStatutAvecDetails(StatutDemandeAchat.APPROUVE).stream()
                .filter(d -> !bonCommandeRepository.existePourDemande(d.getId()))
                .toList();
    }

    public List<Fournisseur> fournisseursActifs() {
        return fournisseurRepository.findByActifTrue().stream()
                .sorted(Comparator.comparing(Fournisseur::getRaisonSociale)).toList();
    }

    public DemandeAchat demandeApprouvee(Integer id) { return chargerDemandeApprouvee(id); }

    public BonCommandeForm preparerFormulaire(Integer demandeId) {
        DemandeAchat demande = chargerDemandeApprouvee(demandeId);
        BonCommandeForm form = new BonCommandeForm();
        form.setDemandeAchatId(demandeId);
        form.setDateLivraisonPrevue(demande.getDateSouhaitee());
        for (DemandeAchatLigne ligne : demande.getLignes()) {
            BonCommandeForm.Ligne saisie = new BonCommandeForm.Ligne();
            saisie.setDemandeAchatLigneId(ligne.getId());
            saisie.setPrixUnitaireHt(ligne.getPrixEstimeUnitaire());
            form.getLignes().add(saisie);
        }
        return form;
    }

    public BonCommandeForm formulaireDepuis(BonCommande bc) {
        BonCommandeForm form = new BonCommandeForm();
        DemandeAchat demande = bc.getLignes().getFirst().getDemandeAchatLigne().getDemandeAchat();
        form.setDemandeAchatId(demande.getId());
        form.setFournisseurId(bc.getFournisseur().getId());
        form.setDateLivraisonPrevue(bc.getDateLivraisonPrevue());
        form.setConditionsPaiement(bc.getConditionsPaiement());
        for (DemandeAchatLigne demandeLigne : demande.getLignes()) {
            BonCommandeLigne ligne = bc.getLignes().stream()
                    .filter(l -> Objects.equals(l.getDemandeAchatLigne().getId(), demandeLigne.getId()))
                    .findFirst().orElseThrow(() -> new BusinessException("Une ligne du BC ne correspond plus à sa demande."));
            BonCommandeForm.Ligne saisie = new BonCommandeForm.Ligne();
            saisie.setDemandeAchatLigneId(ligne.getDemandeAchatLigne().getId());
            saisie.setPrixUnitaireHt(ligne.getPrixUnitaireHt());
            form.getLignes().add(saisie);
        }
        return form;
    }

    @Transactional
    public BonCommande creer(Utilisateur acheteur, BonCommandeForm form) {
        verifierAcheteur(acheteur);
        valider(form);
        DemandeAchat demande = chargerDemandeApprouvee(form.getDemandeAchatId());
        if (bonCommandeRepository.existePourDemande(demande.getId())) {
            throw new BusinessException("Un bon de commande existe déjà pour cette demande.");
        }
        BonCommande bc = new BonCommande();
        bc.setNumero(bonCommandeRepository.prochainNumero());
        bc.setAcheteur(acheteur);
        bc.setDateCommande(LocalDateTime.now());
        construire(bc, demande, form);
        return bonCommandeRepository.save(bc);
    }

    @Transactional
    public BonCommande modifier(Integer id, Utilisateur acheteur, BonCommandeForm form) {
        verifierAcheteur(acheteur);
        valider(form);
        BonCommande bc = trouver(id);
        verifierBrouillon(bc);
        DemandeAchat demande = bc.getLignes().getFirst().getDemandeAchatLigne().getDemandeAchat();
        if (!Objects.equals(demande.getId(), form.getDemandeAchatId())) {
            throw new BusinessException("La demande d'origine du bon de commande ne peut pas être modifiée.");
        }
        construire(bc, demande, form);
        return bonCommandeRepository.save(bc);
    }

    @Transactional
    public void supprimer(Integer id, Utilisateur acheteur) {
        verifierAcheteur(acheteur);
        BonCommande bc = trouver(id);
        verifierBrouillon(bc);
        if (receptionRepository.existsByBonCommandeId(id) || factureRepository.existsByBonCommandeId(id)) {
            throw new BusinessException("Ce bon de commande est déjà utilisé par une réception ou une facture.");
        }
        bonCommandeRepository.delete(bc);
    }

    public boolean peutModifier(BonCommande bc, Utilisateur user) {
        return estAcheteur(user) && bc.getStatut() == StatutBonCommande.BROUILLON;
    }

    private void construire(BonCommande bc, DemandeAchat demande, BonCommandeForm form) {
        Fournisseur fournisseur = fournisseurRepository.findById(form.getFournisseurId())
                .filter(f -> Boolean.TRUE.equals(f.getActif()))
                .orElseThrow(() -> new BusinessException("Le fournisseur sélectionné est absent ou inactif."));
        if (form.getDateLivraisonPrevue().isBefore(LocalDate.now())) {
            throw new BusinessException("La date de livraison prévue ne peut pas être passée.");
        }
        bc.setFournisseur(fournisseur);
        bc.setDateLivraisonPrevue(form.getDateLivraisonPrevue());
        bc.setConditionsPaiement(form.getConditionsPaiement() == null || form.getConditionsPaiement().isBlank()
                ? fournisseur.getConditionsPaiement() : form.getConditionsPaiement().trim());

        List<BonCommandeLigne> anciennes = new ArrayList<>(bc.getLignes());
        anciennes.forEach(bc::removeLigne);
        for (DemandeAchatLigne daLigne : demande.getLignes()) {
            BonCommandeForm.Ligne saisie = form.getLignes().stream()
                    .filter(l -> Objects.equals(l.getDemandeAchatLigneId(), daLigne.getId()))
                    .findFirst().orElseThrow(() -> new BusinessException("Une ligne de la demande est manquante."));
            if (saisie.getPrixUnitaireHt() == null || saisie.getPrixUnitaireHt().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Le prix unitaire doit être strictement supérieur à zéro.");
            }
            BonCommandeLigne ligne = new BonCommandeLigne();
            ligne.setDemandeAchatLigne(daLigne);
            ligne.setArticle(daLigne.getArticle());
            ligne.setQuantiteCommandee(daLigne.getQuantiteDemandee());
            ligne.setPrixUnitaireHt(saisie.getPrixUnitaireHt());
            ligne.setTauxTva(daLigne.getTauxTva());
            bc.addLigne(ligne);
        }
        if (form.getLignes().size() != demande.getLignes().size()) {
            throw new BusinessException("Le bon de commande doit reprendre toutes les lignes de la demande.");
        }
    }

    private void valider(BonCommandeForm form) {
        if (form == null || form.getDemandeAchatId() == null || form.getFournisseurId() == null
                || form.getDateLivraisonPrevue() == null || form.getLignes() == null) {
            throw new BusinessException("Complétez les informations obligatoires du bon de commande.");
        }
        if (form.getConditionsPaiement() != null && form.getConditionsPaiement().length() > 100) {
            throw new BusinessException("Les conditions de paiement sont limitées à 100 caractères.");
        }
    }

    private DemandeAchat chargerDemandeApprouvee(Integer id) {
        DemandeAchat da = demandeAchatRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette demande d'achat n'existe pas."));
        if (da.getStatut() != StatutDemandeAchat.APPROUVE) {
            throw new BusinessException("La demande doit être approuvée avant la création du BC.");
        }
        if (da.getLignes().isEmpty()) throw new BusinessException("La demande ne contient aucune ligne.");
        return da;
    }

    private void verifierBrouillon(BonCommande bc) {
        if (bc.getStatut() != StatutBonCommande.BROUILLON) {
            throw new BusinessException("Seul un bon de commande en brouillon peut être modifié ou supprimé.");
        }
    }

    private boolean estAcheteur(Utilisateur user) {
        return user != null && (user.getRole() == RoleUtilisateur.ACHETEUR
                || user.getRole() == RoleUtilisateur.DIRECTEUR);
    }

    private void verifierAcheteur(Utilisateur user) {
        if (!estAcheteur(user)) throw new BusinessException("Cette action est réservée au rôle Acheteur.");
    }
}
