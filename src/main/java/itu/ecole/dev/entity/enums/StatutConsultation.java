package itu.ecole.dev.entity.enums;

public enum StatutConsultation {
    OUVERTE("Ouverte", "badge--pending"),
    CLOTUREE("Clôturée", "badge--approved"),
    ANNULEE("Annulée", "badge--rejected");

    private final String libelle;
    private final String badgeClass;

    StatutConsultation(String libelle, String badgeClass) {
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
