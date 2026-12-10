package itu.ecole.dev.service;

import itu.ecole.dev.dto.ApprobationView;
import itu.ecole.dev.dto.ConfigurationApprobationForm;
import itu.ecole.dev.dto.RegleApprobationForm;
import itu.ecole.dev.entity.ApprovalRule;
import itu.ecole.dev.entity.ApprovalStep;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.DecisionApprobation;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.entity.enums.TypeDocument;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.ApprovalRuleRepository;
import itu.ecole.dev.repository.ApprovalStepRepository;
import itu.ecole.dev.repository.DemandeAchatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprobationServiceTest {

    @Mock
    private ApprovalRuleRepository approvalRuleRepository;

    @Mock
    private ApprovalStepRepository approvalStepRepository;

    @Mock
    private DemandeAchatRepository demandeAchatRepository;

    private ApprobationService service;

    @BeforeEach
    void initialiser() {
        service = new ApprobationService(
                approvalRuleRepository,
                approvalStepRepository,
                demandeAchatRepository);
    }

    @Test
    void refuseDesSeuilsIncoherents() {
        ConfigurationApprobationForm form = formulaire("6000000", "2000000");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.enregistrerRegles(form, directeur(1)));

        assertTrue(exception.getMessage().contains("niveau 2"));
        verify(approvalRuleRepository, never()).saveAll(anyList());
    }

    @Test
    void enregistreDesSeuilsContigus() {
        when(approvalRuleRepository.findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA))
                .thenReturn(List.of());

        service.enregistrerRegles(formulaire("2000000", "6000000"), directeur(1));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ApprovalRule>> capteur = ArgumentCaptor.forClass(List.class);
        verify(approvalRuleRepository).saveAll(capteur.capture());
        List<ApprovalRule> regles = capteur.getValue();

        assertEquals(3, regles.size());
        assertEquals(new BigDecimal("0.00"), regles.get(0).getMontantMin());
        assertEquals(new BigDecimal("2000000.00"), regles.get(0).getMontantMax());
        assertEquals(new BigDecimal("2000000.00"), regles.get(1).getMontantMin());
        assertEquals(new BigDecimal("6000000.00"), regles.get(1).getMontantMax());
        assertEquals(new BigDecimal("6000000.00"), regles.get(2).getMontantMin());
        assertNull(regles.get(2).getMontantMax());
    }

    @Test
    void seulLeDirecteurConfigureLesSeuils() {
        ConfigurationApprobationForm form = formulaire("1000000", "5000000");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.enregistrerRegles(form, utilisateur(2, RoleUtilisateur.FINANCE)));

        assertTrue(exception.getMessage().contains("Directeur"));
        verify(approvalRuleRepository, never()).saveAll(anyList());
    }

    @Test
    void exclutLeCreateurDeLaFileDApprobation() {
        Utilisateur createur = utilisateur(3, RoleUtilisateur.FINANCE);
        DemandeAchat demande = demandeSoumise(createur);
        when(demandeAchatRepository.findByStatutAvecDetails(StatutDemandeAchat.SOUMIS))
                .thenReturn(List.of(demande));
        when(approvalStepRepository.findByTypeDocumentOrderByDocumentIdAscLevelAsc(TypeDocument.DA))
                .thenReturn(List.of(etapeEnAttente(demande.getId())));
        when(approvalRuleRepository.findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA))
                .thenReturn(List.of(regleN1()));

        List<ApprobationView> vuesCreateur = service.demandesEnAttente(createur);
        assertEquals(1, vuesCreateur.size());
        assertTrue(vuesCreateur.get(0).isCreateur());
        assertFalse(vuesCreateur.get(0).isActionnable());
        assertFalse(vuesCreateur.get(0).isRejetable());

        List<ApprobationView> vuesAutreFinance = service.demandesEnAttente(
                utilisateur(4, RoleUtilisateur.FINANCE));
        assertEquals(1, vuesAutreFinance.size());
        assertFalse(vuesAutreFinance.get(0).isCreateur());
        assertTrue(vuesAutreFinance.get(0).isActionnable());
        assertTrue(vuesAutreFinance.get(0).isRejetable());
    }

    @Test
    void laFileFinanceInclutLesBudgetsAVerifierQuelQueSoitLeRoleDuNiveau() {
        DemandeAchat demande = demandeSoumise(utilisateur(3, RoleUtilisateur.DEMANDEUR));
        demande.setBudgetVerifie(false);
        ApprobationView vue = new ApprobationView(demande,
                1,
                RoleUtilisateur.ACHETEUR,
                "Acheteur",
                false,
                false,
                false,
                true,
                0,
                1);

        assertEquals(List.of(vue), service.actionsAttendues(List.of(vue),
                utilisateur(4, RoleUtilisateur.FINANCE)));
        assertTrue(service.actionsAttendues(List.of(vue),
                utilisateur(5, RoleUtilisateur.DIRECTEUR)).isEmpty());
    }

    private ConfigurationApprobationForm formulaire(String plafondN1, String plafondN2) {
        ConfigurationApprobationForm form = new ConfigurationApprobationForm();
        form.setRegles(List.of(
                ligne(1, plafondN1, RoleUtilisateur.FINANCE),
                ligne(2, plafondN2, RoleUtilisateur.DIRECTEUR),
                ligne(3, null, RoleUtilisateur.DIRECTEUR)));
        return form;
    }

    private RegleApprobationForm ligne(int niveau, String plafond, RoleUtilisateur role) {
        RegleApprobationForm ligne = new RegleApprobationForm();
        ligne.setNiveau(niveau);
        ligne.setMontantMax(plafond == null ? null : new BigDecimal(plafond));
        ligne.setRoleApprobateur(role);
        ligne.setCumulatif(true);
        return ligne;
    }

    private Utilisateur directeur(Integer id) {
        return utilisateur(id, RoleUtilisateur.DIRECTEUR);
    }

    private Utilisateur utilisateur(Integer id, RoleUtilisateur role) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setId(id);
        utilisateur.setNom("Utilisateur " + id);
        utilisateur.setRole(role);
        return utilisateur;
    }

    private DemandeAchat demandeSoumise(Utilisateur createur) {
        DemandeAchat demande = new DemandeAchat();
        demande.setId(10);
        demande.setNumero("DA-2026-0010");
        demande.setDemandeur(createur);
        demande.setStatut(StatutDemandeAchat.SOUMIS);
        demande.setBudgetVerifie(true);
        return demande;
    }

    private ApprovalStep etapeEnAttente(Integer documentId) {
        ApprovalStep etape = new ApprovalStep();
        etape.setTypeDocument(TypeDocument.DA);
        etape.setDocumentId(documentId);
        etape.setLevel(1);
        etape.setDecision(DecisionApprobation.EN_ATTENTE);
        return etape;
    }

    private ApprovalRule regleN1() {
        ApprovalRule regle = new ApprovalRule();
        regle.setTypeDocument(TypeDocument.DA);
        regle.setNiveau(1);
        regle.setMontantMin(BigDecimal.ZERO);
        regle.setMontantMax(new BigDecimal("1000000"));
        regle.setRoleApprobateur(RoleUtilisateur.FINANCE);
        regle.setCumulatif(true);
        return regle;
    }
}
