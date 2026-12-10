package itu.ecole.dev.dto;

import itu.ecole.dev.entity.ApprovalRule;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Formulaire de configuration des seuils d'approbation des demandes d'achat.
 */
public class ConfigurationApprobationForm {

    private List<RegleApprobationForm> regles = new ArrayList<>();

    public static ConfigurationApprobationForm depuis(List<ApprovalRule> regles) {
        ConfigurationApprobationForm form = new ConfigurationApprobationForm();
        form.setRegles(regles.stream()
                .sorted(Comparator.comparing(ApprovalRule::getNiveau))
                .map(RegleApprobationForm::depuis)
                .toList());
        return form;
    }

    public List<RegleApprobationForm> getRegles() {
        return regles;
    }

    public void setRegles(List<RegleApprobationForm> regles) {
        this.regles = regles == null ? new ArrayList<>() : new ArrayList<>(regles);
    }
}
