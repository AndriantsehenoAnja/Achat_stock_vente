package itu.ecole.dev.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReceptionForm {
    private Integer bonCommandeId;
    private String numeroBlFournisseur;
    private List<Ligne> lignes = new ArrayList<>();

    public Integer getBonCommandeId() { return bonCommandeId; }
    public void setBonCommandeId(Integer bonCommandeId) { this.bonCommandeId = bonCommandeId; }
    public String getNumeroBlFournisseur() { return numeroBlFournisseur; }
    public void setNumeroBlFournisseur(String numeroBlFournisseur) { this.numeroBlFournisseur = numeroBlFournisseur; }
    public List<Ligne> getLignes() { return lignes; }
    public void setLignes(List<Ligne> lignes) { this.lignes = lignes; }

    public static class Ligne {
        private Integer bonCommandeLigneId;
        private BigDecimal quantiteRecue = BigDecimal.ZERO;
        private BigDecimal quantiteAcceptee = BigDecimal.ZERO;
        private Integer depotId;
        private String numeroLot;
        private LocalDate datePeremption;
        private String motifRefus;

        public Integer getBonCommandeLigneId() { return bonCommandeLigneId; }
        public void setBonCommandeLigneId(Integer bonCommandeLigneId) { this.bonCommandeLigneId = bonCommandeLigneId; }
        public BigDecimal getQuantiteRecue() { return quantiteRecue; }
        public void setQuantiteRecue(BigDecimal quantiteRecue) { this.quantiteRecue = quantiteRecue; }
        public BigDecimal getQuantiteAcceptee() { return quantiteAcceptee; }
        public void setQuantiteAcceptee(BigDecimal quantiteAcceptee) { this.quantiteAcceptee = quantiteAcceptee; }
        public Integer getDepotId() { return depotId; }
        public void setDepotId(Integer depotId) { this.depotId = depotId; }
        public String getNumeroLot() { return numeroLot; }
        public void setNumeroLot(String numeroLot) { this.numeroLot = numeroLot; }
        public LocalDate getDatePeremption() { return datePeremption; }
        public void setDatePeremption(LocalDate datePeremption) { this.datePeremption = datePeremption; }
        public String getMotifRefus() { return motifRefus; }
        public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }
    }
}
