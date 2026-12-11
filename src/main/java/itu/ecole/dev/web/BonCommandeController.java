package itu.ecole.dev.web;

import itu.ecole.dev.dto.BonCommandeForm;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.BonCommandeService;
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
@RequestMapping("/bons-commande")
public class BonCommandeController {
    private final BonCommandeService service;

    public BonCommandeController(BonCommandeService service) { this.service = service; }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("bonsCommande", service.rechercher());
        model.addAttribute("demandesDisponibles", service.demandesApprouveesDisponibles());
        return "bons-commande/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Integer demandeAchatId, Model model,
                          RedirectAttributes redirectAttributes) {
        try {
            preparerFormulaire(model, service.preparerFormulaire(demandeAchatId), false, null);
            return "bons-commande/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/bons-commande";
        }
    }

    @PostMapping
    public String creer(@ModelAttribute("form") BonCommandeForm form,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model, RedirectAttributes redirectAttributes) {
        try {
            BonCommande bc = service.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "Le bon de commande " + bc.getNumero() + " a été créé en brouillon.");
            return "redirect:/bons-commande/" + bc.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, false, null);
                model.addAttribute("erreur", exception.getMessage());
                return "bons-commande/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/bons-commande";
            }
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model, RedirectAttributes redirectAttributes) {
        try {
            BonCommande bc = service.trouver(id);
            model.addAttribute("bonCommande", bc);
            model.addAttribute("peutGerer", service.peutModifier(bc, principal.getUtilisateur()));
            return "bons-commande/detail";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/bons-commande";
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Integer id, @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model, RedirectAttributes redirectAttributes) {
        try {
            BonCommande bc = service.trouver(id);
            if (!service.peutModifier(bc, principal.getUtilisateur())) {
                throw new BusinessException("Seul un brouillon peut être modifié par un acheteur.");
            }
            BonCommandeForm form = service.formulaireDepuis(bc);
            form.setDemandeAchatId(bc.getLignes().getFirst().getDemandeAchatLigne().getDemandeAchat().getId());
            preparerFormulaire(model, form, true, bc);
            return "bons-commande/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/bons-commande/" + id;
        }
    }

    @PostMapping("/{id}")
    public String enregistrerModification(@PathVariable Integer id,
                                          @ModelAttribute("form") BonCommandeForm form,
                                          @AuthenticationPrincipal AppUserPrincipal principal,
                                          Model model, RedirectAttributes redirectAttributes) {
        try {
            BonCommande bc = service.modifier(id, principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "Le bon de commande a été mis à jour.");
            return "redirect:/bons-commande/" + bc.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, true, service.trouver(id));
                model.addAttribute("erreur", exception.getMessage());
                return "bons-commande/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/bons-commande";
            }
        }
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id, @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            service.supprimer(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "Le brouillon a été supprimé.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/bons-commande/" + id;
        }
        return "redirect:/bons-commande";
    }

    private void preparerFormulaire(Model model, BonCommandeForm form, boolean edition, BonCommande bc) {
        DemandeAchat demande = bc != null
                ? bc.getLignes().getFirst().getDemandeAchatLigne().getDemandeAchat()
                : service.demandeApprouvee(form.getDemandeAchatId());
        model.addAttribute("form", form);
        model.addAttribute("demande", demande);
        model.addAttribute("fournisseurs", service.fournisseursActifs());
        model.addAttribute("edition", edition);
        model.addAttribute("bonCommande", bc);
    }
}
