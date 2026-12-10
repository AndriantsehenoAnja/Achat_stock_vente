package itu.ecole.dev.dto;

public class ConsultationStatistiques {

    private final long total;
    private final long ouvertes;
    private final long cloturees;
    private final long proformas;

    public ConsultationStatistiques(long total,
                                    long ouvertes,
                                    long cloturees,
                                    long proformas) {
        this.total = total;
        this.ouvertes = ouvertes;
        this.cloturees = cloturees;
        this.proformas = proformas;
    }

    public long getTotal() {
        return total;
    }

    public long getOuvertes() {
        return ouvertes;
    }

    public long getCloturees() {
        return cloturees;
    }

    public long getProformas() {
        return proformas;
    }
}
