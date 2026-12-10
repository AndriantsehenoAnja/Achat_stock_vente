package itu.ecole.dev.repository;

import itu.ecole.dev.entity.Consultation;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.enums.StatutConsultation;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ConsultationRepository extends JpaRepository<Consultation, Integer> {

    Optional<Consultation> findByNumero(String numero);

    boolean existsByDemandeAchatIdAndStatut(Integer demandeAchatId, StatutConsultation statut);

    Optional<Consultation> findFirstByDemandeAchatIdOrderByDateCreationDesc(Integer demandeAchatId);

    long countByStatut(StatutConsultation statut);

    /**
     * Charge une consultation avec ses relations d'en-tête. Les sollicitations
     * et les pro-formas sont chargées séparément pour éviter les produits
     * cartésiens entre collections.
     */
    @Query("""
            select c from Consultation c
            join fetch c.demandeAchat d
            join fetch d.demandeur
            join fetch d.centreCout
            left join fetch d.lignes dl
            left join fetch dl.article
            join fetch c.acheteur
            left join fetch c.cloturePar
            left join fetch c.proformaRetenue p
            left join fetch p.fournisseur
            where c.id = :id
            """)
    Optional<Consultation> findDetailById(@Param("id") Integer id);

    /**
     * Liste filtrable des consultations, avec les fournisseurs sollicités pour
     * afficher le taux de réponse sans requête supplémentaire.
     */
    @Query("""
            select distinct c from Consultation c
            join fetch c.demandeAchat d
            join fetch d.demandeur
            join fetch c.acheteur
            left join fetch c.sollicitations s
            left join fetch s.fournisseur f
            left join fetch c.proformaRetenue p
            left join fetch p.fournisseur
            where (:statut is null or c.statut = :statut)
              and (:q is null or :q = ''
                   or lower(c.numero) like lower(concat('%', :q, '%'))
                   or lower(d.numero) like lower(concat('%', :q, '%'))
                   or lower(d.justification) like lower(concat('%', :q, '%'))
                   or lower(c.acheteur.nom) like lower(concat('%', :q, '%'))
                   or lower(f.raisonSociale) like lower(concat('%', :q, '%')))
            order by c.dateCreation desc, c.id desc
            """)
    List<Consultation> rechercher(@Param("statut") StatutConsultation statut,
                                  @Param("q") String q);

    /**
     * Demandes d'achat approuvées qui ne font pas déjà l'objet d'une
     * consultation ouverte.
     */
    @Query("""
            select distinct d from DemandeAchat d
            join fetch d.demandeur
            join fetch d.centreCout
            left join fetch d.lignes l
            left join fetch l.article
            where d.statut = :statut
              and not exists (
                  select c.id from Consultation c
                  where c.demandeAchat = d
                    and c.statut = :statutConsultation
              )
            order by d.dateSouhaitee asc, d.id desc
            """)
    List<DemandeAchat> findDemandesAConsulter(
            @Param("statut") StatutDemandeAchat statut,
            @Param("statutConsultation") StatutConsultation statutConsultation);

    /**
     * Utilise la fonction PostgreSQL installée par la migration V2.
     */
    @Query(value = "select prochain_numero_document('CONSULTATION', 'CF')", nativeQuery = true)
    String prochainNumero();
}
