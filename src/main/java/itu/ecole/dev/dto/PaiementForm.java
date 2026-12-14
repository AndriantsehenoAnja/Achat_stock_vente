package itu.ecole.dev.dto;

import itu.ecole.dev.entity.enums.ModePaiement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PaiementForm {
    private Integer fournisseurId;
    private LocalDate datePaiement;
    private ModePaiement modePaiement;
    private String referenceBancaire;
    private BigDecimal montantTotalVerse;
    private List<Affectation> affectations = new ArrayList<>();

    public Integer getFournisseurId() {
        return fournisseurId;
    }

    public void setFournisseurId(Integer fournisseurId) {
        this.fournisseurId = fournisseurId;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public ModePaiement getModePaiement() {
        return modePaiement;
    }

    public void setModePaiement(ModePaiement modePaiement) {
        this.modePaiement = modePaiement;
    }

    public String getReferenceBancaire() {
        return referenceBancaire;
    }

    public void setReferenceBancaire(String referenceBancaire) {
        this.referenceBancaire = referenceBancaire;
    }

    public BigDecimal getMontantTotalVerse() {
        return montantTotalVerse;
    }

    public void setMontantTotalVerse(BigDecimal montantTotalVerse) {
        this.montantTotalVerse = montantTotalVerse;
    }

    public List<Affectation> getAffectations() {
        return affectations;
    }

    public void setAffectations(List<Affectation> affectations) {
        this.affectations = affectations;
    }

    public static class Affectation {
        private Integer factureId;
        private BigDecimal montantAffecte = BigDecimal.ZERO;

        public Integer getFactureId() {
            return factureId;
        }

        public void setFactureId(Integer factureId) {
            this.factureId = factureId;
        }

        public BigDecimal getMontantAffecte() {
            return montantAffecte;
        }

        public void setMontantAffecte(BigDecimal montantAffecte) {
            this.montantAffecte = montantAffecte;
        }
    }
}
