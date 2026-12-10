package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Fournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FournisseurRepository extends JpaRepository<Fournisseur, Integer> {

    Optional<Fournisseur> findByCode(String code);

    List<Fournisseur> findByActifTrue();
}
