package itu.ecole.dev.dto;

import java.math.BigDecimal;

/**
 * Prix d'un article dans une offre donnée.
 */
public class CelluleComparaison {

    private final BigDecimal prixUnitaireHt;
    private final BigDecimal montantHt;
    private final boolean meilleurPrix;

    public CelluleComparaison(BigDecimal prixUnitaireHt,
                              BigDecimal montantHt,
                              boolean meilleurPrix) {
        this.prixUnitaireHt = prixUnitaireHt;
        this.montantHt = montantHt;
        this.meilleurPrix = meilleurPrix;
    }

    public BigDecimal getPrixUnitaireHt() {
        return prixUnitaireHt;
    }

    public BigDecimal getMontantHt() {
        return montantHt;
    }

    public boolean isMeilleurPrix() {
        return meilleurPrix;
    }
}
