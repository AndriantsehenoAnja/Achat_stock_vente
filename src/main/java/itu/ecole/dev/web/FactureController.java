package itu.ecole.dev.web;

import itu.ecole.dev.dto.FactureForm;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.FactureService;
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
@RequestMapping("/factures")
public class FactureController {
    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("factures", service.rechercher());
        model.addAttribute("stats", service.statistiques());
        model.addAttribute("bonsCommande", service.bonsCommandeFacturables());
        return "factures/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(@RequestParam Integer bonCommandeId, Model model,
                          RedirectAttributes redirectAttributes) {
        try {
            preparerFormulaire(model, service.preparerFormulaire(bonCommandeId), false, null);
            return "factures/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/factures";
        }
    }

    @PostMapping
    public String creer(@ModelAttribute("form") FactureForm form,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model, RedirectAttributes redirectAttributes) {
        try {
            FactureFournisseur facture = service.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "La facture " + facture.getNumeroInterne() + " a été enregistrée en contrôle.");
            return "redirect:/factures/" + facture.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, false, null);
                model.addAttribute("erreur", exception.getMessage());
                return "factures/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/factures";
            }
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id,
                         @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model, RedirectAttributes redirectAttributes) {
        try {
            FactureFournisseur facture = service.trouver(id);
            model.addAttribute("facture", facture);
            model.addAttribute("vue", service.vue(facture));
            model.addAttribute("paiements", service.paiements(facture));
            model.addAttribute("avoirs", service.avoirs(facture));
            model.addAttribute("peutGerer", service.peutGerer(facture, principal.getUtilisateur()));
            model.addAttribute("peutValider", service.peutValider(facture, principal.getUtilisateur()));
            model.addAttribute("peutAutoriser",
                    service.peutAutoriserException(facture, principal.getUtilisateur()));
            model.addAttribute("acceptees", facture.getBonCommande() == null
                    ? java.util.Map.of()
                    : service.quantitesAcceptees(facture.getBonCommande().getId()));
            return "factures/detail";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/factures";
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Integer id,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model, RedirectAttributes redirectAttributes) {
        try {
            FactureFournisseur facture = service.trouver(id);
            if (!service.peutGerer(facture, principal.getUtilisateur())) {
                throw new BusinessException("Seule une facture en contrôle peut être modifiée par la Finance.");
            }
            preparerFormulaire(model, service.formulaireDepuis(facture), true, facture);
            return "factures/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/factures/" + id;
        }
    }

    @PostMapping("/{id}")
    public String enregistrerModification(@PathVariable Integer id,
                                          @ModelAttribute("form") FactureForm form,
                                          @AuthenticationPrincipal AppUserPrincipal principal,
                                          Model model, RedirectAttributes redirectAttributes) {
        try {
            FactureFournisseur facture = service.modifier(id, principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "La facture a été mise à jour.");
            return "redirect:/factures/" + facture.getId();
        } catch (BusinessException exception) {
            try {
                preparerFormulaire(model, form, true, service.trouver(id));
                model.addAttribute("erreur", exception.getMessage());
                return "factures/formulaire";
            } catch (BusinessException ignored) {
                redirectAttributes.addFlashAttribute("error", exception.getMessage());
                return "redirect:/factures";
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
                    "Facture validée : elle devient payable par la Finance.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/factures/" + id;
    }

    @PostMapping("/{id}/exception")
    public String autoriserException(@PathVariable Integer id,
                                     @RequestParam(required = false) String motif,
                                     @AuthenticationPrincipal AppUserPrincipal principal,
                                     RedirectAttributes redirectAttributes) {
        try {
            service.autoriserException(id, principal.getUtilisateur(), motif);
            redirectAttributes.addFlashAttribute("success",
                    "Exception autorisée : la facture devient payable malgré l'écart.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/factures/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id,
                            @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            service.supprimer(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "La facture a été supprimée.");
            return "redirect:/factures";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/factures/" + id;
        }
    }

    private void preparerFormulaire(Model model, FactureForm form, boolean edition,
                                    FactureFournisseur facture) {
        BonCommande bonCommande = service.bonCommande(form.getBonCommandeId());
        Map<Integer, BonCommandeLigne> lignesBc = new LinkedHashMap<>();
        for (BonCommandeLigne ligne : bonCommande.getLignes()) {
            lignesBc.put(ligne.getId(), ligne);
        }
        model.addAttribute("form", form);
        model.addAttribute("bonCommande", bonCommande);
        model.addAttribute("facture", facture);
        model.addAttribute("edition", edition);
        model.addAttribute("lignesBc", lignesBc);
        model.addAttribute("acceptees", service.quantitesAcceptees(bonCommande.getId()));
    }
}
