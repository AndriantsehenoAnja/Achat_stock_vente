package itu.ecole.dev.web;

import itu.ecole.dev.dto.DemandeAchatForm;
import itu.ecole.dev.dto.WorkflowStepView;
import itu.ecole.dev.entity.Consultation;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.ConsultationService;
import itu.ecole.dev.service.DemandeAchatService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/demandes-achat")
public class DemandeAchatController {

    private final DemandeAchatService demandeAchatService;
    private final ConsultationService consultationService;

    public DemandeAchatController(DemandeAchatService demandeAchatService,
                                  ConsultationService consultationService) {
        this.demandeAchatService = demandeAchatService;
        this.consultationService = consultationService;
    }

    // ------------------------------------------------------------------
    // Liste
    // ------------------------------------------------------------------

    @GetMapping
    public String liste(@RequestParam(required = false) StatutDemandeAchat statut,
                        @RequestParam(required = false) Integer centreCoutId,
                        @RequestParam(required = false, defaultValue = "") String q,
                        Model model) {
        model.addAttribute("demandes", demandeAchatService.rechercher(statut, centreCoutId, q));
        model.addAttribute("statistiques", demandeAchatService.statistiques());
        model.addAttribute("centres", demandeAchatService.centresCout());
        model.addAttribute("statuts", StatutDemandeAchat.values());
        model.addAttribute("filtreStatut", statut);
        model.addAttribute("filtreCentre", centreCoutId);
        model.addAttribute("recherche", q);
        return "demandes/liste";
    }

    // ------------------------------------------------------------------
    // Création
    // ------------------------------------------------------------------

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        DemandeAchatForm form = new DemandeAchatForm();
        form.setDateSouhaitee(LocalDate.now().plusDays(7));
        demandeAchatService.centresCout().stream().findFirst()
                .ifPresent(centre -> form.setCentreCoutId(centre.getId()));

