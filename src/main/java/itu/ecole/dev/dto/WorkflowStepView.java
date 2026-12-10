package itu.ecole.dev.dto;

import itu.ecole.dev.entity.enums.DecisionApprobation;
import itu.ecole.dev.entity.enums.RoleUtilisateur;

/**
 * Étape de validation enrichie pour l'affichage.
 */
public class WorkflowStepView {

    private final Integer level;
    private final RoleUtilisateur role;
    private final String roleLibelle;
    private final DecisionApprobation decision;
    private final String approverNom;
    private final String commentaire;
    private final String dateDecision;
    private final boolean courante;
    private final boolean actionnable;
    private final boolean rejetable;

    public WorkflowStepView(Integer level,
                            RoleUtilisateur role,
                            String roleLibelle,
                            DecisionApprobation decision,
                            String approverNom,
                            String commentaire,
                            String dateDecision,
                            boolean courante,
                            boolean actionnable,
                            boolean rejetable) {
        this.level = level;
        this.role = role;
        this.roleLibelle = roleLibelle;
        this.decision = decision;
        this.approverNom = approverNom;
        this.commentaire = commentaire;
        this.dateDecision = dateDecision;
        this.courante = courante;
        this.actionnable = actionnable;
        this.rejetable = rejetable;
    }

    public Integer getLevel() {
        return level;
    }

    public RoleUtilisateur getRole() {
        return role;
    }

    public String getRoleLibelle() {
        return roleLibelle;
    }

    public DecisionApprobation getDecision() {
        return decision;
    }

    public String getApproverNom() {
        return approverNom;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public String getDateDecision() {
        return dateDecision;
    }

    public boolean isCourante() {
        return courante;
    }

    public boolean isActionnable() {
        return actionnable;
    }

    public boolean isRejetable() {
        return rejetable;
    }
}
