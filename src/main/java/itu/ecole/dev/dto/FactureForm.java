package itu.ecole.dev.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FactureForm {
    private Integer bonCommandeId;
    private String numeroFactureFournisseur;
    private LocalDate dateFacture;
    private LocalDate dateEcheance;
    private List<Ligne> lignes = new ArrayList<>();

    public Integer getBonCommandeId() {
        return bonCommandeId;
    }

    public void setBonCommandeId(Integer bonCommandeId) {
        this.bonCommandeId = bonCommandeId;
    }

    public String getNumeroFactureFournisseur() {
        return numeroFactureFournisseur;
    }

    public void setNumeroFactureFournisseur(String numeroFactureFournisseur) {
        this.numeroFactureFournisseur = numeroFactureFournisseur;
    }

    public LocalDate getDateFacture() {
        return dateFacture;
    }

    public void setDateFacture(LocalDate dateFacture) {
        this.dateFacture = dateFacture;
    }

    public LocalDate getDateEcheance() {
        return dateEcheance;
    }

    public void setDateEcheance(LocalDate dateEcheance) {
        this.dateEcheance = dateEcheance;
    }

    public List<Ligne> getLignes() {
        return lignes;
    }

    public void setLignes(List<Ligne> lignes) {
        this.lignes = lignes;
    }

    public static class Ligne {
        private Integer bonCommandeLigneId;
        private BigDecimal quantiteFacturee = BigDecimal.ZERO;
        private BigDecimal prixUnitaireHt;
        private BigDecimal tauxTva;

        public Integer getBonCommandeLigneId() {
            return bonCommandeLigneId;
        }

        public void setBonCommandeLigneId(Integer bonCommandeLigneId) {
            this.bonCommandeLigneId = bonCommandeLigneId;
        }

        public BigDecimal getQuantiteFacturee() {
            return quantiteFacturee;
        }

        public void setQuantiteFacturee(BigDecimal quantiteFacturee) {
            this.quantiteFacturee = quantiteFacturee;
        }

        public BigDecimal getPrixUnitaireHt() {
            return prixUnitaireHt;
        }

        public void setPrixUnitaireHt(BigDecimal prixUnitaireHt) {
            this.prixUnitaireHt = prixUnitaireHt;
        }

        public BigDecimal getTauxTva() {
            return tauxTva;
        }

        public void setTauxTva(BigDecimal tauxTva) {
            this.tauxTva = tauxTva;
        }
    }
}
