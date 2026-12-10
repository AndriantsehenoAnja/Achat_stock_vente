package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.CritereConsultation;
import itu.ecole.dev.entity.enums.StatutConsultation;
import itu.ecole.dev.entity.enums.StatutSollicitation;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Consultation lancée par un acheteur auprès de plusieurs fournisseurs pour
 * une demande d'achat approuvée.
 */
@Entity
@Table(name = "consultation")
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "demande_achat_id", nullable = false)
    private DemandeAchat demandeAchat;

    @ManyToOne(optional = false)
    @JoinColumn(name = "acheteur_id", nullable = false)
    private Utilisateur acheteur;

    @Column(name = "date_creation", nullable = false)
    private OffsetDateTime dateCreation;

    @Column(name = "date_limite", nullable = false)
    private LocalDate dateLimite;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutConsultation statut = StatutConsultation.OUVERTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "critere_decision", nullable = false, length = 20)
    private CritereConsultation critereDecision = CritereConsultation.GLOBAL;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    @Column(name = "date_cloture")
    private OffsetDateTime dateCloture;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cloture_par_id")
    private Utilisateur cloturePar;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proforma_retenue_id")
    private ProformaFournisseur proformaRetenue;

    @Column(name = "commentaire_decision", columnDefinition = "TEXT")
    private String commentaireDecision;

    @OneToMany(mappedBy = "consultation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ConsultationFournisseur> sollicitations = new ArrayList<>();

    public void addSollicitation(ConsultationFournisseur sollicitation) {
        sollicitations.add(sollicitation);
        sollicitation.setConsultation(this);
    }

    public void removeSollicitation(ConsultationFournisseur sollicitation) {
        sollicitations.remove(sollicitation);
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

    public DemandeAchat getDemandeAchat() {
        return demandeAchat;
    }

    public void setDemandeAchat(DemandeAchat demandeAchat) {
        this.demandeAchat = demandeAchat;
    }

    public Utilisateur getAcheteur() {
        return acheteur;
    }

    public void setAcheteur(Utilisateur acheteur) {
        this.acheteur = acheteur;
    }

    public OffsetDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(OffsetDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDate getDateLimite() {
        return dateLimite;
    }

    public void setDateLimite(LocalDate dateLimite) {
        this.dateLimite = dateLimite;
    }

    public StatutConsultation getStatut() {
        return statut;
    }

    public void setStatut(StatutConsultation statut) {
        this.statut = statut;
    }

    public CritereConsultation getCritereDecision() {
        return critereDecision;
    }

    public void setCritereDecision(CritereConsultation critereDecision) {
        this.critereDecision = critereDecision;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public OffsetDateTime getDateCloture() {
        return dateCloture;
    }

    public void setDateCloture(OffsetDateTime dateCloture) {
        this.dateCloture = dateCloture;
    }

    public Utilisateur getCloturePar() {
        return cloturePar;
    }

    public void setCloturePar(Utilisateur cloturePar) {
        this.cloturePar = cloturePar;
    }

    public ProformaFournisseur getProformaRetenue() {
        return proformaRetenue;
    }

    public void setProformaRetenue(ProformaFournisseur proformaRetenue) {
        this.proformaRetenue = proformaRetenue;
    }

    public String getCommentaireDecision() {
        return commentaireDecision;
    }

    public void setCommentaireDecision(String commentaireDecision) {
        this.commentaireDecision = commentaireDecision;
    }

    public List<ConsultationFournisseur> getSollicitations() {
        return sollicitations;
    }

    public void setSollicitations(List<ConsultationFournisseur> sollicitations) {
        this.sollicitations = sollicitations;
    }

    // ------------------------------------------------------------------
    // Valeurs calculées
    // ------------------------------------------------------------------

    public boolean isOuverte() {
        return statut == StatutConsultation.OUVERTE;
    }

    public boolean isCloturee() {
        return statut == StatutConsultation.CLOTUREE;
    }

    public boolean isAnnulee() {
        return statut == StatutConsultation.ANNULEE;
    }

    public int getNombreFournisseurs() {
        return sollicitations.size();
    }

    public int getNombreReponses() {
        return (int) sollicitations.stream()
                .filter(s -> s.getStatut() == StatutSollicitation.REPONDU)
                .count();
    }

    public int getTauxReponse() {
        if (sollicitations.isEmpty()) {
            return 0;
        }
        return Math.round(getNombreReponses() * 100f / sollicitations.size());
    }

    public long getJoursRestants() {
        if (dateLimite == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), dateLimite);
    }

    public boolean isEnRetard() {
        return isOuverte() && dateLimite != null && dateLimite.isBefore(LocalDate.now());
    }

    public String getEcheanceLibelle() {
        if (dateLimite == null) {
            return "—";
        }
        long jours = getJoursRestants();
        if (jours > 1) {
            return "J-" + jours;
        }
        if (jours == 1) {
            return "Demain";
        }
        if (jours == 0) {
            return "Aujourd'hui";
        }
        return "Dépassée";
    }

    public String getDateCreationFormatee() {
        return formater(dateCreation);
    }

    public String getDateLimiteFormatee() {
        return dateLimite == null ? "—" : dateLimite.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getDateClotureFormatee() {
        return formater(dateCloture);
    }

    private String formater(OffsetDateTime valeur) {
        return valeur == null ? "—" : valeur.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}
