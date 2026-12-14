package itu.ecole.dev.dto;

import itu.ecole.dev.entity.FactureFournisseur;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Facture enrichie avec son solde réel, en tenant compte des paiements et des
 * avoirs imputés.
 */
public class FactureVue {

    private final FactureFournisseur facture;
    private final BigDecimal montantPaye;
    private final BigDecimal montantAvoirs;
    private final BigDecimal solde;

    public FactureVue(FactureFournisseur facture,
                      BigDecimal montantPaye,
                      BigDecimal montantAvoirs) {
        this.facture = facture;
        this.montantPaye = valeur(montantPaye);
        this.montantAvoirs = valeur(montantAvoirs);
        this.solde = valeur(facture.getMontantTtc())
                .subtract(this.montantPaye)
                .subtract(this.montantAvoirs)
                .max(BigDecimal.ZERO);
    }

    public FactureFournisseur getFacture() {
        return facture;
    }

    public BigDecimal getMontantPaye() {
        return montantPaye;
    }

    public BigDecimal getMontantAvoirs() {
        return montantAvoirs;
    }

    public BigDecimal getSolde() {
        return solde;
    }

    public boolean isSoldee() {
        return solde.signum() == 0;
    }

    public boolean isPayable() {
        return facture.isPayable() && !isSoldee();
    }

    public boolean isEnRetard() {
        return isPayable()
                && facture.getDateEcheance() != null
                && facture.getDateEcheance().isBefore(LocalDate.now());
    }

    private static BigDecimal valeur(BigDecimal montant) {
        return montant == null ? BigDecimal.ZERO : montant;
    }
}
