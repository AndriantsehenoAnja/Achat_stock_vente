package itu.ecole.dev.entity.enums;

public enum StatutRetourFournisseur {
    BROUILLON("Brouillon", "badge--draft"),
    VALIDE("Validé", "badge--approved"),
    ANNULE("Annulé", "badge--neutral");

    private final String libelle;
    private final String badgeClass;

    StatutRetourFournisseur(String libelle, String badgeClass) {
        this.libelle = libelle;
        this.badgeClass = badgeClass;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isModifiable() {
        return this == BROUILLON;
    }
}
