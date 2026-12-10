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
import java.time.LocalDate;

@Entity
@Table(name = "receipt_line")
public class ReceiptLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "reception_id", nullable = false)
    private Reception reception;

    @ManyToOne(optional = false)
    @JoinColumn(name = "purchase_order_line_id", nullable = false)
    private BonCommandeLigne bonCommandeLigne;

    @ManyToOne(optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @ManyToOne(optional = false)
    @JoinColumn(name = "depot_destination_id", nullable = false)
    private Depot depotDestination;

    @Column(name = "numero_lot", length = 50)
    private String numeroLot;

    @Column(name = "date_peremption")
    private LocalDate datePeremption;

    @Column(name = "quantite_recue", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteRecue;

    @Column(name = "quantite_acceptee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteAcceptee;

    @Column(name = "quantite_refusee", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantiteRefusee;

    @Column(name = "motif_refus", columnDefinition = "TEXT")
    private String motifRefus;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Reception getReception() {
        return reception;
    }

    public void setReception(Reception reception) {
        this.reception = reception;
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

    public Depot getDepotDestination() {
        return depotDestination;
    }

    public void setDepotDestination(Depot depotDestination) {
        this.depotDestination = depotDestination;
    }

    public String getNumeroLot() {
        return numeroLot;
    }

    public void setNumeroLot(String numeroLot) {
        this.numeroLot = numeroLot;
    }

    public LocalDate getDatePeremption() {
        return datePeremption;
    }

    public void setDatePeremption(LocalDate datePeremption) {
        this.datePeremption = datePeremption;
    }

    public BigDecimal getQuantiteRecue() {
        return quantiteRecue;
    }

    public void setQuantiteRecue(BigDecimal quantiteRecue) {
        this.quantiteRecue = quantiteRecue;
    }

    public BigDecimal getQuantiteAcceptee() {
        return quantiteAcceptee;
    }

    public void setQuantiteAcceptee(BigDecimal quantiteAcceptee) {
        this.quantiteAcceptee = quantiteAcceptee;
    }

    public BigDecimal getQuantiteRefusee() {
        return quantiteRefusee;
    }

    public void setQuantiteRefusee(BigDecimal quantiteRefusee) {
        this.quantiteRefusee = quantiteRefusee;
    }

    public String getMotifRefus() {
        return motifRefus;
    }

    public void setMotifRefus(String motifRefus) {
        this.motifRefus = motifRefus;
    }
}
