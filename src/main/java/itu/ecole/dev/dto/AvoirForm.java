package itu.ecole.dev.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AvoirForm {
    private Integer fournisseurId;
    private Integer retourId;
    private Integer factureOrigineId;
    private LocalDate dateAvoir;
    private BigDecimal montantTtc;

    public Integer getFournisseurId() {
        return fournisseurId;
    }

    public void setFournisseurId(Integer fournisseurId) {
        this.fournisseurId = fournisseurId;
    }

    public Integer getRetourId() {
        return retourId;
    }

    public void setRetourId(Integer retourId) {
        this.retourId = retourId;
    }

    public Integer getFactureOrigineId() {
        return factureOrigineId;
    }

    public void setFactureOrigineId(Integer factureOrigineId) {
        this.factureOrigineId = factureOrigineId;
    }

    public LocalDate getDateAvoir() {
        return dateAvoir;
    }

    public void setDateAvoir(LocalDate dateAvoir) {
        this.dateAvoir = dateAvoir;
    }

    public BigDecimal getMontantTtc() {
        return montantTtc;
    }

    public void setMontantTtc(BigDecimal montantTtc) {
        this.montantTtc = montantTtc;
    }
}
