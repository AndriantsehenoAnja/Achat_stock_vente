package itu.ecole.dev.dto;

import itu.ecole.dev.entity.ApprovalRule;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import java.math.BigDecimal;

/**
 * Ligne de configuration d'un niveau d'approbation des demandes d'achat.
 */
public class RegleApprobationForm {

    private Integer niveau;
    private BigDecimal montantMin;
    private BigDecimal montantMax;
    private RoleUtilisateur roleApprobateur;
    private Boolean cumulatif = Boolean.TRUE;

    public static RegleApprobationForm depuis(ApprovalRule regle) {
        RegleApprobationForm form = new RegleApprobationForm();
        form.setNiveau(regle.getNiveau());
        form.setMontantMin(regle.getMontantMin());
        form.setMontantMax(regle.getMontantMax());
        form.setRoleApprobateur(regle.getRoleApprobateur());
        form.setCumulatif(regle.getCumulatif());
        return form;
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
}
