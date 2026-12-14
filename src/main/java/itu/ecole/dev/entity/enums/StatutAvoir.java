package itu.ecole.dev.entity.enums;

public enum StatutAvoir {
    DISPONIBLE("Disponible", "badge--info"),
    IMPUTE("Imputé", "badge--approved"),
    ANNULE("Annulé", "badge--neutral");

    private final String libelle;
    private final String badgeClass;

    StatutAvoir(String libelle, String badgeClass) {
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
