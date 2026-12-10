package itu.ecole.dev.dto;

import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.enums.RoleUtilisateur;

/**
 * Demande en attente de validation, enrichie avec l'étape courante et les
 * droits de l'utilisateur connecté.
 */
public class ApprobationView {

    private final DemandeAchat demande;
    private final Integer niveau;
    private final RoleUtilisateur role;
    private final String roleLibelle;
    private final boolean actionnable;
    private final boolean rejetable;
    private final boolean createur;
    private final boolean budgetAVerifier;
    private final int etapesValidees;
    private final int etapesTotal;

    public ApprobationView(DemandeAchat demande,
                           Integer niveau,
                           RoleUtilisateur role,
                           String roleLibelle,
                           boolean actionnable,
                           boolean rejetable,
                           boolean createur,
                           boolean budgetAVerifier,
                           int etapesValidees,
                           int etapesTotal) {
        this.demande = demande;
        this.niveau = niveau;
        this.role = role;
        this.roleLibelle = roleLibelle;
        this.actionnable = actionnable;
        this.rejetable = rejetable;
        this.createur = createur;
        this.budgetAVerifier = budgetAVerifier;
        this.etapesValidees = etapesValidees;
        this.etapesTotal = etapesTotal;
    }

    public DemandeAchat getDemande() {
        return demande;
    }

    public Integer getNiveau() {
        return niveau;
    }

    public RoleUtilisateur getRole() {
        return role;
    }

    public String getRoleLibelle() {
        return roleLibelle;
    }

    public boolean isActionnable() {
        return actionnable;
    }

    public boolean isRejetable() {
        return rejetable;
    }

    public boolean isCreateur() {
        return createur;
    }

    public boolean isBudgetAVerifier() {
        return budgetAVerifier;
    }

    public int getEtapesValidees() {
        return etapesValidees;
    }

    public int getEtapesTotal() {
        return etapesTotal;
    }

    public String getEtapeLibelle() {
        return roleLibelle + " — niveau " + niveau;
    }

    public int getProgression() {
        return etapesTotal == 0 ? 0 : Math.round(etapesValidees * 100f / etapesTotal);
    }
}
