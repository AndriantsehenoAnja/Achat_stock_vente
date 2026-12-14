package itu.ecole.dev.service;

import itu.ecole.dev.dto.FactureForm;
import itu.ecole.dev.entity.Article;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.ReceiptLine;
import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutRapprochement;
import itu.ecole.dev.entity.enums.StatutReception;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.AvoirFournisseurRepository;
import itu.ecole.dev.repository.BonCommandeRepository;
import itu.ecole.dev.repository.FactureFournisseurRepository;
import itu.ecole.dev.repository.PaiementAffectationRepository;
import itu.ecole.dev.repository.ReceptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FactureServiceTest {

    @Mock
    private FactureFournisseurRepository factureRepository;

    @Mock
    private BonCommandeRepository bonCommandeRepository;

    @Mock
    private ReceptionRepository receptionRepository;

    @Mock
    private PaiementAffectationRepository paiementAffectationRepository;

    @Mock
    private AvoirFournisseurRepository avoirRepository;

    private FactureService service;

    @BeforeEach
    void initialiser() {
        service = new FactureService(
                factureRepository,
                bonCommandeRepository,
                receptionRepository,
                paiementAffectationRepository,
                avoirRepository);
    }

    @Test
    void creeUneFactureConformeAuRapprochement() {
        BonCommande bc = bonCommande();
        preparer(bc, new BigDecimal("55.00"));
        FactureForm form = formulaire(bc, new BigDecimal("55.00"), new BigDecimal("10000.00"));
        when(factureRepository.save(any(FactureFournisseur.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FactureFournisseur facture = service.creer(finance(), form);

        assertEquals(StatutValidationFacture.EN_CONTROLE, facture.getStatutValidation());
        assertEquals(0, new BigDecimal("660000.00").compareTo(facture.getMontantTtc()));
        assertEquals(1, facture.getLignes().size());
        assertEquals(StatutRapprochement.CONFORME,
                facture.getLignes().get(0).getStatutRapprochement());
        assertEquals(0, new BigDecimal("55.00")
                .compareTo(facture.getLignes().get(0).getQuantiteRapprochee()));
    }

    @Test
    void bloqueLaFactureQuandLaQuantiteDepasseLaTolerance() {
        BonCommande bc = bonCommande();
        preparer(bc, new BigDecimal("55.00"));
        FactureForm form = formulaire(bc, new BigDecimal("60.00"), new BigDecimal("10000.00"));
        when(factureRepository.save(any(FactureFournisseur.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FactureFournisseur facture = service.creer(finance(), form);

        assertEquals(StatutValidationFacture.BLOQUEE_ECART, facture.getStatutValidation());
        assertEquals(StatutRapprochement.ECART_BLOQUE,
                facture.getLignes().get(0).getStatutRapprochement());
        assertNotNull(facture.getMotifBlocageOuException());
    }

    @Test
    void refuseUneFactureQuiOmetUneQuantiteAcceptee() {
        BonCommande bc = bonCommande();
        preparer(bc, new BigDecimal("55.00"));
        FactureForm form = formulaire(bc, new BigDecimal("55.00"), new BigDecimal("10000.00"));
        form.getLignes().clear();

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.creer(finance(), form));

        assertTrue(exception.getMessage().contains("Toutes les quantités acceptées"));
    }

    private void preparer(BonCommande bc, BigDecimal quantiteAcceptee) {
        when(bonCommandeRepository.findWithLinesById(bc.getId())).thenReturn(Optional.of(bc));
        when(factureRepository.existsByBonCommandeId(bc.getId())).thenReturn(false);
        when(factureRepository
                .findByFournisseurIdAndNumeroFactureFournisseur(bc.getFournisseur().getId(), "F-TEST-0001"))
                .thenReturn(Optional.empty());
        when(factureRepository.prochainNumero()).thenReturn("FF-TEST-0001");

        ReceiptLine ligne = new ReceiptLine();
        ligne.setBonCommandeLigne(bc.getLignes().get(0));
        ligne.setQuantiteRecue(quantiteAcceptee);
        ligne.setQuantiteAcceptee(quantiteAcceptee);
        ligne.setQuantiteRefusee(BigDecimal.ZERO);
        Reception reception = new Reception();
        reception.setId(1);
        reception.setBonCommande(bc);
        reception.setStatut(StatutReception.VALIDEE);
        reception.setLignes(List.of(ligne));
        when(receptionRepository.findValideesParBonCommande(bc.getId(), StatutReception.VALIDEE))
                .thenReturn(List.of(reception));
    }

    private BonCommande bonCommande() {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(1);
        fournisseur.setRaisonSociale("Minoterie Centrale");
        fournisseur.setToleranceQtePct(new BigDecimal("2.00"));
        fournisseur.setTolerancePrixPct(new BigDecimal("1.00"));

        Article article = new Article();
        article.setReference("FARINE-T55-50");
        article.setDesignation("Sac de farine T55 - 50 kg");

        BonCommandeLigne ligne = new BonCommandeLigne();
        ligne.setId(10);
        ligne.setArticle(article);
        ligne.setQuantiteCommandee(new BigDecimal("100.00"));
        ligne.setPrixUnitaireHt(new BigDecimal("10000.00"));
        ligne.setTauxTva(new BigDecimal("20.00"));

        BonCommande bc = new BonCommande();
        bc.setId(1);
        bc.setNumero("BC-TEST-0001");
        bc.setFournisseur(fournisseur);
        bc.setLignes(List.of(ligne));
        ligne.setBonCommande(bc);
        return bc;
    }

    private FactureForm formulaire(BonCommande bc, BigDecimal quantite, BigDecimal prix) {
        FactureForm form = new FactureForm();
        form.setBonCommandeId(bc.getId());
        form.setNumeroFactureFournisseur("F-TEST-0001");
        form.setDateFacture(LocalDate.of(2026, 12, 14));
        form.setDateEcheance(LocalDate.of(2027, 1, 14));
        FactureForm.Ligne ligne = new FactureForm.Ligne();
        ligne.setBonCommandeLigneId(bc.getLignes().get(0).getId());
        ligne.setQuantiteFacturee(quantite);
        ligne.setPrixUnitaireHt(prix);
        ligne.setTauxTva(new BigDecimal("20.00"));
        form.getLignes().add(ligne);
        return form;
    }

    private Utilisateur finance() {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setId(3);
        utilisateur.setMatricule("U-COM");
        utilisateur.setNom("Randria Finance");
        utilisateur.setRole(RoleUtilisateur.FINANCE);
        return utilisateur;
    }
}
