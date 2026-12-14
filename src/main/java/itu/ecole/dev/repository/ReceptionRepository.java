package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Reception;
import itu.ecole.dev.entity.enums.StatutReception;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface ReceptionRepository extends JpaRepository<Reception, Integer> {

    boolean existsByBonCommandeId(Integer bonCommandeId);

    @Query(value = "select prochain_numero_document('RECEPTION', 'REC')", nativeQuery = true)
    String prochainNumero();

    @Query("""
            select distinct r from Reception r
            join fetch r.bonCommande bc
            join fetch bc.fournisseur
            join fetch r.magasinier
            order by r.dateReception desc, r.id desc
            """)
    List<Reception> findAllDetails();

    @Query("""
            select distinct r from Reception r
            join fetch r.bonCommande bc
            join fetch bc.fournisseur
            join fetch r.magasinier
            left join fetch r.valideePar
            left join fetch r.lignes l
            left join fetch l.bonCommandeLigne bl
            left join fetch bl.article
            left join fetch l.article a
            left join fetch l.depotDestination
            where r.id = :id
            """)
    Optional<Reception> findDetailById(@Param("id") Integer id);

    Optional<Reception> findByNumero(String numero);

    List<Reception> findByBonCommandeId(Integer bonCommandeId);

    List<Reception> findByStatut(StatutReception statut);

    @Query("""
            select distinct r from Reception r
            join fetch r.bonCommande bc
            join fetch bc.fournisseur
            left join fetch r.lignes l
            left join fetch l.bonCommandeLigne bl
            left join fetch bl.article
            left join fetch l.article a
            left join fetch l.depotDestination
            where r.statut = :statut
            order by r.dateReception desc, r.id desc
            """)
    List<Reception> findByStatutWithDetails(@Param("statut") StatutReception statut);

    @Query("""
            select distinct r from Reception r
            join fetch r.bonCommande bc
            join fetch bc.fournisseur
            left join fetch r.lignes l
            left join fetch l.bonCommandeLigne bl
            left join fetch bl.article
            left join fetch l.article a
            left join fetch l.depotDestination
            where bc.id = :bcId and r.statut = :statut
            order by r.dateReception asc
            """)
    List<Reception> findValideesParBonCommande(@Param("bcId") Integer bcId,
                                               @Param("statut") StatutReception statut);
}
