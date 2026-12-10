package itu.ecole.dev.repository;

import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DemandeAchatRepository extends JpaRepository<DemandeAchat, Integer> {

    Optional<DemandeAchat> findByNumero(String numero);

    List<DemandeAchat> findByStatut(StatutDemandeAchat statut);

    List<DemandeAchat> findByDemandeurId(Integer demandeurId);

    long countByStatut(StatutDemandeAchat statut);

    /**
     * Charge une demande avec toutes ses relations utiles à l'affichage.
     */
    @Query("""
            select distinct d from DemandeAchat d
            join fetch d.demandeur
            join fetch d.centreCout
            left join fetch d.decidePar
            left join fetch d.lignes l
            left join fetch l.article
            where d.id = :id
            """)
    Optional<DemandeAchat> findDetailById(@Param("id") Integer id);

    /**
     * Liste filtrable des demandes. Les relations sont chargées en une seule
     * requête pour rester utilisables hors transaction (open-in-view=false).
     */
    @Query("""
            select distinct d from DemandeAchat d
            join fetch d.demandeur u
            join fetch d.centreCout c
            left join fetch d.lignes l
            left join fetch l.article
            where (:statut is null or d.statut = :statut)
              and (:centreCoutId is null or c.id = :centreCoutId)
              and (:q is null or :q = ''
                   or lower(d.numero) like lower(concat('%', :q, '%'))
                   or lower(d.justification) like lower(concat('%', :q, '%'))
                   or lower(u.nom) like lower(concat('%', :q, '%'))
                   or lower(c.libelle) like lower(concat('%', :q, '%')))
            order by d.dateDemande desc, d.id desc
            """)
    List<DemandeAchat> rechercher(@Param("statut") StatutDemandeAchat statut,
                                  @Param("centreCoutId") Integer centreCoutId,
                                  @Param("q") String q);

    /**
     * Demandes d'un statut avec les relations nécessaires au tableau de bord
     * d'approbation, chargées hors session.
     */
    @Query("""
            select distinct d from DemandeAchat d
            join fetch d.demandeur
            join fetch d.centreCout
            left join fetch d.lignes l
            left join fetch l.article
            where d.statut = :statut
            order by d.dateSoumission asc, d.id asc
            """)
    List<DemandeAchat> findByStatutAvecDetails(@Param("statut") StatutDemandeAchat statut);

    /**
     * Utilise la fonction PostgreSQL installée par la migration V2.
     */
    @Query(value = "select prochain_numero_document('DA', 'DA')", nativeQuery = true)
    String prochainNumero();
}
