package itu.ecole.dev.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "proforma_fournisseur")
public class ProformaFournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero_proforma", nullable = false, length = 50)
    private String numeroProforma;

    @ManyToOne(optional = false)
    @JoinColumn(name = "demande_achat_id", nullable = false)
    private DemandeAchat demandeAchat;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @ManyToOne
    @JoinColumn(name = "consultation_id")
    private Consultation consultation;

    @Column(name = "date_proforma", nullable = false)
    private LocalDate dateProforma;

    @Column(name = "date_reception")
    private LocalDate dateReception;

    @Column(name = "delai_annonce_jours")
    private Integer delaiAnnonceJours;

    @Column(name = "conditions", columnDefinition = "TEXT")
    private String conditions;

    @Column(name = "note_qualite", precision = 3, scale = 1)
    private BigDecimal noteQualite;

    @Column(name = "est_retenue")
    private Boolean estRetenue = Boolean.FALSE;

    @OneToMany(mappedBy = "proformaFournisseur", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProformaFournisseurLigne> lignes = new ArrayList<>();

    public void addLigne(ProformaFournisseurLigne ligne) {
        lignes.add(ligne);
        ligne.setProformaFournisseur(this);
    }

    public void removeLigne(ProformaFournisseurLigne ligne) {
        lignes.remove(ligne);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumeroProforma() {
        return numeroProforma;
    }

    public void setNumeroProforma(String numeroProforma) {
        this.numeroProforma = numeroProforma;
    }

    public DemandeAchat getDemandeAchat() {
        return demandeAchat;
    }

    public void setDemandeAchat(DemandeAchat demandeAchat) {
        this.demandeAchat = demandeAchat;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public Consultation getConsultation() {
        return consultation;
    }

    public void setConsultation(Consultation consultation) {
        this.consultation = consultation;
    }

    public LocalDate getDateProforma() {
        return dateProforma;
    }

    public void setDateProforma(LocalDate dateProforma) {
        this.dateProforma = dateProforma;
    }

    public LocalDate getDateReception() {
        return dateReception;
    }

    public void setDateReception(LocalDate dateReception) {
        this.dateReception = dateReception;
    }

    public Integer getDelaiAnnonceJours() {
        return delaiAnnonceJours;
    }

    public void setDelaiAnnonceJours(Integer delaiAnnonceJours) {
        this.delaiAnnonceJours = delaiAnnonceJours;
    }

    public String getConditions() {
        return conditions;
    }

    public void setConditions(String conditions) {
        this.conditions = conditions;
    }

    public BigDecimal getNoteQualite() {
        return noteQualite;
    }

    public void setNoteQualite(BigDecimal noteQualite) {
        this.noteQualite = noteQualite;
    }

    public Boolean getEstRetenue() {
        return estRetenue;
    }

    public void setEstRetenue(Boolean estRetenue) {
        this.estRetenue = estRetenue;
    }

    public List<ProformaFournisseurLigne> getLignes() {
        return lignes;
    }

    public void setLignes(List<ProformaFournisseurLigne> lignes) {
        this.lignes = lignes;
    }

    // ------------------------------------------------------------------
    // Valeurs calculées
    // ------------------------------------------------------------------

    public boolean isRetenue() {
        return Boolean.TRUE.equals(estRetenue);
    }

    public int getNombreLignes() {
        return lignes.size();
    }

    public BigDecimal getTotalHt() {
        return lignes.stream()
                .map(ProformaFournisseurLigne::getMontantHt)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalTva() {
        return lignes.stream()
                .map(ProformaFournisseurLigne::getMontantTva)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalTtc() {
        return getTotalHt().add(getTotalTva()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getEcartEstimation() {
        return demandeAchat == null
                ? BigDecimal.ZERO
                : getTotalHt().subtract(demandeAchat.getTotalHt()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getNoteQualiteOuZero() {
        return noteQualite == null ? BigDecimal.ZERO : noteQualite;
    }

    public String getEtoiles() {
        int pleines = getNoteQualiteOuZero()
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
        StringBuilder etoiles = new StringBuilder();
        for (int index = 1; index <= 5; index++) {
            etoiles.append(index <= pleines ? '★' : '☆');
        }
        return etoiles.toString();
    }

    public String getNoteAffichee() {
        if (noteQualite == null) {
            return "Non notée";
        }
        return noteQualite.setScale(1, RoundingMode.HALF_UP)
                .toPlainString()
                .replace('.', ',') + " / 5";
    }

    public String getDelaiAffiche() {
        return delaiAnnonceJours == null ? "—" : delaiAnnonceJours + " jour(s)";
    }

    public ProformaFournisseurLigne getLignePourArticle(Integer articleId) {
        if (articleId == null) {
            return null;
        }
        return lignes.stream()
                .filter(ligne -> ligne.getArticle() != null
                        && articleId.equals(ligne.getArticle().getId()))
                .findFirst()
                .orElse(null);
    }

    public String getDateProformaFormatee() {
        return dateProforma == null ? "—" : dateProforma.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getDateReceptionFormatee() {
        return dateReception == null ? "—" : dateReception.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }
}
