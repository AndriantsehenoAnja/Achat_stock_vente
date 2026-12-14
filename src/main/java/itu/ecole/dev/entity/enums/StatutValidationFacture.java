package itu.ecole.dev.entity.enums;

public enum StatutValidationFacture {
    EN_CONTROLE("En contrôle", "badge--pending"),
    BLOQUEE_ECART("Bloquée — écart", "badge--rejected"),
    VALIDEE("Validée", "badge--approved"),
    EXCEPTION_AUTORISEE("Exception autorisée", "badge--warn");

    private final String libelle;
    private final String badgeClass;

    StatutValidationFacture(String libelle, String badgeClass) {
        this.libelle = libelle;
        this.badgeClass = badgeClass;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isPayable() {
        return this == VALIDEE || this == EXCEPTION_AUTORISEE;
    }
}
