package itu.ecole.dev.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class RetourForm {
    private Integer receptionId;
    private String motif;
    private List<Ligne> lignes = new ArrayList<>();

    public Integer getReceptionId() {
        return receptionId;
    }

    public void setReceptionId(Integer receptionId) {
        this.receptionId = receptionId;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public List<Ligne> getLignes() {
        return lignes;
    }

    public void setLignes(List<Ligne> lignes) {
        this.lignes = lignes;
    }

    public static class Ligne {
        private Integer bonCommandeLigneId;
        private Integer depotId;
        private String numeroLot;
        private BigDecimal quantiteRetournee = BigDecimal.ZERO;

        public Integer getBonCommandeLigneId() {
            return bonCommandeLigneId;
        }

        public void setBonCommandeLigneId(Integer bonCommandeLigneId) {
            this.bonCommandeLigneId = bonCommandeLigneId;
        }

        public Integer getDepotId() {
            return depotId;
        }

        public void setDepotId(Integer depotId) {
            this.depotId = depotId;
        }

        public String getNumeroLot() {
            return numeroLot;
        }

        public void setNumeroLot(String numeroLot) {
            this.numeroLot = numeroLot;
        }

        public BigDecimal getQuantiteRetournee() {
            return quantiteRetournee;
        }

        public void setQuantiteRetournee(BigDecimal quantiteRetournee) {
            this.quantiteRetournee = quantiteRetournee;
        }
    }
}
