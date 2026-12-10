package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.TypeDocument;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

@Entity
@Table(name = "approval_rule")
public class ApprovalRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_document", nullable = false, length = 30)
    private TypeDocument typeDocument;

    @Column(name = "niveau", nullable = false)
    private Integer niveau;

    @Column(name = "montant_min", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantMin = BigDecimal.ZERO;

    @Column(name = "montant_max", precision = 15, scale = 2)
    private BigDecimal montantMax;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_approbateur", nullable = false, length = 30)
    private RoleUtilisateur roleApprobateur;

    @Column(name = "cumulatif")
    private Boolean cumulatif = Boolean.TRUE;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public TypeDocument getTypeDocument() {
        return typeDocument;
    }

    public void setTypeDocument(TypeDocument typeDocument) {
        this.typeDocument = typeDocument;
    }

    public Integer getNiveau() {
        return niveau;
    }

    public void setNiveau(Integer niveau) {
        this.niveau = niveau;
    }

    public BigDecimal getMontantMin() {
        return montantMin;
    }

    public void setMontantMin(BigDecimal montantMin) {
        this.montantMin = montantMin;
    }

    public BigDecimal getMontantMax() {
        return montantMax;
    }

    public void setMontantMax(BigDecimal montantMax) {
        this.montantMax = montantMax;
    }

    public RoleUtilisateur getRoleApprobateur() {
        return roleApprobateur;
    }

    public void setRoleApprobateur(RoleUtilisateur roleApprobateur) {
        this.roleApprobateur = roleApprobateur;
    }

    public Boolean getCumulatif() {
        return cumulatif;
    }

    public void setCumulatif(Boolean cumulatif) {
        this.cumulatif = cumulatif;
    }

    /**
     * Libellé de la tranche de montant, utilisé dans les écrans de suivi.
     */
    public String getTrancheLibelle() {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.FRANCE);
        format.setMaximumFractionDigits(0);
        if (montantMax == null) {
            return "Plus de " + format.format(montantMin) + " Ar";
        }
        if (niveau != null && niveau == 1) {
            return "Jusqu'à " + format.format(montantMax) + " Ar";
        }
        return "Plus de " + format.format(montantMin)
                + " et jusqu'à " + format.format(montantMax) + " Ar";
    }
}
