package itu.ecole.dev.dto;

import java.math.BigDecimal;

public class FactureStatistiques {

    private final long total;
    private final long enControle;
    private final long bloquees;
    private final long validees;
    private final long soldees;
    private final BigDecimal montantDu;

    public FactureStatistiques(long total,
                               long enControle,
                               long bloquees,
                               long validees,
                               long soldees,
                               BigDecimal montantDu) {
        this.total = total;
        this.enControle = enControle;
        this.bloquees = bloquees;
        this.validees = validees;
        this.soldees = soldees;
        this.montantDu = montantDu == null ? BigDecimal.ZERO : montantDu;
    }

    public long getTotal() { return total; }
    public long getEnControle() { return enControle; }
    public long getBloquees() { return bloquees; }
    public long getValidees() { return validees; }
    public long getSoldees() { return soldees; }
    public BigDecimal getMontantDu() { return montantDu; }
}
