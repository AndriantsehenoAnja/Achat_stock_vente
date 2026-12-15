package itu.ecole.dev.service;

import itu.ecole.dev.dto.DemandeAchatForm;
import itu.ecole.dev.dto.DemandeAchatStatistiques;
import itu.ecole.dev.dto.LigneDemandeForm;
import itu.ecole.dev.dto.WorkflowStepView;
import itu.ecole.dev.entity.ApprovalRule;
import itu.ecole.dev.entity.ApprovalStep;
import itu.ecole.dev.entity.Article;
import itu.ecole.dev.entity.CentreCout;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.DemandeAchatLigne;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.DecisionApprobation;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.entity.enums.TypeDocument;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.ApprovalRuleRepository;
import itu.ecole.dev.repository.ApprovalStepRepository;
import itu.ecole.dev.repository.ArticleRepository;
import itu.ecole.dev.repository.CentreCoutRepository;
import itu.ecole.dev.repository.DemandeAchatRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class DemandeAchatService {

    private final DemandeAchatRepository demandeAchatRepository;
    private final ApprovalRuleRepository approvalRuleRepository;
    private final ApprovalStepRepository approvalStepRepository;
    private final ArticleRepository articleRepository;
    private final CentreCoutRepository centreCoutRepository;

    public DemandeAchatService(DemandeAchatRepository demandeAchatRepository,
                               ApprovalRuleRepository approvalRuleRepository,
                               ApprovalStepRepository approvalStepRepository,
                               ArticleRepository articleRepository,
                               CentreCoutRepository centreCoutRepository) {
        this.demandeAchatRepository = demandeAchatRepository;
        this.approvalRuleRepository = approvalRuleRepository;
        this.approvalStepRepository = approvalStepRepository;
        this.articleRepository = articleRepository;
        this.centreCoutRepository = centreCoutRepository;
    }

    // ------------------------------------------------------------------
    // Consultation
    // ------------------------------------------------------------------

    public List<DemandeAchat> rechercher(StatutDemandeAchat statut, Integer centreCoutId, String recherche) {
        String q = recherche == null ? null : recherche.trim();
        return demandeAchatRepository.rechercher(statut, centreCoutId, q);
    }

    public DemandeAchat trouver(Integer id) {
        return demandeAchatRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette demande d'achat n'existe pas."));
    }

    public DemandeAchatStatistiques statistiques() {
        return new DemandeAchatStatistiques(
                demandeAchatRepository.count(),
                demandeAchatRepository.countByStatut(StatutDemandeAchat.BROUILLON),
                demandeAchatRepository.countByStatut(StatutDemandeAchat.SOUMIS),
                demandeAchatRepository.countByStatut(StatutDemandeAchat.APPROUVE),
                demandeAchatRepository.countByStatut(StatutDemandeAchat.REJETE));
    }

    public List<Article> articlesActifs() {
        return articleRepository.findByActifTrue();
    }

    public List<CentreCout> centresCout() {
        return centreCoutRepository.findAll(Sort.by(Sort.Direction.ASC, "code"));
    }

    /**
     * Construit l'historique de validation affichable. La première étape en
     * attente est celle qui peut être décidée par le rôle attendu.
     */
    public List<WorkflowStepView> workflow(DemandeAchat demande, Utilisateur utilisateur) {
        List<ApprovalStep> etapes = approvalStepRepository
                .findByTypeDocumentAndDocumentIdOrderByLevelAsc(TypeDocument.DA, demande.getId());
        if (etapes.isEmpty()) {
            return List.of();
        }

        Map<Integer, ApprovalRule> regles = new LinkedHashMap<>();
        for (ApprovalRule regle : approvalRuleRepository.findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA)) {
            regles.put(regle.getNiveau(), regle);
        }

        Integer premierNiveauEnAttente = etapes.stream()
                .filter(e -> e.getDecision() == DecisionApprobation.EN_ATTENTE)
                .map(ApprovalStep::getLevel)
                .findFirst()
                .orElse(null);

        List<WorkflowStepView> vues = new ArrayList<>();
        for (ApprovalStep etape : etapes) {
            ApprovalRule regle = regles.get(etape.getLevel());
            RoleUtilisateur role = regle != null ? regle.getRoleApprobateur() : RoleUtilisateur.DIRECTEUR;
            boolean courante = etape.getDecision() == DecisionApprobation.EN_ATTENTE
                    && Objects.equals(etape.getLevel(), premierNiveauEnAttente);
            boolean decideurAttendu = courante
                    && demande.getStatut() == StatutDemandeAchat.SOUMIS
                    && !demande.isCreePar(utilisateur)
                    && utilisateur != null
                    && role == utilisateur.getRole();
            boolean actionnable = decideurAttendu && demande.isBudgetVerifie();
            // La Finance peut rejeter avant le contrôle budgétaire (budget
            // insuffisant). Les autres rôles ne peuvent décider qu'après.
            boolean rejetable = decideurAttendu
                    && (demande.isBudgetVerifie() || role == RoleUtilisateur.FINANCE);

            vues.add(new WorkflowStepView(
                    etape.getLevel(),
                    role,
                    role.getLibelle() + " — niveau " + etape.getLevel(),
                    etape.getDecision(),
                    etape.getApproverNom(),
                    etape.getCommentaire(),
                    etape.getDecidedAtFormate(),
                    courante,
                    actionnable,
                    rejetable));
        }
        return vues;
    }

    // ------------------------------------------------------------------
    // Cycle de vie de la demande
    // ------------------------------------------------------------------

    @Transactional
    public DemandeAchat creer(Utilisateur demandeur, DemandeAchatForm form) {
        if (demandeur == null || (demandeur.getRole() != RoleUtilisateur.DEMANDEUR
                && demandeur.getRole() != RoleUtilisateur.DIRECTEUR)) {
            throw new BusinessException("Seul le rôle Demandeur peut créer une demande d'achat.");
        }
        List<LigneValidee> lignes = validerFormulaire(form);
        CentreCout centre = chargerCentre(form.getCentreCoutId());

        DemandeAchat demande = new DemandeAchat();
        demande.setNumero(demandeAchatRepository.prochainNumero());
        demande.setDemandeur(demandeur);
        demande.setCentreCout(centre);
        demande.setDateDemande(LocalDateTime.now());
        demande.setDateSouhaitee(form.getDateSouhaitee());
        demande.setJustification(form.getJustification().trim());
        demande.setBudgetVerifie(false);
        demande.setStatut(StatutDemandeAchat.BROUILLON);
        ajouterLignes(demande, lignes);

        return demandeAchatRepository.save(demande);
    }

    @Transactional
    public DemandeAchat modifier(Integer id, Utilisateur utilisateur, DemandeAchatForm form) {
        DemandeAchat demande = charger(id);
        verifierCreateur(demande, utilisateur, "modifier");
        if (!demande.isModifiable()) {
            throw new BusinessException("Seule une demande en brouillon peut être modifiée.");
        }

        List<LigneValidee> lignes = validerFormulaire(form);
        CentreCout centre = chargerCentre(form.getCentreCoutId());

        demande.setCentreCout(centre);
        demande.setDateSouhaitee(form.getDateSouhaitee());
        demande.setJustification(form.getJustification().trim());
        demande.setBudgetVerifie(false);
        demande.setMotifRejet(null);
        demande.setDateDecision(null);
        demande.setDecidePar(null);

        demande.getLignes().clear();
        ajouterLignes(demande, lignes);
        return demande;
    }

    @Transactional
    public void supprimer(Integer id, Utilisateur utilisateur) {
        DemandeAchat demande = charger(id);
        verifierCreateur(demande, utilisateur, "supprimer");
        if (!demande.isModifiable()) {
            throw new BusinessException("Seule une demande en brouillon peut être supprimée.");
        }
        demandeAchatRepository.delete(demande);
    }

    @Transactional
    public DemandeAchat soumettre(Integer id, Utilisateur utilisateur) {
        DemandeAchat demande = charger(id);
        verifierCreateur(demande, utilisateur, "soumettre");
        if (!demande.isSoumissible()) {
            throw new BusinessException("Cette demande a déjà été soumise.");
        }
        validerContenuExistant(demande);

        demande.setStatut(StatutDemandeAchat.SOUMIS);
        demande.setDateSoumission(OffsetDateTime.now());
        demande.setMotifRejet(null);
        demande.setBudgetVerifie(false);

        supprimerEtapes(demande.getId());
        creerEtapesApprobation(demande);
        return demande;
    }

    // ------------------------------------------------------------------
    // Contrôle budgétaire et décision
    // ------------------------------------------------------------------

    @Transactional
    public DemandeAchat verifierBudget(Integer id, Utilisateur finance) {
        if (finance == null || (finance.getRole() != RoleUtilisateur.FINANCE
                && finance.getRole() != RoleUtilisateur.DIRECTEUR)) {
            throw new BusinessException("Seul le service Finance peut vérifier la disponibilité budgétaire.");
        }

        DemandeAchat demande = charger(id);
        if (demande.getStatut() != StatutDemandeAchat.SOUMIS) {
            throw new BusinessException("La demande doit être soumise avant la vérification budgétaire.");
        }
        if (demande.isBudgetVerifie()) {
            throw new BusinessException("Le budget de cette demande est déjà vérifié.");
        }
        if (demande.getTotalHt().compareTo(demande.getBudgetDisponible()) > 0) {
            throw new BusinessException("Budget insuffisant : "
                    + formatMontant(demande.getTotalHt())
                    + " Ar HT demandés pour "
                    + formatMontant(demande.getBudgetDisponible())
                    + " Ar disponibles sur le centre "
                    + demande.getCentreCout().getCode() + ".");
        }

        demande.setBudgetVerifie(true);
        return demande;
    }

    @Transactional
    public DemandeAchat approuver(Integer id, Utilisateur approbateur, String commentaire) {
        DemandeAchat demande = chargerPourDecision(id, approbateur);
        List<ApprovalStep> etapes = etapesDeLaDemande(demande);
        ApprovalStep etape = etapes.stream()
                .filter(e -> e.getDecision() == DecisionApprobation.EN_ATTENTE)
                .findFirst()
                .orElseThrow(() -> new BusinessException("Aucune étape de validation n'est en attente."));
        verifierRoleApprobateur(demande, etape, approbateur);

        etape.setApprover(approbateur);
        etape.setDecision(DecisionApprobation.APPROUVE);
        etape.setCommentaire(nettoyer(commentaire));
        etape.setDecidedAt(LocalDateTime.now());

        boolean resteUneEtape = etapes.stream()
                .anyMatch(e -> e.getDecision() == DecisionApprobation.EN_ATTENTE);

        if (!resteUneEtape) {
            demande.setStatut(StatutDemandeAchat.APPROUVE);
            demande.setDateDecision(OffsetDateTime.now());
            demande.setDecidePar(approbateur);
        }
        return demande;
    }

    @Transactional
    public DemandeAchat rejeter(Integer id, Utilisateur approbateur, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new BusinessException("Le motif de rejet est obligatoire.");
        }

        DemandeAchat demande = chargerPourRejet(id, approbateur);
        List<ApprovalStep> etapes = etapesDeLaDemande(demande);
        ApprovalStep etape = etapes.stream()
                .filter(e -> e.getDecision() == DecisionApprobation.EN_ATTENTE)
                .findFirst()
                .orElseThrow(() -> new BusinessException("Aucune étape de validation n'est en attente."));
        verifierRoleApprobateur(demande, etape, approbateur);

        etape.setApprover(approbateur);
        etape.setDecision(DecisionApprobation.REJETE);
        etape.setCommentaire(motif.trim());
        etape.setDecidedAt(LocalDateTime.now());

        // Les étapes suivantes n'ont plus lieu d'être : on ne conserve que
        // l'historique des décisions déjà prises et le rejet courant.
        etapes.stream()
                .filter(e -> e.getDecision() == DecisionApprobation.EN_ATTENTE)
                .filter(e -> !Objects.equals(e.getId(), etape.getId()))
                .forEach(approvalStepRepository::delete);

        demande.setStatut(StatutDemandeAchat.REJETE);
        demande.setMotifRejet(motif.trim());
        demande.setDateDecision(OffsetDateTime.now());
        demande.setDecidePar(approbateur);
        return demande;
    }

    // ------------------------------------------------------------------
    // Droits d'affichage
    // ------------------------------------------------------------------

    public boolean peutModifier(DemandeAchat demande, Utilisateur utilisateur) {
        return demande.isModifiable() && (demande.isCreePar(utilisateur) || estDirecteur(utilisateur));
    }

    public boolean peutSupprimer(DemandeAchat demande, Utilisateur utilisateur) {
        return demande.isModifiable() && (demande.isCreePar(utilisateur) || estDirecteur(utilisateur));
    }

    public boolean peutSoumettre(DemandeAchat demande, Utilisateur utilisateur) {
        return demande.isSoumissible() && (demande.isCreePar(utilisateur) || estDirecteur(utilisateur));
    }

    public boolean peutVerifierBudget(DemandeAchat demande, Utilisateur utilisateur) {
        return utilisateur != null
                && (utilisateur.getRole() == RoleUtilisateur.FINANCE
                    || utilisateur.getRole() == RoleUtilisateur.DIRECTEUR)
                && demande.getStatut() == StatutDemandeAchat.SOUMIS
                && !demande.isBudgetVerifie();
    }

    // ------------------------------------------------------------------
    // Validation et construction
    // ------------------------------------------------------------------

    private List<LigneValidee> validerFormulaire(DemandeAchatForm form) {
        if (form == null) {
            throw new BusinessException("Le formulaire est vide.");
        }
        if (form.getCentreCoutId() == null) {
            throw new BusinessException("Choisissez un centre de coût.");
        }
        if (form.getDateSouhaitee() == null) {
            throw new BusinessException("Indiquez la date souhaitée.");
        }
        if (form.getDateSouhaitee().isBefore(LocalDate.now())) {
            throw new BusinessException("La date souhaitée doit être aujourd'hui ou dans le futur.");
        }
        if (form.getJustification() == null || form.getJustification().isBlank()) {
            throw new BusinessException("La justification est obligatoire.");
        }
        if (form.getJustification().trim().length() > 2000) {
            throw new BusinessException("La justification ne peut pas dépasser 2 000 caractères.");
        }

        List<LigneDemandeForm> lignesSaisies = form.getLignes() == null
                ? List.of()
                : form.getLignes().stream().filter(Objects::nonNull).filter(l -> !l.estVide()).toList();

        if (lignesSaisies.isEmpty()) {
            throw new BusinessException("Ajoutez au moins une ligne d'article.");
        }

        List<Integer> articleIds = lignesSaisies.stream()
                .map(LigneDemandeForm::getArticleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Integer, Article> articles = new LinkedHashMap<>();
        for (Article article : articleRepository.findAllById(articleIds)) {
            articles.put(article.getId(), article);
        }

        Set<Integer> dejaVus = new HashSet<>();
        List<LigneValidee> resultat = new ArrayList<>();
        int numero = 1;
        for (LigneDemandeForm ligne : lignesSaisies) {
            if (ligne.getArticleId() == null) {
                throw new BusinessException("Sélectionnez un article sur la ligne " + numero + ".");
            }
            Article article = articles.get(ligne.getArticleId());
            if (article == null || !Boolean.TRUE.equals(article.getActif())) {
                throw new BusinessException("L'article de la ligne " + numero + " est introuvable ou inactif.");
            }
            if (!dejaVus.add(article.getId())) {
                throw new BusinessException("L'article " + article.getReference()
                        + " apparaît plusieurs fois. Regroupez les quantités sur une seule ligne.");
            }
            if (ligne.getQuantiteDemandee() == null
                    || ligne.getQuantiteDemandee().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("La quantité de la ligne " + numero
                        + " doit être strictement supérieure à 0.");
            }
            if (ligne.getPrixEstimeUnitaire() == null
                    || ligne.getPrixEstimeUnitaire().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Le prix estimé de la ligne " + numero
                        + " doit être strictement supérieur à 0.");
            }
            resultat.add(new LigneValidee(article, ligne.getQuantiteDemandee(), ligne.getPrixEstimeUnitaire()));
            numero++;
        }
        return resultat;
    }

    private void validerContenuExistant(DemandeAchat demande) {
        if (demande.getLignes().isEmpty()) {
            throw new BusinessException("La demande ne contient aucune ligne.");
        }
        if (demande.getDateSouhaitee() == null || demande.getDateSouhaitee().isBefore(LocalDate.now())) {
            throw new BusinessException("La date souhaitée est dépassée. Modifiez la demande avant de la soumettre.");
        }
        for (DemandeAchatLigne ligne : demande.getLignes()) {
            if (ligne.getQuantiteDemandee() == null
                    || ligne.getQuantiteDemandee().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Une ligne a une quantité invalide.");
            }
            if (ligne.getPrixEstimeUnitaire() == null
                    || ligne.getPrixEstimeUnitaire().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Une ligne a un prix estimé invalide.");
            }
            if (ligne.getArticle() == null || !Boolean.TRUE.equals(ligne.getArticle().getActif())) {
                throw new BusinessException("Un article de la demande n'est plus actif.");
            }
        }
    }

    private void ajouterLignes(DemandeAchat demande, List<LigneValidee> lignes) {
        for (LigneValidee ligne : lignes) {
            DemandeAchatLigne entite = new DemandeAchatLigne();
            entite.setArticle(ligne.article());
            entite.setQuantiteDemandee(ligne.quantite());
            entite.setPrixEstimeUnitaire(ligne.prix());
            demande.addLigne(entite);
        }
    }

    private CentreCout chargerCentre(Integer centreCoutId) {
        return centreCoutRepository.findById(centreCoutId)
                .orElseThrow(() -> new BusinessException("Le centre de coût sélectionné n'existe pas."));
    }

    // ------------------------------------------------------------------
    // Workflow
    // ------------------------------------------------------------------

    private void creerEtapesApprobation(DemandeAchat demande) {
        List<ApprovalRule> regles = determinerRegles(demande.getTotalHt());
        List<ApprovalStep> etapes = new ArrayList<>();

        if (regles.isEmpty()) {
            // Aucune règle configurée : la direction valide par défaut.
            ApprovalStep etape = new ApprovalStep();
            etape.setTypeDocument(TypeDocument.DA);
            etape.setDocumentId(demande.getId());
            etape.setLevel(1);
            etape.setDecision(DecisionApprobation.EN_ATTENTE);
            etapes.add(etape);
        } else {
            for (ApprovalRule regle : regles) {
                ApprovalStep etape = new ApprovalStep();
                etape.setTypeDocument(TypeDocument.DA);
                etape.setDocumentId(demande.getId());
                etape.setLevel(regle.getNiveau());
                etape.setDecision(DecisionApprobation.EN_ATTENTE);
                etapes.add(etape);
            }
        }

        approvalStepRepository.saveAll(etapes);
    }

    /**
     * Sélectionne la règle la plus haute dont la tranche contient le montant,
     * puis ajoute les niveaux inférieurs si la validation est cumulative.
     *
     * Les tranches sont interprétées comme (montant minimum, montant maximum] :
     * avec N1 ≤ 1 M Ar et N2 ≤ 5 M Ar, un montant de 1 M Ar déclenche N1 et un
     * montant de 2 M Ar déclenche N1 puis N2 (règles cumulatives).
     */
    private List<ApprovalRule> determinerRegles(BigDecimal montant) {
        List<ApprovalRule> regles = approvalRuleRepository
                .findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA);
        if (regles.isEmpty() || montant == null) {
            return List.of();
        }

        ApprovalRule cible = null;
        for (ApprovalRule regle : regles) {
            if (regle.getMontantMin() == null) {
                continue;
            }
            boolean auDessusDuMinimum = montant.compareTo(regle.getMontantMin()) > 0
                    || (montant.compareTo(BigDecimal.ZERO) > 0
                    && regle.getMontantMin().compareTo(BigDecimal.ZERO) == 0);
            boolean sousLePlafond = regle.getMontantMax() == null
                    || montant.compareTo(regle.getMontantMax()) <= 0;
            if (auDessusDuMinimum
                    && sousLePlafond
                    && (cible == null || regle.getNiveau() > cible.getNiveau())) {
                cible = regle;
            }
        }

        if (cible == null) {
            return List.of();
        }
        if (!Boolean.TRUE.equals(cible.getCumulatif())) {
            return List.of(cible);
        }

        final Integer niveauCible = cible.getNiveau();
        return regles.stream()
                .filter(r -> r.getNiveau() <= niveauCible)
                .toList();
    }

    /**
     * Circuit prévisionnel appliqué à un montant donné. Utilisé pour afficher
     * les niveaux requis avant la soumission d'un brouillon.
     */
    public List<ApprovalRule> circuitRequis(BigDecimal montant) {
        return determinerRegles(montant);
    }

    private DemandeAchat chargerPourDecision(Integer id, Utilisateur approbateur) {
        DemandeAchat demande = charger(id);
        if (demande.getStatut() != StatutDemandeAchat.SOUMIS) {
            throw new BusinessException("Cette demande n'est pas en attente de décision.");
        }
        if (!demande.isBudgetVerifie()) {
            throw new BusinessException("La finance doit d'abord vérifier la disponibilité budgétaire.");
        }
        if (demande.isCreePar(approbateur)) {
            throw new BusinessException("Le créateur d'une demande ne peut pas l'approuver lui-même.");
        }
        return demande;
    }

    /**
     * Un rejet peut intervenir sans contrôle budgétaire préalable : c'est
     * précisément le cas lorsque la Finance constate que le budget est
     * insuffisant.
     */
    private DemandeAchat chargerPourRejet(Integer id, Utilisateur approbateur) {
        DemandeAchat demande = charger(id);
        if (demande.getStatut() != StatutDemandeAchat.SOUMIS) {
            throw new BusinessException("Cette demande n'est pas en attente de décision.");
        }
        if (demande.isCreePar(approbateur)) {
            throw new BusinessException("Le créateur d'une demande ne peut pas la rejeter lui-même.");
        }
        if (!demande.isBudgetVerifie()
                && (approbateur == null || approbateur.getRole() != RoleUtilisateur.FINANCE)) {
            throw new BusinessException("La finance doit d'abord vérifier la disponibilité budgétaire.");
        }
        return demande;
    }

    private List<ApprovalStep> etapesDeLaDemande(DemandeAchat demande) {
        return approvalStepRepository
                .findByTypeDocumentAndDocumentIdOrderByLevelAsc(TypeDocument.DA, demande.getId());
    }

    private void verifierRoleApprobateur(DemandeAchat demande, ApprovalStep etape, Utilisateur approbateur) {
        RoleUtilisateur roleAttendu = approvalRuleRepository
                .findByTypeDocumentAndNiveau(TypeDocument.DA, etape.getLevel())
                .map(ApprovalRule::getRoleApprobateur)
                .orElse(RoleUtilisateur.DIRECTEUR);

        if (approbateur == null || approbateur.getRole() != roleAttendu) {
            throw new BusinessException("Cette étape doit être traitée par le rôle "
                    + roleAttendu.getLibelle() + ".");
        }
    }

    private void supprimerEtapes(Integer demandeId) {
        List<ApprovalStep> etapes = approvalStepRepository
                .findByTypeDocumentAndDocumentIdOrderByLevelAsc(TypeDocument.DA, demandeId);
        if (!etapes.isEmpty()) {
            approvalStepRepository.deleteAll(etapes);
        }
    }

    private DemandeAchat charger(Integer id) {
        return demandeAchatRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette demande d'achat n'existe pas."));
    }

    private void verifierCreateur(DemandeAchat demande, Utilisateur utilisateur, String action) {
        if (!demande.isCreePar(utilisateur) && !estDirecteur(utilisateur)) {
            throw new BusinessException("Seul le demandeur peut " + action + " cette demande.");
        }
    }

    private boolean estDirecteur(Utilisateur utilisateur) {
        return utilisateur != null && utilisateur.getRole() == RoleUtilisateur.DIRECTEUR;
    }

    // ------------------------------------------------------------------
    // Utilitaires
    // ------------------------------------------------------------------

    private String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }

    private String formatMontant(BigDecimal montant) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.FRANCE);
        format.setMaximumFractionDigits(0);
        return format.format(montant);
    }

    private record LigneValidee(Article article, BigDecimal quantite, BigDecimal prix) {
    }
}
