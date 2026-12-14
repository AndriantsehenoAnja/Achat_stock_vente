package itu.ecole.dev.repository;

import itu.ecole.dev.entity.RetourFournisseur;
import itu.ecole.dev.entity.enums.StatutRetourFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface RetourFournisseurRepository extends JpaRepository<RetourFournisseur, Integer> {

    Optional<RetourFournisseur> findByNumero(String numero);

    List<RetourFournisseur> findByFournisseurId(Integer fournisseurId);

    List<RetourFournisseur> findByStatut(StatutRetourFournisseur statut);

    List<RetourFournisseur> findByStatutOrderByDateRetourDesc(StatutRetourFournisseur statut);

    @Query("""
            select distinct r from RetourFournisseur r
            join fetch r.fournisseur
            left join fetch r.reception rec
            left join fetch rec.bonCommande bc
            left join fetch bc.fournisseur
            where r.statut = :statut
            order by r.dateRetour desc, r.id desc
            """)
    List<RetourFournisseur> findDetailsByStatut(@Param("statut") StatutRetourFournisseur statut);

    @Query(value = "select prochain_numero_document('RETOUR', 'RET')", nativeQuery = true)
    String prochainNumero();

    @Query("""
            select distinct r from RetourFournisseur r
            join fetch r.fournisseur
            left join fetch r.reception rec
            left join fetch rec.bonCommande bc
            left join fetch bc.fournisseur
            order by r.dateRetour desc, r.id desc
            """)
    List<RetourFournisseur> findAllDetails();

    @Query("""
            select distinct r from RetourFournisseur r
            join fetch r.fournisseur
            left join fetch r.reception rec
            left join fetch rec.bonCommande bc
            left join fetch bc.fournisseur
            left join fetch r.lignes l
            left join fetch l.article
            left join fetch l.depot
            left join fetch l.bonCommandeLigne bl
            left join fetch bl.article
            left join fetch bl.bonCommande
            where r.id = :id
            """)
    Optional<RetourFournisseur> findDetailById(@Param("id") Integer id);
}
