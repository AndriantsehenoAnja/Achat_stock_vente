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
@Table(name = "bon_commande_ligne")
public class BonCommandeLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "bon_commande_id", nullable = false)
    private BonCommande bonCommande;

    @ManyToOne
    @JoinColumn(name = "demande_achat_ligne_id")
    private DemandeAchatLigne demandeAchatLigne;

    @ManyToOne(optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(name = "quantite_commandee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteCommandee;

    @Column(name = "quantite_recue_acceptee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteRecueAcceptee = BigDecimal.ZERO;

    @Column(name = "quantite_facturee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteFacturee = BigDecimal.ZERO;

    @Column(name = "quantite_retournee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteRetournee = BigDecimal.ZERO;

    @Column(name = "prix_unitaire_ht", nullable = false, precision = 15, scale = 2)
    private BigDecimal prixUnitaireHt;

    @Column(name = "taux_tva", nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxTva = new BigDecimal("20.00");

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public BonCommande getBonCommande() {
        return bonCommande;
    }

    public void setBonCommande(BonCommande bonCommande) {
        this.bonCommande = bonCommande;
    }

    public DemandeAchatLigne getDemandeAchatLigne() {
        return demandeAchatLigne;
    }

    public void setDemandeAchatLigne(DemandeAchatLigne demandeAchatLigne) {
        this.demandeAchatLigne = demandeAchatLigne;
    }

    public Article getArticle() {
        return article;
    }

    public void setArticle(Article article) {
        this.article = article;
    }

    public BigDecimal getQuantiteCommandee() {
        return quantiteCommandee;
    }

    public void setQuantiteCommandee(BigDecimal quantiteCommandee) {
        this.quantiteCommandee = quantiteCommandee;
    }

    public BigDecimal getQuantiteRecueAcceptee() {
        return quantiteRecueAcceptee;
    }

    public void setQuantiteRecueAcceptee(BigDecimal quantiteRecueAcceptee) {
        this.quantiteRecueAcceptee = quantiteRecueAcceptee;
    }

    public BigDecimal getQuantiteFacturee() {
        return quantiteFacturee;
    }

    public void setQuantiteFacturee(BigDecimal quantiteFacturee) {
        this.quantiteFacturee = quantiteFacturee;
    }

    public BigDecimal getQuantiteRetournee() {
        return quantiteRetournee;
    }

    public void setQuantiteRetournee(BigDecimal quantiteRetournee) {
        this.quantiteRetournee = quantiteRetournee;
    }

    public BigDecimal getQuantiteRetournable() {
        BigDecimal recue = quantiteRecueAcceptee == null ? BigDecimal.ZERO : quantiteRecueAcceptee;
        BigDecimal retournee = quantiteRetournee == null ? BigDecimal.ZERO : quantiteRetournee;
        return recue.subtract(retournee).max(BigDecimal.ZERO);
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

    public BigDecimal getMontantHt() {
        if (quantiteCommandee == null || prixUnitaireHt == null) return BigDecimal.ZERO.setScale(2);
        return quantiteCommandee.multiply(prixUnitaireHt).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMontantTva() {
        if (tauxTva == null) return BigDecimal.ZERO.setScale(2);
        return getMontantHt().multiply(tauxTva).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMontantTtc() {
        return getMontantHt().add(getMontantTva());
    }
}
