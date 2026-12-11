package itu.ecole.dev.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BonCommandeForm {
    private Integer demandeAchatId;
    private Integer fournisseurId;
    private LocalDate dateLivraisonPrevue;
    private String conditionsPaiement;
    private List<Ligne> lignes = new ArrayList<>();

    public Integer getDemandeAchatId() { return demandeAchatId; }
    public void setDemandeAchatId(Integer demandeAchatId) { this.demandeAchatId = demandeAchatId; }
    public Integer getFournisseurId() { return fournisseurId; }
    public void setFournisseurId(Integer fournisseurId) { this.fournisseurId = fournisseurId; }
    public LocalDate getDateLivraisonPrevue() { return dateLivraisonPrevue; }
    public void setDateLivraisonPrevue(LocalDate dateLivraisonPrevue) { this.dateLivraisonPrevue = dateLivraisonPrevue; }
    public String getConditionsPaiement() { return conditionsPaiement; }
    public void setConditionsPaiement(String conditionsPaiement) { this.conditionsPaiement = conditionsPaiement; }
    public List<Ligne> getLignes() { return lignes; }
    public void setLignes(List<Ligne> lignes) { this.lignes = lignes; }

    public static class Ligne {
        private Integer demandeAchatLigneId;
        private BigDecimal prixUnitaireHt;
        public Integer getDemandeAchatLigneId() { return demandeAchatLigneId; }
        public void setDemandeAchatLigneId(Integer demandeAchatLigneId) { this.demandeAchatLigneId = demandeAchatLigneId; }
        public BigDecimal getPrixUnitaireHt() { return prixUnitaireHt; }
        public void setPrixUnitaireHt(BigDecimal prixUnitaireHt) { this.prixUnitaireHt = prixUnitaireHt; }
    }
}
