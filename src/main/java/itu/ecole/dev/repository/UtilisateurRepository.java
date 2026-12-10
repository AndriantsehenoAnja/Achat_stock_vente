package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {

    Optional<Utilisateur> findByMatricule(String matricule);

    List<Utilisateur> findByRole(RoleUtilisateur role);

    List<Utilisateur> findByActifTrue();
}
