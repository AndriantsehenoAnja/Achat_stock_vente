package itu.ecole.dev.web;

import itu.ecole.dev.dto.AvoirForm;
import itu.ecole.dev.entity.AvoirFournisseur;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.AvoirService;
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

@Controller
@RequestMapping("/avoirs")
public class AvoirController {
    private final AvoirService service;

    public AvoirController(AvoirService service) {
        this.service = service;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("avoirs", service.rechercher());
        model.addAttribute("stats", service.statistiques());
        model.addAttribute("retours", service.retoursValides());
        model.addAttribute("factures", service.facturesImputables());
        return "avoirs/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam(required = false) Integer retourId,
                          @RequestParam(required = false) Integer factureId,
                          Model model, RedirectAttributes redirectAttributes) {
        try {
            preparerFormulaire(model, service.preparerFormulaire(retourId, factureId), null);
            return "avoirs/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/avoirs";
        }
    }

    @PostMapping
    public String creer(@ModelAttribute("form") AvoirForm form,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model, RedirectAttributes redirectAttributes) {
        try {
            AvoirFournisseur avoir = service.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "L'avoir " + avoir.getNumero() + " a été enregistré.");
            return "redirect:/avoirs/" + avoir.getId();
        } catch (BusinessException exception) {
            preparerFormulaire(model, form, null);
            model.addAttribute("erreur", exception.getMessage());
            return "avoirs/formulaire";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id,
                         @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model, RedirectAttributes redirectAttributes) {
        try {
            AvoirFournisseur avoir = service.trouver(id);
            model.addAttribute("avoir", avoir);
            model.addAttribute("peutImputer", service.peutImputer(avoir, principal.getUtilisateur()));
            model.addAttribute("peutAnnuler", service.peutAnnuler(avoir, principal.getUtilisateur()));
            model.addAttribute("factures", service.facturesImputables(avoir));
            return "avoirs/detail";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/avoirs";
        }
    }

    @PostMapping("/{id}/imputer")
    public String imputer(@PathVariable Integer id,
                          @RequestParam(required = false) Integer factureId,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        try {
            service.imputer(id, principal.getUtilisateur(), factureId);
            redirectAttributes.addFlashAttribute("success",
                    "L'avoir a été imputé à la facture et son solde a été recalculé.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/avoirs/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Integer id,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        try {
            service.annuler(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "L'avoir a été annulé.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/avoirs/" + id;
    }

    private void preparerFormulaire(Model model, AvoirForm form, AvoirFournisseur avoir) {
        model.addAttribute("form", form);
        model.addAttribute("avoir", avoir);
        model.addAttribute("edition", avoir != null);
        model.addAttribute("retours", service.retoursValides());
        model.addAttribute("factures", service.facturesImputables());
        model.addAttribute("fournisseurs", service.fournisseursActifs());
    }
}
