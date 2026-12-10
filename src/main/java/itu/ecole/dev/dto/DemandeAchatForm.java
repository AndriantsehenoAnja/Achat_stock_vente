package itu.ecole.dev.dto;

import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.DemandeAchatLigne;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Formulaire de création / modification d'une demande d'achat.
 */
public class DemandeAchatForm {

    @NotNull(message = "Choisissez un centre de coût.")
    private Integer centreCoutId;

    @NotNull(message = "Indiquez la date souhaitée.")
    @FutureOrPresent(message = "La date souhaitée doit être aujourd'hui ou dans le futur.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateSouhaitee;

    @NotBlank(message = "La justification est obligatoire.")
    @Size(max = 2000, message = "La justification ne peut pas dépasser 2 000 caractères.")
    private String justification;

    private List<LigneDemandeForm> lignes = new ArrayList<>();

    public DemandeAchatForm() {
        lignes.add(new LigneDemandeForm());
    }

    public static DemandeAchatForm depuis(DemandeAchat demande) {
        DemandeAchatForm form = new DemandeAchatForm();
        form.setCentreCoutId(demande.getCentreCout().getId());
        form.setDateSouhaitee(demande.getDateSouhaitee());
        form.setJustification(demande.getJustification());

        List<LigneDemandeForm> lignesExistantes = new ArrayList<>();
        for (DemandeAchatLigne ligne : demande.getLignes()) {
            lignesExistantes.add(new LigneDemandeForm(
                    ligne.getArticle().getId(),
                    ligne.getQuantiteDemandee(),
                    ligne.getPrixEstimeUnitaire()));
        }
        lignesExistantes.add(new LigneDemandeForm());
        form.setLignes(lignesExistantes);
        return form;
    }

    public Integer getCentreCoutId() {
        return centreCoutId;
    }

    public void setCentreCoutId(Integer centreCoutId) {
        this.centreCoutId = centreCoutId;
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

    public List<LigneDemandeForm> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneDemandeForm> lignes) {
        this.lignes = lignes == null ? new ArrayList<>() : lignes;
    }
}
