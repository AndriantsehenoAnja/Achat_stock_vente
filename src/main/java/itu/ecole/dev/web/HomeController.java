package itu.ecole.dev.web;

import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.repository.UtilisateurRepository;
import itu.ecole.dev.security.AppUserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Comparator;
import java.util.List;

@Controller
public class HomeController {

    private final UtilisateurRepository utilisateurRepository;
    private final String demoPassword;

    public HomeController(UtilisateurRepository utilisateurRepository,
                          @Value("${app.demo-password:demo123}") String demoPassword) {
        this.utilisateurRepository = utilisateurRepository;
        this.demoPassword = demoPassword;
    }

    @GetMapping("/")
    public String accueil() {
        return "redirect:/demandes-achat";
    }

    @GetMapping("/login")
    public String connexion(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
        if (principal != null) {
            return "redirect:/demandes-achat";
        }

        List<Utilisateur> utilisateurs = utilisateurRepository.findByActifTrue();
        utilisateurs.sort(Comparator
                .comparing((Utilisateur u) -> u.getRole().ordinal())
                .thenComparing(Utilisateur::getNom));

        model.addAttribute("utilisateursDemo", utilisateurs);
        model.addAttribute("demoPassword", demoPassword);
        return "login";
    }
}
