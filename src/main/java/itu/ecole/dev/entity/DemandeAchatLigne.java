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
@Table(name = "demande_achat_ligne")
public class DemandeAchatLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "demande_achat_id", nullable = false)
    private DemandeAchat demandeAchat;

    @ManyToOne(optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(name = "quantite_demandee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteDemandee;

    @Column(name = "prix_estime_unitaire", precision = 15, scale = 2)
    private BigDecimal prixEstimeUnitaire;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public DemandeAchat getDemandeAchat() {
        return demandeAchat;
    }

    public void setDemandeAchat(DemandeAchat demandeAchat) {
        this.demandeAchat = demandeAchat;
    }

    public Article getArticle() {
        return article;
    }

    public void setArticle(Article article) {
        this.article = article;
    }

    public BigDecimal getQuantiteDemandee() {
        return quantiteDemandee;
    }

    public void setQuantiteDemandee(BigDecimal quantiteDemandee) {
        this.quantiteDemandee = quantiteDemandee;
    }

    public BigDecimal getPrixEstimeUnitaire() {
        return prixEstimeUnitaire;
    }

    public void setPrixEstimeUnitaire(BigDecimal prixEstimeUnitaire) {
        this.prixEstimeUnitaire = prixEstimeUnitaire;
    }

    public BigDecimal getMontantHt() {
        if (quantiteDemandee == null || prixEstimeUnitaire == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return quantiteDemandee.multiply(prixEstimeUnitaire).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTauxTva() {
        return article != null && article.getTauxTva() != null
                ? article.getTauxTva()
                : new BigDecimal("20.00");
    }

    public BigDecimal getMontantTva() {
        return getMontantHt()
                .multiply(getTauxTva())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMontantTtc() {
        return getMontantHt().add(getMontantTva());
    }
}
