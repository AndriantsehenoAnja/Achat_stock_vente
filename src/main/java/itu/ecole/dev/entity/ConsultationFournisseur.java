package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutSollicitation;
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
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Fournisseur sollicité dans le cadre d'une consultation.
 */
@Entity
@Table(name = "consultation_fournisseur")
public class ConsultationFournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "consultation_id", nullable = false)
    private Consultation consultation;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @Column(name = "date_sollicitation", nullable = false)
    private OffsetDateTime dateSollicitation;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutSollicitation statut = StatutSollicitation.SOLLICITE;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Consultation getConsultation() {
        return consultation;
    }

    public void setConsultation(Consultation consultation) {
        this.consultation = consultation;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public OffsetDateTime getDateSollicitation() {
        return dateSollicitation;
    }

    public void setDateSollicitation(OffsetDateTime dateSollicitation) {
        this.dateSollicitation = dateSollicitation;
    }

    public StatutSollicitation getStatut() {
        return statut;
    }

    public void setStatut(StatutSollicitation statut) {
        this.statut = statut;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public boolean isRepondu() {
        return statut == StatutSollicitation.REPONDU;
    }

    public String getDateSollicitationFormatee() {
        if (dateSollicitation == null) {
            return "—";
        }
        return dateSollicitation.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }
}
