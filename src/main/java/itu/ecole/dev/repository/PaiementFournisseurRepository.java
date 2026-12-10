package itu.ecole.dev.repository;

import itu.ecole.dev.entity.PaiementFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaiementFournisseurRepository extends JpaRepository<PaiementFournisseur, Integer> {

    Optional<PaiementFournisseur> findByNumeroReglement(String numeroReglement);

    List<PaiementFournisseur> findByFournisseurId(Integer fournisseurId);
}
