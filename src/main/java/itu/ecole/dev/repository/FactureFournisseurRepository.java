package itu.ecole.dev.repository;

import itu.ecole.dev.entity.FactureFournisseur;
import itu.ecole.dev.entity.enums.StatutPaiementFacture;
import itu.ecole.dev.entity.enums.StatutValidationFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FactureFournisseurRepository extends JpaRepository<FactureFournisseur, Integer> {

    boolean existsByBonCommandeId(Integer bonCommandeId);

    Optional<FactureFournisseur> findByNumeroInterne(String numeroInterne);

    Optional<FactureFournisseur> findByFournisseurIdAndNumeroFactureFournisseur(
            Integer fournisseurId, String numeroFactureFournisseur);

    List<FactureFournisseur> findByStatutValidation(StatutValidationFacture statutValidation);

    List<FactureFournisseur> findByStatutPaiement(StatutPaiementFacture statutPaiement);
}
