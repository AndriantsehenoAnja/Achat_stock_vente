package itu.ecole.dev.dto;

import itu.ecole.dev.entity.ProformaFournisseur;
import java.math.BigDecimal;

/**
 * Offre fournisseur enrichie pour la comparaison.
 */
public class ComparaisonOffre {

    private final ProformaFournisseur proforma;
    private final BigDecimal totalHt;
    private final BigDecimal totalTtc;
    private final BigDecimal ecartEstimation;
    private final BigDecimal score;
    private final int rang;
    private final boolean meilleurPrix;
    private final boolean meilleurDelai;
    private final boolean meilleureQualite;
    private final boolean recommandee;

    public ComparaisonOffre(ProformaFournisseur proforma,
                            BigDecimal totalHt,
                            BigDecimal totalTtc,
                            BigDecimal ecartEstimation,
                            BigDecimal score,
                            int rang,
                            boolean meilleurPrix,
                            boolean meilleurDelai,
                            boolean meilleureQualite,
                            boolean recommandee) {
        this.proforma = proforma;
        this.totalHt = totalHt;
        this.totalTtc = totalTtc;
        this.ecartEstimation = ecartEstimation;
        this.score = score;
        this.rang = rang;
        this.meilleurPrix = meilleurPrix;
        this.meilleurDelai = meilleurDelai;
        this.meilleureQualite = meilleureQualite;
        this.recommandee = recommandee;
    }

    public ProformaFournisseur getProforma() {
        return proforma;
    }

    public BigDecimal getTotalHt() {
        return totalHt;
    }

    public BigDecimal getTotalTtc() {
        return totalTtc;
    }

    public BigDecimal getEcartEstimation() {
        return ecartEstimation;
    }

    public boolean isEcartPositif() {
        return ecartEstimation != null && ecartEstimation.compareTo(BigDecimal.ZERO) > 0;
    }

    public BigDecimal getScore() {
        return score;
    }

    public int getRang() {
        return rang;
    }

    public boolean isMeilleurPrix() {
        return meilleurPrix;
    }

    public boolean isMeilleurDelai() {
        return meilleurDelai;
    }

    public boolean isMeilleureQualite() {
        return meilleureQualite;
    }

    public boolean isRecommandee() {
        return recommandee;
    }
}
