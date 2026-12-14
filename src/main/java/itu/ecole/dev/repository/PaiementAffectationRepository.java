package itu.ecole.dev.repository;

import itu.ecole.dev.entity.PaiementAffectation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PaiementAffectationRepository extends JpaRepository<PaiementAffectation, Integer> {

    List<PaiementAffectation> findByPaiementFournisseurId(Integer paiementFournisseurId);

    List<PaiementAffectation> findByFactureFournisseurId(Integer factureFournisseurId);

    @Query("""
            select a from PaiementAffectation a
            join fetch a.paiementFournisseur p
            join fetch p.fournisseur
            join fetch p.utilisateur
            where a.factureFournisseur.id = :factureId
            order by p.datePaiement desc, p.id desc
            """)
    List<PaiementAffectation> findDetailsByFactureId(@Param("factureId") Integer factureId);

    @Query("""
            select coalesce(sum(a.montantAffecte), 0)
            from PaiementAffectation a
            where a.factureFournisseur.id = :factureId
            """)
    BigDecimal sommeAffecteeParFacture(@Param("factureId") Integer factureId);
}
