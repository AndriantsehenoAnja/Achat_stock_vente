package itu.ecole.dev.entity.enums;

public enum StatutDemandeAchat {
    BROUILLON("Brouillon", "badge--draft"),
    SOUMIS("Soumise", "badge--pending"),
    APPROUVE("Approuvée", "badge--approved"),
    REJETE("Rejetée", "badge--rejected"),
    COMMANDE("Commandée", "badge--ordered");

    private final String libelle;
    private final String badgeClass;

    StatutDemandeAchat(String libelle, String badgeClass) {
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
