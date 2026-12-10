package itu.ecole.dev.service;

import itu.ecole.dev.dto.ApprobationView;
import itu.ecole.dev.dto.ConfigurationApprobationForm;
import itu.ecole.dev.dto.RegleApprobationForm;
import itu.ecole.dev.entity.ApprovalRule;
import itu.ecole.dev.entity.ApprovalStep;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.DecisionApprobation;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.entity.enums.TypeDocument;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.ApprovalRuleRepository;
import itu.ecole.dev.repository.ApprovalStepRepository;
import itu.ecole.dev.repository.DemandeAchatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Circuit d'approbation des demandes d'achat : configuration des seuils,
 * file d'attente et contrôles d'accès.
 */
@Service
@Transactional(readOnly = true)
public class ApprobationService {

    private static final int NOMBRE_NIVEAUX = 3;

    private final ApprovalRuleRepository approvalRuleRepository;
    private final ApprovalStepRepository approvalStepRepository;
    private final DemandeAchatRepository demandeAchatRepository;

    public ApprobationService(ApprovalRuleRepository approvalRuleRepository,
                              ApprovalStepRepository approvalStepRepository,
                              DemandeAchatRepository demandeAchatRepository) {
        this.approvalRuleRepository = approvalRuleRepository;
        this.approvalStepRepository = approvalStepRepository;
        this.demandeAchatRepository = demandeAchatRepository;
    }

    // ------------------------------------------------------------------
    // Configuration des seuils
    // ------------------------------------------------------------------

    public List<ApprovalRule> regles() {
        Map<Integer, ApprovalRule> existantes = new HashMap<>();
        for (ApprovalRule regle : approvalRuleRepository
                .findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA)) {
            existantes.put(regle.getNiveau(), regle);
        }

