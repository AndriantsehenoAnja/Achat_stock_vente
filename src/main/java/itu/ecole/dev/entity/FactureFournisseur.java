package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutPaiementFacture;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "facture_fournisseur",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_facture_fournisseur",
                columnNames = {"fournisseur_id", "numero_facture_fournisseur"}))
public class FactureFournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero_interne", nullable = false, unique = true, length = 30)
    private String numeroInterne;

    @Column(name = "numero_facture_fournisseur", nullable = false, length = 50)
    private String numeroFactureFournisseur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @ManyToOne
    @JoinColumn(name = "bon_commande_id")
    private BonCommande bonCommande;

    @Column(name = "date_facture", nullable = false)
    private LocalDate dateFacture;

    @Column(name = "date_echeance", nullable = false)
    private LocalDate dateEcheance;

    @Column(name = "montant_ht", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "montant_tva", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTtc;

    @Column(name = "montant_regle", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantRegle = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_validation", nullable = false, length = 30)
    private StatutValidationFacture statutValidation = StatutValidationFacture.EN_CONTROLE;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_paiement", nullable = false, length = 30)
    private StatutPaiementFacture statutPaiement = StatutPaiementFacture.A_PAYER;

    @Column(name = "motif_blocage_ou_exception", columnDefinition = "TEXT")
    private String motifBlocageOuException;

    @Column(name = "date_validation")
    private OffsetDateTime dateValidation;

    @ManyToOne
    @JoinColumn(name = "validee_par_id")
    private Utilisateur valideePar;

    @OneToMany(mappedBy = "factureFournisseur", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FactureFournisseurLigne> lignes = new ArrayList<>();

    public void addLigne(FactureFournisseurLigne ligne) {
        lignes.add(ligne);
        ligne.setFactureFournisseur(this);
    }

    public void removeLigne(FactureFournisseurLigne ligne) {
        lignes.remove(ligne);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumeroInterne() {
        return numeroInterne;
    }

    public void setNumeroInterne(String numeroInterne) {
        this.numeroInterne = numeroInterne;
    }

    public String getNumeroFactureFournisseur() {
        return numeroFactureFournisseur;
    }

    public void setNumeroFactureFournisseur(String numeroFactureFournisseur) {
        this.numeroFactureFournisseur = numeroFactureFournisseur;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public BonCommande getBonCommande() {
        return bonCommande;
    }

    public void setBonCommande(BonCommande bonCommande) {
        this.bonCommande = bonCommande;
    }

    public LocalDate getDateFacture() {
        return dateFacture;
    }

    public void setDateFacture(LocalDate dateFacture) {
        this.dateFacture = dateFacture;
    }

    public LocalDate getDateEcheance() {
        return dateEcheance;
    }

    public void setDateEcheance(LocalDate dateEcheance) {
        this.dateEcheance = dateEcheance;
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

    public BigDecimal getMontantRegle() {
        return montantRegle;
    }

    public void setMontantRegle(BigDecimal montantRegle) {
        this.montantRegle = montantRegle;
    }

    public StatutValidationFacture getStatutValidation() {
        return statutValidation;
    }

    public void setStatutValidation(StatutValidationFacture statutValidation) {
        this.statutValidation = statutValidation;
    }

    public StatutPaiementFacture getStatutPaiement() {
        return statutPaiement;
    }

    public void setStatutPaiement(StatutPaiementFacture statutPaiement) {
        this.statutPaiement = statutPaiement;
    }

    public String getMotifBlocageOuException() {
        return motifBlocageOuException;
    }

    public void setMotifBlocageOuException(String motifBlocageOuException) {
        this.motifBlocageOuException = motifBlocageOuException;
    }

    public OffsetDateTime getDateValidation() {
        return dateValidation;
    }

    public void setDateValidation(OffsetDateTime dateValidation) {
        this.dateValidation = dateValidation;
    }

    public Utilisateur getValideePar() {
        return valideePar;
    }

    public void setValideePar(Utilisateur valideePar) {
        this.valideePar = valideePar;
    }

    public boolean isPayable() {
        return statutValidation != null && statutValidation.isPayable();
    }

    public BigDecimal getSoldeDu() {
        if (montantTtc == null) return BigDecimal.ZERO;
        return montantTtc.subtract(montantRegle == null ? BigDecimal.ZERO : montantRegle);
    }

    public List<FactureFournisseurLigne> getLignes() {
        return lignes;
    }

    public void setLignes(List<FactureFournisseurLigne> lignes) {
        this.lignes = lignes;
    }
}
