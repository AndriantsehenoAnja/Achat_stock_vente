package itu.ecole.dev.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Ligne de formulaire d'une demande d'achat.
 */
public class LigneDemandeForm {

    private Integer articleId;
    private BigDecimal quantiteDemandee;
    private BigDecimal prixEstimeUnitaire;

    public LigneDemandeForm() {
    }

    public LigneDemandeForm(Integer articleId, BigDecimal quantiteDemandee, BigDecimal prixEstimeUnitaire) {
        this.articleId = articleId;
        this.quantiteDemandee = quantiteDemandee;
        this.prixEstimeUnitaire = prixEstimeUnitaire;
    }

    public boolean estVide() {
        return articleId == null
                && (quantiteDemandee == null || quantiteDemandee.compareTo(BigDecimal.ZERO) == 0)
                && prixEstimeUnitaire == null;
    }

    public BigDecimal getMontantHt() {
        if (quantiteDemandee == null || prixEstimeUnitaire == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return quantiteDemandee.multiply(prixEstimeUnitaire).setScale(2, RoundingMode.HALF_UP);
    }

    public Integer getArticleId() {
        return articleId;
    }

    public void setArticleId(Integer articleId) {
        this.articleId = articleId;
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
}
