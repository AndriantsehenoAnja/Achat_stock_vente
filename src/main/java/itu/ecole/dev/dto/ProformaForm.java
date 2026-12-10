package itu.ecole.dev.dto;

import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.DemandeAchatLigne;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.ProformaFournisseur;
import itu.ecole.dev.entity.ProformaFournisseurLigne;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Formulaire de saisie d'une pro-forma fournisseur.
 */
public class ProformaForm {

    private Integer consultationId;

    private String consultationNumero;

    private String demandeNumero;

    private Integer fournisseurId;

    private String fournisseurNom;

    @NotBlank(message = "Le numéro de la pro-forma est obligatoire.")
    @Size(max = 50, message = "Le numéro ne peut pas dépasser 50 caractères.")
    private String numeroProforma;

    @NotNull(message = "Indiquez la date de la pro-forma.")
    @PastOrPresent(message = "La date de la pro-forma ne peut pas être dans le futur.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateProforma;

    @NotNull(message = "Indiquez le délai de livraison annoncé.")
    @Min(value = 0, message = "Le délai doit être positif ou nul.")
    @Max(value = 365, message = "Le délai ne peut pas dépasser 365 jours.")
    private Integer delaiAnnonceJours;

    @NotNull(message = "Attribuez une note qualité de 0 à 5.")
    @DecimalMin(value = "0.0", message = "La note qualité doit être comprise entre 0 et 5.")
    @DecimalMax(value = "5.0", message = "La note qualité doit être comprise entre 0 et 5.")
    private BigDecimal noteQualite;

    @Size(max = 2000, message = "Les conditions ne peuvent pas dépasser 2 000 caractères.")
    private String conditions;

    @Valid
    private List<LigneProformaForm> lignes = new ArrayList<>();

    public ProformaForm() {
    }

    public static ProformaForm nouvelle(DemandeAchat demande, Fournisseur fournisseur) {
        ProformaForm form = new ProformaForm();
        form.setFournisseurId(fournisseur.getId());
        form.setFournisseurNom(fournisseur.getRaisonSociale());
        form.setDemandeNumero(demande.getNumero());
        form.setDateProforma(LocalDate.now());
        form.setDelaiAnnonceJours(fournisseur.getDelaiLivraisonJours());
        form.setConditions(fournisseur.getConditionsPaiement());
        form.setNoteQualite(new BigDecimal("3.0"));

        for (DemandeAchatLigne ligne : demande.getLignes()) {
            LigneProformaForm ligneForm = new LigneProformaForm();
            ligneForm.setArticleId(ligne.getArticle().getId());
            ligneForm.setReference(ligne.getArticle().getReference());
            ligneForm.setDesignation(ligne.getArticle().getDesignation());
            ligneForm.setUniteMesure(ligne.getArticle().getUniteMesure());
            ligneForm.setQuantite(ligne.getQuantiteDemandee());
            ligneForm.setTauxTva(ligne.getTauxTva());
            ligneForm.setPrixEstime(ligne.getPrixEstimeUnitaire());
            form.getLignes().add(ligneForm);
        }
        return form;
    }

    public static ProformaForm depuis(ProformaFournisseur proforma) {
        ProformaForm form = new ProformaForm();
        form.setFournisseurId(proforma.getFournisseur().getId());
        form.setFournisseurNom(proforma.getFournisseur().getRaisonSociale());
        form.setDemandeNumero(proforma.getDemandeAchat().getNumero());
        if (proforma.getConsultation() != null) {
            form.setConsultationId(proforma.getConsultation().getId());
            form.setConsultationNumero(proforma.getConsultation().getNumero());
        }
        form.setNumeroProforma(proforma.getNumeroProforma());
        form.setDateProforma(proforma.getDateProforma());
        form.setDelaiAnnonceJours(proforma.getDelaiAnnonceJours());
        form.setNoteQualite(proforma.getNoteQualite());
        form.setConditions(proforma.getConditions());

        for (ProformaFournisseurLigne ligne : proforma.getLignes()) {
            LigneProformaForm ligneForm = new LigneProformaForm();
            ligneForm.setArticleId(ligne.getArticle().getId());
            ligneForm.setReference(ligne.getArticle().getReference());
            ligneForm.setDesignation(ligne.getArticle().getDesignation());
            ligneForm.setUniteMesure(ligne.getArticle().getUniteMesure());
            ligneForm.setQuantite(ligne.getQuantite());
            ligneForm.setTauxTva(ligne.getTauxTva());
            ligneForm.setPrixUnitaireHt(ligne.getPrixUnitaireHt());
            form.getLignes().add(ligneForm);
        }
        return form;
    }

    public Integer getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(Integer consultationId) {
        this.consultationId = consultationId;
    }

    public String getConsultationNumero() {
        return consultationNumero;
    }

    public void setConsultationNumero(String consultationNumero) {
        this.consultationNumero = consultationNumero;
    }

    public String getDemandeNumero() {
        return demandeNumero;
    }

    public void setDemandeNumero(String demandeNumero) {
        this.demandeNumero = demandeNumero;
    }

    public Integer getFournisseurId() {
        return fournisseurId;
    }

    public void setFournisseurId(Integer fournisseurId) {
        this.fournisseurId = fournisseurId;
    }

    public String getFournisseurNom() {
        return fournisseurNom;
    }

    public void setFournisseurNom(String fournisseurNom) {
        this.fournisseurNom = fournisseurNom;
    }

    public String getNumeroProforma() {
        return numeroProforma;
    }

    public void setNumeroProforma(String numeroProforma) {
        this.numeroProforma = numeroProforma;
    }

    public LocalDate getDateProforma() {
        return dateProforma;
    }

    public void setDateProforma(LocalDate dateProforma) {
        this.dateProforma = dateProforma;
    }

    public Integer getDelaiAnnonceJours() {
        return delaiAnnonceJours;
    }

    public void setDelaiAnnonceJours(Integer delaiAnnonceJours) {
        this.delaiAnnonceJours = delaiAnnonceJours;
    }

    public BigDecimal getNoteQualite() {
        return noteQualite;
    }

    public void setNoteQualite(BigDecimal noteQualite) {
        this.noteQualite = noteQualite;
    }

    public String getConditions() {
        return conditions;
    }

    public void setConditions(String conditions) {
        this.conditions = conditions;
    }

    public List<LigneProformaForm> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneProformaForm> lignes) {
        this.lignes = lignes == null ? new ArrayList<>() : lignes;
    }
}
