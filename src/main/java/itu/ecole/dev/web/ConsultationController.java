package itu.ecole.dev.web;

import itu.ecole.dev.dto.ComparaisonConsultation;
import itu.ecole.dev.dto.ConsultationForm;
import itu.ecole.dev.dto.ProformaForm;
import itu.ecole.dev.entity.Consultation;
import itu.ecole.dev.entity.ConsultationFournisseur;
import itu.ecole.dev.entity.ProformaFournisseur;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.CritereConsultation;
import itu.ecole.dev.entity.enums.StatutConsultation;
import itu.ecole.dev.entity.enums.StatutSollicitation;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.security.AppUserPrincipal;
import itu.ecole.dev.service.ConsultationService;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/consultations")
public class ConsultationController {

    private final ConsultationService consultationService;

    public ConsultationController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    // ------------------------------------------------------------------
    // Liste
    // ------------------------------------------------------------------

    @GetMapping
    public String liste(@RequestParam(required = false) StatutConsultation statut,
                        @RequestParam(required = false, defaultValue = "") String q,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model) {
        model.addAttribute("consultations", consultationService.rechercher(statut, q));
        model.addAttribute("statistiques", consultationService.statistiques());
        model.addAttribute("statuts", StatutConsultation.values());
        model.addAttribute("filtreStatut", statut);
        model.addAttribute("recherche", q);
        model.addAttribute("peutCreer", consultationService.estAcheteur(principal.getUtilisateur()));
        return "consultations/liste";
    }

    // ------------------------------------------------------------------
    // Création / modification
    // ------------------------------------------------------------------

