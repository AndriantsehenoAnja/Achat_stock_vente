package itu.ecole.dev.entity.enums;

public enum CritereConsultation {
    PRIX("Prix", "Retenir l'offre au montant total le plus bas."),
    DELAI("Délai", "Privilégier le délai de livraison le plus court."),
    QUALITE("Qualité", "Privilégier la meilleure note qualité."),
    CONDITIONS("Conditions", "Comparer les conditions de paiement et de livraison."),
    GLOBAL("Score global", "Combiner le prix (50 %), le délai (30 %) et la qualité (20 %).");

    private final String libelle;
    private final String description;

    CritereConsultation(String libelle, String description) {
        this.libelle = libelle;
        this.description = description;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getDescription() {
        return description;
    }
}
