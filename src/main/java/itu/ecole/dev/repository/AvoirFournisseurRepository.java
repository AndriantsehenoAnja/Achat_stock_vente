package itu.ecole.dev.repository;

import itu.ecole.dev.entity.AvoirFournisseur;
import itu.ecole.dev.entity.enums.StatutAvoir;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvoirFournisseurRepository extends JpaRepository<AvoirFournisseur, Integer> {

    Optional<AvoirFournisseur> findByNumero(String numero);

    List<AvoirFournisseur> findByStatut(StatutAvoir statut);

    List<AvoirFournisseur> findByFournisseurId(Integer fournisseurId);
}