    @GetMapping("/nouvelle")
    public String nouvelle(@RequestParam(required = false) Integer demandeId,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (!consultationService.estAcheteur(principal.getUtilisateur())) {
            redirectAttributes.addFlashAttribute("error",
                    "Seul le rôle Acheteur peut lancer une consultation fournisseurs.");
            return "redirect:/consultations";
        }

        ConsultationForm form = new ConsultationForm();
        form.setDateLimite(LocalDate.now().plusDays(14));
        form.setCritereDecision(CritereConsultation.GLOBAL);
        form.setDemandeAchatId(demandeId);

        preparerFormulaire(model, form, false, null, null, Set.of());
        return "consultations/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") ConsultationForm form,
                        BindingResult result,
                        @AuthenticationPrincipal AppUserPrincipal principal,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            preparerFormulaire(model, form, false, null, null, Set.of());
            return "consultations/formulaire";
        }

        try {
            Consultation consultation = consultationService.creer(principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success",
                    "La consultation " + consultation.getNumero() + " a été ouverte.");
            return "redirect:/consultations/" + consultation.getId();
        } catch (BusinessException exception) {
            result.reject("business", exception.getMessage());
            preparerFormulaire(model, form, false, null, null, Set.of());
            return "consultations/formulaire";
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Integer id,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = principal.getUtilisateur();
        try {
            Consultation consultation = consultationService.trouver(id);
            if (!consultationService.peutGerer(consultation, utilisateur)) {
                redirectAttributes.addFlashAttribute("error",
                        "Cette consultation ne peut plus être modifiée.");
                return "redirect:/consultations/" + id;
            }
            ConsultationForm form = consultationService.preparerModification(id, utilisateur);
            preparerFormulaire(model, form, true, consultation.getId(), consultation.getNumero(),
                    consultationService.fournisseursAvecDevis(id));
            model.addAttribute("demandeEdition", consultation.getDemandeAchat());
            return "consultations/formulaire";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/consultations/" + id;
        }
    }

    @PostMapping("/{id}")
    public String enregistrerModification(@PathVariable Integer id,
                                          @Valid @ModelAttribute("form") ConsultationForm form,
                                          BindingResult result,
                                          @AuthenticationPrincipal AppUserPrincipal principal,
                                          Model model,
                                          RedirectAttributes redirectAttributes) {
        Utilisateur utilisateur = principal.getUtilisateur();
        if (result.hasErrors()) {
            preparerFormulaire(model, form, true, id, numeroConsultation(id),
                    consultationService.fournisseursAvecDevis(id));
            ajouterDemandeEdition(model, id);
            return "consultations/formulaire";
        }

        try {
            Consultation consultation = consultationService.modifier(id, utilisateur, form);
            redirectAttributes.addFlashAttribute("success",
                    "La consultation " + consultation.getNumero() + " a été mise à jour.");
            return "redirect:/consultations/" + id;
        } catch (BusinessException exception) {
            result.reject("business", exception.getMessage());
            preparerFormulaire(model, form, true, id, numeroConsultation(id),
                    consultationService.fournisseursAvecDevis(id));
            ajouterDemandeEdition(model, id);
            return "consultations/formulaire";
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
        Consultation consultation = consultationService.trouver(id);
        List<ConsultationFournisseur> sollicitations = consultationService.sollicitations(consultation);
        List<ProformaFournisseur> proformas = consultationService.proformas(consultation);
        ComparaisonConsultation comparaison = consultationService.comparer(consultation, proformas);

        Map<Integer, ProformaFournisseur> proformaParFournisseur = new LinkedHashMap<>();
        for (ProformaFournisseur proforma : proformas) {
            proformaParFournisseur.put(proforma.getFournisseur().getId(), proforma);
        }

        model.addAttribute("consultation", consultation);
        model.addAttribute("bonCommande", consultationService
                .bonCommandePourDemande(consultation.getDemandeAchat().getId()).orElse(null));
        model.addAttribute("sollicitations", sollicitations);
        model.addAttribute("proformas", proformas);
        model.addAttribute("comparaison", comparaison);
        model.addAttribute("proformaParFournisseur", proformaParFournisseur);
        long nombreReponses = sollicitations.stream()
                .filter(ConsultationFournisseur::isRepondu)
                .count();
        model.addAttribute("nombreFournisseurs", sollicitations.size());
        model.addAttribute("nombreReponses", nombreReponses);
        model.addAttribute("tauxReponse", sollicitations.isEmpty()
                ? 0
                : Math.round(nombreReponses * 100f / sollicitations.size()));
        model.addAttribute("peutGerer", consultationService.peutGerer(consultation, utilisateur));
        model.addAttribute("peutCloturer", consultationService.peutCloturer(
                consultation, utilisateur, proformas.size()));
        model.addAttribute("estAcheteur", consultationService.estAcheteur(utilisateur));
        model.addAttribute("aujourdhui", LocalDate.now());
        return "consultations/detail";
    }

    // ------------------------------------------------------------------
    // Pro-formas
    // ------------------------------------------------------------------

    @GetMapping("/{id}/proformas/{fournisseurId}")
    public String proforma(@PathVariable Integer id,
                           @PathVariable Integer fournisseurId,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            ProformaForm form = consultationService.preparerProforma(
                    id, fournisseurId, principal.getUtilisateur());
            preparerProformaModel(model, id, fournisseurId, form);
            return "consultations/proforma";
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/consultations/" + id;
        }
    }

    @PostMapping("/{id}/proformas/{fournisseurId}")
    public String enregistrerProforma(@PathVariable Integer id,
                                      @PathVariable Integer fournisseurId,
                                      @Valid @ModelAttribute("form") ProformaForm form,
                                      BindingResult result,
                                      @AuthenticationPrincipal AppUserPrincipal principal,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            preparerProformaModel(model, id, fournisseurId, form);
            return "consultations/proforma";
        }

        try {
            consultationService.enregistrerProforma(
                    id, fournisseurId, principal.getUtilisateur(), form);
            redirectAttributes.addFlashAttribute("success", "La pro-forma a été enregistrée.");
            return "redirect:/consultations/" + id;
        } catch (BusinessException exception) {
            result.reject("business", exception.getMessage());
            preparerProformaModel(model, id, fournisseurId, form);
            return "consultations/proforma";
        }
    }

    @PostMapping("/{id}/proformas/{proformaId}/supprimer")
    public String supprimerProforma(@PathVariable Integer id,
                                    @PathVariable Integer proformaId,
                                    @AuthenticationPrincipal AppUserPrincipal principal,
                                    RedirectAttributes redirectAttributes) {
        try {
            consultationService.supprimerProforma(id, proformaId, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success", "La pro-forma a été supprimée.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    @PostMapping("/{id}/fournisseurs/{sollicitationId}/statut")
    public String changerStatutSollicitation(@PathVariable Integer id,
                                             @PathVariable Integer sollicitationId,
                                             @RequestParam(required = false) StatutSollicitation statut,
                                             @AuthenticationPrincipal AppUserPrincipal principal,
                                             RedirectAttributes redirectAttributes) {
        try {
            consultationService.changerStatutSollicitation(
                    id, sollicitationId, statut, principal.getUtilisateur());
            redirectAttributes.addFlashAttribute("success",
                    "Le statut de la sollicitation a été mis à jour.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Integer id,
                          @RequestParam(required = false) String motif,
                          @AuthenticationPrincipal AppUserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        try {
            consultationService.annuler(id, principal.getUtilisateur(), motif);
            redirectAttributes.addFlashAttribute("success", "La consultation a été annulée.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    @PostMapping("/{id}/cloturer")
    public String cloturer(@PathVariable Integer id,
                           @RequestParam(required = false) Integer proformaId,
                           @RequestParam(required = false) String commentaireDecision,
                           @AuthenticationPrincipal AppUserPrincipal principal,
                           RedirectAttributes redirectAttributes) {
        try {
            Consultation consultation = consultationService.cloturer(
                    id, principal.getUtilisateur(), proformaId, commentaireDecision);
            redirectAttributes.addFlashAttribute("success",
                    "La consultation " + consultation.getNumero()
                            + " est clôturée. Le bon de commande a été créé et est prêt à être envoyé au fournisseur.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    // ------------------------------------------------------------------
    // Préparation des modèles
    // ------------------------------------------------------------------

    private void preparerFormulaire(Model model,
                                    ConsultationForm form,
                                    boolean edition,
                                    Integer consultationId,
                                    String numero,
                                    Set<Integer> fournisseursAvecDevis) {
        model.addAttribute("form", form);
        model.addAttribute("demandes", consultationService.demandesAConsulter());
        model.addAttribute("fournisseurs", consultationService.fournisseursActifs());
        model.addAttribute("criteres", CritereConsultation.values());
        model.addAttribute("edition", edition);
        model.addAttribute("consultationId", consultationId);
        model.addAttribute("numero", numero);
        model.addAttribute("fournisseursAvecDevis", fournisseursAvecDevis);
        model.addAttribute("aujourdhui", LocalDate.now());
    }

    private void preparerProformaModel(Model model,
                                       Integer consultationId,
                                       Integer fournisseurId,
                                       ProformaForm form) {
        Consultation consultation = consultationService.trouver(consultationId);
        form.setConsultationId(consultation.getId());
        form.setConsultationNumero(consultation.getNumero());
        form.setDemandeNumero(consultation.getDemandeAchat().getNumero());
        model.addAttribute("consultation", consultation);
        model.addAttribute("fournisseur", consultationService.fournisseurDe(consultationId, fournisseurId));
        model.addAttribute("form", form);
        model.addAttribute("edition", consultationService.aDejaUnDevis(consultationId, fournisseurId));
        model.addAttribute("aujourdhui", LocalDate.now());
    }

    private void ajouterDemandeEdition(Model model, Integer id) {
        try {
            model.addAttribute("demandeEdition", consultationService.trouver(id).getDemandeAchat());
        } catch (BusinessException ignored) {
            // Le formulaire affichera simplement l'identifiant de la demande.
        }
    }

    private String numeroConsultation(Integer id) {
        try {
            return consultationService.trouver(id).getNumero();
        } catch (BusinessException ignored) {
            return null;
        }
    }
}
