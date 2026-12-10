package itu.ecole.dev.security;

import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentification de démonstration : le matricule est l'identifiant et tous
 * les comptes partagent le mot de passe défini par app.demo-password.
 *
 * <p>La table utilisateur ne contient pas de mot de passe dans le schéma du
 * module achat. Cette classe isole cette règle pour pouvoir la remplacer par
 * un vrai stockage de hash plus tard.</p>
 */
@Service
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;
    private final String demoPassword;

    public UtilisateurDetailsService(UtilisateurRepository utilisateurRepository,
                                     @Value("${app.demo-password:demo123}") String demoPassword) {
        this.utilisateurRepository = utilisateurRepository;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String matricule) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByMatricule(matricule)
                .filter(u -> Boolean.TRUE.equals(u.getActif()))
                .orElseThrow(() -> new UsernameNotFoundException("Aucun utilisateur actif : " + matricule));

        // Le préfixe {noop} est compris par le DelegatingPasswordEncoder.
        return new AppUserPrincipal(utilisateur, "{noop}" + demoPassword);
    }
}
