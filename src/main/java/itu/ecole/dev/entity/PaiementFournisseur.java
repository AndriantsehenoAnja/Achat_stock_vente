package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.ModePaiement;
import itu.ecole.dev.entity.enums.StatutPaiementFournisseur;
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
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "paiement_fournisseur")
public class PaiementFournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero_reglement", nullable = false, unique = true, length = 30)
    private String numeroReglement;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @Column(name = "date_paiement", nullable = false)
    private LocalDate datePaiement;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode_paiement", nullable = false, length = 30)
    private ModePaiement modePaiement;

    @Column(name = "reference_bancaire", length = 100)
    private String referenceBancaire;

    @Column(name = "montant_total_verse", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantTotalVerse;

    @ManyToOne(optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutPaiementFournisseur statut = StatutPaiementFournisseur.VALIDE;

    @OneToMany(mappedBy = "paiementFournisseur", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PaiementAffectation> affectations = new ArrayList<>();

    public void addAffectation(PaiementAffectation affectation) {
        affectations.add(affectation);
        affectation.setPaiementFournisseur(this);
    }

    public void removeAffectation(PaiementAffectation affectation) {
        affectations.remove(affectation);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumeroReglement() {
        return numeroReglement;
    }

    public void setNumeroReglement(String numeroReglement) {
        this.numeroReglement = numeroReglement;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public ModePaiement getModePaiement() {
        return modePaiement;
    }

    public void setModePaiement(ModePaiement modePaiement) {
        this.modePaiement = modePaiement;
    }

    public String getReferenceBancaire() {
        return referenceBancaire;
    }

    public void setReferenceBancaire(String referenceBancaire) {
        this.referenceBancaire = referenceBancaire;
    }

    public BigDecimal getMontantTotalVerse() {
        return montantTotalVerse;
    }

    public void setMontantTotalVerse(BigDecimal montantTotalVerse) {
        this.montantTotalVerse = montantTotalVerse;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public StatutPaiementFournisseur getStatut() {
        return statut;
    }

    public void setStatut(StatutPaiementFournisseur statut) {
        this.statut = statut;
    }

    public boolean isAnnule() {
        return statut == StatutPaiementFournisseur.ANNULE;
    }

    public List<PaiementAffectation> getAffectations() {
        return affectations;
    }

    public void setAffectations(List<PaiementAffectation> affectations) {
        this.affectations = affectations;
    }
}
