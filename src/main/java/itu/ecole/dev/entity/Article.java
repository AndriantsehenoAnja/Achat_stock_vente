package itu.ecole.dev.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "article")
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "reference", nullable = false, unique = true, length = 50)
    private String reference;

    @Column(name = "designation", nullable = false, length = 150)
    private String designation;

    @Column(name = "type_farine", length = 30)
    private String typeFarine;

    @Column(name = "poids_sac_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal poidsSacKg;

    @Column(name = "unite_mesure", length = 20)
    private String uniteMesure = "SAC";

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva = new BigDecimal("20.00");

    @Column(name = "gestion_lot")
    private Boolean gestionLot = Boolean.TRUE;

    @Column(name = "actif")
    private Boolean actif = Boolean.TRUE;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getTypeFarine() {
        return typeFarine;
    }

    public void setTypeFarine(String typeFarine) {
        this.typeFarine = typeFarine;
    }

    public BigDecimal getPoidsSacKg() {
        return poidsSacKg;
    }

    public void setPoidsSacKg(BigDecimal poidsSacKg) {
        this.poidsSacKg = poidsSacKg;
    }

    public String getUniteMesure() {
        return uniteMesure;
    }

    public void setUniteMesure(String uniteMesure) {
        this.uniteMesure = uniteMesure;
    }

    public BigDecimal getTauxTva() {
        return tauxTva;
    }

    public void setTauxTva(BigDecimal tauxTva) {
        this.tauxTva = tauxTva;
    }

    public Boolean getGestionLot() {
        return gestionLot;
    }

    public void setGestionLot(Boolean gestionLot) {
        this.gestionLot = gestionLot;
    }

    public Boolean getActif() {
        return actif;
    }

    public void setActif(Boolean actif) {
        this.actif = actif;
    }
}
