package itu.ecole.dev.repository;

import itu.ecole.dev.entity.AvoirFournisseur;
import itu.ecole.dev.entity.enums.StatutAvoir;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvoirFournisseurRepository extends JpaRepository<AvoirFournisseur, Integer> {

    Optional<AvoirFournisseur> findByNumero(String numero);

    List<AvoirFournisseur> findByStatut(StatutAvoir statut);

    List<AvoirFournisseur> findByFournisseurId(Integer fournisseurId);

    List<AvoirFournisseur> findByFactureOrigineIdOrderByDateAvoirDesc(Integer factureOrigineId);

    boolean existsByFactureOrigineId(Integer factureOrigineId);

    @Query(value = "select prochain_numero_document('AVOIR', 'AV')", nativeQuery = true)
    String prochainNumero();

    @Query("""
            select distinct a from AvoirFournisseur a
            join fetch a.fournisseur
            left join fetch a.factureOrigine f
            left join fetch f.fournisseur
            left join fetch a.retourFournisseur r
            order by a.dateAvoir desc, a.id desc
            """)
    List<AvoirFournisseur> findAllDetails();

    @Query("""
            select distinct a from AvoirFournisseur a
            join fetch a.fournisseur
            left join fetch a.factureOrigine f
            left join fetch f.fournisseur
            left join fetch a.retourFournisseur r
            left join fetch r.fournisseur
            where a.id = :id
            """)
    Optional<AvoirFournisseur> findDetailById(@Param("id") Integer id);

    @Query("""
            select coalesce(sum(a.montantTtc), 0)
            from AvoirFournisseur a
            where a.factureOrigine.id = :factureId
              and a.statut = :statut
            """)
    BigDecimal sommeImputeeParFacture(@Param("factureId") Integer factureId,
                                      @Param("statut") StatutAvoir statut);
}
