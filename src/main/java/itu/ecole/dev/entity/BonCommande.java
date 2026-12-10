package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutBonCommande;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bon_commande")
public class BonCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @Column(name = "version", nullable = false)
    private Integer version = 1;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "acheteur_id", nullable = false)
    private Utilisateur acheteur;

    @Column(name = "date_commande", nullable = false)
    private LocalDateTime dateCommande;

    @Column(name = "date_livraison_prevue")
    private LocalDate dateLivraisonPrevue;

    @Column(name = "conditions_paiement", length = 100)
    private String conditionsPaiement;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    private StatutBonCommande statut = StatutBonCommande.BROUILLON;

    @Column(name = "montant_total_ht", precision = 15, scale = 2)
    private BigDecimal montantTotalHt = BigDecimal.ZERO;

    @Column(name = "montant_total_tva", precision = 15, scale = 2)
    private BigDecimal montantTotalTva = BigDecimal.ZERO;

    @Column(name = "montant_total_ttc", precision = 15, scale = 2)
    private BigDecimal montantTotalTtc = BigDecimal.ZERO;

    @OneToMany(mappedBy = "bonCommande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BonCommandeLigne> lignes = new ArrayList<>();

    public void addLigne(BonCommandeLigne ligne) {
        lignes.add(ligne);
        ligne.setBonCommande(this);
    }

    public void removeLigne(BonCommandeLigne ligne) {
        lignes.remove(ligne);
    }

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

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public Utilisateur getAcheteur() {
        return acheteur;
    }

    public void setAcheteur(Utilisateur acheteur) {
        this.acheteur = acheteur;
    }

    public LocalDateTime getDateCommande() {
        return dateCommande;
    }

    public void setDateCommande(LocalDateTime dateCommande) {
        this.dateCommande = dateCommande;
    }

    public LocalDate getDateLivraisonPrevue() {
        return dateLivraisonPrevue;
    }

    public void setDateLivraisonPrevue(LocalDate dateLivraisonPrevue) {
        this.dateLivraisonPrevue = dateLivraisonPrevue;
    }

    public String getConditionsPaiement() {
        return conditionsPaiement;
    }

    public void setConditionsPaiement(String conditionsPaiement) {
        this.conditionsPaiement = conditionsPaiement;
    }

    public StatutBonCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutBonCommande statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantTotalHt() {
        return montantTotalHt;
    }

    public void setMontantTotalHt(BigDecimal montantTotalHt) {
        this.montantTotalHt = montantTotalHt;
    }

    public BigDecimal getMontantTotalTva() {
        return montantTotalTva;
    }

    public void setMontantTotalTva(BigDecimal montantTotalTva) {
        this.montantTotalTva = montantTotalTva;
    }

    public BigDecimal getMontantTotalTtc() {
        return montantTotalTtc;
    }

    public void setMontantTotalTtc(BigDecimal montantTotalTtc) {
        this.montantTotalTtc = montantTotalTtc;
    }

    public List<BonCommandeLigne> getLignes() {
        return lignes;
    }

    public void setLignes(List<BonCommandeLigne> lignes) {
        this.lignes = lignes;
    }
}
