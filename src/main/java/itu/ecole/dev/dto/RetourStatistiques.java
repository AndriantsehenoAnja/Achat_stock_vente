package itu.ecole.dev.dto;

public class RetourStatistiques {

    private final long total;
    private final long brouillons;
    private final long valides;
    private final long annules;

    public RetourStatistiques(long total, long brouillons, long valides, long annules) {
        this.total = total;
        this.brouillons = brouillons;
        this.valides = valides;
        this.annules = annules;
    }

    public long getTotal() { return total; }
    public long getBrouillons() { return brouillons; }
    public long getValides() { return valides; }
    public long getAnnules() { return annules; }
}
