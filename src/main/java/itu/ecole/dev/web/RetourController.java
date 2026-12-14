package itu.ecole.dev.web;

import itu.ecole.dev.dto.RetourForm;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.ReceiptLine;
import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.RetourFournisseur;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.RetourService;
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

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/retours")
public class RetourController {
    private final RetourService service;

    public RetourController(RetourService service) {
        this.service = service;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("retours", service.rechercher());
        model.addAttribute("stats", service.statistiques());
        model.addAttribute("receptions", service.receptionsValidees());
        return "retours/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Integer receptionId, Model model,
                          RedirectAttributes redirectAttributes) {
        try {
            preparerFormulaire(model, service.preparerFormulaire(receptionId), null);
            return "retours/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/retours";
        }
    }

    @PostMapping
    public String creer(@ModelAttribute("form") RetourForm form,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model, RedirectAttributes redirectAttributes) {
        try {
            RetourFournisseur retour = service.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "Le retour " + retour.getNumero() + " a été enregistré en brouillon.");
            return "redirect:/retours/" + retour.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, null);
                model.addAttribute("erreur", exception.getMessage());
                return "retours/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/retours";
            }
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id,
                         @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model, RedirectAttributes redirectAttributes) {
        try {
            RetourFournisseur retour = service.trouver(id);
            model.addAttribute("retour", retour);
            model.addAttribute("peutGerer", service.peutGerer(retour, principal.getUtilisateur()));
            model.addAttribute("peutValider", service.peutValider(retour, principal.getUtilisateur()));
            return "retours/detail";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/retours";
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Integer id,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model, RedirectAttributes redirectAttributes) {
        try {
            RetourFournisseur retour = service.trouver(id);
            if (!service.peutGerer(retour, principal.getUtilisateur())) {
                throw new BusinessException("Seul un brouillon peut être modifié par un magasinier.");
            }
            preparerFormulaire(model, service.formulaireDepuis(retour), retour);
            return "retours/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/retours/" + id;
        }
    }

    @PostMapping("/{id}")
    public String enregistrerModification(@PathVariable Integer id,
                                          @ModelAttribute("form") RetourForm form,
                                          @AuthenticationPrincipal AppUserPrincipal principal,
                                          Model model, RedirectAttributes redirectAttributes) {
        try {
            RetourFournisseur retour = service.modifier(id, principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "Le brouillon de retour a été mis à jour.");
            return "redirect:/retours/" + retour.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, service.trouver(id));
                model.addAttribute("erreur", exception.getMessage());
                return "retours/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/retours";
            }
        }
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Integer id,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        try {
            service.valider(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success",
                    "Retour validé : le stock est diminué et les quantités retournées sont suivies sur le BC.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/retours/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id,
                            @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            service.supprimer(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "Le brouillon de retour a été supprimé.");
            return "redirect:/retours";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/retours/" + id;
        }
    }

    private void preparerFormulaire(Model model, RetourForm form, RetourFournisseur retour) {
        Reception reception = service.reception(form.getReceptionId());
        Map<Integer, BonCommandeLigne> lignesBc = new LinkedHashMap<>();
        for (ReceiptLine ligne : reception.getLignes()) {
            if (ligne.getQuantiteAcceptee().signum() <= 0) continue;
            lignesBc.putIfAbsent(ligne.getBonCommandeLigne().getId(), ligne.getBonCommandeLigne());
        }
        model.addAttribute("form", form);
        model.addAttribute("reception", reception);
        model.addAttribute("retour", retour);
        model.addAttribute("edition", retour != null);
        model.addAttribute("depotsStock", service.depotsStock());
        model.addAttribute("lignesBc", lignesBc);
        model.addAttribute("acceptees", service.quantitesAcceptees(reception));
        model.addAttribute("plafonds", service.plafonds(reception));
    }
}
