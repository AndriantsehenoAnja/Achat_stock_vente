package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "demande_achat")
public class DemandeAchat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "demandeur_id", nullable = false)
    private Utilisateur demandeur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "centre_cout_id", nullable = false)
    private CentreCout centreCout;

    @Column(name = "date_demande", nullable = false)
    private LocalDateTime dateDemande;

    @Column(name = "date_souhaitee", nullable = false)
    private LocalDate dateSouhaitee;

    @Column(name = "justification", nullable = false, columnDefinition = "TEXT")
    private String justification;

    @Column(name = "budget_verifie")
    private Boolean budgetVerifie = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    private StatutDemandeAchat statut = StatutDemandeAchat.BROUILLON;

    @Column(name = "motif_rejet", columnDefinition = "TEXT")
    private String motifRejet;

    @Column(name = "date_soumission")
    private OffsetDateTime dateSoumission;

    @Column(name = "date_decision")
    private OffsetDateTime dateDecision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decide_par_id")
    private Utilisateur decidePar;

    @OneToMany(mappedBy = "demandeAchat", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DemandeAchatLigne> lignes = new ArrayList<>();

    public void addLigne(DemandeAchatLigne ligne) {
        lignes.add(ligne);
        ligne.setDemandeAchat(this);
    }

    public void removeLigne(DemandeAchatLigne ligne) {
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

    public Utilisateur getDemandeur() {
        return demandeur;
    }

    public void setDemandeur(Utilisateur demandeur) {
        this.demandeur = demandeur;
    }

    public CentreCout getCentreCout() {
        return centreCout;
    }

    public void setCentreCout(CentreCout centreCout) {
        this.centreCout = centreCout;
    }

    public LocalDateTime getDateDemande() {
        return dateDemande;
    }

    public void setDateDemande(LocalDateTime dateDemande) {
        this.dateDemande = dateDemande;
    }

    public LocalDate getDateSouhaitee() {
        return dateSouhaitee;
    }

    public void setDateSouhaitee(LocalDate dateSouhaitee) {
        this.dateSouhaitee = dateSouhaitee;
    }

    public String getJustification() {
        return justification;
    }

    public void setJustification(String justification) {
        this.justification = justification;
    }

    public Boolean getBudgetVerifie() {
        return budgetVerifie;
    }

    public void setBudgetVerifie(Boolean budgetVerifie) {
        this.budgetVerifie = budgetVerifie;
    }

    public StatutDemandeAchat getStatut() {
        return statut;
    }

    public void setStatut(StatutDemandeAchat statut) {
        this.statut = statut;
    }

    public String getMotifRejet() {
        return motifRejet;
    }

    public void setMotifRejet(String motifRejet) {
        this.motifRejet = motifRejet;
    }

    public OffsetDateTime getDateSoumission() {
        return dateSoumission;
    }

    public void setDateSoumission(OffsetDateTime dateSoumission) {
        this.dateSoumission = dateSoumission;
    }

    public OffsetDateTime getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(OffsetDateTime dateDecision) {
        this.dateDecision = dateDecision;
    }

    public Utilisateur getDecidePar() {
        return decidePar;
    }

    public void setDecidePar(Utilisateur decidePar) {
        this.decidePar = decidePar;
    }

    public List<DemandeAchatLigne> getLignes() {
        return lignes;
    }

    public void setLignes(List<DemandeAchatLigne> lignes) {
        this.lignes = lignes;
    }

    // ------------------------------------------------------------------
    // Valeurs calculées (non persistées)
    // ------------------------------------------------------------------

    public BigDecimal getTotalHt() {
        return lignes.stream()
                .map(DemandeAchatLigne::getMontantHt)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalTva() {
        return lignes.stream()
                .map(DemandeAchatLigne::getMontantTva)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalTtc() {
        return getTotalHt().add(getTotalTva()).setScale(2, RoundingMode.HALF_UP);
    }

    public int getNombreLignes() {
        return lignes.size();
    }

    public boolean isBudgetVerifie() {
        return Boolean.TRUE.equals(budgetVerifie);
    }

    public BigDecimal getBudgetDisponible() {
        return centreCout != null && centreCout.getBudgetDisponible() != null
                ? centreCout.getBudgetDisponible()
                : BigDecimal.ZERO;
    }

    public BigDecimal getEcartBudget() {
        return getBudgetDisponible().subtract(getTotalHt());
    }

    public boolean isBudgetSuffisant() {
        return getEcartBudget().compareTo(BigDecimal.ZERO) >= 0;
    }

    public boolean isCreePar(Utilisateur utilisateur) {
        return utilisateur != null
                && demandeur != null
                && demandeur.getId() != null
                && demandeur.getId().equals(utilisateur.getId());
    }

    public boolean isModifiable() {
        return statut == StatutDemandeAchat.BROUILLON;
    }

    public boolean isSoumissible() {
        return statut == StatutDemandeAchat.BROUILLON;
    }

    public boolean isEnAttenteDeValidation() {
        return statut == StatutDemandeAchat.SOUMIS;
    }

    public boolean isApprouvee() {
        return statut == StatutDemandeAchat.APPROUVE;
    }

    public String getDateDemandeFormatee() {
        return formater(dateDemande, "dd/MM/yyyy HH:mm");
    }

    public String getDateSouhaiteeFormatee() {
        return formater(dateSouhaitee, "dd/MM/yyyy");
    }

    public String getDateSoumissionFormatee() {
        return formater(dateSoumission, "dd/MM/yyyy HH:mm");
    }

    public String getDateDecisionFormatee() {
        return formater(dateDecision, "dd/MM/yyyy HH:mm");
    }

    private String formater(Object valeur, String motif) {
        if (valeur == null) {
            return "—";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(motif);
        return switch (valeur) {
            case LocalDateTime dateTime -> dateTime.format(formatter);
            case LocalDate date -> date.format(formatter);
            case OffsetDateTime offsetDateTime -> offsetDateTime.format(formatter);
            default -> String.valueOf(valeur);
        };
    }
}
