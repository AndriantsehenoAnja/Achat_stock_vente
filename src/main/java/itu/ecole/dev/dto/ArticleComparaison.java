package itu.ecole.dev.dto;

import itu.ecole.dev.entity.Article;
import itu.ecole.dev.entity.DemandeAchatLigne;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Ligne d'article comparée entre les différentes offres.
 */
public class ArticleComparaison {

    private final DemandeAchatLigne ligne;
    private final BigDecimal quantite;
    private final BigDecimal prixEstime;
    private final Map<Integer, CelluleComparaison> cellules;

    public ArticleComparaison(DemandeAchatLigne ligne,
                              BigDecimal quantite,
                              BigDecimal prixEstime,
                              Map<Integer, CelluleComparaison> cellules) {
        this.ligne = ligne;
        this.quantite = quantite;
        this.prixEstime = prixEstime;
        this.cellules = cellules;
    }

    public DemandeAchatLigne getLigne() {
        return ligne;
    }

    public Article getArticle() {
        return ligne.getArticle();
    }

    public BigDecimal getQuantite() {
        return quantite;
    }

    public BigDecimal getPrixEstime() {
        return prixEstime;
    }

    public Map<Integer, CelluleComparaison> getCellules() {
        return cellules;
    }
}
