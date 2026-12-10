package itu.ecole.dev.service;

import itu.ecole.dev.entity.ApprovalRule;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.entity.enums.TypeDocument;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.ApprovalRuleRepository;
import itu.ecole.dev.repository.ApprovalStepRepository;
import itu.ecole.dev.repository.ArticleRepository;
import itu.ecole.dev.repository.CentreCoutRepository;
import itu.ecole.dev.repository.DemandeAchatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandeAchatServiceTest {

    @Mock
    private DemandeAchatRepository demandeAchatRepository;

    @Mock
    private ApprovalRuleRepository approvalRuleRepository;

    @Mock
    private ApprovalStepRepository approvalStepRepository;

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private CentreCoutRepository centreCoutRepository;

    private DemandeAchatService service;

    @BeforeEach
    void initialiser() {
        service = new DemandeAchatService(
                demandeAchatRepository,
                approvalRuleRepository,
                approvalStepRepository,
                articleRepository,
                centreCoutRepository);
    }

    @Test
    void appliqueLesTranchesAvecBorneInferieureExclue() {
        when(approvalRuleRepository.findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA))
                .thenReturn(regles(true));

        assertEquals(List.of(1), niveaux("500000"));
        assertEquals(List.of(1), niveaux("1000000"));
        assertEquals(List.of(1, 2), niveaux("1000001"));
        assertEquals(List.of(1, 2), niveaux("5000000"));
        assertEquals(List.of(1, 2, 3), niveaux("5000001"));
    }

    @Test
    void respecteUneRegleNonCumulative() {
        when(approvalRuleRepository.findByTypeDocumentOrderByNiveauAsc(TypeDocument.DA))
                .thenReturn(regles(false));

        assertEquals(List.of(2), niveaux("2000000"));
    }

    @Test
    void interditAUnRoleNonFinanceDeRejeterAvantLeControleBudgetaire() {
        DemandeAchat demande = new DemandeAchat();
        demande.setId(10);
        demande.setStatut(StatutDemandeAchat.SOUMIS);
        demande.setBudgetVerifie(false);
        demande.setDemandeur(utilisateur(1, RoleUtilisateur.DEMANDEUR));
        when(demandeAchatRepository.findDetailById(10)).thenReturn(Optional.of(demande));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.rejeter(10,
                        utilisateur(2, RoleUtilisateur.DIRECTEUR),
                        "Budget insuffisant"));

        assertTrue(exception.getMessage().contains("finance"));
    }

    private Utilisateur utilisateur(Integer id, RoleUtilisateur role) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setId(id);
        utilisateur.setNom("Utilisateur " + id);
        utilisateur.setRole(role);
        return utilisateur;
    }

    private List<Integer> niveaux(String montant) {
        return service.circuitRequis(new BigDecimal(montant)).stream()
                .map(ApprovalRule::getNiveau)
                .toList();
    }

    private List<ApprovalRule> regles(boolean cumulatif) {
        ApprovalRule n1 = regle(1, "0", "1000000", RoleUtilisateur.FINANCE, cumulatif);
        ApprovalRule n2 = regle(2, "1000000", "5000000", RoleUtilisateur.DIRECTEUR, cumulatif);
        ApprovalRule n3 = regle(3, "5000000", null, RoleUtilisateur.DIRECTEUR, cumulatif);
        return List.of(n1, n2, n3);
    }

    private ApprovalRule regle(int niveau,
                               String minimum,
                               String maximum,
                               RoleUtilisateur role,
                               boolean cumulatif) {
        ApprovalRule regle = new ApprovalRule();
        regle.setTypeDocument(TypeDocument.DA);
        regle.setNiveau(niveau);
        regle.setMontantMin(new BigDecimal(minimum));
        regle.setMontantMax(maximum == null ? null : new BigDecimal(maximum));
        regle.setRoleApprobateur(role);
        regle.setCumulatif(cumulatif);
        return regle;
    }
}
