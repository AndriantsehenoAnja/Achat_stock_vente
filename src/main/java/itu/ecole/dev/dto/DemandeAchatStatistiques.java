package itu.ecole.dev.dto;

public class DemandeAchatStatistiques {

    private final long total;
    private final long brouillons;
    private final long soumises;
    private final long approuvees;
    private final long rejetees;

    public DemandeAchatStatistiques(long total,
                                    long brouillons,
                                    long soumises,
                                    long approuvees,
                                    long rejetees) {
        this.total = total;
        this.brouillons = brouillons;
        this.soumises = soumises;
        this.approuvees = approuvees;
        this.rejetees = rejetees;
    }

    public long getTotal() {
        return total;
    }

    public long getBrouillons() {
        return brouillons;
    }

    public long getSoumises() {
        return soumises;
    }

    public long getApprouvees() {
        return approuvees;
    }

    public long getRejetees() {
        return rejetees;
    }
}
