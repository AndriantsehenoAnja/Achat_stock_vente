package itu.ecole.dev.web;

import itu.ecole.dev.dto.ApprobationView;
import itu.ecole.dev.dto.ConfigurationApprobationForm;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.ApprobationService;
import itu.ecole.dev.service.DemandeAchatService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
@RequestMapping("/approbations")
public class ApprobationController {

    private final ApprobationService approbationService;
    private final DemandeAchatService demandeAchatService;

    public ApprobationController(ApprobationService approbationService,
                                 DemandeAchatService demandeAchatService) {
        this.approbationService = approbationService;
        this.demandeAchatService = demandeAchatService;
    }

    @GetMapping
    public String liste(@AuthenticationPrincipal AppUserPrincipal principal,
                        Model model) {
        Utilisateur utilisateur = principal.getUtilisateur();
        List<ApprobationView> demandes = approbationService.demandesEnAttente(utilisateur);

        model.addAttribute("demandes", demandes);
        model.addAttribute("actionsAttendues",
                approbationService.actionsAttendues(demandes, utilisateur));
        model.addAttribute("nombreBudgetsAVerifier", approbationService.nombreBudgetsAVerifier(demandes));
        model.addAttribute("regles", approbationService.regles());
        model.addAttribute("peutConfigurer", approbationService.peutConfigurer(utilisateur));
        model.addAttribute("estFinance", approbationService.estFinance(utilisateur));
        model.addAttribute("statistiques", demandeAchatService.statistiques());
        return "approbations/liste";
    }

    @GetMapping("/regles")
    public String regles(@AuthenticationPrincipal AppUserPrincipal principal,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = principal.getUtilisateur();
        if (!approbationService.peutConfigurer(utilisateur)) {
            redirectAttributes.addFlashAttribute("error",
                    "Seul le Directeur peut configurer les seuils d'approbation.");
            return "redirect:/approbations";
        }

        if (!model.containsAttribute("form")) {
            model.addAttribute("form", approbationService.formulaireRegles());
        }
        preparerModelRegles(model);
        return "approbations/regles";
    }

    @PostMapping("/regles")
    public String enregistrerRegles(@ModelAttribute("form") ConfigurationApprobationForm form,
                                    BindingResult result,
                                    @AuthenticationPrincipal AppUserPrincipal principal,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = principal.getUtilisateur();
        if (!approbationService.peutConfigurer(utilisateur)) {
            redirectAttributes.addFlashAttribute("error",
                    "Seul le Directeur peut configurer les seuils d'approbation.");
            return "redirect:/approbations";
        }

        if (!result.hasErrors()) {
            try {
                approbationService.enregistrerRegles(form, utilisateur);
                redirectAttributes.addFlashAttribute("success",
                        "Les seuils d'approbation ont été enregistrés.");
                return "redirect:/approbations/regles";
            } catch (BusinessException exception) {
                result.reject("business", exception.getMessage());
            }
        }

        model.addAttribute("form", approbationService.preparerAffichage(form));
        preparerModelRegles(model);
        return "approbations/regles";
    }

    private void preparerModelRegles(Model model) {
        model.addAttribute("roles", approbationService.rolesApprobateurs());
        model.addAttribute("regles", approbationService.regles());
    }
}
