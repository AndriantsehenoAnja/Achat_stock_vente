package itu.ecole.dev.dto;

import java.math.BigDecimal;

public class AvoirStatistiques {

    private final long total;
    private final long disponibles;
    private final long imputes;
    private final long annules;
    private final BigDecimal montantDisponible;

    public AvoirStatistiques(long total,
                             long disponibles,
                             long imputes,
                             long annules,
                             BigDecimal montantDisponible) {
        this.total = total;
        this.disponibles = disponibles;
        this.imputes = imputes;
        this.annules = annules;
        this.montantDisponible = montantDisponible == null ? BigDecimal.ZERO : montantDisponible;
    }

    public long getTotal() { return total; }
    public long getDisponibles() { return disponibles; }
    public long getImputes() { return imputes; }
    public long getAnnules() { return annules; }
    public BigDecimal getMontantDisponible() { return montantDisponible; }
}
