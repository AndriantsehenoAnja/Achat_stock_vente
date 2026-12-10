package itu.ecole.dev.web;

import itu.ecole.dev.security.AppUserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {

    @ModelAttribute
    public void ajouterUtilisateurCourant(Model model,
                                          @AuthenticationPrincipal AppUserPrincipal principal) {
        if (principal != null) {
            model.addAttribute("currentUser", principal.getUtilisateur());
        }
    }
}
