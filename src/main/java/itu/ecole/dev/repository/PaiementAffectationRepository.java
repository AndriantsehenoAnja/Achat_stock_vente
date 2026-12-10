package itu.ecole.dev.repository;

import itu.ecole.dev.entity.PaiementAffectation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PaiementAffectationRepository extends JpaRepository<PaiementAffectation, Integer> {

    List<PaiementAffectation> findByPaiementFournisseurId(Integer paiementFournisseurId);

    List<PaiementAffectation> findByFactureFournisseurId(Integer factureFournisseurId);
}