        preparerFormulaire(model, form, false, null, null);
        return "demandes/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") DemandeAchatForm form,
                        BindingResult result,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            preparerFormulaire(model, form, false, null, null);
            return "demandes/formulaire";
        }

        try {
            DemandeAchat demande = demandeAchatService.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "La demande " + demande.getNumero() + " a été créée en brouillon.");
            return "redirect:/demandes-achat/" + demande.getId();
        } catch (BusinessException exception) {
            result.reject("business", exception.getMessage());
            preparerFormulaire(model, form, false, null, null);
            return "demandes/formulaire";
        }
    }

    // ------------------------------------------------------------------
    // Détail
    // ------------------------------------------------------------------

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id,
                         @AuthenticationPrincipal AppUserPrincipal principal,
                         Model model) {
        Utilisateur utilisateur = principal.getUtilisateur();
        DemandeAchat demande = demandeAchatService.trouver(id);
        List<WorkflowStepView> workflow = demandeAchatService.workflow(demande, utilisateur);

        WorkflowStepView etapeCourante = workflow.stream()
                .filter(WorkflowStepView::isCourante)
                .findFirst()
                .orElse(null);

        model.addAttribute("demande", demande);
        model.addAttribute("workflow", workflow);
        model.addAttribute("etapeCourante", etapeCourante);
        model.addAttribute("circuitPrevisionnel", demandeAchatService.circuitRequis(demande.getTotalHt()));
        model.addAttribute("createurEtapeCourante", etapeCourante != null
                && demande.isCreePar(utilisateur)
                && etapeCourante.getRole() == utilisateur.getRole());
        model.addAttribute("peutModifier", demandeAchatService.peutModifier(demande, utilisateur));
        model.addAttribute("peutSupprimer", demandeAchatService.peutSupprimer(demande, utilisateur));
        model.addAttribute("peutSoumettre", demandeAchatService.peutSoumettre(demande, utilisateur));
        model.addAttribute("peutVerifierBudget", demandeAchatService.peutVerifierBudget(demande, utilisateur));
        model.addAttribute("peutApprouver", workflow.stream().anyMatch(WorkflowStepView::isActionnable));
        model.addAttribute("peutRejeter", workflow.stream().anyMatch(WorkflowStepView::isRejetable));

        Consultation consultation = consultationService
                .consultationPourDemande(id)
                .orElse(null);
        model.addAttribute("consultation", consultation);
        model.addAttribute("consultationOuverte", consultation != null && consultation.isOuverte());
        model.addAttribute("peutLancerConsultation", demande.getStatut() == StatutDemandeAchat.APPROUVE
                && consultationService.estAcheteur(utilisateur));
        return "demandes/detail";
    }

    // ------------------------------------------------------------------
    // Modification
    // ------------------------------------------------------------------

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Integer id,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        DemandeAchat demande = demandeAchatService.trouver(id);
        if (!demandeAchatService.peutModifier(demande, principal.getUtilisateur())) {
            redirectAttributes.addFlashAttribute("error",
                    "Cette demande ne peut plus être modifiée.");
            return "redirect:/demandes-achat/" + id;
        }

        DemandeAchatForm form = DemandeAchatForm.depuis(demande);
        preparerFormulaire(model, form, true, id, demande.getNumero());
        return "demandes/formulaire";
    }

    @PostMapping("/{id}")
    public String enregistrerModification(@PathVariable Integer id,
                                          @Valid @ModelAttribute("form") DemandeAchatForm form,
                                          BindingResult result,
                                          @AuthenticationPrincipal AppUserPrincipal principal,
                                          Model model,
                                          RedirectAttributes redirectAttributes) {
        DemandeAchat demande = null;
        try {
            demande = demandeAchatService.trouver(id);
        } catch (BusinessException ignored) {
            // Le service de modification produira le message définitif.
        }

        String numero = demande != null ? demande.getNumero() : null;
        if (result.hasErrors()) {
            preparerFormulaire(model, form, true, id, numero);
            return "demandes/formulaire";
        }

        try {
            DemandeAchat modifiee = demandeAchatService.modifier(id, principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "La demande " + modifiee.getNumero() + " a été mise à jour.");
            return "redirect:/demandes-achat/" + id;
        } catch (BusinessException exception) {
            result.reject("business", exception.getMessage());
            preparerFormulaire(model, form, true, id, numero);
            return "demandes/formulaire";
        }
    }

    // ------------------------------------------------------------------
    // Actions du workflow
    // ------------------------------------------------------------------

    @PostMapping("/{id}/soumettre")
    public String soumettre(@PathVariable Integer id,
                            @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        return executer(id, () -> demandeAchatService.soumettre(id, principal.getUtilisateur()),
                "La demande a été soumise pour validation.", redirectAttributes);
    }

    @PostMapping("/{id}/verifier-budget")
    public String verifierBudget(@PathVariable Integer id,
                                 @AuthenticationPrincipal AppUserPrincipal principal,
                                 RedirectAttributes redirectAttributes) {
        return executer(id, () -> demandeAchatService.verifierBudget(id, principal.getUtilisateur()),
                "La disponibilité budgétaire a été confirmée.", redirectAttributes);
    }

    @PostMapping("/{id}/approuver")
    public String approuver(@PathVariable Integer id,
                            @RequestParam(required = false) String commentaire,
                            @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        return executer(id, () -> demandeAchatService.approuver(id, principal.getUtilisateur(), commentaire),
                "Votre approbation a été enregistrée.", redirectAttributes);
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Integer id,
                          @RequestParam(required = false) String motif,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        return executer(id, () -> demandeAchatService.rejeter(id, principal.getUtilisateur(), motif),
                "La demande a été rejetée.", redirectAttributes);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id,
                            @AuthenticationPrincipal AppUserPrincipal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            demandeAchatService.supprimer(id, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "La demande a été supprimée.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/demandes-achat";
    }

    private String executer(Integer id, Runnable action, String message, RedirectAttributes redirectAttributes) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("success", message);
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/demandes-achat/" + id;
    }

    private void preparerFormulaire(Model model, DemandeAchatForm form, boolean edition,
                                    Integer demandeId, String numero) {
        model.addAttribute("form", form);
        model.addAttribute("articles", demandeAchatService.articlesActifs());
        model.addAttribute("centres", demandeAchatService.centresCout());
        model.addAttribute("edition", edition);
        model.addAttribute("demandeId", demandeId);
        model.addAttribute("numero", numero);
        model.addAttribute("aujourdhui", LocalDate.now());
    }
}
