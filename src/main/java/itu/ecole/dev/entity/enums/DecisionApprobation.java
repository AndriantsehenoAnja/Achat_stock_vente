package itu.ecole.dev.entity.enums;

public enum DecisionApprobation {
    EN_ATTENTE("En attente", "badge--pending"),
    APPROUVE("Approuvée", "badge--approved"),
    REJETE("Rejetée", "badge--rejected");

    private final String libelle;
    private final String badgeClass;

    DecisionApprobation(String libelle, String badgeClass) {
        this.libelle = libelle;
        this.badgeClass = badgeClass;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
