package itu.ecole.dev.dto;

import itu.ecole.dev.entity.DemandeAchat;
import java.math.BigDecimal;
import java.util.List;

/**
 * Vue consolidée de la comparaison des pro-formas d'une consultation.
 */
public class ComparaisonConsultation {

    private final DemandeAchat demande;
    private final List<ComparaisonOffre> offres;
    private final List<ArticleComparaison> articles;
    private final BigDecimal totalEstimeHt;
    private final BigDecimal meilleurTotalHt;
    private final BigDecimal ecartMeilleureOffre;

    public ComparaisonConsultation(DemandeAchat demande,
                                   List<ComparaisonOffre> offres,
                                   List<ArticleComparaison> articles,
                                   BigDecimal totalEstimeHt,
                                   BigDecimal meilleurTotalHt,
                                   BigDecimal ecartMeilleureOffre) {
        this.demande = demande;
        this.offres = offres;
        this.articles = articles;
        this.totalEstimeHt = totalEstimeHt;
        this.meilleurTotalHt = meilleurTotalHt;
        this.ecartMeilleureOffre = ecartMeilleureOffre;
    }

    public DemandeAchat getDemande() {
        return demande;
    }

    public List<ComparaisonOffre> getOffres() {
        return offres;
    }

    public List<ArticleComparaison> getArticles() {
        return articles;
    }

    public BigDecimal getTotalEstimeHt() {
        return totalEstimeHt;
    }

    public BigDecimal getMeilleurTotalHt() {
        return meilleurTotalHt;
    }

    public BigDecimal getEcartMeilleureOffre() {
        return ecartMeilleureOffre;
    }

    public int getNombreOffres() {
        return offres.size();
    }

    public boolean isAuMoinsDeuxOffres() {
        return offres.size() >= 2;
    }

    public boolean isAvecOffres() {
        return !offres.isEmpty();
    }
}
