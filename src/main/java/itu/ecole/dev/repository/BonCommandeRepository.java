package itu.ecole.dev.repository;

import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.enums.StatutBonCommande;
import itu.ecole.dev.entity.enums.StatutReception;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BonCommandeRepository extends JpaRepository<BonCommande, Integer> {

    @Query("""
            select distinct bc from BonCommande bc
            join fetch bc.fournisseur
            join fetch bc.acheteur
            left join fetch bc.lignes l
            left join fetch l.article
            left join fetch l.demandeAchatLigne
            order by bc.dateCommande desc, bc.id desc
            """)
    List<BonCommande> findAllDetails();

    @Query("""
            select distinct bc from BonCommande bc
            join fetch bc.fournisseur
            join fetch bc.acheteur
            left join fetch bc.lignes l
            left join fetch l.article
            left join fetch l.demandeAchatLigne daLigne
            left join fetch daLigne.demandeAchat
            where bc.id = :id
            """)
    Optional<BonCommande> findDetailById(@Param("id") Integer id);

    @Query("""
            select distinct bc from BonCommande bc
            join fetch bc.fournisseur
            left join fetch bc.lignes l
            left join fetch l.article
            where bc.statut in (itu.ecole.dev.entity.enums.StatutBonCommande.APPROUVE,
                                itu.ecole.dev.entity.enums.StatutBonCommande.PARTIELLEMENT_RECU)
            order by bc.dateCommande desc
            """)
    List<BonCommande> findRecevables();

    @Query("""
            select distinct bc from BonCommande bc
            join fetch bc.fournisseur
            left join fetch bc.lignes l
            left join fetch l.article
            where bc.id = :id
              and bc.statut in (itu.ecole.dev.entity.enums.StatutBonCommande.APPROUVE,
                                itu.ecole.dev.entity.enums.StatutBonCommande.PARTIELLEMENT_RECU)
            """)
    Optional<BonCommande> findRecevableById(@Param("id") Integer id);

    @Query("""
            select distinct bc from BonCommande bc
            join fetch bc.fournisseur
            join fetch bc.acheteur
            left join fetch bc.lignes l
            left join fetch l.article
            where bc.id = :id
            """)
    Optional<BonCommande> findWithLinesById(@Param("id") Integer id);

    Optional<BonCommande> findByNumero(String numero);

    List<BonCommande> findByStatut(StatutBonCommande statut);

    List<BonCommande> findByFournisseurId(Integer fournisseurId);

    @Query("select count(ligne) > 0 from BonCommandeLigne ligne where ligne.demandeAchatLigne.demandeAchat.id = :demandeAchatId")
    boolean existePourDemande(@Param("demandeAchatId") Integer demandeAchatId);

    @Query("select distinct bc from BonCommande bc join bc.lignes ligne join ligne.demandeAchatLigne daLigne where daLigne.demandeAchat.id = :demandeAchatId")
    Optional<BonCommande> trouverPourDemande(@Param("demandeAchatId") Integer demandeAchatId);

    @Query(value = "select prochain_numero_document('BC', 'BC')", nativeQuery = true)
    String prochainNumero();

    @Query("""
            select distinct bc from BonCommande bc
            join fetch bc.fournisseur
            join fetch bc.acheteur
            left join fetch bc.lignes l
            left join fetch l.article
            where exists (
                select 1 from Reception r
                where r.bonCommande = bc and r.statut = :statutReception
            )
            and not exists (
                select 1 from FactureFournisseur f where f.bonCommande = bc
            )
            order by bc.dateCommande desc, bc.id desc
            """)
    List<BonCommande> findFacturables(@Param("statutReception") StatutReception statutReception);
}
