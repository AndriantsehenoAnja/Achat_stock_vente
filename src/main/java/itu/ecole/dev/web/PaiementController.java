package itu.ecole.dev.web;

import itu.ecole.dev.dto.FactureVue;
import itu.ecole.dev.dto.PaiementForm;
import itu.ecole.dev.entity.PaiementFournisseur;
import itu.ecole.dev.entity.enums.ModePaiement;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.PaiementService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/paiements")
public class PaiementController {
    private final PaiementService service;

    public PaiementController(PaiementService service) {
        this.service = service;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("paiements", service.rechercher());
        model.addAttribute("stats", service.statistiques());
        model.addAttribute("facturesPayables", service.facturesPayables());
        return "paiements/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam(required = false) Integer factureId,
                          Model model, RedirectAttributes redirectAttributes) {
        try {
            preparerFormulaire(model, service.preparerFormulaire(factureId), null);
            return "paiements/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/paiements";
        }
    }

    @PostMapping
    public String creer(@ModelAttribute("form") PaiementForm form,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model, RedirectAttributes redirectAttributes) {
        try {
            PaiementFournisseur paiement = service.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "Le paiement " + paiement.getNumeroReglement() + " a été enregistré.");
            return "redirect:/paiements/" + paiement.getId();
        } catch (BusinessException exception) {
            preparerFormulaire(model, form, null);
            model.addAttribute("erreur", exception.getMessage());
            return "paiements/formulaire";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id,
                         @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model, RedirectAttributes redirectAttributes) {
        try {
            PaiementFournisseur paiement = service.trouver(id);
            model.addAttribute("paiement", paiement);
            model.addAttribute("peutAnnuler", service.peutAnnuler(paiement, principal.getUtilisateur()));
            return "paiements/detail";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/paiements";
        }
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Integer id,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        try {
            service.annuler(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "Le paiement a été annulé.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/paiements/" + id;
    }

    private void preparerFormulaire(Model model, PaiementForm form, PaiementFournisseur paiement) {
        List<FactureVue> factures = service.facturesPayables();
        Map<Integer, PaiementForm.Affectation> saisies = new HashMap<>();
        if (form.getAffectations() != null) {
            for (PaiementForm.Affectation affectation : form.getAffectations()) {
                if (affectation != null && affectation.getFactureId() != null) {
                    saisies.put(affectation.getFactureId(), affectation);
                }
            }
        }
        List<PaiementForm.Affectation> lignes = new ArrayList<>();
        Map<Integer, FactureVue> facturesParId = new HashMap<>();
        for (FactureVue vue : factures) {
            Integer factureId = vue.getFacture().getId();
            facturesParId.put(factureId, vue);
            PaiementForm.Affectation affectation = saisies.get(factureId);
            if (affectation == null) {
                affectation = new PaiementForm.Affectation();
                affectation.setFactureId(factureId);
                affectation.setMontantAffecte(BigDecimal.ZERO);
            }
            lignes.add(affectation);
        }
        form.setAffectations(lignes);
        model.addAttribute("form", form);
        model.addAttribute("paiement", paiement);
        model.addAttribute("factures", factures);
        model.addAttribute("facturesParId", facturesParId);
        model.addAttribute("modes", ModePaiement.values());
    }
}
