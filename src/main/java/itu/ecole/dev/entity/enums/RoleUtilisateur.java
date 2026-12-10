package itu.ecole.dev.entity.enums;

public enum RoleUtilisateur {
    DEMANDEUR("Demandeur"),
    ACHETEUR("Acheteur"),
    FINANCE("Finance"),
    MAGASINIER("Magasinier"),
    DIRECTEUR("Directeur");

    private final String libelle;

    RoleUtilisateur(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
