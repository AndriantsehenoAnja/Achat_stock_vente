package itu.ecole.dev.repository;

import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.enums.StatutBonCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BonCommandeRepository extends JpaRepository<BonCommande, Integer> {

    Optional<BonCommande> findByNumero(String numero);

    List<BonCommande> findByStatut(StatutBonCommande statut);

    List<BonCommande> findByFournisseurId(Integer fournisseurId);
}
