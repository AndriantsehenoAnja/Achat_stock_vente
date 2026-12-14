package itu.ecole.dev.entity.enums;

public enum ModePaiement {
    VIREMENT("Virement"),
    CHEQUE("Chèque"),
    ESPECES("Espèces"),
    MOBILE_MONEY("Mobile money");

    private final String libelle;

    ModePaiement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
