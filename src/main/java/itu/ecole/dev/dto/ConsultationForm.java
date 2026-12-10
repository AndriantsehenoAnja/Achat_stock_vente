package itu.ecole.dev.dto;

import itu.ecole.dev.entity.Consultation;
import itu.ecole.dev.entity.ConsultationFournisseur;
import itu.ecole.dev.entity.enums.CritereConsultation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Formulaire de création / modification d'une consultation fournisseurs.
 */
public class ConsultationForm {

    @NotNull(message = "Choisissez la demande d'achat à consulter.")
    private Integer demandeAchatId;

    @NotNull(message = "Indiquez la date limite de réponse.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateLimite;

    @NotNull(message = "Choisissez le critère de décision.")
    private CritereConsultation critereDecision = CritereConsultation.GLOBAL;

    @Size(max = 2000, message = "Le commentaire ne peut pas dépasser 2 000 caractères.")
    private String commentaire;

    @Size(min = 2, message = "Sollicitez au moins deux fournisseurs pour permettre la comparaison.")
    private List<Integer> fournisseurIds = new ArrayList<>();

    public ConsultationForm() {
    }

    public static ConsultationForm depuis(Consultation consultation) {
        ConsultationForm form = new ConsultationForm();
        form.setDemandeAchatId(consultation.getDemandeAchat().getId());
        form.setDateLimite(consultation.getDateLimite());
        form.setCritereDecision(consultation.getCritereDecision());
        form.setCommentaire(consultation.getCommentaire());
        form.setFournisseurIds(consultation.getSollicitations().stream()
                .map(ConsultationFournisseur::getFournisseur)
                .map(fournisseur -> fournisseur.getId())
                .toList());
        return form;
    }

    public Integer getDemandeAchatId() {
        return demandeAchatId;
    }

    public void setDemandeAchatId(Integer demandeAchatId) {
        this.demandeAchatId = demandeAchatId;
    }

    public LocalDate getDateLimite() {
        return dateLimite;
    }

    public void setDateLimite(LocalDate dateLimite) {
        this.dateLimite = dateLimite;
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

    public List<Integer> getFournisseurIds() {
        return fournisseurIds;
    }

    public void setFournisseurIds(List<Integer> fournisseurIds) {
        this.fournisseurIds = fournisseurIds == null ? new ArrayList<>() : fournisseurIds;
    }
}
