package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutRapprochement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "facture_fournisseur_ligne")
public class FactureFournisseurLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "facture_id", nullable = false)
    private FactureFournisseur factureFournisseur;

    @ManyToOne
    @JoinColumn(name = "bon_commande_ligne_id")
    private BonCommandeLigne bonCommandeLigne;

    @ManyToOne
    @JoinColumn(name = "receipt_line_id")
    private ReceiptLine receiptLine;

    @ManyToOne(optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(name = "quantite_facturee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteFacturee;

    @Column(name = "prix_unitaire_ht", nullable = false, precision = 15, scale = 2)
    private BigDecimal prixUnitaireHt;

    @Column(name = "taux_tva", nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(name = "montant_ht", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "montant_tva", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTtc;

    @Column(name = "quantite_rapprochee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteRapprochee = BigDecimal.ZERO;

    @Column(name = "ecart_prix_unitaire", nullable = false, precision = 15, scale = 2)
    private BigDecimal ecartPrixUnitaire = BigDecimal.ZERO;

    @Column(name = "ecart_quantite", nullable = false, precision = 12, scale = 2)
    private BigDecimal ecartQuantite = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_rapprochement", nullable = false, length = 20)
    private StatutRapprochement statutRapprochement = StatutRapprochement.NON_VERIFIE;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public FactureFournisseur getFactureFournisseur() {
        return factureFournisseur;
    }

    public void setFactureFournisseur(FactureFournisseur factureFournisseur) {
        this.factureFournisseur = factureFournisseur;
    }

    public BonCommandeLigne getBonCommandeLigne() {
        return bonCommandeLigne;
    }

    public void setBonCommandeLigne(BonCommandeLigne bonCommandeLigne) {
        this.bonCommandeLigne = bonCommandeLigne;
    }

    public ReceiptLine getReceiptLine() {
        return receiptLine;
    }

    public void setReceiptLine(ReceiptLine receiptLine) {
        this.receiptLine = receiptLine;
    }

    public Article getArticle() {
        return article;
    }

    public void setArticle(Article article) {
        this.article = article;
    }

    public BigDecimal getQuantiteFacturee() {
        return quantiteFacturee;
    }

    public void setQuantiteFacturee(BigDecimal quantiteFacturee) {
        this.quantiteFacturee = quantiteFacturee;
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
        return montantHt;
    }

    public void setMontantHt(BigDecimal montantHt) {
        this.montantHt = montantHt;
    }

    public BigDecimal getMontantTva() {
        return montantTva;
    }

    public void setMontantTva(BigDecimal montantTva) {
        this.montantTva = montantTva;
    }

    public BigDecimal getMontantTtc() {
        return montantTtc;
    }

    public void setMontantTtc(BigDecimal montantTtc) {
        this.montantTtc = montantTtc;
    }

    public BigDecimal getQuantiteRapprochee() {
        return quantiteRapprochee;
    }

    public void setQuantiteRapprochee(BigDecimal quantiteRapprochee) {
        this.quantiteRapprochee = quantiteRapprochee;
    }

    public BigDecimal getEcartPrixUnitaire() {
        return ecartPrixUnitaire;
    }

    public void setEcartPrixUnitaire(BigDecimal ecartPrixUnitaire) {
        this.ecartPrixUnitaire = ecartPrixUnitaire;
    }

    public BigDecimal getEcartQuantite() {
        return ecartQuantite;
    }

    public void setEcartQuantite(BigDecimal ecartQuantite) {
        this.ecartQuantite = ecartQuantite;
    }

    public StatutRapprochement getStatutRapprochement() {
        return statutRapprochement;
    }

    public void setStatutRapprochement(StatutRapprochement statutRapprochement) {
        this.statutRapprochement = statutRapprochement;
    }
}
