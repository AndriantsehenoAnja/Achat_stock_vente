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

@Entity
@Table(name = "retour_fournisseur_ligne")
public class RetourFournisseurLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "retour_id", nullable = false)
    private RetourFournisseur retourFournisseur;

    @ManyToOne
    @JoinColumn(name = "bon_commande_ligne_id")
    private BonCommandeLigne bonCommandeLigne;

    @ManyToOne(optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @ManyToOne(optional = false)
    @JoinColumn(name = "depot_id", nullable = false)
    private Depot depot;

    @Column(name = "numero_lot", length = 50)
    private String numeroLot;

    @Column(name = "quantite_retournee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteRetournee;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public RetourFournisseur getRetourFournisseur() {
        return retourFournisseur;
    }

    public void setRetourFournisseur(RetourFournisseur retourFournisseur) {
        this.retourFournisseur = retourFournisseur;
    }

    public BonCommandeLigne getBonCommandeLigne() {
        return bonCommandeLigne;
    }

    public void setBonCommandeLigne(BonCommandeLigne bonCommandeLigne) {
        this.bonCommandeLigne = bonCommandeLigne;
    }

    public Article getArticle() {
        return article;
    }

    public void setArticle(Article article) {
        this.article = article;
    }

    public Depot getDepot() {
        return depot;
    }

    public void setDepot(Depot depot) {
        this.depot = depot;
    }

    public String getNumeroLot() {
        return numeroLot;
    }

    public void setNumeroLot(String numeroLot) {
        this.numeroLot = numeroLot;
    }

    public BigDecimal getQuantiteRetournee() {
        return quantiteRetournee;
    }

    public void setQuantiteRetournee(BigDecimal quantiteRetournee) {
        this.quantiteRetournee = quantiteRetournee;
    }
}
