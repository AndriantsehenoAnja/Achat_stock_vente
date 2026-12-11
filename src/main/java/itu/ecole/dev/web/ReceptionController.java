package itu.ecole.dev.web;

import itu.ecole.dev.dto.ReceptionForm;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.ReceptionService;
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
@RequestMapping("/receptions")
public class ReceptionController {
    private final ReceptionService service;

    public ReceptionController(ReceptionService service) { this.service = service; }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("receptions", service.rechercher());
        model.addAttribute("bonsCommande", service.bonsCommandeRecevables());
        return "receptions/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Integer bonCommandeId, Model model,
                          RedirectAttributes redirectAttributes) {
        try {
            ReceptionForm form = service.preparerFormulaire(bonCommandeId);
            preparerFormulaire(model, form, null);
            return "receptions/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/receptions";
        }
    }

    @PostMapping
    public String creer(@ModelAttribute("form") ReceptionForm form,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model, RedirectAttributes redirectAttributes) {
        try {
            Reception reception = service.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "La réception " + reception.getNumero() + " a été enregistrée en brouillon.");
            return "redirect:/receptions/" + reception.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, null);
                model.addAttribute("erreur", exception.getMessage());
                return "receptions/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/receptions";
            }
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id,
                         @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model, RedirectAttributes redirectAttributes) {
        try {
            Reception reception = service.trouver(id);
            model.addAttribute("reception", reception);
            model.addAttribute("peutGerer", service.peutGerer(reception, principal.getUtilisateur()));
            return "receptions/detail";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/receptions";
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Integer id,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model, RedirectAttributes redirectAttributes) {
        try {
            Reception reception = service.trouver(id);
            if (!service.peutGerer(reception, principal.getUtilisateur())) {
                throw new BusinessException("Seul un brouillon peut être modifié par un magasinier.");
            }
            preparerFormulaire(model, service.formulaireDepuis(reception), reception);
            return "receptions/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/receptions/" + id;
        }
    }

    @PostMapping("/{id}")
    public String enregistrerModification(@PathVariable Integer id,
                                          @ModelAttribute("form") ReceptionForm form,
                                          @AuthenticationPrincipal AppUserPrincipal principal,
                                          Model model, RedirectAttributes redirectAttributes) {
        try {
            Reception reception = service.modifier(id, principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "Le brouillon de réception a été mis à jour.");
            return "redirect:/receptions/" + reception.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, service.trouver(id));
                model.addAttribute("erreur", exception.getMessage());
                return "receptions/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/receptions";
            }
        }
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Integer id,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        try {
            service.valider(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "Réception validée : les quantités acceptées sont disponibles en stock et les refusées sont en quarantaine.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/receptions/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id,
                            @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            service.supprimer(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "Le brouillon de réception a été supprimé.");
            return "redirect:/receptions";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/receptions/" + id;
        }
    }

    private void preparerFormulaire(Model model, ReceptionForm form, Reception reception) {
        BonCommande bonCommande = reception != null
                ? service.bonCommande(reception.getBonCommande().getId())
                : service.bonsCommandeRecevables().stream()
                .filter(bc -> bc.getId().equals(form.getBonCommandeId())).findFirst()
                .orElseThrow(() -> new BusinessException("Le bon de commande n'est plus recevable."));
        model.addAttribute("form", form);
        model.addAttribute("bonCommande", bonCommande);
        model.addAttribute("reception", reception);
        model.addAttribute("edition", reception != null);
        model.addAttribute("depotsStock", service.depotsStock());
        model.addAttribute("quarantaineDisponible", !service.depotsQuarantaine().isEmpty());
    }
}