        List<ApprovalRule> resultat = new ArrayList<>();
        for (int niveau = 1; niveau <= NOMBRE_NIVEAUX; niveau++) {
            ApprovalRule regle = existantes.get(niveau);
            resultat.add(regle != null ? regle : regleParDefaut(niveau));
        }
        return resultat;
    }

    public List<RoleUtilisateur> rolesApprobateurs() {
        return List.of(RoleUtilisateur.FINANCE,
                RoleUtilisateur.DIRECTEUR,
                RoleUtilisateur.ACHETEUR);
    }

    public boolean peutConfigurer(Utilisateur utilisateur) {
        return utilisateur != null && utilisateur.getRole() == RoleUtilisateur.DIRECTEUR;
    }

    public ConfigurationApprobationForm formulaireRegles() {
        return ConfigurationApprobationForm.depuis(regles());
    }

    /**
     * Recalcule les bornes basses pour l'affichage après une erreur de
     * validation. Les plafonds saisis sont conservés.
     */
    public ConfigurationApprobationForm preparerAffichage(ConfigurationApprobationForm form) {
        List<RegleApprobationForm> lignes;
        if (form == null || form.getRegles() == null
                || form.getRegles().size() != NOMBRE_NIVEAUX) {
            form = formulaireRegles();
            lignes = new ArrayList<>(form.getRegles());
        } else {
            lignes = new ArrayList<>(form.getRegles());
            lignes.sort(Comparator.comparing(ligne -> ligne.getNiveau() == null
                    ? 0
                    : ligne.getNiveau()));
        }

        BigDecimal minimum = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (int index = 0; index < lignes.size(); index++) {
            RegleApprobationForm ligne = lignes.get(index);
            ligne.setNiveau(index + 1);
            ligne.setMontantMin(minimum);
            if (index < NOMBRE_NIVEAUX - 1) {
                BigDecimal plafond = arrondir(ligne.getMontantMax());
                ligne.setMontantMax(plafond);
                minimum = plafond;
            } else {
                ligne.setMontantMax(null);
            }
        }
        form.setRegles(lignes);
        return form;
    }

    @Transactional
    public void enregistrerRegles(ConfigurationApprobationForm form, Utilisateur utilisateur) {
        if (!peutConfigurer(utilisateur)) {
            throw new BusinessException("Seul le Directeur peut configurer les seuils d'approbation.");
        }

        List<RegleApprobationForm> lignes = validerRegles(form);
        Map<Integer, ApprovalRule> existantes = new HashMap<>();
        for (ApprovalRule regle : approvalRuleRepository
                .findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA)) {
            existantes.put(regle.getNiveau(), regle);
        }

        List<ApprovalRule> aEnregistrer = new ArrayList<>();
        for (RegleApprobationForm ligne : lignes) {
            ApprovalRule regle = existantes.get(ligne.getNiveau());
            if (regle == null) {
                regle = new ApprovalRule();
                regle.setTypeDocument(TypeDocument.DA);
                regle.setNiveau(ligne.getNiveau());
            }
            regle.setMontantMin(ligne.getMontantMin());
            regle.setMontantMax(ligne.getMontantMax());
            regle.setRoleApprobateur(ligne.getRoleApprobateur());
            regle.setCumulatif(Boolean.TRUE.equals(ligne.getCumulatif()));
            aEnregistrer.add(regle);
        }
        approvalRuleRepository.saveAll(aEnregistrer);
    }

    private List<RegleApprobationForm> validerRegles(ConfigurationApprobationForm form) {
        if (form == null || form.getRegles() == null
                || form.getRegles().size() != NOMBRE_NIVEAUX) {
            throw new BusinessException("Le circuit doit comporter exactement trois niveaux (N1, N2, N3).");
        }

        List<RegleApprobationForm> lignes = new ArrayList<>(form.getRegles());
        lignes.sort(Comparator.comparing(ligne -> ligne.getNiveau() == null
                ? 0
                : ligne.getNiveau()));
        Set<Integer> niveaux = new HashSet<>();
        for (RegleApprobationForm ligne : lignes) {
            if (ligne.getNiveau() == null || ligne.getNiveau() < 1
                    || ligne.getNiveau() > NOMBRE_NIVEAUX) {
                throw new BusinessException("Chaque niveau doit être compris entre N1 et N3.");
            }
            niveaux.add(ligne.getNiveau());
        }
        if (!niveaux.equals(Set.of(1, 2, 3))) {
            throw new BusinessException("Les niveaux N1, N2 et N3 doivent être présents une seule fois.");
        }

        BigDecimal plafondN1 = arrondir(lignes.get(0).getMontantMax());
        BigDecimal plafondN2 = arrondir(lignes.get(1).getMontantMax());
        if (plafondN1 == null || plafondN1.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Le plafond du niveau 1 doit être supérieur à 0 Ar.");
        }
        if (plafondN2 == null || plafondN2.compareTo(plafondN1) <= 0) {
            throw new BusinessException("Le plafond du niveau 2 doit être supérieur au plafond du niveau 1.");
        }
        if (lignes.get(2).getMontantMax() != null) {
            throw new BusinessException("Le niveau 3 est sans plafond : ne renseignez pas de montant maximum.");
        }

        for (RegleApprobationForm ligne : lignes) {
            if (ligne.getRoleApprobateur() == null) {
                throw new BusinessException("Choisissez un rôle approbateur pour chaque niveau.");
            }
            if (!rolesApprobateurs().contains(ligne.getRoleApprobateur())) {
                throw new BusinessException("Le rôle " + ligne.getRoleApprobateur().getLibelle()
                        + " n'est pas habilité à valider une demande d'achat.");
            }
        }

        lignes.get(0).setMontantMin(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        lignes.get(0).setMontantMax(plafondN1);
        lignes.get(1).setMontantMin(plafondN1);
        lignes.get(1).setMontantMax(plafondN2);
        lignes.get(2).setMontantMin(plafondN2);
        lignes.get(2).setMontantMax(null);
        return lignes;
    }

    private ApprovalRule regleParDefaut(int niveau) {
        ApprovalRule regle = new ApprovalRule();
        regle.setTypeDocument(TypeDocument.DA);
        regle.setNiveau(niveau);
        regle.setCumulatif(Boolean.TRUE);
        switch (niveau) {
            case 1 -> {
                regle.setMontantMin(BigDecimal.ZERO);
                regle.setMontantMax(new BigDecimal("1000000.00"));
                regle.setRoleApprobateur(RoleUtilisateur.FINANCE);
            }
            case 2 -> {
                regle.setMontantMin(new BigDecimal("1000000.00"));
                regle.setMontantMax(new BigDecimal("5000000.00"));
                regle.setRoleApprobateur(RoleUtilisateur.DIRECTEUR);
            }
            default -> {
                regle.setMontantMin(new BigDecimal("5000000.00"));
                regle.setMontantMax(null);
                regle.setRoleApprobateur(RoleUtilisateur.DIRECTEUR);
            }
        }
        return regle;
    }

    private BigDecimal arrondir(BigDecimal montant) {
        return montant == null ? null : montant.setScale(2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------
    // File d'attente
    // ------------------------------------------------------------------

    public List<ApprobationView> demandesEnAttente(Utilisateur utilisateur) {
        List<DemandeAchat> demandes = demandeAchatRepository
                .findByStatutAvecDetails(StatutDemandeAchat.SOUMIS);
        if (demandes.isEmpty()) {
            return List.of();
        }

        Map<Integer, List<ApprovalStep>> etapesParDemande = new LinkedHashMap<>();
        for (ApprovalStep etape : approvalStepRepository
                .findByTypeDocumentOrderByDocumentIdAscLevelAsc(TypeDocument.DA)) {
            etapesParDemande.computeIfAbsent(etape.getDocumentId(), id -> new ArrayList<>())
                    .add(etape);
        }

        Map<Integer, ApprovalRule> reglesParNiveau = new HashMap<>();
        for (ApprovalRule regle : regles()) {
            reglesParNiveau.put(regle.getNiveau(), regle);
        }

        List<ApprobationView> vues = new ArrayList<>();
        for (DemandeAchat demande : demandes) {
            List<ApprovalStep> etapes = etapesParDemande.getOrDefault(demande.getId(), List.of());
            ApprovalStep courante = etapes.stream()
                    .filter(etape -> etape.getDecision() == DecisionApprobation.EN_ATTENTE)
                    .findFirst()
                    .orElse(null);
            if (courante == null) {
                continue;
            }

            ApprovalRule regle = reglesParNiveau.get(courante.getLevel());
            RoleUtilisateur role = regle != null && regle.getRoleApprobateur() != null
                    ? regle.getRoleApprobateur()
                    : RoleUtilisateur.DIRECTEUR;
            boolean createur = demande.isCreePar(utilisateur);
            boolean roleAttendu = utilisateur != null && role == utilisateur.getRole();
            boolean budgetVerifie = demande.isBudgetVerifie();
            boolean actionnable = roleAttendu && !createur && budgetVerifie;
            boolean rejetable = roleAttendu && !createur
                    && (budgetVerifie || role == RoleUtilisateur.FINANCE);
            int validees = (int) etapes.stream()
                    .filter(etape -> etape.getDecision() == DecisionApprobation.APPROUVE)
                    .count();

            vues.add(new ApprobationView(
                    demande,
                    courante.getLevel(),
                    role,
                    role.getLibelle(),
                    actionnable,
                    rejetable,
                    createur,
                    !budgetVerifie,
                    validees,
                    etapes.size()));
        }
        return vues;
    }

    public List<ApprobationView> actionsAttendues(List<ApprobationView> demandes,
                                                  Utilisateur utilisateur) {
        boolean finance = estFinance(utilisateur);
        return demandes.stream()
                .filter(demande -> demande.isActionnable()
                        || demande.isRejetable()
                        || (finance && demande.isBudgetAVerifier()))
                .toList();
    }

    public long nombreBudgetsAVerifier(List<ApprobationView> demandes) {
        return demandes.stream()
                .filter(ApprobationView::isBudgetAVerifier)
                .count();
    }

    public boolean estFinance(Utilisateur utilisateur) {
        return utilisateur != null && utilisateur.getRole() == RoleUtilisateur.FINANCE;
    }
}
