package itu.ecole.dev.entity.enums;

public enum StatutPaiementFacture {
    A_PAYER("À payer", "badge--warn"),
    PARTIELLEMENT_PAYEE("Partiellement payée", "badge--pending"),
    SOLDEE("Soldée", "badge--approved");

    private final String libelle;
    private final String badgeClass;

    StatutPaiementFacture(String libelle, String badgeClass) {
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
