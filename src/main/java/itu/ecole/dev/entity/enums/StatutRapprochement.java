package itu.ecole.dev.entity.enums;

public enum StatutRapprochement {
    NON_VERIFIE("Non vérifié", "badge--neutral"),
    CONFORME("Conforme", "badge--approved"),
    ECART_TOLERE("Écart toléré", "badge--warn"),
    ECART_BLOQUE("Écart bloqué", "badge--rejected");

    private final String libelle;
    private final String badgeClass;

    StatutRapprochement(String libelle, String badgeClass) {
        this.libelle = libelle;
        this.badgeClass = badgeClass;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isBloque() {
        return this == ECART_BLOQUE;
    }
}
