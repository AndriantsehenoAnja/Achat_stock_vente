package itu.ecole.dev.entity.enums;

public enum StatutSollicitation {
    SOLLICITE("Sollicité", "badge--neutral"),
    REPONDU("Devis reçu", "badge--approved"),
    REFUSE("Refusé", "badge--rejected"),
    SANS_REPONSE("Sans réponse", "badge--warn");

    private final String libelle;
    private final String badgeClass;

    StatutSollicitation(String libelle, String badgeClass) {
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
