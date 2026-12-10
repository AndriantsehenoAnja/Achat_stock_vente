package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutAvoir;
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
import java.time.LocalDate;

@Entity
@Table(name = "avoir_fournisseur")
public class AvoirFournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @ManyToOne
    @JoinColumn(name = "facture_origine_id")
    private FactureFournisseur factureOrigine;

    @ManyToOne
    @JoinColumn(name = "retour_fournisseur_id")
    private RetourFournisseur retourFournisseur;

    @Column(name = "date_avoir", nullable = false)
    private LocalDate dateAvoir;

    @Column(name = "montant_ttc", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutAvoir statut = StatutAvoir.DISPONIBLE;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public FactureFournisseur getFactureOrigine() {
        return factureOrigine;
    }

    public void setFactureOrigine(FactureFournisseur factureOrigine) {
        this.factureOrigine = factureOrigine;
    }

    public RetourFournisseur getRetourFournisseur() {
        return retourFournisseur;
    }

    public void setRetourFournisseur(RetourFournisseur retourFournisseur) {
        this.retourFournisseur = retourFournisseur;
    }

    public LocalDate getDateAvoir() {
        return dateAvoir;
    }

    public void setDateAvoir(LocalDate dateAvoir) {
        this.dateAvoir = dateAvoir;
    }

    public BigDecimal getMontantTtc() {
        return montantTtc;
    }

    public void setMontantTtc(BigDecimal montantTtc) {
        this.montantTtc = montantTtc;
    }

    public StatutAvoir getStatut() {
        return statut;
    }

    public void setStatut(StatutAvoir statut) {
        this.statut = statut;
    }
}
