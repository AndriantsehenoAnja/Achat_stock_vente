package itu.ecole.dev.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "fournisseur")
public class Fournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "raison_sociale", nullable = false, length = 150)
    private String raisonSociale;

    @Column(name = "nif", length = 50)
    private String nif;

    @Column(name = "stat", length = 50)
    private String stat;

    @Column(name = "delai_livraison_jours")
    private Integer delaiLivraisonJours = 3;

    @Column(name = "conditions_paiement", length = 100)
    private String conditionsPaiement;

    @Column(name = "tolerance_qte_pct", precision = 5, scale = 2)
    private BigDecimal toleranceQtePct = BigDecimal.ZERO;

    @Column(name = "tolerance_prix_pct", precision = 5, scale = 2)
    private BigDecimal tolerancePrixPct = BigDecimal.ZERO;

    @Column(name = "actif")
    private Boolean actif = Boolean.TRUE;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getRaisonSociale() {
        return raisonSociale;
    }

    public void setRaisonSociale(String raisonSociale) {
        this.raisonSociale = raisonSociale;
    }

    public String getNif() {
        return nif;
    }

    public void setNif(String nif) {
        this.nif = nif;
    }

    public String getStat() {
        return stat;
    }

    public void setStat(String stat) {
        this.stat = stat;
    }

    public Integer getDelaiLivraisonJours() {
        return delaiLivraisonJours;
    }

    public void setDelaiLivraisonJours(Integer delaiLivraisonJours) {
        this.delaiLivraisonJours = delaiLivraisonJours;
    }

    public String getConditionsPaiement() {
        return conditionsPaiement;
    }

    public void setConditionsPaiement(String conditionsPaiement) {
        this.conditionsPaiement = conditionsPaiement;
    }

    public BigDecimal getToleranceQtePct() {
        return toleranceQtePct;
    }

    public void setToleranceQtePct(BigDecimal toleranceQtePct) {
        this.toleranceQtePct = toleranceQtePct;
    }

    public BigDecimal getTolerancePrixPct() {
        return tolerancePrixPct;
    }

    public void setTolerancePrixPct(BigDecimal tolerancePrixPct) {
        this.tolerancePrixPct = tolerancePrixPct;
    }

    public Boolean getActif() {
        return actif;
    }

    public void setActif(Boolean actif) {
        this.actif = actif;
    }
}
