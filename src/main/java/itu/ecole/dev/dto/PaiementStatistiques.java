package itu.ecole.dev.dto;

import java.math.BigDecimal;

public class PaiementStatistiques {

    private final long total;
    private final long valides;
    private final long annules;
    private final BigDecimal montantVerse;

    public PaiementStatistiques(long total,
                                long valides,
                                long annules,
                                BigDecimal montantVerse) {
        this.total = total;
        this.valides = valides;
        this.annules = annules;
        this.montantVerse = montantVerse == null ? BigDecimal.ZERO : montantVerse;
    }

    public long getTotal() { return total; }
    public long getValides() { return valides; }
    public long getAnnules() { return annules; }
    public BigDecimal getMontantVerse() { return montantVerse; }
}
