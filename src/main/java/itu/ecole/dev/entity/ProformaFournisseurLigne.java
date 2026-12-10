package itu.ecole.dev.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "proforma_fournisseur_ligne")
public class ProformaFournisseurLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "proforma_id", nullable = false)
    private ProformaFournisseur proformaFournisseur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(name = "quantite", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantite;

    @Column(name = "prix_unitaire_ht", nullable = false, precision = 15, scale = 2)
    private BigDecimal prixUnitaireHt;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva = new BigDecimal("20.00");

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public ProformaFournisseur getProformaFournisseur() {
        return proformaFournisseur;
    }

    public void setProformaFournisseur(ProformaFournisseur proformaFournisseur) {
        this.proformaFournisseur = proformaFournisseur;
    }

    public Article getArticle() {
        return article;
    }

    public void setArticle(Article article) {
        this.article = article;
    }

    public BigDecimal getQuantite() {
        return quantite;
    }

    public void setQuantite(BigDecimal quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaireHt() {
        return prixUnitaireHt;
    }

    public void setPrixUnitaireHt(BigDecimal prixUnitaireHt) {
        this.prixUnitaireHt = prixUnitaireHt;
    }

    public BigDecimal getTauxTva() {
        return tauxTva;
    }

    public void setTauxTva(BigDecimal tauxTva) {
        this.tauxTva = tauxTva;
    }

    // ------------------------------------------------------------------
    // Valeurs calculées
    // ------------------------------------------------------------------

    public BigDecimal getMontantHt() {
        if (quantite == null || prixUnitaireHt == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return quantite.multiply(prixUnitaireHt).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTauxTvaEffectif() {
        return tauxTva == null ? new BigDecimal("20.00") : tauxTva;
    }

    public BigDecimal getMontantTva() {
        return getMontantHt()
                .multiply(getTauxTvaEffectif())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMontantTtc() {
        return getMontantHt().add(getMontantTva()).setScale(2, RoundingMode.HALF_UP);
    }
}
