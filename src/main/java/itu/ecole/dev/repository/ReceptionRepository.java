package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.enums.StatutReception;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReceptionRepository extends JpaRepository<Reception, Integer> {

    boolean existsByBonCommandeId(Integer bonCommandeId);

    Optional<Reception> findByNumero(String numero);

    List<Reception> findByBonCommandeId(Integer bonCommandeId);

    List<Reception> findByStatut(StatutReception statut);
}
